package view;

import interface_adapter.ViewManagerModel;
import interface_adapter.home.HomeViewModel;
import interface_adapter.settings.SettingsViewModel;
import view.components.CardSummary;
import view.components.LabelHoverZoom;
import view.components.OutlinedLabel;
import view.components.SpinningIconButton;
import view.components.StudyButton;
import view.style.FontLoader;
import view.style.IconLoader;
import view.style.Theme;

import javax.swing.*;
import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.List;

/**
 * Studies the cards of a deck: the card shows its front (deck title, divider, question); Flip turns
 * it over; once the answer has been seen the user marks the card Wrong or Correct and the next card
 * appears. When the last card is done the card shows the result, and the buttons become Retry (the
 * wrong ones) / Restart / Done.
 */
public class StudyPanel extends JPanel {
    private static final double BASE_W = 651.0;
    private static final double BASE_H = 394.0;
    private static final Color WRONG_FILL = new Color(0xC4, 0x7A, 0x78);
    private static final Color CORRECT_FILL = new Color(0x9A, 0xDF, 0xB0);
    private static final Color FLIP_FILL = new Color(0x52, 0x83, 0xA9);

    private final double s;
    private final ViewManagerModel viewManagerModel;

    private final OutlinedLabel titleFlash;
    private final SpinningIconButton settingsButton;
    private final StudyCard card;
    private final JLabel rightLabel = new JLabel(" ");
    private final JLabel progressLabel = new JLabel(" ", SwingConstants.RIGHT);
    private final StudyButton wrongButton;
    private final StudyButton correctButton;
    private final StudyButton flipButton;
    private final Font cardFont;
    private final Font titleFont;

    // the session
    private int deckId;
    private String deckName = "";
    private String mode = "";
    private List<CardSummary> allCards = new ArrayList<>(); // what this session started with
    private final List<CardSummary> wrongCards = new ArrayList<>();
    private int position = 0;
    private int right = 0;
    private boolean showingBack = false;
    private boolean answerSeen = false;
    private boolean finished = false;

    private int sc(double v) {
        return (int) Math.round(v * s);
    }

    private void styleAndFit(
            OutlinedLabel label, double strokeW, Font f, int shadowX, int shadowY) {
        label.setFont(f);
        label.setStrokeWidth((float) (strokeW * s));
        label.setShadowColor(new Color(0, 20, 40, 150));
        label.setShadowOffset(sc(shadowX), sc(shadowY));
        FontMetrics fm = label.getFontMetrics(f);
        int pad = sc(8);
        label.setSize(fm.stringWidth(label.getText()) + 2 * pad, fm.getHeight() + 2 * pad);
    }

    public StudyPanel(int width, ViewManagerModel viewManagerModel) {
        this.viewManagerModel = viewManagerModel;
        s = width / BASE_W;
        int height = sc(BASE_H);

        setLayout(null);
        setPreferredSize(new Dimension(width, height));

        // --- Flash title (top-left, click to go home) ---
        titleFlash = new OutlinedLabel("FlashShare");
        Font f1 = FontLoader.loadDamion((float) (26f * s));
        styleAndFit(titleFlash, 0.9, f1, 2, 3);
        titleFlash.setLocation(0, 0);
        LabelHoverZoom.attach(
                titleFlash,
                f1,
                (float) (0.9 * s),
                sc(2),
                sc(3),
                sc(8),
                1.08,
                () -> viewManagerModel.navigate(HomeViewModel.VIEW_NAME, false));

        // --- Settings button (top-right) ---
        int margin = sc(10);
        int settingsSlot = sc(40);
        int lift = sc(8);
        int iconSize = settingsSlot - sc(6);
        ImageIcon rawIcon = IconLoader.load("settings2.jpeg");
        Image scaledIcon =
                rawIcon.getImage().getScaledInstance(iconSize, iconSize, Image.SCALE_SMOOTH);
        settingsButton = new SpinningIconButton(scaledIcon);
        settingsButton.setSize(settingsSlot, settingsSlot);
        settingsButton.setToolTipText("Settings");
        settingsButton.setLocation(
                width - margin - settingsSlot,
                margin - lift + (titleFlash.getHeight() - settingsSlot) / 2);
        settingsButton.addActionListener(
                e -> viewManagerModel.navigate(SettingsViewModel.VIEW_NAME, true));

        // --- The card ---
        cardFont = FontLoader.loadAdlam((float) (20f * s)).deriveFont(Font.BOLD);
        titleFont = FontLoader.loadAdlam((float) (24f * s)).deriveFont(Font.BOLD);
        int cardW = sc(366);
        int cardH = sc(216);
        card = new StudyCard();
        card.setBounds((width - cardW) / 2, sc(50), cardW, cardH);

        // --- Counter line under the card ---
        Font labelFont = FontLoader.loadAdlam((float) (16f * s)).deriveFont(Font.BOLD);
        rightLabel.setFont(labelFont);
        rightLabel.setBounds(card.getX() + sc(62), sc(280), sc(220), sc(28));
        progressLabel.setFont(FontLoader.loadAdlam((float) (13f * s)));
        progressLabel.setBounds(card.getX() + cardW - sc(140), sc(282), sc(140), sc(26));

        // --- Wrong / Correct / Flip ---
        Font buttonFont = FontLoader.loadAdlam((float) (16f * s)).deriveFont(Font.BOLD);
        float stroke = (float) (1.6 * s);
        int bw = sc(93);
        int bh = sc(34);
        int gap = sc(46);
        int by = sc(330);
        int bx = (width - (3 * bw + 2 * gap)) / 2;
        wrongButton = new StudyButton("Wrong", buttonFont, WRONG_FILL, stroke);
        wrongButton.setBounds(bx, by, bw, bh);
        wrongButton.addActionListener(e -> mark(false));

        correctButton = new StudyButton("Correct", buttonFont, CORRECT_FILL, stroke);
        correctButton.setBounds(bx + bw + gap, by, bw, bh);
        correctButton.addActionListener(e -> mark(true));

        flipButton = new StudyButton("Flip", buttonFont, FLIP_FILL, stroke);
        flipButton.setBounds(bx + 2 * (bw + gap), by, bw, bh);
        flipButton.addActionListener(e -> flip());

        add(titleFlash);
        add(settingsButton);
        add(card);
        add(rightLabel);
        add(progressLabel);
        add(wrongButton);
        add(correctButton);
        add(flipButton);

        Theme.addListener(this::applyTheme);
        applyTheme();
        refresh();
    }

