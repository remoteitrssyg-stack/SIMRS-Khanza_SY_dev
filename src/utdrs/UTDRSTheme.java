package utdrs;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.RoundRectangle2D;
import java.util.Locale;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JViewport;
import javax.swing.border.AbstractBorder;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import javax.swing.table.JTableHeader;

final class UTDRSTheme {
    private static final Color BACKGROUND = new Color(245, 248, 250);
    private static final Color BORDER = new Color(207, 218, 226);
    private static final Color TEXT = new Color(42, 57, 68);
    private static final Color ACCENT = new Color(12, 132, 82);

    private UTDRSTheme() {
    }

    static void apply(Component component) {
        if (component instanceof widget.Tanggal) {
            return;
        }
        if (component instanceof JTabbedPane) {
            JTabbedPane tabs = (JTabbedPane) component;
            styleTabs(tabs);
            for (int i = 0; i < tabs.getTabCount(); i++) {
                apply(tabs.getComponentAt(i));
            }
            return;
        }
        if (component instanceof JScrollPane) {
            JScrollPane scrollPane = (JScrollPane) component;
            styleScrollPane(scrollPane);
            Component view = scrollPane.getViewport().getView();
            if (view != null) {
                apply(view);
            }
            return;
        }
        if (component instanceof JComboBox) {
            styleInput((JComponent) component, new Insets(1, 5, 1, 5));
            return;
        }
        if (component instanceof JSpinner) {
            styleInput((JComponent) component, new Insets(1, 4, 1, 4));
            return;
        }
        if (component instanceof JTable) {
            styleTable((JTable) component);
            return;
        } else if (component instanceof JButton) {
            styleButton((JButton) component);
        } else if (component instanceof JTextField
                && !(component instanceof widget.TextBox)) {
            styleInput((JComponent) component, new Insets(3, 8, 3, 8));
        } else if (component instanceof JTextArea) {
            styleInput((JComponent) component, new Insets(3, 8, 3, 8));
        }

        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                apply(child);
            }
        }
    }

    private static void styleTabs(JTabbedPane tabs) {
        tabs.setUI(new RoundedTabsUI());
        tabs.setOpaque(false);
        tabs.setFont(tabs.getFont().deriveFont(java.awt.Font.BOLD, 12f));
        tabs.setForeground(TEXT);
        tabs.setBackground(BACKGROUND);
    }

    private static void styleButton(JButton button) {
        if (button instanceof widget.ButtonBig) {
            ((widget.ButtonBig) button).setCornerRadius(12);
            return;
        }
        if (button instanceof widget.Button) {
            ((widget.Button) button).setCornerRadius(12);
            return;
        }

        String label = button.getText() == null
                ? "" : button.getText().toLowerCase(Locale.ROOT);
        boolean destructive = label.contains("hapus") || label.contains("tolak")
                || label.contains("batalkan");
        boolean primary = label.contains("simpan") || label.contains("setujui")
                || label.contains("serahkan") || label.contains("verifikasi")
                || label.contains("siapkan") || label.contains("kirim")
                || label.equals("cari");
        button.setBackground(destructive ? new Color(253, 232, 230)
                : primary ? ACCENT : new Color(232, 239, 244));
        button.setForeground(destructive ? new Color(170, 44, 38)
                : primary ? Color.WHITE : TEXT);
        button.setUI(new RoundedButtonUI());
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);
        button.setBorder(BorderFactory.createEmptyBorder(6, 13, 6, 13));
    }

    private static void styleInput(JComponent input, Insets insets) {
        if (input.isEnabled()) {
            input.setBackground(Color.WHITE);
        }
        input.setBorder(new RoundedInputBorder(insets));
    }

    private static void styleScrollPane(JScrollPane scrollPane) {
        scrollPane.setBorder(new RoundedInputBorder(new Insets(4, 6, 4, 6)));
        scrollPane.setOpaque(false);
        JViewport viewport = scrollPane.getViewport();
        viewport.setBackground(Color.WHITE);
        viewport.setOpaque(true);
    }

    private static void styleTable(JTable table) {
        table.setRowHeight(Math.max(table.getRowHeight(), 26));
        table.setGridColor(new Color(226, 232, 237));
        table.setSelectionBackground(new Color(218, 241, 228));
        table.setSelectionForeground(TEXT);
        table.setShowVerticalLines(false);
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setBackground(new Color(232, 239, 244));
        header.setForeground(TEXT);
        header.setFont(header.getFont().deriveFont(java.awt.Font.BOLD));
        header.setOpaque(true);
    }

    private static Color hoverColor(Color color) {
        return new Color(
                Math.min(255, color.getRed() + 12),
                Math.min(255, color.getGreen() + 12),
                Math.min(255, color.getBlue() + 12));
    }

    private static final class RoundedButtonUI extends BasicButtonUI {
        @Override
        public void paint(Graphics graphics, JComponent component) {
            AbstractButton button = (AbstractButton) component;
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            Color background = button.getBackground();
            if (!button.isEnabled()) {
                background = new Color(232, 235, 238);
            } else if (button.getModel().isPressed()) {
                background = background.darker();
            } else if (button.getModel().isRollover()) {
                background = hoverColor(background);
            }

            g2.setColor(background);
            g2.fillRoundRect(0, 0, component.getWidth() - 1,
                    component.getHeight() - 1, 16, 16);
            if (button.isFocusOwner()) {
                g2.setColor(ACCENT);
                g2.drawRoundRect(1, 1, component.getWidth() - 3,
                        component.getHeight() - 3, 14, 14);
            }
            g2.dispose();
            super.paint(graphics, component);
        }
    }

    private static final class RoundedTabsUI extends BasicTabbedPaneUI {
        @Override
        protected void installDefaults() {
            super.installDefaults();
            tabInsets = new Insets(7, 12, 7, 12);
            selectedTabPadInsets = new Insets(0, 0, 0, 0);
            tabAreaInsets = new Insets(0, 6, 0, 6);
            contentBorderInsets = new Insets(8, 0, 0, 0);
        }

        @Override
        protected void paintTabBackground(Graphics graphics, int placement, int index,
                int x, int y, int width, int height, boolean selected) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(selected ? Color.WHITE : new Color(232, 239, 244));
            g2.fillRoundRect(x + 2, y + 2, width - 4, height - 3, 14, 14);
            g2.dispose();
        }

        @Override
        protected void paintTabBorder(Graphics graphics, int placement, int index,
                int x, int y, int width, int height, boolean selected) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(selected ? ACCENT : BORDER);
            g2.drawRoundRect(x + 2, y + 2, width - 5, height - 4, 14, 14);
            g2.dispose();
        }

        @Override
        protected void paintContentBorder(Graphics graphics, int placement,
                int selectedIndex) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(BORDER);
            g2.draw(new RoundRectangle2D.Float(
                    1, calculateTabAreaHeight(placement, runCount, maxTabHeight),
                    tabPane.getWidth() - 3,
                    tabPane.getHeight() - calculateTabAreaHeight(placement,
                            runCount, maxTabHeight) - 2,
                    14, 14));
            g2.dispose();
        }
    }

    private static final class RoundedInputBorder extends AbstractBorder {
        private final Insets insets;

        private RoundedInputBorder(Insets insets) {
            this.insets = (Insets) insets.clone();
        }

        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y,
                int width, int height) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            Area rounded = new Area(new RoundRectangle2D.Float(
                    x, y, width - 1, height - 1, 12, 12));
            if (component.getParent() != null) {
                Area corners = new Area(new java.awt.Rectangle(x, y, width, height));
                corners.subtract(rounded);
                g2.setColor(component.getParent().getBackground());
                g2.fill(corners);
            }
            g2.setColor(component.isFocusOwner() ? ACCENT : BORDER);
            g2.draw(rounded);
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component component) {
            return (Insets) insets.clone();
        }
    }
}
