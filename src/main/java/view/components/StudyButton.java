package view.components;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.font.FontRenderContext;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;

/** The coloured rounded-rectangle buttons of the study view: white text with a dark outline. */
public class StudyButton extends JButton {
    private final Font font;
    private final float strokeWidth;
    private Color fill;
    private boolean hovering = false;

    public StudyButton(String text, Font font, Color fill, float strokeWidth) {
        super(text);
        this.font = font;
        this.fill = fill;
        this.strokeWidth = strokeWidth;

        setBorderPainted(false);
        setContentAreaFilled(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        addMouseListener(
                new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        hovering = true;
                        repaint();
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        hovering = false;
                        repaint();
                    }
                });
    }

    public void setFill(Color c) {
        this.fill = c;
        repaint();
    }

    @Override
    public void setEnabled(boolean b) {
        super.setEnabled(b);
        setCursor(Cursor.getPredefinedCursor(b ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(
                RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        if (!isEnabled()) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.45f));
        }

        int w = getWidth(), h = getHeight();
        g2.setColor(hovering && isEnabled() ? fill.brighter() : fill);
        int arc = (int) (h * 0.7);
        g2.fillRoundRect(0, 0, w, h, arc, arc);

        TextLayout tl = new TextLayout(getText(), font, new FontRenderContext(null, true, true));
        float x = (w - tl.getAdvance()) / 2f;
        float y = (h - (tl.getAscent() + tl.getDescent())) / 2f + tl.getAscent();
        Shape outline = tl.getOutline(AffineTransform.getTranslateInstance(x, y));
        g2.setStroke(new BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(Color.BLACK);
        g2.draw(outline);
        g2.setColor(Color.WHITE);
        g2.fill(outline);
        g2.dispose();
    }
}
