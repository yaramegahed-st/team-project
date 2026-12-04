package view;

import interface_adapter.ViewManagerModel;
import interface_adapter.home.HomeViewModel;
import interface_adapter.settings.SettingsViewModel;
import view.components.CardSummary;
import view.components.LabelHoverZoom;
import view.components.OutlinedLabel;
import view.components.PillButton;
import view.components.SpinningIconButton;
import view.style.FontLoader;
import view.style.IconLoader;
import view.style.Theme;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Shown when a deck is opened: the deck's name, a scrolling row of previews of its cards, and an
 * Edit cards button that opens the card editor. Clicking a preview opens the editor on that card.
 */
public class DeckPanel extends JPanel {
    public static final String VIEW_NAME = "deck";

    private static final double BASE_W = 651.0;
    private static final double BASE_H = 394.0;

    private final double s;
    private final int width;
    private final ViewManagerModel viewManagerModel;

    private final OutlinedLabel titleFlash;
    private final SpinningIconButton settingsButton;
    private final OutlinedLabel heading;
    private final JLabel countLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JPanel box;
    private final JPanel previewBox;
    private final JScrollPane previewScroll;
    private final JLabel emptyLabel = new JLabel("No cards yet", SwingConstants.CENTER);
    private final PillButton backButton;
    private final PillButton editButton;

    private final int previewW, previewH, previewGap, previewStartX, previewTopY, viewW, viewH;
    private final Font questionFont, answerFont, indexFont;

    private final List<CardSummary> cards = new ArrayList<>();
    private Integer deckId;
    private String deckName = "";
    private String originView = HomeViewModel.VIEW_NAME;
    private Consumer<Integer> onEditCards; // gets the position of the card to start on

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

