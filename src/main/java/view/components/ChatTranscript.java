package view.components;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.HeadlessException;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.font.FontRenderContext;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.awt.geom.Path2D;
import java.text.AttributedCharacterIterator;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JComponent;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import view.style.Theme;

/**
 * The conversation, drawn like an AI chat: the user's messages in a rounded bubble on the right,
 * the assistant's answers on the left next to a small sparkle avatar (typed out letter by letter as
 * they arrive, with a Copy link underneath), and three pulsing dots while the assistant is
 * thinking.
 *
 * <p>Put it inside a JScrollPane. Everything is drawn here rather than with one component per
 * message, which keeps wrapping, scrolling and the typing effect simple. All calls must be made on
 * the UI thread.
 */
public class ChatTranscript extends JComponent implements Scrollable {

  private static final String COPY_LABEL = "Copy";
  private static final String COPIED_LABEL = "Copied";

  // timing
  private static final int TYPING_DELAY_MS = 16;
  private static final int DOTS_DELAY_MS = 90;
  private static final int COPY_RESET_MS = 1500;
  private static final int STICK_MS = 400;
  private static final int MIN_TYPING_STEP = 2;
  private static final int TYPING_STEP_DIVISOR = 150;

  // sizes, in units that are scaled to the window
  private static final int EDGE_UNITS = 2;
  private static final int GAP_UNITS = 16;
  private static final int PAD_X_UNITS = 14;
  private static final int PAD_Y_UNITS = 9;
  private static final int AVATAR_UNITS = 26;
  private static final int AVATAR_GAP_UNITS = 10;
  private static final int COPY_HEIGHT_UNITS = 22;
  private static final int TOP_MARGIN_UNITS = 4;
  private static final int ERROR_RIGHT_MARGIN_UNITS = 30;
  private static final int BODY_EXTRA_UNITS = 6;
  private static final int COPY_EXTRA_WIDTH_UNITS = 8;
  private static final int COPY_TEXT_OFFSET_UNITS = 4;
  private static final int TEXT_TOP_UNITS = 3;
  private static final int USER_RADIUS_UNITS = 24;
  private static final int ERROR_RADIUS_UNITS = 18;
  private static final int SCROLL_UNIT_UNITS = 24;
  private static final int VIEWPORT_HEIGHT_UNITS = 300;
  private static final int NEAR_BOTTOM_UNITS = 80;
  private static final int DOT_RADIUS_UNITS = 4;
  private static final int DOT_LEFT_UNITS = 4;
  private static final int DOT_SPACING_UNITS = 15;

  // proportions
  private static final float COPY_FONT_FACTOR = 0.78f;
  private static final float BLANK_LINE_FACTOR = 1.1f;
  private static final float FORMULA_PAD_FACTOR = 0.35f;
  private static final float MIN_WRAP_WIDTH = 20f;
  private static final double USER_WIDTH_FRACTION = 0.80;
  private static final double STAR_RADIUS_FACTOR = 0.30;

  // pulsing dots
  private static final int DOT_COUNT = 3;
  private static final int DOT_PHASE_STEP = 3;
  private static final int DOT_CYCLE = 12;
  private static final double DOT_MIN_STRENGTH = 0.30;
  private static final double DOT_STRENGTH_RANGE = 0.70;
  private static final int MAX_ALPHA = 255;
  private static final int COPY_ALPHA = 200;

  // colours
  private static final Color DARK_ASSISTANT_TEXT = new Color(0xF1FBFE);
  private static final Color AVATAR_DISC = new Color(0x8AD1D1);
  private static final Color AVATAR_STAR = new Color(0x1F3A4D);
  private static final Color ERROR_FILL_DARK = new Color(0x5A2B33);
  private static final Color ERROR_FILL_LIGHT = new Color(0xFDE8E8);
  private static final Color ERROR_BORDER_DARK = new Color(0xE29AA5);
  private static final Color ERROR_BORDER_LIGHT = new Color(0xD99A9A);
  private static final Color ERROR_TEXT_DARK = new Color(0xFFDDE0);
  private static final Color ERROR_TEXT_LIGHT = new Color(0x8A1F1F);

  private enum Kind {
    USER,
    ASSISTANT,
    ERROR
  }

