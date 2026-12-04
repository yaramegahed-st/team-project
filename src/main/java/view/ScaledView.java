package view;

import view.style.Theme;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

/**
 * Keeps the whole app at its design size (see AppBuilder.W / H) and scales it to fit the window,
 * centred, with the proportions unchanged. This is what makes entering and leaving full screen (or
 * resizing the window) look right: the panels are still laid out for the base size, only the
 * picture is scaled.
 *
 * <p>How it works: - paintChildren draws the content with a scale + translate transform; - the
 * frame's glass pane (see {@link #glassPane()}) turns mouse events on the scaled picture back into
 * base-size coordinates and hands them to the component underneath; - a RepaintManager makes any
 * repaint inside the content repaint the whole ScaledView, because a dirty rectangle in base-size
 * coordinates would be the wrong place on screen.
 */
public class ScaledView extends JPanel {
    private final JComponent content;
    private final int baseW, baseH;
    private final GlassPane glass = new GlassPane();

    public ScaledView(JComponent content, int baseW, int baseH) {
        super(null);
        this.content = content;
        this.baseW = baseW;
        this.baseH = baseH;
        setOpaque(true);
        setPreferredSize(new Dimension(baseW, baseH));
        content.setBounds(0, 0, baseW, baseH);
        add(content);

        RepaintManager.setCurrentManager(
                new RepaintManager() {
                    @Override
                    public void addDirtyRegion(JComponent c, int x, int y, int w, int h) {
                        Container sv =
                                c instanceof ScaledView
                                        ? c
                                        : SwingUtilities.getAncestorOfClass(ScaledView.class, c);
                        if (sv != null && sv != c) {
                            super.addDirtyRegion(
                                    (JComponent) sv, 0, 0, sv.getWidth(), sv.getHeight());
                        } else {
                            super.addDirtyRegion(c, x, y, w, h);
                        }
                    }
                });

        // popups are separate windows, so the glass pane never gets in their way (and they stay
        // crisp)
        JPopupMenu.setDefaultLightWeightPopupEnabled(false);
    }

    /** Install this as the frame's glass pane: frame.setGlassPane(view.glassPane()). */
    public JComponent glassPane() {
        return glass;
    }

    // ---- geometry ----
    private double scale() {
        return Math.max(0.01, Math.min(getWidth() / (double) baseW, getHeight() / (double) baseH));
    }

    private int offsetX() {
        return (int) Math.round((getWidth() - baseW * scale()) / 2);
    }

    private int offsetY() {
        return (int) Math.round((getHeight() - baseH * scale()) / 2);
    }

    /** A point in this view's coordinates -> the same point in base-size (content) coordinates. */
    private Point toContent(Point p) {
        double k = scale();
        return new Point(
                (int) Math.floor((p.x - offsetX()) / k), (int) Math.floor((p.y - offsetY()) / k));
    }

    // ---- painting ----
    @Override
    protected void paintComponent(Graphics g) {
        g.setColor(Theme.background()); // the bars around the picture when the shapes differ
        g.fillRect(0, 0, getWidth(), getHeight());
    }