    /** Call before navigating to this view: the deck's chosen cards, in the order to study them. */
    public void startSession(int deckId, String deckName, String mode, List<CardSummary> cards) {
        this.deckId = deckId;
        this.deckName = deckName == null ? "" : deckName;
        this.mode = mode == null ? "" : mode;
        this.allCards = new ArrayList<>(cards);
        begin(this.allCards);
    }

    public int getDeckId() {
        return deckId;
    }

    public String getMode() {
        return mode;
    }

    private void begin(List<CardSummary> cards) {
        List<CardSummary> session = new ArrayList<>(cards);
        allCardsInPlay = session;
        wrongCards.clear();
        position = 0;
        right = 0;
        showingBack = false;
        answerSeen = false;
        finished = session.isEmpty();
        refresh();
    }

    private List<CardSummary> allCardsInPlay =
            new ArrayList<>(); // the cards of the round on screen

    // ----- actions -----

    private void flip() {
        if (finished) { // on the results card this button is Done
            viewManagerModel.navigate(HomeViewModel.VIEW_NAME, false);
            return;
        }
        showingBack = !showingBack;
        if (showingBack) {
            answerSeen = true;
        }
        refresh();
    }

    private void mark(boolean correct) {
        if (finished) {
            if (correct) {
                begin(allCards);
            } // Restart
            else {
                begin(new ArrayList<>(wrongCards));
            } // Retry wrong
            return;
        }
        if (!answerSeen) {
            return;
        }
        CardSummary current = allCardsInPlay.get(position);
        if (correct) {
            right++;
        } else {
            wrongCards.add(current);
        }
        position++;
        showingBack = false;
        answerSeen = false;
        finished = position >= allCardsInPlay.size();
        refresh();
    }

    // ----- screen state -----

    private void refresh() {
        int total = allCardsInPlay.size();
        rightLabel.setText("No. cards right: " + right);
        if (finished) {
            progressLabel.setText(total == 0 ? " " : "Finished");
            wrongButton.setText("Retry");
            wrongButton.setToolTipText("Study the cards you got wrong again");
            correctButton.setText("Restart");
            flipButton.setText("Done");
            wrongButton.setVisible(!wrongCards.isEmpty());
            correctButton.setFill(FLIP_FILL);
            wrongButton.setFill(FLIP_FILL);
            wrongButton.setEnabled(true);
            correctButton.setEnabled(total > 0);
        } else {
            progressLabel.setText("Card " + (position + 1) + " of " + total);
            wrongButton.setText("Wrong");
            correctButton.setText("Correct");
            flipButton.setText("Flip");
            wrongButton.setVisible(true);
            wrongButton.setFill(WRONG_FILL);
            correctButton.setFill(CORRECT_FILL);
            wrongButton.setEnabled(answerSeen); // mark a card once its answer has been seen
            correctButton.setEnabled(answerSeen);
        }
        flipButton.setEnabled(true);
        card.repaint();
    }

    /** What the card face shows right now. */
    private String faceText() {
        if (finished) {
            int total = allCardsInPlay.size();
            if (total == 0) {
                return "There are no cards to study.";
            }
            return "You got " + right + " of " + total + " right.";
        }
        CardSummary c = allCardsInPlay.get(position);
        return showingBack ? c.getAnswer() : c.getQuestion();
    }