  /**
   * One wrapped line of text. The layout is null for an empty line (a gap between paragraphs).
   */
  private static final class Line {
    private final TextLayout layout;
    private final float ascent;
    private final float below; // descent + leading
    private final float height;
    private final boolean center; // a display formula, centred on its own line

    Line(TextLayout layout, float ascent, float below, float height, boolean center) {
      this.layout = layout;
      this.ascent = ascent;
      this.below = below;
      this.height = height;
      this.center = center;
    }
  }

  /**
   * Text that has been wrapped to a given width.
   */
  private static final class Wrapped {
    private final List<Line> lines = new ArrayList<>();
    private float height;
    private float maxWidth;
    private float wrapWidth;
  }

  /**
   * One message in the conversation.
   */
  private static final class Entry {
    private final Kind kind;
    private final String raw;
    private final MarkdownLite.Parsed parsed;
    private int visible; // how many characters are shown so far (all, unless still typing)
    private boolean animating;
    private boolean copied;

    private Wrapped wrapped; // cache, valid for wrappedWidth / wrappedVisible
    private int wrappedWidth = -1;
    private int wrappedVisible = -1;

    private int y;
    private int height;
    private int bubbleWidth;
    private Rectangle copyRect;

    Entry(Kind kind, String raw, MarkdownLite.Parsed parsed) {
      this.kind = kind;
      this.raw = raw;
      this.parsed = parsed;
      this.visible = parsed.text.length();
    }
  }

  private final double scale;
  private final MarkdownLite markdown;
  private final Font copyFont;
  private final FontRenderContext frc = new FontRenderContext(null, true, true);
  private final int preferredWidth;

  private final List<Entry> entries = new ArrayList<>();
  private boolean thinking;
  private int dotPhase;
  private Entry typing;
  private int totalHeight;
  private int thinkingY;
  private long stickUntil; // until then, growing keeps the view pinned to the bottom

  private final Timer typingTimer;
  private final Timer dotsTimer;

  // sizes, scaled to the window
  private final int edge;
  private final int gap;
  private final int padX;
  private final int padY;
  private final int avatar;
  private final int avatarGap;
  private final int copyHeight;
  private final int textX;

  /**
   * Creates an empty transcript.
   *
   * @param baseFont       the font the messages are drawn in
   * @param scale          how much to scale the built-in sizes by
   * @param preferredWidth the width to use before the component has been laid out
   */
  public ChatTranscript(Font baseFont, double scale, int preferredWidth) {
    this.scale = scale;
    this.preferredWidth = preferredWidth;
    this.markdown = new MarkdownLite(baseFont);
    this.copyFont = baseFont.deriveFont(baseFont.getSize2D() * COPY_FONT_FACTOR);

    edge = sc(EDGE_UNITS);
    gap = sc(GAP_UNITS);
    padX = sc(PAD_X_UNITS);
    padY = sc(PAD_Y_UNITS);
    avatar = sc(AVATAR_UNITS);
    avatarGap = sc(AVATAR_GAP_UNITS);
    copyHeight = sc(COPY_HEIGHT_UNITS);
    textX = avatar + avatarGap;

    setOpaque(false);

    typingTimer = new Timer(TYPING_DELAY_MS, e -> typeNextChunk());
    dotsTimer = new Timer(DOTS_DELAY_MS, e -> {
      dotPhase++;
      repaint();
    });

    addListeners();
  }

  private void addListeners() {
    addComponentListener(new ComponentAdapter() {
      @Override
      public void componentResized(ComponentEvent e) {
        revalidate();
        repaint();
        if (System.currentTimeMillis() < stickUntil) {
          SwingUtilities.invokeLater(ChatTranscript.this::scrollNow);
        }
      }
    });
    addMouseMotionListener(new MouseAdapter() {
      @Override
      public void mouseMoved(MouseEvent e) {
        if (copyEntryAt(e.getPoint()) != null) {
          setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        } else {
          setCursor(Cursor.getDefaultCursor());
        }
      }
    });
    addMouseListener(new MouseAdapter() {
      @Override
      public void mouseClicked(MouseEvent e) {
        final Entry entry = copyEntryAt(e.getPoint());
        if (entry != null) {
          copyToClipboard(entry);
        }
      }
    });
  }