    public DeckPanel(int width, ViewManagerModel viewManagerModel) {
        this.width = width;
        this.viewManagerModel = viewManagerModel;
        s = width / BASE_W;
        int height = sc(BASE_H);
        setLayout(null);
        setPreferredSize(new Dimension(width, height));

        int margin = sc(10);
        int settingsSlot = sc(40);
        int lift = sc(8);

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

        int titleRowBottom =
                Math.max(
                        titleFlash.getY() + titleFlash.getHeight(),
                        settingsButton.getY() + settingsButton.getHeight());

        // --- Deck name (set in showDeck) ---
        heading = new OutlinedLabel(" ");
        heading.setBounds(0, titleRowBottom, width, sc(52));
        heading.setHorizontalAlignment(SwingConstants.CENTER);

        countLabel.setFont(FontLoader.loadAdlam((float) (14f * s)));
        countLabel.setBounds(0, heading.getY() + heading.getHeight(), width, sc(24));

        // --- Container with the card previews ---
        int boxW = width - 2 * sc(15);
        int boxH = sc(160);
        int boxY = countLabel.getY() + countLabel.getHeight() + sc(8);
        box = new JPanel(null);
        box.setBounds((width - boxW) / 2, boxY, boxW, boxH);

        int barH = sc(10);
        viewW = boxW - 2;
        viewH = boxH - 2 - barH;
        previewH = (int) Math.round(boxH * 0.68);
        previewW = (int) Math.round(previewH * 1.69); // same proportions as the card in the editor
        previewGap = sc(24);
        previewStartX = sc(20);
        previewTopY = (viewH - previewH) / 2;
        questionFont = FontLoader.loadAdlam((float) (13f * s)).deriveFont(Font.BOLD);
        answerFont = FontLoader.loadAdlam((float) (11f * s));
        indexFont = FontLoader.loadAdlam((float) (10f * s)).deriveFont(Font.BOLD);

        previewBox = new JPanel(null);
        previewBox.setOpaque(false);
        previewBox.setPreferredSize(new Dimension(viewW, viewH));

        previewScroll =
                new JScrollPane(
                        previewBox,
                        JScrollPane.VERTICAL_SCROLLBAR_NEVER,
                        JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        previewScroll.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        previewScroll.setBorder(null);
        previewScroll.setOpaque(false);
        previewScroll.getViewport().setOpaque(false);
        previewScroll.getHorizontalScrollBar().setPreferredSize(new Dimension(0, barH));
        previewScroll.getHorizontalScrollBar().setUnitIncrement(sc(20));
        previewScroll.setBounds(1, 1, viewW, boxH - 2);
        box.add(previewScroll);

        emptyLabel.setFont(FontLoader.loadAdlam((float) (16f * s)));
        emptyLabel.setBounds(0, 0, boxW, boxH);
        emptyLabel.setVisible(false);
        box.add(emptyLabel, 0);

        // --- Buttons ---
        Font buttonFont = FontLoader.loadAdlam((float) (15f * s));
        int bh = sc(32);
        int by = sc(355);
        int backW = sc(94);
        int editW = sc(120);
        backButton = new PillButton("Back", buttonFont, Theme.pill(), (float) (0.6 * s));
        backButton.setBounds(width / 2 - sc(30) - backW, by, backW, bh);
        backButton.addActionListener(e -> viewManagerModel.navigate(originView, false));

        editButton = new PillButton("Edit cards", buttonFont, Theme.pill(), (float) (0.6 * s));
        editButton.setBounds(width / 2 + sc(30), by, editW, bh);
        editButton.addActionListener(
                e -> {
                    if (onEditCards != null) {
                        onEditCards.accept(0);
                    }
                });

        add(titleFlash);
        add(settingsButton);
        add(heading);
        add(countLabel);
        add(box);
        add(backButton);
        add(editButton);

        Theme.addListener(this::applyTheme);
        applyTheme();
    }

    // ----- public API -----

    /** Called with the position (0-based) of the card the editor should open on. */
    public void setOnEditCards(Consumer<Integer> c) {
        this.onEditCards = c;
    }

    public Integer getDeckId() {
        return deckId;
    }

    public String getOriginView() {
        return originView;
    }

    /** Shows a deck. originView is where Back returns to (the home screen or a folder). */
    public void showDeck(int deckId, String name, List<CardSummary> deckCards, String originView) {
        showDeck(deckId, name, deckCards, originView, true);
    }

    /**
     * Shows a deck. canEdit is false for someone who may only look at the deck: the button then
     * reads "View cards" (and is hidden when there is nothing to view).
     */
    public void showDeck(
            int deckId,
            String name,
            List<CardSummary> deckCards,
            String originView,
            boolean canEdit) {
        this.deckId = deckId;
        this.originView = originView == null ? HomeViewModel.VIEW_NAME : originView;
        setDeckName(name);

        cards.clear();
        cards.addAll(deckCards);
        previewBox.removeAll();
        for (int i = 0; i < cards.size(); i++) {
            final int position = i;
            CardPreview preview = new CardPreview(i + 1, cards.get(i));
            preview.setBounds(
                    previewStartX + i * (previewW + previewGap), previewTopY, previewW, previewH);
            preview.setOnOpen(
                    () -> {
                        if (onEditCards != null) {
                            onEditCards.accept(position);
                        }
                    });
            previewBox.add(preview);
        }
        int contentW =
                2 * previewStartX
                        + cards.size() * previewW
                        + Math.max(0, cards.size() - 1) * previewGap;
        previewBox.setPreferredSize(new Dimension(Math.max(viewW, contentW), viewH));
        previewBox.revalidate();
        previewBox.repaint();
        previewScroll.getHorizontalScrollBar().setValue(0);

        boolean empty = cards.isEmpty();
        emptyLabel.setVisible(empty);
        countLabel.setText(
                empty
                        ? (canEdit
                                ? "Press Add card to add your first card"
                                : "This deck has no cards yet")
                        : cards.size() + (cards.size() == 1 ? " card" : " cards"));
        editButton.setText(!canEdit ? "View cards" : empty ? "Add card" : "Edit cards");
        editButton.setVisible(canEdit || !empty);
    }

    /** Keeps the name in step when the deck is renamed elsewhere. */
    public void renameDeck(int id, String name) {
        if (deckId != null && deckId == id) {
            setDeckName(name);
        }
    }

    // ----- helpers -----

    private void setDeckName(String name) {
        deckName = name == null ? "" : name;
        // shrink the name until it fits the width
        float size = (float) (26f * s);
        Font f = FontLoader.loadAdlam(size);
        int maxW = width - 2 * sc(40);
        FontMetrics fm = heading.getFontMetrics(f);
        while (size > 12f && fm.stringWidth(deckName) > maxW) {
            size -= 1f;
            f = FontLoader.loadAdlam(size);
            fm = heading.getFontMetrics(f);
        }
        heading.setFont(f);
        heading.setStrokeWidth((float) (1.0 * s));
        heading.setShadowColor(new Color(0, 20, 40, 150));
        heading.setShadowOffset(sc(1), sc(2));
        heading.setText(deckName);
        heading.repaint();
    }

    private void applyTheme() {
        setBackground(Theme.background());
        titleFlash.setForeground(Theme.flashFill());
        titleFlash.setStrokeColor(Theme.flashStroke());
        heading.setForeground(Theme.headingFill());
        heading.setStrokeColor(Theme.headingStroke());
        countLabel.setForeground(Theme.textColor());
        emptyLabel.setForeground(Theme.tileFill());
        box.setBackground(Theme.containerFill());
        box.setBorder(BorderFactory.createLineBorder(Theme.containerBorder(), 1));
        repaint();
    }

    /** A small version of the card: its number, the question, a divider and the answer. */
    private final class CardPreview extends JComponent {
        private final int number;
        private final CardSummary card;
        private boolean hovering = false;
        private Runnable onOpen;

        CardPreview(int number, CardSummary card) {
            this.number = number;
            this.card = card;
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

                        @Override
                        public void mouseClicked(MouseEvent e) {
                            if (onOpen != null) {
                                onOpen.run();
                            }
                        }
                    });
        }

