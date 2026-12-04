package view;

import interface_adapter.ViewManagerModel;
import interface_adapter.login.LoginViewModel;
import interface_adapter.signup.SignupViewModel;
import view.components.OutlinedLabel;
import view.style.FontLoader;
import view.style.Theme;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.Rectangle2D;

/**
 * The first screen a logged-out user sees. It follows the same look as the home screen: the themed
 * background, an outlined "FlashShare" style heading, a rounded container, and theme-coloured pill
 * buttons (SIGN UP and LOGIN). Everything is positioned as a fraction of the panel size (see
 * doLayout), so it stays correct if the window size changes, and it restyles itself in dark mode.
 */
public class AccountsView extends JPanel {
    // Vertical values are fractions of the panel height, horizontal ones of the panel width.
    private static final double TITLE_TOP = 0.08;
    private static final double BOX_W = 0.78;
    private static final double BOX_TOP = 0.36, BOX_BOTTOM = 0.88;
    private static final double BUTTON_W = 0.34; // each button, as a fraction of the panel width
    private static final double BUTTON_H = 0.20; // as a fraction of the panel height
    private static final double BUTTON_GAP = 0.04; // gap between the two buttons (panel width)

    private final OutlinedLabel title = new OutlinedLabel("Accounts");
    private final RoundedBox box = new RoundedBox();
    private final Pill signUp = new Pill("SIGN UP");
    private final Pill logIn = new Pill("LOGIN");
    private int lastTitleSize = -1;
    private int lastButtonSize = -1;

    public AccountsView(ViewManagerModel viewManagerModel) {
        setLayout(null); // children are placed in doLayout()

        signUp.addActionListener(e -> viewManagerModel.navigate(SignupViewModel.VIEW_NAME, true));
        logIn.addActionListener(e -> viewManagerModel.navigate(LoginViewModel.VIEW_NAME, true));

        add(title);
        add(signUp);
        add(logIn);
        add(box); // added last so it paints behind the buttons
        setComponentZOrder(box, getComponentCount() - 1);

        Theme.addListener(this::applyTheme);
        applyTheme();
    }

    @Override
    public void doLayout() {
        final int w = getWidth();
        final int h = getHeight();

        // heading: Damion, like "FlashShare" on the home screen
        final int titleSize = Math.max(12, (int) Math.round(h * 0.15));
        if (titleSize != lastTitleSize) {
            lastTitleSize = titleSize;
            final Font f = FontLoader.loadAdlam(titleSize);
            title.setFont(f);
            title.setStrokeWidth(Math.max(1f, titleSize * 0.03f));
        }
        final FontMetrics tfm = title.getFontMetrics(title.getFont());
        final int pad = Math.max(4, titleSize / 5);
        final int titleW = tfm.stringWidth(title.getText()) + 2 * pad;
        final int titleH = tfm.getHeight() + 2 * pad;
        title.setBounds((w - titleW) / 2, (int) Math.round(h * TITLE_TOP), titleW, titleH);

        // container
        final int boxW = px(w, BOX_W);
        final int boxY = px(h, BOX_TOP);
        final int boxH = px(h, BOX_BOTTOM) - boxY;
        box.setBounds((w - boxW) / 2, boxY, boxW, boxH);

        // buttons, centred inside the container
        final int bw = px(w, BUTTON_W);
        final int bh = Math.min(px(h, BUTTON_H), boxH - 2 * Math.max(8, boxH / 6));
        final int gap = px(w, BUTTON_GAP);
        final int by = boxY + (boxH - bh) / 2;
        final int bx = (w - (2 * bw + gap)) / 2;
        signUp.setBounds(bx, by, bw, bh);
        logIn.setBounds(bx + bw + gap, by, bw, bh);

        final int buttonSize = Math.max(10, (int) Math.round(bh * 0.40));
        if (buttonSize != lastButtonSize) { // only reload the font when the size really changed
            lastButtonSize = buttonSize;
            final Font font = FontLoader.loadAdlam(buttonSize);
            signUp.setFont(font);
            logIn.setFont(font);
        }
    }

    private void applyTheme() {
        setBackground(Theme.background());
        title.setForeground(Theme.flashFill());
        title.setStrokeColor(Theme.flashStroke());
        title.setShadowColor(new Color(0, 20, 40, 150));
        repaint();
    }

    private static int px(int total, double fraction) {
        return (int) Math.round(total * fraction);
    }

    /** The rounded container behind the buttons, in the same colours as the home screen's box. */
    private static class RoundedBox extends JComponent {
        RoundedBox() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            final Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            final int w = getWidth(), h = getHeight();
            final int arc = Math.min(w, h) / 3;
            g2.setColor(Theme.containerFill());
            g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);
            g2.setColor(Theme.containerBorder());
            g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);
            g2.dispose();
        }
    }

    /** A fully rounded pill in the theme's pill colours, with the text centred on its ink. */
    private static class Pill extends JButton {
        private boolean hovering;

        Pill(String text) {
            super(text);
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

        @Override
        protected void paintComponent(Graphics g) {
            final Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(
                    RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(
                    RenderingHints.KEY_FRACTIONALMETRICS,
                    RenderingHints.VALUE_FRACTIONALMETRICS_ON);

            final int w = getWidth();
            final int h = getHeight();

            Color fill = Theme.pill();
            if (getModel().isPressed()) {
                fill = fill.darker();
            } else if (hovering) {
                fill = fill.brighter();
            }
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, w, h, h, h); // corner diameter = height: fully rounded ends

            // centre the actual ink of the text, so the letters look centred in the pill
            final FontRenderContext frc = g2.getFontRenderContext();
            final GlyphVector glyphs = getFont().createGlyphVector(frc, getText());
            final Rectangle2D ink = glyphs.getVisualBounds();
            final float x = (float) ((w - ink.getWidth()) / 2 - ink.getX());
            final float y = (float) ((h - ink.getHeight()) / 2 - ink.getY());

            // dark outline only in light mode, like the other pill buttons
            if (!Theme.isDark()) {
                g2.setStroke(
                        new BasicStroke(
                                Math.max(1f, h * 0.02f),
                                BasicStroke.CAP_ROUND,
                                BasicStroke.JOIN_ROUND));
                g2.setColor(Color.BLACK);
                g2.translate(x, y);
                g2.draw(glyphs.getOutline());
                g2.translate(-x, -y);
            }
            g2.setColor(Theme.pillText());
            g2.drawGlyphVector(glyphs, x, y);
            g2.dispose();
        }
    }
}