  private int sc(double value) {
    return (int) Math.round(value * scale);
  }

  /**
   * Prepares the maths font in the background (call once when the chat screen is created).
   */
  public static void warmUp() {
    MathRenderer.warmUp();
  }

  // ----- what the panel can do -----

  /**
   * Returns how many messages are in the conversation.
   *
   * @return the number of messages
   */
  public int getEntryCount() {
    return entries.size();
  }

  /**
   * Removes every message from the conversation.
   */
  public void clear() {
    stopTyping();
    entries.clear();
    setThinking(false);
    revalidate();
    repaint();
  }

  /**
   * Adds a message written by the user.
   *
   * @param text the message
   */
  public void addUser(String text) {
    add(new Entry(Kind.USER, text, markdown.plain(text)), true);
  }

  /**
   * Adds an answer from the assistant.
   *
   * @param text    the answer, in the simple markdown that the assistant writes
   * @param animate true to type the answer out; false to show it at once
   */
  public void addAssistant(String text, boolean animate) {
    final Entry entry = new Entry(Kind.ASSISTANT, text, markdown.parse(text));
    if (animate && !entry.parsed.text.isEmpty()) {
      entry.visible = 0;
      entry.animating = true;
    }
    add(entry, nearBottom());
  }

  /**
   * Adds an error message.
   *
   * @param text the message
   */
  public void addError(String text) {
    add(new Entry(Kind.ERROR, text, markdown.plain(text)), true);
  }

  /**
   * Shows or hides the pulsing dots that mean the assistant is thinking.
   *
   * @param on true to show the dots
   */
  public void setThinking(boolean on) {
    if (thinking == on) {
      return;
    }
    final boolean stick = nearBottom();
    thinking = on;
    if (on) {
      dotsTimer.start();
    } else {
      dotsTimer.stop();
    }
    revalidate();
    repaint();
    if (on && stick) {
      scrollToBottom();
    }
  }

  private void add(Entry entry, boolean scroll) {
    finishTyping(); // a newer message arrived: show an unfinished one in full
    entries.add(entry);
    if (entry.animating) {
      typing = entry;
      typingTimer.start();
    }
    revalidate();
    repaint();
    if (scroll) {
      scrollToBottom();
    }
  }

  // ----- typing effect -----

  private void typeNextChunk() {
    if (typing == null) {
      typingTimer.stop();
      return;
    }
    final int length = typing.parsed.text.length();
    // long answers speed up: about 2.5 seconds at most
    final int step = Math.max(MIN_TYPING_STEP, length / TYPING_STEP_DIVISOR);
    final boolean stick = nearBottom();
    typing.visible = Math.min(length, typing.visible + step);
    if (typing.visible >= length) {
      finishTyping();
    }
    revalidate();
    repaint();
    if (stick) {
      scrollToBottom();
    }
  }

  private void finishTyping() {
    if (typing != null) {
      typing.visible = typing.parsed.text.length();
      typing.animating = false;
      typing = null;
    }
    typingTimer.stop();
  }

  private void stopTyping() {
    typing = null;
    typingTimer.stop();
  }

  // ----- scrolling -----

  private JScrollPane scrollPane() {
    return (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, this);
  }

  private boolean nearBottom() {
    final JScrollPane pane = scrollPane();
    if (pane == null) {
      return true;
    }
    final JScrollBar bar = pane.getVerticalScrollBar();
    return bar.getValue() + bar.getVisibleAmount() >= bar.getMaximum() - sc(NEAR_BOTTOM_UNITS);
  }

  /**
   * Scrolls to the newest message once the new size has been laid out. Layout can finish a moment
   * after this is called (and the text re-wraps once when the scroll bar first appears), so for a
   * short while every resize of the transcript scrolls to the bottom again.
   */
  private void scrollToBottom() {
    stickUntil = System.currentTimeMillis() + STICK_MS;
    SwingUtilities.invokeLater(() -> SwingUtilities.invokeLater(this::scrollNow));
  }

  private void scrollNow() {
    final JScrollPane pane = scrollPane();
    if (pane != null) {
      final JScrollBar bar = pane.getVerticalScrollBar();
      bar.setValue(bar.getMaximum());
    }
  }

  // ----- copy -----

