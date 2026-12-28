package widget;

import java.awt.Color;
import javax.swing.JComboBox;
import javax.swing.UIManager;

/**
 * ComboBox mengikuti tampilan sistem operasi.
 * 
 * @author dosen3
 */
public final class ComboBox extends JComboBox {

    private static final long serialVersionUID = 1L;

    public ComboBox() {
        super();
        setDefaults();
        applySystemDefaults();
    }

    /**
     * Mengatur properti default ComboBox.
     */
    private void setDefaults() {
        // Mengatur font default yang digunakan oleh sistem operasi
        setFont(UIManager.getFont("ComboBox.font"));
        
        // Mengatur warna latar belakang dan teks default
        setBackground(new Color(255, 255, 255));
        setForeground(new Color(50, 50, 50));

        // Menentukan ukuran ComboBox
        setSize(WIDTH, 23);
    }

    /**
     * Method untuk mengatur tampilan sesuai dengan sistem operasi.
     */
    private void applySystemDefaults() {
        setFont(UIManager.getFont("ComboBox.font"));
        setBackground(UIManager.getColor("ComboBox.background"));
        setForeground(UIManager.getColor("ComboBox.foreground"));
    }
}
