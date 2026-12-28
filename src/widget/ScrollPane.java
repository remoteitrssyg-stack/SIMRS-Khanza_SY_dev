package widget;

import java.awt.Color;
import javax.swing.JScrollPane;
import javax.swing.border.LineBorder;
import usu.widget.glass.ViewPortGlass;
import javax.swing.UIManager;

/**
 *
 * @author usu
 */
public class ScrollPane extends JScrollPane {

    public ScrollPane() {
        super();
        setViewport(new ViewPortGlass());
        setOpaque(false);
        setBorder(new LineBorder(new Color(239, 244, 234)));
        setBackground(new Color(255, 255, 255));
        applyScrollBarDefaults();
    }

    /**
     * Method untuk mengatur tampilan sesuai dengan sistem operasi.
     */
    private void applyScrollBarDefaults() {
        UIManager.getLookAndFeelDefaults().put("ScrollBar.thumb", getBackground());
        UIManager.getLookAndFeelDefaults().put("ScrollBar.thumbHighlight", getBackground());
        UIManager.getLookAndFeelDefaults().put("ScrollBar.thumbDarkShadow", getBackground());
        UIManager.getLookAndFeelDefaults().put("ScrollBar.thumbShadow", getBackground());
        UIManager.getLookAndFeelDefaults().put("ScrollBar.track", getBackground());
        UIManager.getLookAndFeelDefaults().put("ScrollBar.trackHighlight", getBackground());
    }
}