    private void applyTheme() {
        setBackground(Theme.background());
        titleFlash.setForeground(Theme.flashFill());
        titleFlash.setStrokeColor(Theme.flashStroke());
        Color text = Theme.isDark() ? Theme.textColor() : Color.BLACK;
        rightLabel.setForeground(text);
        progressLabel.setForeground(Theme.textColor());
        repaint();
    }

    /** The rounded card with outlined white text, like the study mockup. */
    private final class StudyCard extends JComponent {
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(
                    RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();

            g2.setColor(Theme.cardFill());
            int arc = (int) (h * 0.8);
            g2.fillRoundRect(0, 0, w, h, arc, arc);

            boolean front = !showingBack || finished;
            int top = front ? sc(54) : sc(22);
            if (front) {
                String t = fit(deckName, g2.getFontMetrics(titleFont), w - 2 * sc(49));
                drawOutlined(g2, t, titleFont, w / 2f, sc(8), true);

                g2.setColor(new Color(0, 0, 0, 170));
                g2.setStroke(new BasicStroke(Math.max(1f, (float) s)));
                int lineY = sc(46);
                g2.drawLine(sc(49), lineY, w - sc(49), lineY);
            }
            drawBody(g2, faceText(), new Rectangle(sc(44), top, w - 2 * sc(44), h - top - sc(22)));
            g2.dispose();
        }

        /** Wraps the text to the area, shrinking the font until it fits, and centres it. */
        private void drawBody(Graphics2D g2, String text, Rectangle area) {
            float size = cardFont.getSize2D();
            float min = (float) (11f * s);
            Font font = cardFont;
            List<String> lines = wrap(text, g2.getFontMetrics(font), area.width);
            while (size > min && lines.size() * g2.getFontMetrics(font).getHeight() > area.height) {
                size -= 1f;
                font = cardFont.deriveFont(size);
                lines = wrap(text, g2.getFontMetrics(font), area.width);
            }
            FontMetrics fm = g2.getFontMetrics(font);
            int total = lines.size() * fm.getHeight();
            int y = area.y + Math.max(0, (area.height - total) / 2);
            Shape oldClip = g2.getClip();
            g2.clipRect(area.x - sc(6), area.y, area.width + sc(12), area.height);
            for (String line : lines) {
                drawOutlined(g2, line, font, area.x + area.width / 2f, y, false);
                y += fm.getHeight();
            }
            g2.setClip(oldClip);
        }

        /** White text with a dark outline, centred on cx, its top at y. */
        private void drawOutlined(
                Graphics2D g2, String text, Font font, float cx, int y, boolean unused) {
            if (text.isEmpty()) {
                return;
            }
            FontRenderContext frc = g2.getFontRenderContext();
            TextLayout tl = new TextLayout(text, font, frc);
            float x = cx - tl.getAdvance() / 2f;
            float base = y + g2.getFontMetrics(font).getAscent();
            Shape outline = tl.getOutline(AffineTransform.getTranslateInstance(x, base));
            g2.setStroke(
                    new BasicStroke(
                            (float) (1.4 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(new Color(0, 0, 0, 220));
            g2.draw(outline);
            g2.setColor(Color.WHITE);
            g2.fill(outline);
        }

        private List<String> wrap(String text, FontMetrics fm, int maxWidth) {
            List<String> lines = new ArrayList<>();
            for (String paragraph : text.split("\n", -1)) {
                StringBuilder line = new StringBuilder();
                for (String word : paragraph.trim().split("\\s+")) {
                    if (word.isEmpty()) {
                        continue;
                    }
                    String next = line.length() == 0 ? word : line + " " + word;
                    if (fm.stringWidth(next) <= maxWidth) {
                        line.setLength(0);
                        line.append(next);
                        continue;
                    }
                    if (line.length() > 0) {
                        lines.add(line.toString());
                        line.setLength(0);
                    }
                    String rest = word; // a word wider than the card is broken up
                    while (fm.stringWidth(rest) > maxWidth && rest.length() > 1) {
                        int cut = rest.length() - 1;
                        while (cut > 1 && fm.stringWidth(rest.substring(0, cut)) > maxWidth) {
                            cut--;
                        }
                        lines.add(rest.substring(0, cut));
                        rest = rest.substring(cut);
                    }
                    line.append(rest);
                }
                lines.add(line.toString());
            }
            return lines;
        }

        private String fit(String text, FontMetrics fm, int maxWidth) {
            if (fm.stringWidth(text) <= maxWidth) {
                return text;
            }
            String ellipsis = "\u2026";
            String t = text;
            while (!t.isEmpty() && fm.stringWidth(t + ellipsis) > maxWidth) {
                t = t.substring(0, t.length() - 1);
            }
            return t + ellipsis;
        }
    }
}
