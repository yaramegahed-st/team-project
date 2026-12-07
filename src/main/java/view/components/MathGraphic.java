package view.components;

import java.awt.Graphics2D;
import java.awt.font.GraphicAttribute;

/**
 * A formula that sits inside a line of text like a single (large) character. TextLayout asks it how
 * big it is for line breaking and line height, and calls draw() with the text color already set.
 */
final class MathGraphic extends GraphicAttribute {
  private final MathRenderer.Box box;
  private final boolean display;

  MathGraphic(MathRenderer.Box box, boolean display) {
    super(GraphicAttribute.ROMAN_BASELINE);
    this.box = box;
    this.display = display;
  }

  /**
   * True for a formula on its own line, which is centred.
   */
  boolean isDisplay() {
    return display;
  }

  @Override
  public float getAscent() {
    return box.ascent;
  }

  @Override
  public float getDescent() {
    return box.descent;
  }

  @Override
  public float getAdvance() {
    return box.width;
  }

  @Override
  public void draw(Graphics2D graphics, float x, float y) {
    box.draw(graphics, x, y);
  }
}
