package widget;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.event.MouseEvent;
import javax.swing.JPopupMenu;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.Font;
import javax.swing.UIManager;
import javax.swing.table.JTableHeader;
import java.util.Locale;

/**
 *
 * @author usu
 */
public class Table extends JTable {

    /*
     * Serial version UID
     */
    private static final long serialVersionUID = 1L;
    private JPopupMenu rowPopupMenu;
    private Runnable popupSelectionHandler;

    public Table() {
        super();
        setDefaults();
        applyTableDefaults();
    }

    @Override
    protected void processMouseEvent(MouseEvent event) {
        if (event.isPopupTrigger() && rowPopupMenu != null) {
            int row = rowAtPoint(event.getPoint());
            int column = columnAtPoint(event.getPoint());
            super.processMouseEvent(event);
            if (row >= 0 && column >= 0) {
                changeSelection(row, column, false, false);
                if (popupSelectionHandler != null) {
                    popupSelectionHandler.run();
                }
                rowPopupMenu.show(this, event.getX(), event.getY());
            }
            return;
        }
        super.processMouseEvent(event);
    }

    /** Menampilkan menu hanya pada baris yang dipilih dan menyinkronkan konteks form. */
    public void setRowPopupMenu(JPopupMenu popup, Runnable handler) {
        rowPopupMenu = popup;
        popupSelectionHandler = handler;
    }

    public static boolean isPopupMouseClick(MouseEvent event) {
        return SwingUtilities.isRightMouseButton(event)
                || (event.getButton() == MouseEvent.BUTTON1 && event.isControlDown()
                    && System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac"));
    }

    /**
     * Mengatur tampilan default tabel
     */
    private void setDefaults() {
        setBackground(new Color(255, 255, 255)); // Latar belakang tabel
        setGridColor(new Color(220, 221, 223)); // Warna grid tabel
        setForeground(new Color(50, 50, 50)); // Warna teks tabel
        setFont(getSystemFont());  // Mengatur font mengikuti sistem operasi
        setRowHeight(27); // Tinggi baris tabel
        setSelectionBackground(new Color(255, 255, 255)); // Warna latar belakang saat terpilih
        setSelectionForeground(new Color(0,204,102)); // Warna teks saat terpilih

        // Mengatur header tabel
        JTableHeader header = getTableHeader();
        header.setForeground(new Color(50, 50, 50)); // Warna teks header
        header.setBackground(new Color(211, 211, 211)); // Mengubah warna latar belakang header ke abu-abu terang (RGB: 211, 211, 211)
        header.setBorder(javax.swing.BorderFactory.createLineBorder(new Color(255, 250, 250))); // Border header
        header.setFont(getSystemFont());  // Mengatur font header mengikuti sistem operasi
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 30)); // Ukuran header
    }

    /**
     * Method untuk mendapatkan font yang sesuai dengan sistem operasi.
     */
    private Font getSystemFont() {
        // Mendapatkan Look and Feel dari UIManager
        String lookAndFeel = UIManager.getSystemLookAndFeelClassName();
        Font font;

        // Mengatur font berdasarkan Look and Feel
        if (lookAndFeel.contains("Windows")) {
            font = new Font("Segoe UI", Font.PLAIN, 11); // Font untuk Windows
        } else if (lookAndFeel.contains("Mac")) {
            font = new Font("Lucida Grande", Font.PLAIN, 11); // Font untuk Mac
        } else {
            font = new Font("Tahoma", Font.PLAIN, 11); // Font default
        }
        
        return font;
    }

    /**
     * Method untuk mengatur tampilan sesuai dengan sistem operasi.
     */
    private void applyTableDefaults() {
        UIManager.getLookAndFeelDefaults().put("Table.background", getBackground());
        UIManager.getLookAndFeelDefaults().put("Table.gridColor", getGridColor());
        UIManager.getLookAndFeelDefaults().put("Table.foreground", getForeground());
        UIManager.getLookAndFeelDefaults().put("Table.selectionBackground", getSelectionBackground());
        UIManager.getLookAndFeelDefaults().put("Table.selectionForeground", getSelectionForeground());
    }
}
