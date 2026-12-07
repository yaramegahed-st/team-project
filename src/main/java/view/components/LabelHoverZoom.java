package view.components;

import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.Timer;

/**
 * Adds a smooth grow-on-hover effect to an {@link OutlinedLabel}.
 */
public final class LabelHoverZoom {

  private static final double EASE = 0.2;
  private static final double SETTLE_THRESHOLD = 0.001;
  private static final int FRAME_DELAY_MS = 16;

  private LabelHoverZoom() {
    // This utility class should not be instantiated
  }

  /**
   * Call after the label is styled, sized and positioned. Base values must match what you gave
   * the label.
   *
   * @param label       the label to animate
   * @param baseFont    the label's resting font
   * @param baseStroke  the label's resting outline width
   * @param baseShadowX the label's resting horizontal shadow offset
   * @param baseShadowY the label's resting vertical shadow offset
   * @param basePad     the label's resting padding
   * @param hoverScale  how much bigger the label gets while hovered
   * @param onClick     what to do when the label is clicked, or null for nothing
   */
  public static void attach(
      OutlinedLabel label,
      Font baseFont,
      float baseStroke,
      int baseShadowX,
      int baseShadowY,
      int basePad,
      double hoverScale,
      Runnable onClick) {

    // remember the resting center so the label grows outward from it
    final double centerX = label.getX() + label.getWidth() / 2.0;
    final double centerY = label.getY() + label.getHeight() / 2.0;

    final double[] scale = {1.0};
    final double[] target = {1.0};

    final Timer timer = new Timer(FRAME_DELAY_MS, null);
    timer.addActionListener(event -> {
      scale[0] += (target[0] - scale[0]) * EASE;
      if (Math.abs(target[0] - scale[0]) < SETTLE_THRESHOLD) {
        scale[0] = target[0];
        timer.stop();
      }

      final double factor = scale[0];
      final Font font = baseFont.deriveFont((float) (baseFont.getSize2D() * factor));
      label.setFont(font);
      label.setStrokeWidth((float) (baseStroke * factor));
      label.setShadowOffset(
          (int) Math.round(baseShadowX * factor),
          (int) Math.round(baseShadowY * factor));
      resize(label, font, (int) Math.round(basePad * factor), centerX, centerY);
      label.repaint();
    });

    label.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    label.addMouseListener(new MouseAdapter() {
      @Override
      public void mouseEntered(MouseEvent event) {
        target[0] = hoverScale;
        timer.start();
      }

      @Override
      public void mouseExited(MouseEvent event) {
        target[0] = 1.0;
        timer.start();
      }

      @Override
      public void mouseClicked(MouseEvent event) {
        if (onClick != null) {
          onClick.run();
        }
      }
    });
  }

  private static void resize(
      OutlinedLabel label, Font font, int pad, double centerX, double centerY) {
    final FontMetrics metrics = label.getFontMetrics(font);
    final int width = metrics.stringWidth(label.getText()) + 2 * pad;
    final int height = metrics.getHeight() + 2 * pad;
    label.setBounds(
        (int) Math.round(centerX - width / 2.0),
        (int) Math.round(centerY - height / 2.0),
        width,
        height);
  }
}