  private Entry copyEntryAt(Point point) {
    Entry found = null;
    for (Entry entry : entries) {
      if (entry.kind == Kind.ASSISTANT
          && !entry.animating
          && entry.copyRect != null
          && entry.copyRect.contains(point)) {
        found = entry;
        break;
      }
    }
    return found;
  }

  private void copyToClipboard(Entry entry) {
    try {
      Toolkit.getDefaultToolkit()
          .getSystemClipboard()
          .setContents(new StringSelection(entry.raw), null);
    } catch (IllegalStateException | HeadlessException ignored) {
      return;
    }
    entry.copied = true;
    repaint();
    final Timer reset = new Timer(COPY_RESET_MS, e -> {
      entry.copied = false;
      repaint();
    });
    reset.setRepeats(false);
    reset.start();
  }

  private static String copyLabel(Entry entry) {
    final String label;
    if (entry.copied) {
      label = COPIED_LABEL;
    } else {
      label = COPY_LABEL;
    }
    return label;
  }

  // ----- text wrapping -----

  private Wrapped wrap(MarkdownLite.Parsed parsed, int visible, float wrapWidth) {
    final Wrapped result = new Wrapped();
    final String text = parsed.text;
    final int end = Math.min(visible, text.length());
    result.wrapWidth = Math.max(MIN_WRAP_WIDTH, wrapWidth);

    int start = 0;
    boolean last = false;
    while (!last) {
      final int newline = text.indexOf('\n', start);
      last = newline < 0 || newline >= end;
      final int stop;
      if (last) {
        stop = end;
      } else {
        stop = newline;
      }

      if (stop > start) {
        wrapParagraph(result, parsed, start, stop);
      } else {
        final float blankHeight = copyFont.getSize2D() * BLANK_LINE_FACTOR;
        result.lines.add(new Line(null, 0, 0, blankHeight, false));
        result.height += blankHeight;
      }
      start = newline + 1;
    }
    return result;
  }

  private void wrapParagraph(Wrapped result, MarkdownLite.Parsed parsed, int start, int stop) {
    final AttributedCharacterIterator iterator =
        parsed.attributed.getIterator(null, start, stop);
    final boolean displayFormula = stop - start == 1
        && parsed.text.charAt(start) == MarkdownLite.FORMULA
        && isDisplayFormula(iterator);
    // breathing room above and below a display formula
    final float pad;
    if (displayFormula) {
      pad = copyFont.getSize2D() * FORMULA_PAD_FACTOR;
    } else {
      pad = 0f;
    }

    final LineBreakMeasurer measurer = new LineBreakMeasurer(iterator, frc);
    while (measurer.getPosition() < stop) {
      final TextLayout layout = measurer.nextLayout(result.wrapWidth);
      final float ascent = layout.getAscent() + pad;
      final float below = layout.getDescent() + layout.getLeading() + pad;
      result.lines.add(new Line(layout, ascent, below, ascent + below, displayFormula));
      result.height += ascent + below;
      result.maxWidth = Math.max(result.maxWidth, layout.getVisibleAdvance());
    }
  }

  private static boolean isDisplayFormula(AttributedCharacterIterator iterator) {
    final Object attribute = iterator.getAttribute(TextAttribute.CHAR_REPLACEMENT);
    return attribute instanceof MathGraphic && ((MathGraphic) attribute).isDisplay();
  }

  private void ensureWrapped(Entry entry, int textWidth) {
    if (entry.wrapped == null
        || entry.wrappedWidth != textWidth
        || entry.wrappedVisible != entry.visible) {
      entry.wrapped = wrap(entry.parsed, entry.visible, textWidth);
      entry.wrappedWidth = textWidth;
      entry.wrappedVisible = entry.visible;
    }
  }

  // ----- layout -----

  private void layoutEntries(int width) {
    int y = sc(TOP_MARGIN_UNITS);
    for (Entry entry : entries) {
      entry.y = y;
      switch (entry.kind) {
        case USER:
          layoutBubble(entry, (int) (width * USER_WIDTH_FRACTION));
          break;
        case ERROR:
          layoutBubble(entry, width - textX - sc(ERROR_RIGHT_MARGIN_UNITS));
          break;
        default:
          layoutAssistant(entry, width);
          break;
      }
      y += entry.height + gap;
    }
    thinkingY = y;
    if (thinking) {
      y += avatar + gap;
    }
    totalHeight = y;
  }

