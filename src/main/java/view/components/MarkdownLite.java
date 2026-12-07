package view.components;

import java.awt.Font;
import java.awt.font.GraphicAttribute;
import java.awt.font.TextAttribute;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns the little bit of Markdown that chat answers use into styled text: **bold**, *italic*,
 * `code`, "# headings" (shown bold), "- bullets" (shown as a dot) and ``` code blocks, plus LaTeX
 * maths: $x^2$ and \(x^2\) inside a line, $$x^2$$ and \[x^2\] on their own lines (centred).
 * Anything fancier (tables, links, images) is left as the plain text it came as.
 */
public final class MarkdownLite {
  private static final int BOLD = 1;
  private static final int ITALIC = 2;
  private static final int CODE = 4;
  private static final int MATH = 8;

  /**
   * Stands in for a formula in the text; the formula itself is attached to it as a graphic.
   */
  static final char FORMULA = '\uFFFC';

  private static final Pattern HEADING = Pattern.compile("^\\s{0,3}#{1,6}\\s+(.*)$");
  private static final Pattern BULLET = Pattern.compile("^(\\s*)[-*+]\\s+(.*)$");
  private static final Pattern RULE = Pattern.compile("^\\s*([-*_])(\\s*\\1){2,}\\s*$");

  /**
   * The text with the Markdown marks removed, and the same text carrying its fonts.
   */
  public static final class Parsed {
    public final String text;
    public final AttributedString attributed;

    Parsed(String text, AttributedString attributed) {
      this.text = text;
      this.attributed = attributed;
    }
  }

  private final Font base;
  private final Font bold;
  private final Font italic;
  private final Font boldItalic;
  private final Font mono;
  private final float mathSize;
  private List<GraphicAttribute> graphics =
      new ArrayList<>(); // the formulas of the text being parsed

  public MarkdownLite(Font base) {
    this.base = base;
    this.bold = base.deriveFont(Font.BOLD);
    this.italic = base.deriveFont(Font.ITALIC);
    this.boldItalic = base.deriveFont(Font.BOLD | Font.ITALIC);
    this.mono = new Font(Font.MONOSPACED, Font.PLAIN, Math.round(base.getSize2D() * 0.92f));
    this.mathSize = base.getSize2D();
  }

  /**
   * The text exactly as typed, in the base font (used for what the user wrote).
   */
  public Parsed plain(String text) {
    return build(text, new ArrayList<>(), new ArrayList<>());
  }

  public Parsed parse(String markdown) {
    final StringBuilder out = new StringBuilder();
    final List<int[]> spans = new ArrayList<>();
    graphics = new ArrayList<>();
    boolean inCodeBlock = false;
    boolean lastWasBlank = false;

    final String[] lines = markdown.replace("\r\n", "\n").split("\n", -1);
    for (int li = 0; li < lines.length; li++) {
      final String line = lines[li];
      if (line.trim().startsWith("```")) {
        inCodeBlock = !inCodeBlock;
        continue;
      }
      if (inCodeBlock) {
        final int start = out.length();
        out.append(line);
        if (out.length() > start) {
          spans.add(new int[]{start, out.length(), CODE});
        }
        out.append('\n');
        lastWasBlank = false;
        continue;
      }

      // a formula on its own line(s): $$ ... $$ or \[ ... \]
      final int consumed = displayMath(lines, li, out, spans);
      if (consumed > 0) {
        li += consumed - 1;
        lastWasBlank = false;
        continue;
      }

      if (line.trim().isEmpty() || RULE.matcher(line).matches()) {
        if (!lastWasBlank && out.length() > 0) {
          out.append('\n'); // one blank line between paragraphs
        }
        lastWasBlank = true;
        continue;
      }
      lastWasBlank = false;

      final Matcher heading = HEADING.matcher(line);
      if (heading.matches()) {
        inline(heading.group(1), BOLD, out, spans);
        out.append('\n');
        continue;
      }
      final Matcher bullet = BULLET.matcher(line);
      if (bullet.matches()) {
        out.append("    ".repeat(bullet.group(1).length() / 2)).append("\u2022 ");
        inline(bullet.group(2), 0, out, spans);
        out.append('\n');
        continue;
      }
      inline(line, 0, out, spans);
      out.append('\n');
    }

    while (out.length() > 0 && out.charAt(out.length() - 1) == '\n') {
      out.deleteCharAt(out.length() - 1);
    }
    return build(out.toString(), spans, graphics);
  }

  /**
   * If the line at index first starts a display formula ($$...$$ or \[...\], on one line or
   * several), appends it as a centred formula and returns how many lines it used; otherwise
   * returns 0.
   */
  private int displayMath(String[] lines, int first, StringBuilder out, List<int[]> spans) {
    final String t = lines[first].trim();
    final String open;
    final String close;
    if (t.startsWith("$$")) {
      open = "$$";
      close = "$$";
    } else if (t.startsWith("\\[")) {
      open = "\\[";
      close = "\\]";
    } else {
      return 0;
    }

    final StringBuilder tex = new StringBuilder();
    String rest = t.substring(open.length());
    int used = 1;
    String after = "";
    while (true) {
      final int end = rest.indexOf(close);
      if (end >= 0) {
        tex.append(rest, 0, end);
        after = rest.substring(end + close.length()).trim();
        break;
      }
      tex.append(rest).append('\n');
      if (first + used >= lines.length) {
        return 0; // never closed: leave it as ordinary text
      }
      rest = lines[first + used];
      used++;
    }
    if (tex.toString().trim().isEmpty()) {
      return 0;
    }

    if (out.length() > 0 && out.charAt(out.length() - 1) != '\n') {
      out.append('\n');
    }
    appendFormula(tex.toString().trim(), true, out, spans);
    out.append('\n');
    if (!after.isEmpty()) {
      inline(after, 0, out, spans);
      out.append('\n');
    }
    return used;
  }

  private void appendFormula(
      String latex, boolean display, StringBuilder out, List<int[]> spans) {
    final MathRenderer.Box box =
        MathRenderer.render(latex, display, display ? mathSize * 1.12f : mathSize);
    graphics.add(new MathGraphic(box, display));
    final int start = out.length();
    out.append(FORMULA);
    spans.add(new int[]{start, start + 1, MATH, graphics.size() - 1});
  }

  private Parsed build(String text, List<int[]> spans, List<GraphicAttribute> formulas) {
    final AttributedString attributed = new AttributedString(text);
    if (!text.isEmpty()) {
      attributed.addAttribute(TextAttribute.FONT, base, 0, text.length());
      for (int[] span : spans) {
        final int start = span[0];
        final int end = Math.min(span[1], text.length());
        if (start >= end) {
          continue;
        }
        if ((span[2] & MATH) != 0) {
          attributed.addAttribute(
              TextAttribute.CHAR_REPLACEMENT, formulas.get(span[3]), start, end);
        } else {
          attributed.addAttribute(TextAttribute.FONT, fontFor(span[2]), start, end);
        }
      }
    }
    return new Parsed(text, attributed);
  }

  private Font fontFor(int mask) {
    if ((mask & CODE) != 0) {
      return mono;
    }
    if ((mask & BOLD) != 0 && (mask & ITALIC) != 0) {
      return boldItalic;
    }
    if ((mask & BOLD) != 0) {
      return bold;
    }
    return italic;
  }

  /**
   * Appends one line of text to out, removing the **, * and ` marks and recording which stretches
   * are styled.
   */
  private void inline(String s, int mask, StringBuilder out, List<int[]> spans) {
    int runStart = out.length();
    int i = 0;
    final int n = s.length();
    while (i < n) {
      final char c = s.charAt(i);
      if (c == '\\' && i + 1 < n && s.charAt(i + 1) == '$') {
        out.append('$'); // an escaped dollar sign
        i += 2;
        continue;
      }
      final int mathEnd = mathAt(s, i);
      if (mathEnd > 0) {
        flush(out, runStart, mask, spans);
        appendFormula(mathBody(s, i, mathEnd), false, out, spans);
        i = mathEnd;
        runStart = out.length();
        continue;
      }
      if (c == '`') {
        final int close = s.indexOf('`', i + 1);
        if (close > i + 1) {
          flush(out, runStart, mask, spans);
          final int start = out.length();
          out.append(s, i + 1, close);
          spans.add(new int[]{start, out.length(), mask | CODE});
          i = close + 1;
          runStart = out.length();
          continue;
        }
      } else if (c == '*' && i + 1 < n && s.charAt(i + 1) == '*') {
        final int close = s.indexOf("**", i + 2);
        if (close > i + 2) {
          flush(out, runStart, mask, spans);
          inline(s.substring(i + 2, close), mask | BOLD, out, spans);
          i = close + 2;
          runStart = out.length();
          continue;
        }
      } else if (c == '*'
          && i + 1 < n
          && !Character.isWhitespace(s.charAt(i + 1))
          && s.charAt(i + 1) != '*') {
        final int close = s.indexOf('*', i + 1);
        if (close > i + 1
            && !Character.isWhitespace(s.charAt(close - 1))
            && (close + 1 >= n || s.charAt(close + 1) != '*')) {
          flush(out, runStart, mask, spans);
          inline(s.substring(i + 1, close), mask | ITALIC, out, spans);
          i = close + 1;
          runStart = out.length();
          continue;
        }
      }
      out.append(c);
      i++;
    }
    flush(out, runStart, mask, spans);
  }

  /**
   * If a formula starts at index i of s, returns the index just after it; otherwise -1.
   */
  private static int mathAt(String s, int i) {
    final int n = s.length();
    if (s.startsWith("\\(", i)) {
      final int close = s.indexOf("\\)", i + 2);
      return close > i + 2 ? close + 2 : -1;
    }
    if (s.charAt(i) != '$') {
      return -1;
    }
    if (s.startsWith("$$", i)) {
      final int close = s.indexOf("$$", i + 2);
      return close > i + 2 ? close + 2 : -1;
    }
    // a single $: the formula must not start or end with a space, and the closing $ must not be
    // followed by a
    // digit, so that prices such as "$5 and $10" are left alone
    if (i + 1 >= n || Character.isWhitespace(s.charAt(i + 1))) {
      return -1;
    }
    for (int j = i + 1; j < n; j++) {
      final char c = s.charAt(j);
      if (c == '\\') {
        j++; // skip an escaped character such as \$
      } else if (c == '$') {
        final boolean spaceBefore = Character.isWhitespace(s.charAt(j - 1));
        final boolean digitAfter = j + 1 < n && Character.isDigit(s.charAt(j + 1));
        return j > i + 1 && !spaceBefore && !digitAfter ? j + 1 : -1;
      }
    }
    return -1;
  }

  /**
   * The LaTeX between the delimiters of the formula found by mathAt.
   */
  private static String mathBody(String s, int start, int end) {
    final int open = s.startsWith("$$", start) || s.startsWith("\\(", start) ? 2 : 1;
    return s.substring(start + open, end - open).trim();
  }

  private static void flush(StringBuilder out, int runStart, int mask, List<int[]> spans) {
    if (mask != 0 && out.length() > runStart) {
      spans.add(new int[]{runStart, out.length(), mask});
    }
  }
}
