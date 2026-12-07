package view.components;

import java.awt.BasicStroke;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.font.FontRenderContext;
import java.awt.font.TextLayout;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Lays out and draws LaTeX maths with plain Java2D, so no extra library is needed.
 *
 * <p>Supported: letters, numbers, operators and relations with proper spacing; superscripts,
 * subscripts and primes; \frac, \binom, \sqrt (with an index); \left...\right and \big delimiters;
 * Greek letters and the usual symbols; \sum, \prod, \int, \lim and friends (with limits); function
 * names (\sin, \log, ...); accents (\hat, \bar, \vec, \dot, \tilde, \overline, underline); \text,
 * \mathrm, \mathbf, \mathbb; matrices, cases and aligned equations. Anything it does not know is
 * shown as the text it came as, and a formula it cannot read at all is shown as its LaTeX source,
 * so a bad formula never breaks a chat.
 */
final class MathRenderer {
  private static final FontRenderContext FRC = new FontRenderContext(null, true, true);

  // how an atom spaces itself from its neighbours
  private static final int NONE = -1;
  private static final int ORD = 0;
  private static final int BIN = 1;
  private static final int REL = 2;
  private static final int OPEN = 3;
  private static final int CLOSE = 4;
  private static final int PUNCT = 5;
  private static final int OP = 6; // a big operator such as a sum or an integral
  private static final int FUNC = 7; // a function name such as sin

  // font styles (the first three are java.awt.Font styles)
  private static final int ROMAN = Font.PLAIN;
  private static final int ITALIC = Font.ITALIC;
  private static final int BOLD = Font.BOLD;
  private static final int BOLD_ITALIC = Font.BOLD | Font.ITALIC;
  private static final int MONO = 100;

  private static final int MAX_DEPTH = 40;

  private static final Map<String, Sym> SYMBOLS = new HashMap<>();
  private static final Set<String> FUNCTIONS =
      new HashSet<>(
          Arrays.asList(
              "sin", "cos", "tan", "cot", "sec", "csc", "arcsin", "arccos", "arctan",
              "sinh", "cosh", "tanh", "coth", "log", "ln", "lg", "exp", "det", "dim",
              "ker", "gcd", "max", "min", "sup", "inf", "arg", "deg", "Pr", "hom",
              "lim", "limsup", "liminf", "mod"));
  private static final Set<String> LIMIT_FUNCTIONS =
      new HashSet<>(
          Arrays.asList(
              "lim", "limsup", "liminf", "max", "min", "sup", "inf", "gcd", "det",
              "Pr"));

  private static final class Sym {
    final String glyph;
    final int kind;
    final boolean italic;

    Sym(String glyph, int kind, boolean italic) {
      this.glyph = glyph;
      this.kind = kind;
      this.italic = italic;
    }
  }