  private void layoutBubble(Entry entry, int maxBubble) {
    ensureWrapped(entry, maxBubble - 2 * padX);
    entry.bubbleWidth = (int) Math.ceil(entry.wrapped.maxWidth) + 2 * padX;
    entry.height = (int) Math.ceil(entry.wrapped.height) + 2 * padY;
  }

  private void layoutAssistant(Entry entry, int width) {
    ensureWrapped(entry, width - textX - edge);
    final int body = Math.max(
        avatar, (int) Math.ceil(entry.wrapped.height) + sc(BODY_EXTRA_UNITS));
    entry.height = body;
    if (!entry.animating) {
      entry.height += copyHeight;
    }
    entry.copyRect = new Rectangle(
        textX,
        entry.y + body,
        copyWidth(entry) + sc(COPY_EXTRA_WIDTH_UNITS),
        copyHeight);
  }

  private int copyWidth(Entry entry) {
    return (int) Math.ceil(new TextLayout(copyLabel(entry), copyFont, frc).getAdvance());
  }

  @Override
  public Dimension getPreferredSize() {
    final int width;
    if (getWidth() > 0) {
      width = getWidth();
    } else {
      width = preferredWidth;
    }
    layoutEntries(width);
    return new Dimension(width, Math.max(1, totalHeight));
  }

  // ----- painting -----

  private static Color assistantText() {
    final Color color;
    if (Theme.isDark()) {
      color = DARK_ASSISTANT_TEXT;
    } else {
      color = Theme.inputText();
    }
    return color;
  }

