package superadmin;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JButton;

/**
 * Tombol flat dengan sudut membulat dan efek hover, dipakai bersama oleh form
 * Super Administrator (dashboard dan jendela terminal).
 */
final class TombolBulat extends JButton {
    static final Font FONT_TOMBOL = new Font("Segoe UI", Font.BOLD, 11);

    private final Color warnaNormal;
    private final Color warnaHover;
    private final Color warnaGaris;

    TombolBulat(String teks, Color warna, Color warnaTeks, Color warnaGaris) {
        super(teks);
        this.warnaNormal = warna;
        this.warnaHover = lebihTerang(warna);
        this.warnaGaris = warnaGaris;
        setFont(FONT_TOMBOL);
        setForeground(warnaTeks);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(3, 12, 3, 12));
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(getModel().isRollover() ? warnaHover : warnaNormal);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
        if (warnaGaris != null) {
            g2.setColor(warnaGaris);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
        }
        g2.dispose();
        super.paintComponent(g);
    }

    static Color lebihTerang(Color warna) {
        return campur(warna, Color.WHITE, 0.18f);
    }

    private static Color campur(Color a, Color b, float rasio) {
        int merah = Math.round(a.getRed() * (1 - rasio) + b.getRed() * rasio);
        int hijau = Math.round(a.getGreen() * (1 - rasio) + b.getGreen() * rasio);
        int biru = Math.round(a.getBlue() * (1 - rasio) + b.getBlue() * rasio);
        return new Color(merah, hijau, biru);
    }
}