  static {
    SYMBOLS.put("alpha", new Sym("\u03B1", ORD, true));
    SYMBOLS.put("beta", new Sym("\u03B2", ORD, true));
    SYMBOLS.put("gamma", new Sym("\u03B3", ORD, true));
    SYMBOLS.put("delta", new Sym("\u03B4", ORD, true));
    SYMBOLS.put("epsilon", new Sym("\u03F5", ORD, true));
    SYMBOLS.put("varepsilon", new Sym("\u03B5", ORD, true));
    SYMBOLS.put("zeta", new Sym("\u03B6", ORD, true));
    SYMBOLS.put("eta", new Sym("\u03B7", ORD, true));
    SYMBOLS.put("theta", new Sym("\u03B8", ORD, true));
    SYMBOLS.put("vartheta", new Sym("\u03D1", ORD, true));
    SYMBOLS.put("iota", new Sym("\u03B9", ORD, true));
    SYMBOLS.put("kappa", new Sym("\u03BA", ORD, true));
    SYMBOLS.put("lambda", new Sym("\u03BB", ORD, true));
    SYMBOLS.put("mu", new Sym("\u03BC", ORD, true));
    SYMBOLS.put("nu", new Sym("\u03BD", ORD, true));
    SYMBOLS.put("xi", new Sym("\u03BE", ORD, true));
    SYMBOLS.put("pi", new Sym("\u03C0", ORD, true));
    SYMBOLS.put("varpi", new Sym("\u03D6", ORD, true));
    SYMBOLS.put("rho", new Sym("\u03C1", ORD, true));
    SYMBOLS.put("varrho", new Sym("\u03F1", ORD, true));
    SYMBOLS.put("sigma", new Sym("\u03C3", ORD, true));
    SYMBOLS.put("varsigma", new Sym("\u03C2", ORD, true));
    SYMBOLS.put("tau", new Sym("\u03C4", ORD, true));
    SYMBOLS.put("upsilon", new Sym("\u03C5", ORD, true));
    SYMBOLS.put("phi", new Sym("\u03D5", ORD, true));
    SYMBOLS.put("varphi", new Sym("\u03C6", ORD, true));
    SYMBOLS.put("chi", new Sym("\u03C7", ORD, true));
    SYMBOLS.put("psi", new Sym("\u03C8", ORD, true));
    SYMBOLS.put("omega", new Sym("\u03C9", ORD, true));
    SYMBOLS.put("Gamma", new Sym("\u0393", ORD, false));
    SYMBOLS.put("Delta", new Sym("\u0394", ORD, false));
    SYMBOLS.put("Theta", new Sym("\u0398", ORD, false));
    SYMBOLS.put("Lambda", new Sym("\u039B", ORD, false));
    SYMBOLS.put("Xi", new Sym("\u039E", ORD, false));
    SYMBOLS.put("Pi", new Sym("\u03A0", ORD, false));
    SYMBOLS.put("Sigma", new Sym("\u03A3", ORD, false));
    SYMBOLS.put("Upsilon", new Sym("\u03A5", ORD, false));
    SYMBOLS.put("Phi", new Sym("\u03A6", ORD, false));
    SYMBOLS.put("Psi", new Sym("\u03A8", ORD, false));
    SYMBOLS.put("Omega", new Sym("\u03A9", ORD, false));
    SYMBOLS.put("pm", new Sym("\u00B1", BIN, false));
    SYMBOLS.put("mp", new Sym("\u2213", BIN, false));
    SYMBOLS.put("times", new Sym("\u00D7", BIN, false));
    SYMBOLS.put("div", new Sym("\u00F7", BIN, false));
    SYMBOLS.put("cdot", new Sym("\u22C5", BIN, false));
    SYMBOLS.put("ast", new Sym("\u2217", BIN, false));
    SYMBOLS.put("star", new Sym("\u22C6", BIN, false));
    SYMBOLS.put("circ", new Sym("\u2218", BIN, false));
    SYMBOLS.put("bullet", new Sym("\u2219", BIN, false));
    SYMBOLS.put("cup", new Sym("\u222A", BIN, false));
    SYMBOLS.put("cap", new Sym("\u2229", BIN, false));
    SYMBOLS.put("vee", new Sym("\u2228", BIN, false));
    SYMBOLS.put("wedge", new Sym("\u2227", BIN, false));
    SYMBOLS.put("lor", new Sym("\u2228", BIN, false));
    SYMBOLS.put("land", new Sym("\u2227", BIN, false));
    SYMBOLS.put("oplus", new Sym("\u2295", BIN, false));
    SYMBOLS.put("otimes", new Sym("\u2297", BIN, false));
    SYMBOLS.put("setminus", new Sym("\u2216", BIN, false));
    SYMBOLS.put("leq", new Sym("\u2264", REL, false));
    SYMBOLS.put("le", new Sym("\u2264", REL, false));
    SYMBOLS.put("geq", new Sym("\u2265", REL, false));
    SYMBOLS.put("ge", new Sym("\u2265", REL, false));
    SYMBOLS.put("neq", new Sym("\u2260", REL, false));
    SYMBOLS.put("ne", new Sym("\u2260", REL, false));
    SYMBOLS.put("approx", new Sym("\u2248", REL, false));
    SYMBOLS.put("equiv", new Sym("\u2261", REL, false));
    SYMBOLS.put("sim", new Sym("\u223C", REL, false));
    SYMBOLS.put("simeq", new Sym("\u2243", REL, false));
    SYMBOLS.put("cong", new Sym("\u2245", REL, false));
    SYMBOLS.put("propto", new Sym("\u221D", REL, false));
    SYMBOLS.put("in", new Sym("\u2208", REL, false));
    SYMBOLS.put("notin", new Sym("\u2209", REL, false));
    SYMBOLS.put("ni", new Sym("\u220B", REL, false));
    SYMBOLS.put("subset", new Sym("\u2282", REL, false));
    SYMBOLS.put("subseteq", new Sym("\u2286", REL, false));
    SYMBOLS.put("supset", new Sym("\u2283", REL, false));
    SYMBOLS.put("supseteq", new Sym("\u2287", REL, false));
    SYMBOLS.put("ll", new Sym("\u226A", REL, false));
    SYMBOLS.put("gg", new Sym("\u226B", REL, false));
    SYMBOLS.put("to", new Sym("\u2192", REL, false));
    SYMBOLS.put("rightarrow", new Sym("\u2192", REL, false));
    SYMBOLS.put("leftarrow", new Sym("\u2190", REL, false));
    SYMBOLS.put("leftrightarrow", new Sym("\u2194", REL, false));
    SYMBOLS.put("Rightarrow", new Sym("\u21D2", REL, false));
    SYMBOLS.put("Leftarrow", new Sym("\u21D0", REL, false));
    SYMBOLS.put("Leftrightarrow", new Sym("\u21D4", REL, false));
    SYMBOLS.put("iff", new Sym("\u21D4", REL, false));
    SYMBOLS.put("implies", new Sym("\u21D2", REL, false));
    SYMBOLS.put("mapsto", new Sym("\u21A6", REL, false));
    SYMBOLS.put("gets", new Sym("\u2190", REL, false));
    SYMBOLS.put("uparrow", new Sym("\u2191", REL, false));
    SYMBOLS.put("downarrow", new Sym("\u2193", REL, false));
    SYMBOLS.put("perp", new Sym("\u22A5", REL, false));
    SYMBOLS.put("parallel", new Sym("\u2225", REL, false));
    SYMBOLS.put("mid", new Sym("\u2223", REL, false));
    SYMBOLS.put("vdash", new Sym("\u22A2", REL, false));
    SYMBOLS.put("models", new Sym("\u22A8", REL, false));
    SYMBOLS.put("prec", new Sym("\u227A", REL, false));
    SYMBOLS.put("succ", new Sym("\u227B", REL, false));
    SYMBOLS.put("colon", new Sym("\u003A", REL, false));
    SYMBOLS.put("infty", new Sym("\u221E", ORD, false));
    SYMBOLS.put("partial", new Sym("\u2202", ORD, false));
    SYMBOLS.put("nabla", new Sym("\u2207", ORD, false));
    SYMBOLS.put("emptyset", new Sym("\u2205", ORD, false));
    SYMBOLS.put("varnothing", new Sym("\u2205", ORD, false));
    SYMBOLS.put("forall", new Sym("\u2200", ORD, false));
    SYMBOLS.put("exists", new Sym("\u2203", ORD, false));
    SYMBOLS.put("nexists", new Sym("\u2204", ORD, false));
    SYMBOLS.put("neg", new Sym("\u00AC", ORD, false));
    SYMBOLS.put("lnot", new Sym("\u00AC", ORD, false));
    SYMBOLS.put("angle", new Sym("\u2220", ORD, false));
    SYMBOLS.put("degree", new Sym("\u00B0", ORD, false));
    SYMBOLS.put("ldots", new Sym("\u2026", ORD, false));
    SYMBOLS.put("dots", new Sym("\u2026", ORD, false));
    SYMBOLS.put("cdots", new Sym("\u22EF", ORD, false));
    SYMBOLS.put("vdots", new Sym("\u22EE", ORD, false));
    SYMBOLS.put("ddots", new Sym("\u22F1", ORD, false));
    SYMBOLS.put("prime", new Sym("\u2032", ORD, false));
    SYMBOLS.put("hbar", new Sym("\u210F", ORD, false));
    SYMBOLS.put("ell", new Sym("\u2113", ORD, false));
    SYMBOLS.put("Re", new Sym("\u211C", ORD, false));
    SYMBOLS.put("Im", new Sym("\u2111", ORD, false));
    SYMBOLS.put("aleph", new Sym("\u2135", ORD, false));
    SYMBOLS.put("wp", new Sym("\u2118", ORD, false));
    SYMBOLS.put("top", new Sym("\u22A4", ORD, false));
    SYMBOLS.put("bot", new Sym("\u22A5", ORD, false));
    SYMBOLS.put("triangle", new Sym("\u25B3", ORD, false));
    SYMBOLS.put("square", new Sym("\u25A1", ORD, false));
    SYMBOLS.put("therefore", new Sym("\u2234", ORD, false));
    SYMBOLS.put("because", new Sym("\u2235", ORD, false));
    SYMBOLS.put("imath", new Sym("\u0131", ORD, false));
    SYMBOLS.put("jmath", new Sym("\u0237", ORD, false));
    SYMBOLS.put("dagger", new Sym("\u2020", ORD, false));
    SYMBOLS.put("ddagger", new Sym("\u2021", ORD, false));
    SYMBOLS.put("S", new Sym("\u00A7", ORD, false));
    SYMBOLS.put("P", new Sym("\u00B6", ORD, false));
    SYMBOLS.put("vert", new Sym("\u007C", ORD, false));
    SYMBOLS.put("Vert", new Sym("\u2016", ORD, false));
    SYMBOLS.put("backslash", new Sym("\\", ORD, false));
    SYMBOLS.put("lbrace", new Sym("\u007B", ORD, false));
    SYMBOLS.put("rbrace", new Sym("\u007D", ORD, false));
    SYMBOLS.put("langle", new Sym("\u27E8", OPEN, false));
    SYMBOLS.put("lceil", new Sym("\u2308", OPEN, false));
    SYMBOLS.put("lfloor", new Sym("\u230A", OPEN, false));
    SYMBOLS.put("rangle", new Sym("\u27E9", CLOSE, false));
    SYMBOLS.put("rceil", new Sym("\u2309", CLOSE, false));
    SYMBOLS.put("rfloor", new Sym("\u230B", CLOSE, false));
    SYMBOLS.put("sum", new Sym("\u2211", OP, false));
    SYMBOLS.put("prod", new Sym("\u220F", OP, false));
    SYMBOLS.put("coprod", new Sym("\u2210", OP, false));
    SYMBOLS.put("int", new Sym("\u222B", OP, false));
    SYMBOLS.put("iint", new Sym("\u222C", OP, false));
    SYMBOLS.put("iiint", new Sym("\u222D", OP, false));
    SYMBOLS.put("oint", new Sym("\u222E", OP, false));
    SYMBOLS.put("bigcup", new Sym("\u22C3", OP, false));
    SYMBOLS.put("bigcap", new Sym("\u22C2", OP, false));
    SYMBOLS.put("bigvee", new Sym("\u22C1", OP, false));
    SYMBOLS.put("bigwedge", new Sym("\u22C0", OP, false));
    SYMBOLS.put("bigoplus", new Sym("\u2A01", OP, false));
    SYMBOLS.put("bigotimes", new Sym("\u2A02", OP, false));
  }

