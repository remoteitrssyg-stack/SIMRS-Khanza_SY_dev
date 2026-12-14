package fungsi;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import java.sql.SQLException;
import java.util.function.Consumer;

/** Poll ringan di background; semua state UI dan callback hanya di EDT. */
public final class LoginSessionMonitor {
    private static final int MAX_CONSECUTIVE_TRANSIENT_FAILURES = 3;
    private final LoginSessionGuard guard;
    private final Consumer<Boolean> onLost;
    private final Timer timer;
    private volatile LoginSessionGuard.Ticket ticket;
    private SwingWorker<Boolean, Void> worker;
    private int consecutiveTransientFailures;

    public LoginSessionMonitor(LoginSessionGuard guard, Consumer<Boolean> onLost) {
        this(guard, onLost, 2000);
    }

    /** Interval khusus juga memungkinkan pengujian tanpa menunggu dua detik. */
    public LoginSessionMonitor(LoginSessionGuard guard, Consumer<Boolean> onLost, int interval) {
        if (guard == null || onLost == null || interval <= 0) throw new IllegalArgumentException("Pemantau sesi tidak valid.");
        this.guard = guard;
        this.onLost = onLost;
        timer = new Timer(interval, event -> check());
        timer.setCoalesce(true);
    }

    public LoginSessionGuard.Ticket ticket() { return ticket; }

    public void start(LoginSessionGuard.Ticket next) {
        requireEdt();
        if (next == null) throw new IllegalArgumentException("Ticket login belum tersedia.");
        if (ticket == next) return;
        stop(true);
        ticket = next;
        timer.start();
        check();
    }

    public void stop(boolean release) {
        requireEdt();
        LoginSessionGuard.Ticket old = ticket;
        ticket = null;
        timer.stop();
        consecutiveTransientFailures = 0;
        // Worker lama boleh selesai; hasilnya tidak boleh mengakhiri sesi baru.
        worker = null;
        if (release) discard(old);
    }

    public void discard(LoginSessionGuard.Ticket old) {
        if (old == null) return;
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception {
                guard.release(old);
                return null;
            }
            @Override protected void done() {
                try { get(); }
                catch (Exception ignored) {
                    // Sisa row setelah aplikasi/koneksi terputus tidak menghalangi
                    // login baru: claim berikutnya selalu mengganti token.
                }
            }
        }.execute();
    }

    public void releaseOnShutdown() {
        LoginSessionGuard.Ticket current = ticket;
        if (current == null) return;
        try {
            guard.release(current);
        } catch (SQLException | RuntimeException failure) {
            LoginFailureDiagnostics.log(failure, LoginFailureDiagnostics.Stage.SESSION_CHECK);
        }
    }

    private void check() {
        if (ticket == null || worker != null) return;
        final LoginSessionGuard.Ticket checked = ticket;
        worker = new SwingWorker<Boolean, Void>() {
            @Override protected Boolean doInBackground() throws Exception {
                return guard.isCurrent(checked);
            }
            @Override protected void done() {
                if (worker != this || ticket != checked) return;
                worker = null;
                final boolean valid;
                try {
                    valid = get();
                } catch (Exception exception) {
                    LoginFailureDiagnostics.Reason reason = LoginFailureDiagnostics.reason(
                            exception, LoginFailureDiagnostics.Stage.SESSION_CHECK);
                    LoginFailureDiagnostics.log(exception, LoginFailureDiagnostics.Stage.SESSION_CHECK);
                    if ((reason == LoginFailureDiagnostics.Reason.NETWORK
                            || reason == LoginFailureDiagnostics.Reason.TIMEOUT
                            || reason == LoginFailureDiagnostics.Reason.BUSY)
                            && ++consecutiveTransientFailures < MAX_CONSECUTIVE_TRANSIENT_FAILURES) {
                        return;
                    }
                    stop(true);
                    onLost.accept(true);
                    return;
                }
                consecutiveTransientFailures = 0;
                if (!valid) {
                    stop(true);
                    onLost.accept(false);
                }
            }
        };
        worker.execute();
    }

    private static void requireEdt() {
        if (!SwingUtilities.isEventDispatchThread()) throw new IllegalStateException("Pemantau sesi harus di EDT.");
    }
}
