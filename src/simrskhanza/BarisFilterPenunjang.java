package simrskhanza;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

/** Baris filter tetap sejajar; jendela sempit memakai scroll horizontal. */
final class BarisFilterPenunjang extends JScrollPane {
    private final JPanel baris;
    private final Container induk;
    private final int tinggiAwal;

    static void pasang(JPanel baris, Container induk) {
        induk.remove(baris);
        BarisFilterPenunjang scroll = new BarisFilterPenunjang(baris, induk);
        induk.add(scroll, java.awt.BorderLayout.PAGE_START);
        induk.revalidate();
        induk.repaint();
    }

    private BarisFilterPenunjang(JPanel panel, Container parent) {
        super(panel, VERTICAL_SCROLLBAR_NEVER, HORIZONTAL_SCROLLBAR_AS_NEEDED);
        baris = panel;
        induk = parent;
        tinggiAwal = Math.max(43, panel.getPreferredSize().height);
        FlowLayout lama = panel.getLayout() instanceof FlowLayout
                ? (FlowLayout) panel.getLayout() : new FlowLayout(FlowLayout.LEFT, 5, 9);
        panel.setLayout(new LayoutSatuBaris(lama.getHgap(), lama.getVgap()));
        // Preferred size generated (44 x 43/44) tidak menghitung isi baris.
        panel.setPreferredSize(null);
        panel.setMinimumSize(null);
        setBorder(BorderFactory.createEmptyBorder());
        setOpaque(false);
        getViewport().setOpaque(false);
        getHorizontalScrollBar().setUnitIncrement(24);
        setPreferredSize(new Dimension(44, tinggiAwal));

        ComponentAdapter perubahan = new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent evt) { perbaruiUkuran(); }
            @Override public void componentShown(ComponentEvent evt) { perbaruiUkuran(); }
            @Override public void componentHidden(ComponentEvent evt) { perbaruiUkuran(); }
        };
        PropertyChangeListener ukuran = new PropertyChangeListener() {
            @Override public void propertyChange(PropertyChangeEvent evt) {
                if ("preferredSize".equals(evt.getPropertyName())) perbaruiUkuran();
            }
        };
        getViewport().addComponentListener(perubahan);
        for (Component komponen : panel.getComponents()) {
            // Label filter disesuaikan ke panjang teks, tanpa mengubah nilai/input.
            if (komponen instanceof JLabel) {
                JLabel label = (JLabel) komponen;
                String teks = label.getText();
                if (label.getIcon() == null && teks != null && !teks.trim().equals("")
                        && !teks.toLowerCase(java.util.Locale.ROOT).startsWith("<html")) {
                    Dimension ukuranLabel = label.getPreferredSize();
                    label.setPreferredSize(new Dimension(
                            label.getFontMetrics(label.getFont()).stringWidth(teks) + 10,
                            ukuranLabel.height));
                }
            }
            komponen.addComponentListener(perubahan);
            komponen.addPropertyChangeListener(ukuran);
        }
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() { perbaruiUkuran(); }
        });
    }

    private void perbaruiUkuran() {
        Dimension isi = baris.getLayout().preferredLayoutSize(baris);
        int lebar = getViewport().getExtentSize().width;
        int tinggi = Math.max(tinggiAwal, isi.height);
        if (lebar > 0 && isi.width > lebar) {
            tinggi += getHorizontalScrollBar().getPreferredSize().height;
        }
        if (getPreferredSize().height != tinggi) {
            setPreferredSize(new Dimension(44, tinggi));
            induk.revalidate();
        }
        baris.revalidate();
        baris.repaint();
    }

    private static final class LayoutSatuBaris extends FlowLayout {
        LayoutSatuBaris(int hgap, int vgap) { super(LEFT, hgap, vgap); }

        @Override public void layoutContainer(Container target) {
            synchronized (target.getTreeLock()) {
                Insets tepi = target.getInsets();
                int x = tepi.left + getHgap();
                int tinggiIsi = target.getHeight() - tepi.top - tepi.bottom;
                for (Component komponen : target.getComponents()) {
                    if (!komponen.isVisible()) continue;
                    Dimension ukuran = komponen.getPreferredSize();
                    int y = tepi.top + Math.max(getVgap(), (tinggiIsi - ukuran.height) / 2);
                    komponen.setBounds(x, y, ukuran.width, ukuran.height);
                    x += ukuran.width + getHgap();
                }
            }
        }
    }
}