  private MathRenderer() {
  }

  // ================================================================================
  // public entry point
  // ================================================================================

  /**
   * Lays out one formula.
   *
   * @param latex   the LaTeX between the dollar signs
   * @param display true for a formula on its own line (limits go above and below big operators)
   * @param size    the font size in pixels of the text around it
   */
  static Box render(String latex, boolean display, float size) {
    try {
      final Parser parser = new Parser(latex, display, size);
      return parser.parseAll();
    } catch (RuntimeException | StackOverflowError exception) {
      return new TextBox(latex, MONO, size, false); // show the source rather than nothing
    }
  }

  // ================================================================================
  // fonts
  // ================================================================================
  private static String family;

  private static synchronized String family() {
    if (family == null) {
      final Set<String> available =
          new HashSet<>(
              Arrays.asList(
                  GraphicsEnvironment.getLocalGraphicsEnvironment()
                      .getAvailableFontFamilyNames()));
      family = Font.SERIF;
      for (String candidate :
          new String[]{
              "STIXGeneral",
              "STIX Two Text",
              "Cambria Math",
              "Times New Roman",
              "Times",
              "Latin Modern Roman"
          }) {
        if (available.contains(candidate)) {
          family = candidate;
          break;
        }
      }
    }
    return family;
  }

  private static Font font(int style, float size) {
    if (style == MONO) {
      return new Font(Font.MONOSPACED, Font.PLAIN, 12).deriveFont(size * 0.92f);
    }
    return new Font(family(), style, 12).deriveFont(size);
  }

  /**
   * Looks up the maths font now, in the background, so the first formula on screen does not wait
   * for it.
   */
  static void warmUp() {
    final Thread thread = new Thread(MathRenderer::family, "math-font-warmup");
    thread.setDaemon(true);
    thread.start();
  }

  private static float axis(float e) {
    return 0.25f * e; // the height of the minus sign above the baseline
  }

  private static float ruleThickness(float e) {
    return Math.max(0.9f, 0.065f * e);
  }

  // ================================================================================
  // boxes: every piece of a formula knows its size and how to draw itself
  // ================================================================================

  /**
   * A piece of a formula. y is always the baseline; ascent and descent are measured from it.
   */
  abstract static class Box {
    float width;
    float ascent;
    float descent;

    abstract void draw(Graphics2D g, float x, float y);
  }

  private static final class TextBox extends Box {
    final TextLayout layout;
    final Rectangle2D bounds;

    TextBox(String text, int style, float size, boolean minHeight) {
      final String safe = text.isEmpty() ? " " : text;
      Font f = font(style, size);
      if (style != MONO && f.canDisplayUpTo(safe) != -1) {
        f =
            new Font(Font.SERIF, style, 12)
                .deriveFont(size); // the logical font falls back per glyph
      }
      layout = new TextLayout(safe, f, FRC);
      bounds = layout.getBounds();
      width = Math.max(layout.getAdvance(), (float) bounds.getMaxX());
      ascent = Math.max((float) -bounds.getY(), minHeight ? 0.58f * size : 0f);
      descent = Math.max((float) bounds.getMaxY(), 0f);
    }

    @Override
    void draw(Graphics2D g, float x, float y) {
      layout.draw(g, x, y);
    }
  }

  private static final class SpaceBox extends Box {
    SpaceBox(float width) {
      this.width = width;
    }

    SpaceBox(float width, float ascent, float descent) {
      this.width = width;
      this.ascent = ascent;
      this.descent = descent;
    }

    @Override
    void draw(Graphics2D g, float x, float y) {
      // nothing to draw
    }
  }

  private static final class HBox extends Box {
    final List<Box> items = new ArrayList<>();

    void add(Box box) {
      items.add(box);
      width += box.width;
      ascent = Math.max(ascent, box.ascent);
      descent = Math.max(descent, box.descent);
    }

    @Override
    void draw(Graphics2D g, float x, float y) {
      float cx = x;
      for (Box box : items) {
        box.draw(g, cx, y);
        cx += box.width;
      }
    }
  }

  /**
   * A base with a superscript and/or a subscript to its right.
   */
  private static final class ScriptBox extends Box {
    final Box base;
    final Box sup;
    final Box sub;
    final float supShift;
    final float subShift;
    final float kern;

    ScriptBox(Box base, Box sup, Box sub, float e) {
      this.base = base;
      this.sup = sup;
      this.sub = sub;
      this.kern = 0.03f * e;
      float up = sup == null ? 0 : Math.max(0.38f * e, base.ascent - 0.2f * e);
      float down = sub == null ? 0 : Math.max(0.17f * e, base.descent + 0.08f * e);
      if (sup != null && sub != null) {
        final float gap = (down - sub.ascent) - (-up + sup.descent);
        if (gap < 0.12f * e) {
          down += 0.12f * e - gap;
        }
      }
      this.supShift = up;
      this.subShift = down;
      final float scriptWidth =
          Math.max(sup == null ? 0 : sup.width, sub == null ? 0 : sub.width);
      width = base.width + kern + scriptWidth;
      ascent = Math.max(base.ascent, sup == null ? 0 : up + sup.ascent);
      descent = Math.max(base.descent, sub == null ? 0 : down + sub.descent);
    }

    @Override
    void draw(Graphics2D g, float x, float y) {
      base.draw(g, x, y);
      final float sx = x + base.width + kern;
      if (sup != null) {
        sup.draw(g, sx, y - supShift);
      }
      if (sub != null) {
        sub.draw(g, sx, y + subShift);
      }
    }
  }

  /**
   * A base with something centred above and/or below it (limits of a sum, \overset, ...).
   */
  private static final class LimitBox extends Box {
    final Box base;
    final Box upper;
    final Box lower;
    final float gap;

    LimitBox(Box base, Box upper, Box lower, float e) {
      this.base = base;
      this.upper = upper;
      this.lower = lower;
      this.gap = 0.1f * e;
      width =
          Math.max(
              base.width,
              Math.max(
                  upper == null ? 0 : upper.width,
                  lower == null ? 0 : lower.width));
      ascent = base.ascent + (upper == null ? 0 : gap + upper.ascent + upper.descent);
      descent = base.descent + (lower == null ? 0 : gap + lower.ascent + lower.descent);
    }

    @Override
    void draw(Graphics2D g, float x, float y) {
      base.draw(g, x + (width - base.width) / 2, y);
      if (upper != null) {
        upper.draw(g, x + (width - upper.width) / 2, y - base.ascent - gap - upper.descent);
      }
      if (lower != null) {
        lower.draw(g, x + (width - lower.width) / 2, y + base.descent + gap + lower.ascent);
      }
    }
  }