  @Override
  protected void paintComponent(Graphics g) {
    final Graphics2D g2 = (Graphics2D) g.create();
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g2.setRenderingHint(
        RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    g2.setRenderingHint(
        RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);

    final int width = getWidth();
    layoutEntries(width);
    final Rectangle clip = g2.getClipBounds();

    for (Entry entry : entries) {
      if (clip != null
          && (entry.y + entry.height < clip.y || entry.y > clip.y + clip.height)) {
        continue;
      }
      paintEntry(g2, entry, width);
    }
    if (thinking) {
      paintThinking(g2);
    }
    g2.dispose();
  }

  private void paintEntry(Graphics2D g2, Entry entry, int width) {
    switch (entry.kind) {
      case USER:
        paintUser(g2, entry, width);
        break;
      case ERROR:
        paintError(g2, entry);
        break;
      default:
        paintAssistant(g2, entry);
        break;
    }
  }

  private void paintUser(Graphics2D g2, Entry entry, int width) {
    final int x = width - entry.bubbleWidth - edge;
    g2.setColor(Theme.pill());
    g2.fillRoundRect(x, entry.y, entry.bubbleWidth, entry.height,
        sc(USER_RADIUS_UNITS), sc(USER_RADIUS_UNITS));
    g2.setColor(Theme.pillText());
    drawLines(g2, entry.wrapped, x + padX, entry.y + padY);
  }

  private void paintError(Graphics2D g2, Entry entry) {
    final boolean dark = Theme.isDark();
    final int radius = sc(ERROR_RADIUS_UNITS);
    drawAvatar(g2, edge, entry.y);
    g2.setColor(pick(dark, ERROR_FILL_DARK, ERROR_FILL_LIGHT));
    g2.fillRoundRect(textX, entry.y, entry.bubbleWidth, entry.height, radius, radius);
    g2.setColor(pick(dark, ERROR_BORDER_DARK, ERROR_BORDER_LIGHT));
    g2.drawRoundRect(
        textX, entry.y, entry.bubbleWidth - 1, entry.height - 1, radius, radius);
    g2.setColor(pick(dark, ERROR_TEXT_DARK, ERROR_TEXT_LIGHT));
    drawLines(g2, entry.wrapped, textX + padX, entry.y + padY);
  }

  private static Color pick(boolean dark, Color darkColor, Color lightColor) {
    final Color color;
    if (dark) {
      color = darkColor;
    } else {
      color = lightColor;
    }
    return color;
  }

  private void paintAssistant(Graphics2D g2, Entry entry) {
    drawAvatar(g2, edge, entry.y);
    g2.setColor(assistantText());
    drawLines(g2, entry.wrapped, textX, entry.y + sc(TEXT_TOP_UNITS));
    if (!entry.animating && entry.copyRect != null) {
      final Color muted = Theme.textColor();
      g2.setColor(new Color(muted.getRed(), muted.getGreen(), muted.getBlue(), COPY_ALPHA));
      final TextLayout label = new TextLayout(copyLabel(entry), copyFont, frc);
      label.draw(g2, entry.copyRect.x,
          entry.copyRect.y + sc(COPY_TEXT_OFFSET_UNITS) + label.getAscent());
    }
  }

  private void drawLines(Graphics2D g2, Wrapped wrapped, float x, float top) {
    float y = top;
    for (Line line : wrapped.lines) {
      if (line.layout != null) {
        if (line.center) {
          drawCentered(g2, line, wrapped.wrapWidth, x, y + line.ascent);
        } else {
          line.layout.draw(g2, x, y + line.ascent);
        }
      }
      y += line.height;
    }
  }

  /**
   * A display formula: centred in the column, and shrunk to fit if it is wider than the column.
   */
  private void drawCentered(
      Graphics2D g2, Line line, float columnWidth, float x, float baseline) {
    final float advance = line.layout.getAdvance();
    if (advance > columnWidth && advance > 0) {
      final float shrink = columnWidth / advance;
      final Graphics2D shrunk = (Graphics2D) g2.create();
      shrunk.translate(x, baseline);
      shrunk.scale(shrink, shrink);
      line.layout.draw(shrunk, 0, 0);
      shrunk.dispose();
    } else {
      line.layout.draw(g2, x + (columnWidth - advance) / 2, baseline);
    }
  }

  private void paintThinking(Graphics2D g2) {
    drawAvatar(g2, edge, thinkingY);
    final Color base = assistantText();
    final int radius = sc(DOT_RADIUS_UNITS);
    final int spacing = sc(DOT_SPACING_UNITS);
    final int cy = thinkingY + avatar / 2;
    for (int i = 0; i < DOT_COUNT; i++) {
      final double t = ((dotPhase + i * DOT_PHASE_STEP) % DOT_CYCLE) / (double) DOT_CYCLE;
      final double strength =
          DOT_MIN_STRENGTH + DOT_STRENGTH_RANGE * Math.abs(Math.sin(t * Math.PI));
      g2.setColor(new Color(
          base.getRed(),
          base.getGreen(),
          base.getBlue(),
          (int) (MAX_ALPHA * strength)));
      final int cx = textX + radius + sc(DOT_LEFT_UNITS) + i * spacing;
      g2.fillOval(cx - radius, cy - radius, 2 * radius, 2 * radius);
    }
  }

  /**
   * A teal disc with a four-point sparkle.
   */
  private void drawAvatar(Graphics2D g2, int x, int y) {
    g2.setColor(AVATAR_DISC);
    g2.fillOval(x, y, avatar, avatar);

    final double cx = x + avatar / 2.0;
    final double cy = y + avatar / 2.0;
    final double r = avatar * STAR_RADIUS_FACTOR;
    final Path2D star = new Path2D.Double();
    star.moveTo(cx, cy - r);
    star.quadTo(cx, cy, cx + r, cy);
    star.quadTo(cx, cy, cx, cy + r);
    star.quadTo(cx, cy, cx - r, cy);
    star.quadTo(cx, cy, cx, cy - r);
    star.closePath();
    g2.setColor(AVATAR_STAR);
    g2.fill(star);
  }

  // ----- Scrollable -----

  @Override
  public Dimension getPreferredScrollableViewportSize() {
    return new Dimension(preferredWidth, sc(VIEWPORT_HEIGHT_UNITS));
  }

  @Override
  public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
    return sc(SCROLL_UNIT_UNITS);
  }

  @Override
  public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
    return Math.max(sc(SCROLL_UNIT_UNITS), visibleRect.height - sc(SCROLL_UNIT_UNITS));
  }

  @Override
  public boolean getScrollableTracksViewportWidth() {
    return true; // the text wraps to the visible width
  }

  @Override
  public boolean getScrollableTracksViewportHeight() {
    return false;
  }
}
