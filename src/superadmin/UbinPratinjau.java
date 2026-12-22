package superadmin;

import javax.swing.JPanel;

/**
 * Dasar ubin pratinjau pada tab MONITORING dashboard Super Administrator.
 *
 * Turunannya menampilkan pratinjau dari satu instance SIMRS: layar desktop
 * ({@link UbinLayar}) atau keluaran konsol ({@link UbinTerminal}).
 */
abstract class UbinPratinjau extends JPanel {
    /** Mulai menyambung dan menampilkan pratinjau. */
    abstract void mulai();

    /** Hentikan penampil dan putuskan sambungan. */
    abstract void hentikan();

    /** Arahkan ubin ke target baru; sambungan disegarkan bila alamat/port berubah. */
    abstract void perbaruiTarget(String alamatIp, int port);
}