        void setOnOpen(Runnable r) {
            this.onOpen = r;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(
                    RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();

            Color base = Theme.cardFill();
            g2.setColor(hovering ? base.brighter() : base);
            int arc = (int) (h * 0.5);
            g2.fillRoundRect(0, 0, w, h, arc, arc);

            int side = sc(22);
            int textW = w - 2 * side;

            g2.setFont(indexFont);
            g2.setColor(new Color(255, 255, 255, 170));
            g2.drawString("#" + number, side, sc(8) + g2.getFontMetrics().getAscent());

            // user-defined card title
            g2.setFont(indexFont);
            g2.setColor(Theme.cardText());
            int y = sc(22);
            y = drawWrapped(g2, card.getTitle(), textW, side, y, 1);

            // divider, right under the title
            int lineY = y + sc(3);
            g2.setColor(new Color(0, 0, 0, 120));
            g2.setStroke(new BasicStroke(Math.max(1f, (float) s)));
            g2.drawLine(side, lineY, w - side, lineY);

            // question, below the divider
            g2.setFont(questionFont);
            g2.setColor(Theme.cardText());
            y = drawWrapped(g2, card.getQuestion(), textW, side, lineY + sc(6), 2);

            // answer, below the question
            g2.setFont(answerFont);
            g2.setColor(new Color(255, 255, 255, 215));
            drawWrapped(g2, card.getAnswer(), textW, side, y + sc(4), 2);
        }

        /**
         * Draws centred text, wrapped to maxWidth, at most maxLines lines; returns the y below it.
         */
        private int drawWrapped(
                Graphics2D g2, String text, int maxWidth, int x, int top, int maxLines) {
            FontMetrics fm = g2.getFontMetrics();
            List<String> lines = wrap(text.replace('\n', ' '), fm, maxWidth, maxLines);
            int y = top + fm.getAscent();
            for (String line : lines) {
                g2.drawString(line, x + (maxWidth - fm.stringWidth(line)) / 2, y);
                y += fm.getHeight();
            }
            return y;
        }

        private List<String> wrap(String text, FontMetrics fm, int maxWidth, int maxLines) {
            List<String> lines = new ArrayList<>();
            String[] words = text.trim().split("\\s+");
            StringBuilder line = new StringBuilder();
            for (int i = 0; i < words.length; i++) {
                String next = line.length() == 0 ? words[i] : line + " " + words[i];
                if (fm.stringWidth(next) <= maxWidth) {
                    line.setLength(0);
                    line.append(next);
                    continue;
                }
                if (line.length() > 0) {
                    lines.add(line.toString());
                    line.setLength(0);
                    if (lines.size() == maxLines) {
                        return ellipsize(lines, fm, maxWidth, true);
                    }
                    i--; // try this word again on the new line
                } else {
                    lines.add(cut(words[i], fm, maxWidth)); // a single word wider than the card
                    if (lines.size() == maxLines) {
                        return ellipsize(lines, fm, maxWidth, i < words.length - 1);
                    }
                }
            }
            if (line.length() > 0) {
                lines.add(line.toString());
            }
            return lines;
        }

        private List<String> ellipsize(
                List<String> lines, FontMetrics fm, int maxWidth, boolean more) {
            if (more && !lines.isEmpty()) {
                int last = lines.size() - 1;
                lines.set(last, cut(lines.get(last) + "\u2026", fm, maxWidth));
            }
            return lines;
        }

        private String cut(String text, FontMetrics fm, int maxWidth) {
            if (fm.stringWidth(text) <= maxWidth) {
                return text;
            }
            String ellipsis = "\u2026";
            String t = text.endsWith(ellipsis) ? text.substring(0, text.length() - 1) : text;
            while (!t.isEmpty() && fm.stringWidth(t + ellipsis) > maxWidth) {
                t = t.substring(0, t.length() - 1);
            }
            return t + ellipsis;
        }
    }
}