  private static final class FracBox extends Box {
    final Box num;
    final Box den;
    final float e;
    final boolean rule;
    final float axis;
    final float gap;
    final float thickness;

    FracBox(Box num, Box den, float e, boolean rule) {
      this.num = num;
      this.den = den;
      this.e = e;
      this.rule = rule;
      this.axis = axis(e);
      this.gap = 0.14f * e;
      this.thickness = ruleThickness(e);
      width = Math.max(num.width, den.width) + 0.2f * e;
      ascent = axis + gap + num.descent + num.ascent;
      descent = Math.max(0f, gap - axis + den.ascent + den.descent);
    }

    @Override
    void draw(Graphics2D g, float x, float y) {
      num.draw(g, x + (width - num.width) / 2, y - axis - gap - num.descent);
      den.draw(g, x + (width - den.width) / 2, y - axis + gap + den.ascent);
      if (rule) {
        fillRule(g, x + 0.05f * e, y - axis - thickness / 2, width - 0.1f * e, thickness);
      }
    }
  }

  private static final class SqrtBox extends Box {
    final Box inner;
    final Box index;
    final float e;
    final float lead; // room taken by the radical sign (and the index) on the left
    final float top; // the overbar, measured up from the baseline
    final float indexShift;

    SqrtBox(Box inner, Box index, float e) {
      this.inner = inner;
      this.index = index;
      this.e = e;
      final float radical = 0.62f * e;
      indexShift = index == null ? 0 : Math.max(0f, index.width - 0.28f * e);
      lead = radical + indexShift;
      top = Math.max(inner.ascent, 0.62f * e) + 0.16f * e;
      width = lead + inner.width + 0.1f * e;
      ascent = top + ruleThickness(e);
      descent = inner.descent;
    }

    @Override
    void draw(Graphics2D g, float x, float y) {
      inner.draw(g, x + lead, y);
      final float t = ruleThickness(e);
      final float rx = x + indexShift;
      final float topY = y - top;
      final float bottomY = y + Math.max(descent, 0.1f * e);
      final float h = bottomY - topY;

      final Stroke old = g.getStroke();
      final Object oldHint = g.getRenderingHint(RenderingHints.KEY_STROKE_CONTROL);
      g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
      g.setStroke(new BasicStroke(t, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
      final Path2D radical = new Path2D.Float();
      radical.moveTo(rx, topY + 0.60f * h);
      radical.lineTo(rx + 0.12f * e, topY + 0.54f * h);
      radical.lineTo(rx + 0.30f * e, bottomY);
      radical.lineTo(rx + 0.58f * e, topY);
      radical.lineTo(x + lead + inner.width + 0.08f * e, topY);
      g.draw(radical);
      g.setStroke(old);
      if (oldHint != null) {
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, oldHint);
      }
      if (index != null) {
        index.draw(g, x, topY + 0.46f * h);
      }
    }
  }

  /**
   * A big symbol (sum, product, integral) centred on the maths axis.
   */
  private static final class BigOpBox extends Box {
    final TextBox glyph;
    final float offset;

    BigOpBox(String text, float e, boolean display) {
      glyph = new TextBox(text, ROMAN, e * (display ? 1.5f : 1.2f), false);
      final float axis = axis(e);
      final float height = (float) glyph.bounds.getHeight();
      offset = -axis - (float) glyph.bounds.getCenterY();
      width = glyph.width + 0.05f * e;
      ascent = axis + height / 2;
      descent = Math.max(0f, height / 2 - axis);
    }

    @Override
    void draw(Graphics2D g, float x, float y) {
      glyph.draw(g, x, y + offset);
    }
  }

  private static final class DelimBox extends Box {
    final Box inner;
    final String left;
    final String right;
    final float e;
    final float top;
    final float bottom;
    final float leftWidth;
    final float rightWidth;

    DelimBox(Box inner, String left, String right, float e) {
      this.inner = inner;
      this.left = left;
      this.right = right;
      this.e = e;
      final float axis = axis(e);
      final float half =
          Math.max(0.5f * e, Math.max(inner.ascent - axis, inner.descent + axis))
              + 0.04f * e;
      top = axis + half; // measured up from the baseline
      bottom = half - axis; // measured down from the baseline
      leftWidth = delimiterWidth(left, e);
      rightWidth = delimiterWidth(right, e);
      width = leftWidth + inner.width + rightWidth + 0.2f * e;
      ascent = Math.max(inner.ascent, top);
      descent = Math.max(inner.descent, bottom);
    }

    @Override
    void draw(Graphics2D g, float x, float y) {
      drawDelimiter(g, left, false, x, leftWidth, y - top, y + bottom, e);
      inner.draw(g, x + leftWidth + 0.1f * e, y);
      drawDelimiter(
          g, right, true, x + width - rightWidth, rightWidth, y - top, y + bottom, e);
    }
  }

  private static final class AccentBox extends Box {
    static final int HAT = 0;
    static final int BAR = 1;
    static final int VEC = 2;
    static final int DOT = 3;
    static final int DDOT = 4;
    static final int TILDE = 5;
    static final int UNDER = 6;
    static final int CHECK = 7;

    final Box inner;
    final int kind;
    final float e;
    final float halfWidth;

    AccentBox(Box inner, int kind, boolean wide, float e) {
      this.inner = inner;
      this.kind = kind;
      this.e = e;
      this.halfWidth = wide ? Math.max(0.16f * e, inner.width / 2) : 0.16f * e;
      width = inner.width;
      ascent = inner.ascent + (kind == BAR ? 0.2f * e : kind == UNDER ? 0f : 0.27f * e);
      descent = inner.descent + (kind == UNDER ? 0.18f * e : 0f);
    }