    @Override
    protected void paintChildren(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.translate(offsetX(), offsetY());
        double k = scale();
        g2.scale(k, k);
        g2.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(
                RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(
                RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g2.clipRect(0, 0, baseW, baseH);
        super.paintChildren(g2);
        g2.dispose();
    }

    // ---- popup menus ----
    /**
     * Like menu.show(invoker, x, y), but where the scaled picture really is. Falls back to a normal
     * show.
     */
    public static void showPopup(JPopupMenu menu, Component invoker, int x, int y) {
        ScaledView sv = (ScaledView) SwingUtilities.getAncestorOfClass(ScaledView.class, invoker);
        if (sv == null) {
            menu.show(invoker, x, y);
            return;
        }
        Point p = SwingUtilities.convertPoint(invoker, x, y, sv.content);
        double k = sv.scale();
        menu.show(
                sv,
                sv.offsetX() + (int) Math.round(p.x * k),
                sv.offsetY() + (int) Math.round(p.y * k));
    }

    /** Opens the menu upward from the top-left of the invoker (the popup itself is not scaled). */
    public static void showPopupAbove(JPopupMenu menu, Component invoker) {
        ScaledView sv = (ScaledView) SwingUtilities.getAncestorOfClass(ScaledView.class, invoker);
        if (sv == null) {
            menu.show(invoker, 0, -menu.getPreferredSize().height);
            return;
        }
        Point p = SwingUtilities.convertPoint(invoker, 0, 0, sv.content);
        double k = sv.scale();
        menu.show(
                sv,
                sv.offsetX() + (int) Math.round(p.x * k),
                sv.offsetY() + (int) Math.round(p.y * k) - menu.getPreferredSize().height);
    }

    // ---- mouse ----
    /** Transparent layer over the frame that forwards mouse events to the content, un-scaled. */
    private final class GlassPane extends JComponent
            implements MouseListener, MouseMotionListener, MouseWheelListener {
        private Component pressTarget;
        private Component hoverTarget;

        GlassPane() {
            setOpaque(false);
            addMouseListener(this);
            addMouseMotionListener(this);
            addMouseWheelListener(this);
        }

        /** The component under the mouse, or null if it is outside the picture. */
        private Component deepestAt(MouseEvent e) {
            Point p = toContent(SwingUtilities.convertPoint(this, e.getPoint(), ScaledView.this));
            if (p.x < 0 || p.y < 0 || p.x >= baseW || p.y >= baseH) {
                return null;
            }
            return SwingUtilities.getDeepestComponentAt(content, p.x, p.y);
        }

        /**
         * Walks up to the nearest component that actually listens to the mouse, like Swing does.
         */
        private Component listener(Component c, boolean wheel) {
            while (c != null && c != ScaledView.this) {
                boolean has =
                        wheel
                                ? c.getMouseWheelListeners().length > 0
                                : c.getMouseListeners().length > 0
                                        || c.getMouseMotionListeners().length > 0;
                if (has) {
                    return c;
                }
                c = c.getParent();
            }
            return null;
        }

        private MouseEvent translate(MouseEvent e, Component target, int id) {
            Point p = toContent(SwingUtilities.convertPoint(this, e.getPoint(), ScaledView.this));
            Point tp = SwingUtilities.convertPoint(content, p, target);
            return new MouseEvent(
                    target,
                    id,
                    e.getWhen(),
                    e.getModifiersEx(),
                    tp.x,
                    tp.y,
                    e.getClickCount(),
                    e.isPopupTrigger(),
                    e.getButton());
        }

        private void send(MouseEvent e, Component target, int id) {
            if (target != null) {
                target.dispatchEvent(translate(e, target, id));
            }
        }

        private void updateHover(MouseEvent e) {
            Component deepest = deepestAt(e);
            Component t = listener(deepest, false);
            setCursor(deepest != null ? deepest.getCursor() : Cursor.getDefaultCursor());
            if (t != hoverTarget) {
                send(e, hoverTarget, MouseEvent.MOUSE_EXITED);
                hoverTarget = t;
                send(e, hoverTarget, MouseEvent.MOUSE_ENTERED);
            }
        }

        @Override
        public void mouseMoved(MouseEvent e) {
            updateHover(e);
            send(e, hoverTarget, MouseEvent.MOUSE_MOVED);
        }

        @Override
        public void mouseDragged(MouseEvent e) {
            send(e, pressTarget, MouseEvent.MOUSE_DRAGGED);
        }

        @Override
        public void mousePressed(MouseEvent e) {
            updateHover(e);
            pressTarget = hoverTarget;
            send(e, pressTarget, MouseEvent.MOUSE_PRESSED);
        }

        @Override
        public void mouseReleased(MouseEvent e) {
            send(e, pressTarget, MouseEvent.MOUSE_RELEASED);
            Component pressed = pressTarget;
            pressTarget = null;
            updateHover(e);
            if (pressed != null && pressed == hoverTarget) {
                send(e, pressed, MouseEvent.MOUSE_CLICKED);
            }
        }

        @Override
        public void mouseClicked(MouseEvent e) {} // sent from mouseReleased instead

        @Override
        public void mouseEntered(MouseEvent e) {
            updateHover(e);
        }

        @Override
        public void mouseExited(MouseEvent e) {
            if (pressTarget == null) {
                send(e, hoverTarget, MouseEvent.MOUSE_EXITED);
                hoverTarget = null;
            }
        }

        @Override
        public void mouseWheelMoved(MouseWheelEvent e) {
            Component t = listener(deepestAt(e), true);
            if (t == null) {
                return;
            }
            Point p = toContent(SwingUtilities.convertPoint(this, e.getPoint(), ScaledView.this));
            Point tp = SwingUtilities.convertPoint(content, p, t);
            t.dispatchEvent(
                    new MouseWheelEvent(
                            t,
                            e.getID(),
                            e.getWhen(),
                            e.getModifiersEx(),
                            tp.x,
                            tp.y,
                            e.getXOnScreen(),
                            e.getYOnScreen(),
                            e.getClickCount(),
                            e.isPopupTrigger(),
                            e.getScrollType(),
                            e.getScrollAmount(),
                            e.getWheelRotation(),
                            e.getPreciseWheelRotation()));
        }
    }
}