    @Override
    void draw(Graphics2D g, float x, float y) {
      inner.draw(g, x, y);
      final float t = ruleThickness(e);
      final float top = y - inner.ascent;
      final float cx =
          x
              + inner.width / 2
              + (kind == HAT || kind == TILDE || kind == VEC ? 0.02f * e : 0f);
      final Stroke old = g.getStroke();
      g.setStroke(new BasicStroke(t, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
      switch (kind) {
        case BAR:
          g.draw(new Line2D.Float(x, top - 0.12f * e, x + width, top - 0.12f * e));
          break;
        case UNDER:
          g.draw(
              new Line2D.Float(
                  x,
                  y + inner.descent + 0.1f * e,
                  x + width,
                  y + inner.descent + 0.1f * e));
          break;
        case HAT:
        case CHECK: {
          final float sign = kind == HAT ? 1f : -1f;
          final float base = top - (sign > 0 ? 0.07f : 0.2f) * e;
          final Path2D hat = new Path2D.Float();
          hat.moveTo(cx - halfWidth, base);
          hat.lineTo(cx, base - sign * 0.14f * e);
          hat.lineTo(cx + halfWidth, base);
          g.draw(hat);
          break;
        }
        case VEC: {
          final float ay = top - 0.13f * e;
          final float half = Math.max(halfWidth, 0.17f * e);
          g.draw(new Line2D.Float(cx - half, ay, cx + half, ay));
          g.draw(
              new Line2D.Float(
                  cx + half, ay, cx + half - 0.07f * e, ay - 0.05f * e));
          g.draw(
              new Line2D.Float(
                  cx + half, ay, cx + half - 0.07f * e, ay + 0.05f * e));
          break;
        }
        case TILDE: {
          final float ty = top - 0.15f * e;
          final Path2D tilde = new Path2D.Float();
          tilde.moveTo(cx - halfWidth, ty + 0.03f * e);
          tilde.curveTo(
              cx - halfWidth * 0.5f,
              ty - 0.1f * e,
              cx - halfWidth * 0.1f,
              ty - 0.1f * e,
              cx,
              ty);
          tilde.curveTo(
              cx + halfWidth * 0.1f,
              ty + 0.1f * e,
              cx + halfWidth * 0.5f,
              ty + 0.1f * e,
              cx + halfWidth,
              ty - 0.03f * e);
          g.draw(tilde);
          break;
        }
        case DOT:
        case DDOT: {
          final float r = Math.max(0.9f, 0.045f * e);
          final float dy = top - 0.14f * e;
          final float spread = kind == DDOT ? 0.075f * e : 0f;
          g.fill(new Ellipse2D.Float(cx - spread - r, dy - r, 2 * r, 2 * r));
          if (kind == DDOT) {
            g.fill(new Ellipse2D.Float(cx + spread - r, dy - r, 2 * r, 2 * r));
          }
          break;
        }
        default:
          break;
      }
      g.setStroke(old);
    }
  }

  /**
   * Rows and columns: matrices, cases and aligned equations.
   */
  private static final class GridBox extends Box {
    static final int CENTER = 0;
    static final int LEFT = 1;
    static final int ALIGNED = 2;

    final List<List<Box>> rows;
    final int mode;
    final float e;
    final float[] colWidth;
    final float[] rowAscent;
    final float[] rowDescent;
    final float[] colGap;
    final float rowGap;
    final float total;

    GridBox(List<List<Box>> rows, int mode, float e) {
      this.rows = rows;
      this.mode = mode;
      this.e = e;
      int cols = 0;
      for (List<Box> row : rows) {
        cols = Math.max(cols, row.size());
      }
      colWidth = new float[cols];
      colGap = new float[Math.max(cols, 1)];
      rowAscent = new float[rows.size()];
      rowDescent = new float[rows.size()];
      rowGap = 0.4f * e;
      for (int j = 0; j < cols; j++) {
        colGap[j] = mode == ALIGNED ? (j % 2 == 0 ? 0.28f * e : 1.6f * e) : 0.9f * e;
      }
      float height = 0;
      for (int r = 0; r < rows.size(); r++) {
        rowAscent[r] = 0.7f * e;
        rowDescent[r] = 0.25f * e;
        for (int c = 0; c < rows.get(r).size(); c++) {
          final Box cell = rows.get(r).get(c);
          colWidth[c] = Math.max(colWidth[c], cell.width);
          rowAscent[r] = Math.max(rowAscent[r], cell.ascent);
          rowDescent[r] = Math.max(rowDescent[r], cell.descent);
        }
        height += rowAscent[r] + rowDescent[r] + (r > 0 ? rowGap : 0);
      }
      total = height;
      float w = 0;
      for (int j = 0; j < cols; j++) {
        w += colWidth[j] + (j < cols - 1 ? colGap[j] : 0);
      }
      width = w;
      ascent = axis(e) + height / 2;
      descent = Math.max(0f, height / 2 - axis(e));
    }

    @Override
    void draw(Graphics2D g, float x, float y) {
      float rowTop = y - axis(e) - total / 2;
      for (int r = 0; r < rows.size(); r++) {
        final float baseline = rowTop + rowAscent[r];
        float cx = x;
        for (int c = 0; c < colWidth.length; c++) {
          if (c < rows.get(r).size()) {
            final Box cell = rows.get(r).get(c);
            final float room = colWidth[c] - cell.width;
            final float dx;
            if (mode == LEFT || (mode == ALIGNED && c % 2 == 1)) {
              dx = 0;
            } else if (mode == ALIGNED) {
              dx = room; // right-aligned
            } else {
              dx = room / 2;
            }
            cell.draw(g, cx + dx, baseline);
          }
          cx += colWidth[c] + colGap[c];
        }
        rowTop += rowAscent[r] + rowDescent[r] + rowGap;
      }
    }
  }

  private static void fillRule(Graphics2D g, float x, float y, float w, float h) {
    g.fill(new Rectangle2D.Float(x, y, w, h));
  }

  // ================================================================================
  // delimiters: parentheses, brackets, braces, | ‖ ⟨ ⟩ ⌈ ⌉ ⌊ ⌋, stretched to any height
  // ================================================================================
  private static float delimiterWidth(String d, float e) {
    switch (d) {
      case ".":
        return 0f;
      case "|":
        return 0.16f * e;
      case "\u2016":
        return 0.28f * e;
      case "{":
      case "}":
        return 0.42f * e;
      case "(":
      case ")":
        return 0.36f * e;
      default:
        return 0.34f * e;
    }
  }

  private static void drawDelimiter(
      Graphics2D g,
      String d,
      boolean isRight,
      float x,
      float w,
      float top,
      float bottom,
      float e) {
    if (".".equals(d) || d.isEmpty()) {
      return;
    }
    final float h = bottom - top;
    final float mid = (top + bottom) / 2;
    final Path2D p =
        new Path2D.Float(); // drawn as a left delimiter in 0..w, mirrored for the right
    switch (d) {
      case "(":
      case ")":
        p.moveTo(w * 0.80f, top);
        p.curveTo(
            w * 0.15f,
            top + h * 0.25f,
            w * 0.15f,
            bottom - h * 0.25f,
            w * 0.80f,
            bottom);
        break;
      case "[":
      case "]":
        p.moveTo(w * 0.85f, top);
        p.lineTo(w * 0.30f, top);
        p.lineTo(w * 0.30f, bottom);
        p.lineTo(w * 0.85f, bottom);
        break;
      case "{":
      case "}":
        p.moveTo(w * 0.85f, top);
        p.quadTo(w * 0.55f, top, w * 0.55f, top + h * 0.2f);
        p.lineTo(w * 0.55f, mid - h * 0.08f);
        p.quadTo(w * 0.55f, mid, w * 0.10f, mid);
        p.quadTo(w * 0.55f, mid, w * 0.55f, mid + h * 0.08f);
        p.lineTo(w * 0.55f, bottom - h * 0.2f);
        p.quadTo(w * 0.55f, bottom, w * 0.85f, bottom);
        break;
      case "|":
        p.moveTo(w * 0.5f, top);
        p.lineTo(w * 0.5f, bottom);
        break;
      case "\u2016":
        p.moveTo(w * 0.30f, top);
        p.lineTo(w * 0.30f, bottom);
        p.moveTo(w * 0.70f, top);
        p.lineTo(w * 0.70f, bottom);
        break;
      case "\u27E8":
      case "\u27E9":
        p.moveTo(w * 0.80f, top);
        p.lineTo(w * 0.20f, mid);
        p.lineTo(w * 0.80f, bottom);
        break;
      case "\u2308":
      case "\u2309":
        p.moveTo(w * 0.85f, top);
        p.lineTo(w * 0.30f, top);
        p.lineTo(w * 0.30f, bottom);
        break;
      case "\u230A":
      case "\u230B":
        p.moveTo(w * 0.30f, top);
        p.lineTo(w * 0.30f, bottom);
        p.lineTo(w * 0.85f, bottom);
        break;
      default:
        return;
    }
    final AffineTransform at = new AffineTransform();
    if (isRight) {
      at.translate(x + w, 0);
      at.scale(-1, 1);
    } else {
      at.translate(x, 0);
    }
    final Stroke old = g.getStroke();
    g.setStroke(
        new BasicStroke(
            ruleThickness(e) * 1.1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
    g.draw(at.createTransformedShape(p));
    g.setStroke(old);
  }

  // ================================================================================
  // the parser
  // ================================================================================
  private static final class Atom {
    Box box;
    int kind;
    boolean
        limits; // a big operator or function that puts its limits above and below in
    // display maths

    Atom(Box box, int kind) {
      this.box = box;
      this.kind = kind;
    }
  }

  private static final class Parser {
    private final String s;
    private final int n;
    private boolean display;
    private final float baseSize;
    private float size;
    private int style = ITALIC;
    private int depth;
    private int scriptLevel;
    private int i;

    Parser(String latex, boolean display, float size) {
      this.s = latex;
      this.n = latex.length();
      this.display = display;
      this.baseSize = size;
      this.size = size;
    }

    Box parseAll() {
      final HBox all = new HBox();
      while (true) {
        final HBox part = parseList();
        all.add(part);
        if (i >= n) {
          break;
        }
        // something that closes a group we never opened: skip it and carry on
        if (s.startsWith("\\\\", i)) {
          i += 2;
        } else if (startsCommand("right")) {
          i += 6;
          readDelimiter();
        } else if (startsCommand("end")) {
          i += 4;
          readRawGroup();
        } else {
          i++;
        }
        all.add(new SpaceBox(0.25f * size));
      }
      return all;
    }

    // ----- lists of atoms -----

    private HBox parseList() {
      if (++depth > MAX_DEPTH) {
        throw new IllegalStateException("too deeply nested");
      }
      final List<Atom> atoms = new ArrayList<>();
      while (true) {
        skipSpaces();
        if (i >= n) {
          break;
        }
        final char c = s.charAt(i);
        if (c == '}'
            || c == '&'
            || s.startsWith("\\\\", i)
            || startsCommand("right")
            || startsCommand("end")) {
          break;
        }
        final int before = i;
        Atom atom = parseAtom(false);
        if (atom != null) {
          atom = parseScripts(atom);
          atoms.add(atom);
        }
        if (i == before) {
          i++; // never get stuck
        }
      }
      depth--;
      return assemble(atoms);
    }

    /**
     * Puts the atoms side by side, with the space TeX would leave around operators and
     * relations.
     */
    private HBox assemble(List<Atom> atoms) {
      final HBox row = new HBox();
      final float e = size;
      int prev = NONE;
      for (int k = 0; k < atoms.size(); k++) {
        final Atom atom = atoms.get(k);
        int kind = atom.kind;
        final boolean last = k == atoms.size() - 1;
        if (kind == BIN
            && (prev == NONE
            || prev == BIN
            || prev == REL
            || prev == OPEN
            || prev == PUNCT
            || last)) {
          kind = ORD; // a minus sign in front of something is not an operator
        }
        final boolean spaced = scriptLevel == 0;
        if (spaced && prev != NONE) {
          if (kind == REL) {
            row.add(new SpaceBox(0.28f * e));
          } else if (kind == BIN) {
            row.add(new SpaceBox(0.22f * e));
          } else if (prev == REL && kind != CLOSE) {
            row.add(new SpaceBox(0.28f * e));
          } else if (prev == BIN && kind != CLOSE) {
            row.add(new SpaceBox(0.22f * e));
          } else if ((prev == PUNCT) && kind != CLOSE) {
            row.add(new SpaceBox(0.17f * e));
          } else if ((prev == FUNC || prev == OP) && kind != OPEN) {
            row.add(new SpaceBox(0.2f * e));
          }
        } else if (!spaced && prev == FUNC && kind != OPEN) {
          row.add(new SpaceBox(0.08f * e));
        }
        row.add(atom.box);
        prev = kind;
      }
      return row;
    }

    // ----- scripts -----

    private Atom parseScripts(Atom base) {
      Box sup = null;
      Box sub = null;
      while (true) {
        skipSpaces();
        if (i >= n) {
          break;
        }
        final char c = s.charAt(i);
        if (c == '^') {
          i++;
          sup = join(sup, parseScriptArg());
        } else if (c == '_') {
          i++;
          sub = parseScriptArg();
        } else if (c == '\'') {
          i++;
          sup = join(sup, scriptText("\u2032"));
        } else {
          break;
        }
      }
      if (sup == null && sub == null) {
        return base;
      }
      final Box result;
      if (base.limits && display && scriptLevel == 0) {
        result = new LimitBox(base.box, sup, sub, size);
      } else {
        result = new ScriptBox(base.box, sup, sub, size);
      }
      final Atom atom =
          new Atom(result, base.kind == OP || base.kind == FUNC ? ORD : base.kind);
      return atom;
    }

    private Box scriptText(String text) {
      return new TextBox(text, ROMAN, Math.max(size * 0.7f, baseSize * 0.45f), false);
    }

    private Box join(Box a, Box b) {
      if (a == null) {
        return b;
      }
      final HBox row = new HBox();
      row.add(a);
      row.add(b);
      return row;
    }

    private Box parseScriptArg() {
      final float oldSize = size;
      size = Math.max(size * 0.7f, baseSize * 0.45f);
      scriptLevel++;
      try {
        return parseArg();
      } finally {
        size = oldSize;
        scriptLevel--;
      }
    }

    // ----- one atom -----

    /**
     * @param single true to take just one character (as TeX does for a script like x^2)
     */
    private Atom parseAtom(boolean single) {
      skipSpaces();
      if (i >= n) {
        return null;
      }
      final char c = s.charAt(i);
      if (c == '{') {
        i++;
        final HBox group = parseList();
        if (i < n && s.charAt(i) == '}') {
          i++;
        }
        return new Atom(group, ORD);
      }
      if (c == '\\') {
        return parseCommand();
      }
      if (c == '^' || c == '_') {
        return new Atom(new SpaceBox(0), ORD); // a script with nothing in front of it
      }
      if (c < 128 && Character.isLetter(c)) {
        i++;
        final int letterStyle =
            style == ITALIC || style == BOLD_ITALIC || style == BOLD || style == ROMAN
                ? style
                : ITALIC;
        return new Atom(new TextBox(String.valueOf(c), letterStyle, size, true), ORD);
      }
      if (Character.isDigit(c)) {
        final int start = i;
        i++;
        if (!single) {
          while (i < n
              && (Character.isDigit(s.charAt(i))
              || (s.charAt(i) == '.'
              && i + 1 < n
              && Character.isDigit(s.charAt(i + 1))))) {
            i++;
          }
        }
        final int digitStyle = (style == BOLD || style == BOLD_ITALIC) ? BOLD : ROMAN;
        return new Atom(new TextBox(s.substring(start, i), digitStyle, size, true), ORD);
      }
      i++;
      switch (c) {
        case '+':
          return symbol("+", BIN);
        case '-':
          return symbol("\u2212", BIN);
        case '*':
          return symbol("\u2217", BIN);
        case '=':
        case '<':
        case '>':
          return symbol(String.valueOf(c), REL);
        case ':':
          return symbol(":", REL);
        case '(':
        case '[':
          return symbol(String.valueOf(c), OPEN);
        case ')':
        case ']':
          return symbol(String.valueOf(c), CLOSE);
        case ',':
        case ';':
          return symbol(String.valueOf(c), PUNCT);
        case '~':
          return new Atom(new SpaceBox(0.25f * size), ORD);
        case '\'':
          return symbol("\u2032", ORD);
        case '$':
          return null;
        default:
          return symbol(String.valueOf(c), ORD);
      }
    }

    private Atom symbol(String glyph, int kind) {
      final int symbolStyle = (style == BOLD || style == BOLD_ITALIC) ? BOLD : ROMAN;
      return new Atom(new TextBox(glyph, symbolStyle, size, true), kind);
    }

    // ----- commands -----

    private Atom parseCommand() {
      i++; // the backslash
      if (i >= n) {
        return null;
      }
      final char first = s.charAt(i);
      if (!(first < 128 && Character.isLetter(first))) {
        i++;
        switch (first) {
          case ',':
            return space(0.17f);
          case ':':
          case '>':
            return space(0.22f);
          case ';':
            return space(0.28f);
          case '!':
            return space(-0.17f);
          case ' ':
            return space(0.25f);
          case '{':
            return symbol("{", ORD);
          case '}':
            return symbol("}", ORD);
          case '|':
            return symbol("\u2016", ORD);
          case '%':
          case '&':
          case '$':
          case '#':
          case '_':
            return symbol(String.valueOf(first), ORD);
          default:
            return null;
        }
      }
      final int start = i;
      while (i < n && s.charAt(i) < 128 && Character.isLetter(s.charAt(i))) {
        i++;
      }
      final String name = s.substring(start, i);
      final float e = size;

      switch (name) {
        case "frac":
        case "dfrac":
        case "tfrac":
        case "cfrac": {
          final float inner =
              Math.max(
                  size * (name.equals("dfrac") ? 0.95f : 0.84f),
                  baseSize * 0.5f);
          final Box a = parseSizedArg(inner);
          final Box b = parseSizedArg(inner);
          return new Atom(new FracBox(a, b, e, true), ORD);
        }
        case "binom":
        case "dbinom":
        case "tbinom": {
          final float inner = Math.max(size * 0.84f, baseSize * 0.5f);
          final Box a = parseSizedArg(inner);
          final Box b = parseSizedArg(inner);
          return new Atom(
              new DelimBox(new FracBox(a, b, e, false), "(", ")", e), ORD);
        }
        case "sqrt": {
          Box index = null;
          skipSpaces();
          if (i < n && s.charAt(i) == '[') {
            final int close = s.indexOf(']', i);
            if (close > 0) {
              final String text = s.substring(i + 1, close);
              i = close + 1;
              final Parser sub =
                  subParser(text, Math.max(size * 0.6f, baseSize * 0.4f));
              index = sub.parseAll();
            }
          }
          final Box body = parseArg();
          return new Atom(new SqrtBox(body, index, e), ORD);
        }
        case "left": {
          final String open = readDelimiter();
          final HBox inner = parseList();
          String close = ".";
          if (startsCommand("right")) {
            i += 6;
            close = readDelimiter();
          }
          return new Atom(new DelimBox(inner, open, close, e), ORD);
        }
        case "big":
        case "bigl":
        case "bigr":
        case "Big":
        case "Bigl":
        case "Bigr":
        case "bigg":
        case "biggl":
        case "biggr":
        case "Bigg":
        case "Biggl":
        case "Biggr": {
          final String delim = readDelimiter();
          final float factor =
              name.startsWith("bigg")
                  ? 2.1f
                  : name.startsWith("Bigg")
                  ? 2.6f
                  : name.startsWith("Big") ? 1.6f : 1.2f;
          final float half = factor * e * 0.5f;
          final Box filler = new SpaceBox(0, half + axis(e), half - axis(e));
          final boolean closing =
              ")]}\u27E9\u2309\u230B".contains(delim) && !delim.isEmpty();
          final DelimBox box =
              closing
                  ? new DelimBox(filler, ".", delim, e)
                  : new DelimBox(filler, delim, ".", e);
          return new Atom(box, closing ? CLOSE : OPEN);
        }
        case "text":
        case "textrm":
        case "textnormal":
        case "mbox":
        case "textsf":
          return rawText(ROMAN);
        case "textbf":
          return rawText(BOLD);
        case "textit":
        case "emph":
          return rawText(ITALIC);
        case "texttt":
          return rawText(MONO);
        case "mathrm":
        case "mathsf":
        case "mathfrak":
          return styled(ROMAN, ORD);
        case "operatorname":
          return styled(ROMAN, FUNC);
        case "mathbf":
          return styled(BOLD, ORD);
        case "boldsymbol":
        case "bm":
          return styled(BOLD_ITALIC, ORD);
        case "mathit":
        case "mathcal":
        case "mathscr":
          return styled(ITALIC, ORD);
        case "mathbb": {
          final String raw = readRawGroup().trim();
          final String blackboard = blackboard(raw);
          return new Atom(new TextBox(blackboard, ROMAN, size, true), ORD);
        }
        case "hat":
          return accent(AccentBox.HAT, false);
        case "widehat":
          return accent(AccentBox.HAT, true);
        case "check":
          return accent(AccentBox.CHECK, false);
        case "bar":
          return accent(AccentBox.BAR, true);
        case "overline":
        case "overrightarrow":
          return accent(name.equals("overline") ? AccentBox.BAR : AccentBox.VEC, true);
        case "vec":
          return accent(AccentBox.VEC, false);
        case "dot":
          return accent(AccentBox.DOT, false);
        case "ddot":
          return accent(AccentBox.DDOT, false);
        case "tilde":
          return accent(AccentBox.TILDE, false);
        case "widetilde":
          return accent(AccentBox.TILDE, true);
        case "underline":
          return accent(AccentBox.UNDER, true);
        case "overset":
        case "stackrel": {
          final Box top = parseSizedArg(Math.max(size * 0.7f, baseSize * 0.45f));
          final Box base = parseArg();
          return new Atom(new LimitBox(base, top, null, e), REL);
        }
        case "underset": {
          final Box bottom = parseSizedArg(Math.max(size * 0.7f, baseSize * 0.45f));
          final Box base = parseArg();
          return new Atom(new LimitBox(base, null, bottom, e), ORD);
        }
        case "begin":
          return parseEnvironment();
        case "quad":
          return space(1f);
        case "qquad":
          return space(2f);
        case "hspace":
        case "hskip":
        case "label":
        case "tag":
        case "color":
        case "phantom":
        case "vphantom":
        case "hphantom":
          readRawGroup();
          return null;
        case "displaystyle":
          display = true;
          return null;
        case "textstyle":
        case "scriptstyle":
        case "limits":
        case "nolimits":
        case "mathop":
        case "mathrel":
        case "mathbin":
        case "nonumber":
        case "notag":
        case "not":
          return null;
        default:
          break;
      }

      if (FUNCTIONS.contains(name)) {
        final Atom atom = new Atom(new TextBox(name, ROMAN, size, true), FUNC);
        atom.limits = LIMIT_FUNCTIONS.contains(name);
        return atom;
      }
      final Sym sym = SYMBOLS.get(name);
      if (sym != null) {
        if (sym.kind == OP) {
          final Atom atom =
              new Atom(
                  new BigOpBox(sym.glyph, size, display && scriptLevel == 0), OP);
          atom.limits = !(name.contains("int"));
          return atom;
        }
        final int symbolStyle =
            sym.italic && style != ROMAN
                ? (style == BOLD ? BOLD : ITALIC)
                : (style == BOLD || style == BOLD_ITALIC ? BOLD : ROMAN);
        return new Atom(new TextBox(sym.glyph, symbolStyle, size, true), sym.kind);
      }
      return new Atom(
          new TextBox("\\" + name, ROMAN, size, true),
          ORD); // unknown: show it as written
    }

    private Atom space(float em) {
      return new Atom(new SpaceBox(em * size), ORD);
    }

    private Atom accent(int kind, boolean wide) {
      final Box inner = parseArg();
      return new Atom(new AccentBox(inner, kind, wide, size), ORD);
    }

    /**
     * \mathrm{...}, \mathbf{...}: the group is typeset in another style.
     */
    private Atom styled(int newStyle, int kind) {
      final int old = style;
      style = newStyle;
      try {
        return new Atom(parseArg(), kind);
      } finally {
        style = old;
      }
    }

    private Atom rawText(int textStyle) {
      final String raw = readRawGroup();
      if (raw.isEmpty()) {
        return null;
      }
      return new Atom(new TextBox(raw, textStyle, size, false), ORD);
    }

    private static String blackboard(String raw) {
      if (raw.length() == 1) {
        switch (raw.charAt(0)) {
          case 'R':
            return "\u211D";
          case 'N':
            return "\u2115";
          case 'Z':
            return "\u2124";
          case 'Q':
            return "\u211A";
          case 'C':
            return "\u2102";
          case 'P':
            return "\u2119";
          case 'H':
            return "\u210D";
          default:
            break;
        }
      }
      return raw;
    }

    // ----- environments: matrices, cases, aligned -----

    private Atom parseEnvironment() {
      final String env = readRawGroup().trim();
      if (env.equals("array") || env.equals("tabular")) {
        readRawGroup(); // the column specification, e.g. {cc}
      }
      final List<List<Box>> rows = new ArrayList<>();
      List<Box> row = new ArrayList<>();
      while (true) {
        row.add(parseList());
        if (i >= n) {
          rows.add(row);
          break;
        }
        if (s.charAt(i) == '&') {
          i++;
        } else if (s.startsWith("\\\\", i)) {
          i += 2;
          skipSpaces();
          if (i < n && s.charAt(i) == '[') { // \\[4pt]
            final int close = s.indexOf(']', i);
            if (close > 0) {
              i = close + 1;
            }
          }
          rows.add(row);
          row = new ArrayList<>();
        } else if (startsCommand("end")) {
          i += 4;
          readRawGroup();
          rows.add(row);
          break;
        } else {
          i++; // a stray closing brace
        }
      }
      if (!rows.isEmpty()) {
        final List<Box> lastRow = rows.get(rows.size() - 1);
        if (lastRow.size() == 1 && lastRow.get(0).width == 0 && rows.size() > 1) {
          rows.remove(rows.size() - 1); // a trailing \\ leaves an empty row
        }
      }
      final float e = size;
      int mode = GridBox.CENTER;
      String left = ".";
      String right = ".";
      switch (env) {
        case "pmatrix":
          left = "(";
          right = ")";
          break;
        case "bmatrix":
          left = "[";
          right = "]";
          break;
        case "Bmatrix":
          left = "{";
          right = "}";
          break;
        case "vmatrix":
          left = "|";
          right = "|";
          break;
        case "Vmatrix":
          left = "\u2016";
          right = "\u2016";
          break;
        case "cases":
          left = "{";
          mode = GridBox.LEFT;
          break;
        case "align":
        case "align*":
        case "aligned":
        case "split":
        case "eqnarray":
        case "eqnarray*":
          mode = GridBox.ALIGNED;
          break;
        default:
          break;
      }
      final GridBox grid = new GridBox(rows, mode, e);
      if (left.equals(".") && right.equals(".")) {
        return new Atom(grid, ORD);
      }
      return new Atom(new DelimBox(grid, left, right, e), ORD);
    }

    // ----- arguments and small helpers -----

    /**
     * One {group} or one single token.
     */
    private Box parseArg() {
      skipSpaces();
      if (i >= n) {
        return new SpaceBox(0);
      }
      if (s.charAt(i) == '{') {
        i++;
        final HBox group = parseList();
        if (i < n && s.charAt(i) == '}') {
          i++;
        }
        return group;
      }
      final Atom atom = parseAtom(true);
      return atom == null ? new SpaceBox(0) : atom.box;
    }

    /**
     * An argument typeset at another size but still with normal spacing (the parts of a
     * fraction).
     */
    private Box parseSizedArg(float newSize) {
      final float old = size;
      size = newSize;
      try {
        return parseArg();
      } finally {
        size = old;
      }
    }

    private Parser subParser(String text, float newSize) {
      final Parser p = new Parser(text, display, baseSize);
      p.size = newSize;
      p.scriptLevel = 1;
      return p;
    }

    /**
     * The text of the next {group}, braces matched, as written.
     */
    private String readRawGroup() {
      skipSpaces();
      if (i >= n) {
        return "";
      }
      if (s.charAt(i) != '{') {
        return String.valueOf(s.charAt(i++));
      }
      int level = 0;
      final int start = i + 1;
      while (i < n) {
        final char c = s.charAt(i);
        if (c == '{') {
          level++;
        } else if (c == '}') {
          level--;
          if (level == 0) {
            final String text = s.substring(start, i);
            i++;
            return text;
          }
        }
        i++;
      }
      return s.substring(start);
    }

    /**
     * After \left, \right or \big: one delimiter, normalised to a single symbol ("." means
     * none).
     */
    private String readDelimiter() {
      skipSpaces();
      if (i >= n) {
        return ".";
      }
      final char c = s.charAt(i);
      if (c != '\\') {
        i++;
        return String.valueOf(c);
      }
      i++;
      if (i >= n) {
        return ".";
      }
      final char d = s.charAt(i);
      if (!(d < 128 && Character.isLetter(d))) {
        i++;
        switch (d) {
          case '{':
            return "{";
          case '}':
            return "}";
          case '|':
            return "\u2016";
          default:
            return String.valueOf(d);
        }
      }
      final int start = i;
      while (i < n && s.charAt(i) < 128 && Character.isLetter(s.charAt(i))) {
        i++;
      }
      switch (s.substring(start, i)) {
        case "langle":
          return "\u27E8";
        case "rangle":
          return "\u27E9";
        case "lbrace":
          return "{";
        case "rbrace":
          return "}";
        case "lvert":
        case "rvert":
        case "vert":
          return "|";
        case "lVert":
        case "rVert":
        case "Vert":
          return "\u2016";
        case "lceil":
          return "\u2308";
        case "rceil":
          return "\u2309";
        case "lfloor":
          return "\u230A";
        case "rfloor":
          return "\u230B";
        default:
          return ".";
      }
    }

    private boolean startsCommand(String name) {
      final int end = i + 1 + name.length();
      return s.startsWith("\\" + name, i) && (end >= n || !Character.isLetter(s.charAt(end)));
    }

    private void skipSpaces() {
      while (i < n && Character.isWhitespace(s.charAt(i))) {
        i++;
      }
    }
  }
}
