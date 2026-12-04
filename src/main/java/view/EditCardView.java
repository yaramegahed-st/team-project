package view;

import interface_adapter.ViewManagerModel;
import interface_adapter.add_card.AddCardController;
import interface_adapter.add_card.AddCardViewModel;
import interface_adapter.delete_card.DeleteCardController;
import interface_adapter.delete_card.DeleteCardViewModel;
import interface_adapter.edit_card.EditCardController;
import interface_adapter.edit_card.EditCardViewModel;
import interface_adapter.edit_deck.EditDeckController;
import interface_adapter.edit_deck.EditDeckViewModel;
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
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import javax.swing.text.View;
import java.awt.*;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;

/**
 * Shows the cards of one deck the way they are studied: a rounded card with the front (title,
 * divider, question) or the back (answer). Flip turns the card over, the arrows move between the
 * deck's cards, Add card starts a new one, and Edit makes the text (and the title) on the card
 * editable. While editing, Edit becomes Save and Cancel appears. Each card has its own editable
 * title.
 */
public class EditCardView extends JPanel {

    private static final double BASE_W = 651.0;
    private static final double BASE_H = 394.0;
    private static final String DEFAULT_TITLE = "Add title here...";

    private final double s;
    private final ViewManagerModel viewManagerModel;
    private final EditCardController controller;
    private final EditCardViewModel viewModel;
    private final PropertyChangeListener listener = this::displayResult;
    private final PropertyChangeListener addListener = this::displayAddResult;
    private final PropertyChangeListener deleteListener = this::displayDeleteResult;

    private AddCardController addCardController;
    private AddCardViewModel addCardViewModel;
    private DeleteCardController deleteCardController;
    private DeleteCardViewModel deleteCardViewModel;
    private Runnable onBack;

    private final OutlinedLabel titleFlash;
    private final SpinningIconButton settingsButton;
    private final PillButton backButton;
    private final CardFace card;
    private final JTextField titleField = new JTextField();
    private final JTextPane textPane = new JTextPane();
    private final JScrollPane textScroll;
    private final PillButton flipButton;
    private final PillButton editButton;
    private final PillButton cancelButton;
    private final PillButton addButton;
    private final PillButton deleteButton;
    private final PillButton prevButton;
    private final PillButton nextButton;
    private final JLabel counterLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel messageLabel = new JLabel(" ", SwingConstants.CENTER);
    private final Font cardFont;
    private final Font titleFont;

    private Rectangle textRegion = new Rectangle();

    // what is on screen
    private final List<CardSummary> cards = new ArrayList<>(); // the deck's cards, in order
    private int index = -1; // position of the card on screen in 'cards'
    private int previousIndex = -1; // where to return to if a new card is cancelled
    private Integer selectedDeckId;
    private Integer selectedCardId; // null while a new card is being written
    private String cardTitle = DEFAULT_TITLE;
    private String question = ""; // last saved values
    private String answer = "";
    private String draftQuestion = ""; // what the editor holds while editing
    private String draftAnswer = "";
    private boolean showingBack = false;
    private boolean editing = false;
    private boolean creatingNew = false; // a brand new, not yet saved card
    private boolean loadingText = false; // ignore document events while text is set from code
    private boolean recenterPending = false;
    private boolean readOnly = false; // someone who may look at the deck but not change it

    private int sc(double v) {
        return (int) Math.round(v * s);
    }

    private int margin;
    private int lift;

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

    public EditCardView(
            int width,
            ViewManagerModel viewManagerModel,
            EditCardController controller,
            EditCardViewModel viewModel) {
        this.viewManagerModel = viewManagerModel;
        this.controller = controller;
        this.viewModel = viewModel;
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
        margin = sc(10);
        int settingsSlot = sc(40);
        lift = sc(8);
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

        // --- Back to the deck's card list (top-centre) ---
        Font buttonFont = FontLoader.loadAdlam((float) (15f * s));
        int backW = sc(120);
        int backH = sc(30);
        backButton = new PillButton("Back to deck", buttonFont, Theme.pill(), (float) (0.6 * s));
        backButton.setBounds((width - backW) / 2, sc(12), backW, backH);
        backButton.addActionListener(e -> onBackClicked());

        // --- The card ---
        cardFont = FontLoader.loadAdlam((float) (17f * s));
        titleFont = FontLoader.loadAdlam((float) (24f * s)).deriveFont(Font.BOLD);
        int cardW = sc(366);
        int cardH = sc(216);
        card = new CardFace();
        card.setLayout(null);
        card.setBounds((width - cardW) / 2, sc(105), cardW, cardH);

        // the title on the front becomes a text field while editing
        titleField.setFont(titleFont);
        titleField.setOpaque(false);
        titleField.setBorder(null);
        titleField.setHorizontalAlignment(SwingConstants.CENTER);
        titleField.setBounds(sc(49), sc(6), cardW - 2 * sc(49), sc(38));
        titleField.setVisible(false);
        titleField.addActionListener(e -> textPane.requestFocusInWindow());
        card.add(titleField);

        textPane.setFont(cardFont);
        textPane.setOpaque(false);
        textPane.setBackground(new Color(0, 0, 0, 0));
        textPane.setEditable(false);
        textPane.getDocument()
                .addDocumentListener(
                        new DocumentListener() {
                            @Override
                            public void insertUpdate(DocumentEvent e) {
                                onTextEdited();
                            }

                            @Override
                            public void removeUpdate(DocumentEvent e) {
                                onTextEdited();
                            }

                            @Override
                            public void changedUpdate(DocumentEvent e) {
                                onTextEdited();
                            }
                        });
        textScroll =
                new JScrollPane(
                        textPane,
                        JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                        JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        textScroll.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        textScroll.setBorder(null);
        textScroll.setOpaque(false);
        textScroll.getViewport().setOpaque(false);
        textScroll.getVerticalScrollBar().setPreferredSize(new Dimension(sc(8), 0));
        card.add(textScroll);

        // --- Previous / next card (either side of the card) ---
        int arrow = sc(40);
        int arrowY = card.getY() + (cardH - arrow) / 2;
        prevButton = new PillButton("<", buttonFont, Theme.pill(), (float) (0.6 * s));
        prevButton.setBounds(card.getX() - sc(16) - arrow, arrowY, arrow, arrow);
        prevButton.setToolTipText("Previous card");
        prevButton.addActionListener(e -> showCardAt(index - 1));

        nextButton = new PillButton(">", buttonFont, Theme.pill(), (float) (0.6 * s));
        nextButton.setBounds(card.getX() + cardW + sc(16), arrowY, arrow, arrow);
        nextButton.setToolTipText("Next card");
        nextButton.addActionListener(e -> showCardAt(index + 1));

        counterLabel.setFont(FontLoader.loadAdlam((float) (13f * s)));
        counterLabel.setBounds(0, card.getY() + cardH + sc(4), width, sc(24));

        // --- Flip / Add card / Edit buttons ---
        int bw = sc(94);
        int bh = sc(32);
        int by = sc(355);
        flipButton = new PillButton("Flip", buttonFont, Theme.pill(), (float) (0.6 * s));
        flipButton.setBounds(card.getX() + (int) (cardW * 0.2) - bw / 2, by, bw, bh);
        flipButton.addActionListener(e -> onFlip());

        editButton = new PillButton("Edit", buttonFont, Theme.pill(), (float) (0.6 * s));
        editButton.setBounds(card.getX() + (int) (cardW * 0.8) - bw / 2, by, bw, bh);
        editButton.addActionListener(e -> onEditOrSave());

        // Cancel sits between Flip and Edit and only shows while editing
        cancelButton = new PillButton("Cancel", buttonFont, Theme.pill(), (float) (0.6 * s));
        cancelButton.setBounds(card.getX() + cardW / 2 - bw / 2, by, bw, bh);
        cancelButton.addActionListener(e -> onCancel());
        cancelButton.setVisible(false);

        // "Add card" takes Cancel's place in the middle when not editing
        addButton = new PillButton("Add card", buttonFont, Theme.pill(), (float) (0.6 * s));
        addButton.setBounds(card.getX() + cardW / 2 - bw / 2, by, bw, bh);
        addButton.addActionListener(e -> onAddCard());

        // "Delete" sits to the right of Edit and only shows on a saved card while not editing
        deleteButton = new PillButton("Delete", buttonFont, Theme.pill(), (float) (0.6 * s));
        deleteButton.setBounds(editButton.getX() + bw + sc(12), by, bw, bh);
        deleteButton.setToolTipText("Delete this card");
        deleteButton.addActionListener(e -> onDeleteCard());
        deleteButton.setVisible(false);

        // --- Message line (errors and confirmations) ---
        messageLabel.setFont(FontLoader.loadAdlam((float) (13f * s)));
        messageLabel.setBounds(0, sc(72), width, sc(24));

        add(titleFlash);
        add(settingsButton);
        add(backButton);
        add(messageLabel);
        add(card);
        add(prevButton);
        add(nextButton);
        add(counterLabel);
        add(flipButton);
        add(editButton);
        add(cancelButton);
        add(addButton);
        add(deleteButton);

        viewModel.addPropertyChangeListener(listener);
        Theme.addListener(this::applyTheme);
        applyTheme();
        showFace();
    }

    // ----- wiring -----

    /** Lets this screen create cards, so new cards are written on the card itself. */
    public void setAddCardController(AddCardController controller, AddCardViewModel addViewModel) {
        if (addCardViewModel != null) {
            addCardViewModel.removePropertyChangeListener(addListener);
        }
        this.addCardController = controller;
        this.addCardViewModel = addViewModel;
        addViewModel.addPropertyChangeListener(addListener);
        updateChrome();
    }

    /** Lets this screen delete the card on screen. */
    public void setDeleteCardController(
            DeleteCardController controller, DeleteCardViewModel deleteViewModel) {
        if (deleteCardViewModel != null) {
            deleteCardViewModel.removePropertyChangeListener(deleteListener);
        }
        this.deleteCardController = controller;
        this.deleteCardViewModel = deleteViewModel;
        deleteViewModel.addPropertyChangeListener(deleteListener);
        updateChrome();
    }

    /** What the "Back to deck" button does (normally: show the deck's card list again). */
    public void setOnBack(Runnable r) {
        this.onBack = r;
    }

    // ----- public API -----

    /**
     * Opens a deck's cards, starting on the card at startIndex. A deck with no cards opens straight
     * on a blank card in edit mode.
     */
    public void openDeck(int deckId, String title, List<CardSummary> deckCards, int startIndex) {
        openDeck(deckId, title, deckCards, startIndex, false);
    }

    /**
     * Like openDeck, but when readOnly is true the Add card, Edit and Delete buttons are hidden.
     */
    public void openDeck(
            int deckId,
            String title,
            List<CardSummary> deckCards,
            int startIndex,
            boolean readOnly) {
        this.readOnly = readOnly;
        selectedDeckId = deckId;
        cardTitle = DEFAULT_TITLE;
        cards.clear();
        cards.addAll(deckCards);
        previousIndex = -1;
        if (cards.isEmpty()) {
            if (readOnly) {
                onBackClicked();
            } else {
                startNewCard();
            }
        } else {
            showCardAt(Math.max(0, Math.min(startIndex, cards.size() - 1)));
        }
    }

    public void dispose() {
        viewModel.removePropertyChangeListener(listener);
        if (addCardViewModel != null) {
            addCardViewModel.removePropertyChangeListener(addListener);
        }
        if (deleteCardViewModel != null) {
            deleteCardViewModel.removePropertyChangeListener(deleteListener);
        }
    }

    // ----- moving between cards -----

    private void showCardAt(int i) {
        if (i < 0 || i >= cards.size()) {
            return;
        }
        index = i;
        CardSummary c = cards.get(i);
        selectedCardId = c.getId();
        cardTitle = c.getTitle();
        question = c.getQuestion();
        answer = c.getAnswer();
        loadDrafts();
        showingBack = false;
        editing = false;
        creatingNew = false;
        messageLabel.setText(" ");
        showFace();
    }

    private void startNewCard() {
        selectedCardId = null;
        cardTitle = DEFAULT_TITLE;
        question = "";
        answer = "";
        loadDrafts();
        showingBack = false;
        creatingNew = true;
        editing = true;
        messageLabel.setText("Write the question (front), then Flip to write the answer (back).");
        showFace();
        textPane.requestFocusInWindow();
    }

    private void loadDrafts() {
        draftQuestion = question;
        draftAnswer = answer;
        titleField.setText(cardTitle);
    }

    // ----- actions -----

    private void onBackClicked() {
        if (onBack != null) {
            onBack.run();
        } else {
            viewManagerModel.navigate(HomeViewModel.VIEW_NAME, false);
        }
    }

    private void onFlip() {
        if (selectedCardId == null && !creatingNew) {
            messageLabel.setText("Please select a card first.");
            return;
        }
        captureVisibleText();
        showingBack = !showingBack;
        showFace();
    }

    private void onEditOrSave() {
        if (readOnly) {
            return;
        }
        if (selectedDeckId == null || (selectedCardId == null && !creatingNew)) {
            messageLabel.setText("Please select a card first.");
            return;
        }
        if (!editing) {
            editing = true;
            loadDrafts();
            messageLabel.setText(" ");
            showFace();
            textPane.requestFocusInWindow();
            return;
        }

        captureVisibleText();

        String newTitle = titleField.getText().trim();
        if (newTitle.isEmpty()) {
            messageLabel.setText("Card title cannot be blank.");
            return;
        }

        if (creatingNew) {
            addCardController.execute(selectedDeckId, newTitle, draftQuestion, draftAnswer);
        } else {
            controller.execute(
                    selectedDeckId, selectedCardId, newTitle, draftQuestion, draftAnswer);
        }
    }

    /**
     * Starts a new blank card in the same deck, remembering the current card in case it is
     * cancelled.
     */
    private void onAddCard() {
        if (selectedDeckId == null || addCardController == null) {
            return;
        }
        previousIndex = index;
        startNewCard();
    }

    /** Asks for confirmation, then deletes the card on screen. */
    private void onDeleteCard() {
        if (editing
                || deleteCardController == null
                || selectedDeckId == null
                || selectedCardId == null) {
            return;
        }
        int answer =
                JOptionPane.showConfirmDialog(
                        this,
                        "Delete \"" + cardTitle + "\"? This can't be undone.",
                        "Delete card",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE);
        if (answer == JOptionPane.YES_OPTION) {
            deleteCardController.execute(selectedDeckId, selectedCardId);
        }
    }

    /** Throws away what was typed and goes back to the last saved text. */
    private void onCancel() {
        if (!editing) {
            return;
        }
        if (creatingNew) {
            if (previousIndex >= 0 && previousIndex < cards.size()) {
                showCardAt(previousIndex);
            } else {
                creatingNew = false; // nothing to go back to: leave to the deck
                editing = false;
                index = -1;
                onBackClicked();
            }
            return;
        }
        editing = false;
        loadDrafts();
        messageLabel.setText(" ");
        showFace();
    }

    private void displayResult(PropertyChangeEvent event) {
        if (EditCardViewModel.CARD_UPDATED.equals(event.getPropertyName())) {
            question = viewModel.getQuestion();
            answer = viewModel.getAnswer();
            if (index >= 0 && index < cards.size()) {
                cardTitle = viewModel.getTitle();
                cards.set(
                        index, new CardSummary(viewModel.getCardId(), cardTitle, question, answer));
            }
            editing = false;
            loadDrafts();
            messageLabel.setText(viewModel.getMessage());
            showFace();
        } else if (EditCardViewModel.ERROR.equals(event.getPropertyName())) {
            messageLabel.setText(viewModel.getError()); // stay in edit mode so the user can fix it
        }
    }

    private void displayAddResult(PropertyChangeEvent event) {
        if (AddCardViewModel.CARD_ADDED.equals(event.getPropertyName())) {
            selectedDeckId = addCardViewModel.getDeckId();
            cardTitle = addCardViewModel.getTitle();
            cards.add(
                    new CardSummary(
                            addCardViewModel.getCardId(),
                            cardTitle,
                            addCardViewModel.getQuestion(),
                            addCardViewModel.getAnswer()));
            index = cards.size() - 1;
            selectedCardId = addCardViewModel.getCardId();
            question = addCardViewModel.getQuestion();
            answer = addCardViewModel.getAnswer();
            loadDrafts();
            creatingNew = false;
            editing = false;
            showingBack = false;
            messageLabel.setText(addCardViewModel.getMessage());
            showFace();
        } else if (AddCardViewModel.ERROR.equals(event.getPropertyName())) {
            messageLabel.setText(
                    addCardViewModel.getError()); // stay in edit mode so it can be fixed
        }
    }

    private void displayDeleteResult(PropertyChangeEvent event) {
        if (DeleteCardViewModel.CARD_DELETED.equals(event.getPropertyName())) {
            int deletedId = deleteCardViewModel.getCardId();
            cards.removeIf(c -> c.getId() == deletedId);
            if (cards.isEmpty()) { // that was the last card: back to the (now empty) deck
                index = -1;
                selectedCardId = null;
                creatingNew = false;
                editing = false;
                onBackClicked();
                return;
            }
            showCardAt(
                    Math.min(Math.max(index, 0), cards.size() - 1)); // the card that took its place
            messageLabel.setText(deleteCardViewModel.getMessage());
        } else if (DeleteCardViewModel.ERROR.equals(event.getPropertyName())) {
            messageLabel.setText(deleteCardViewModel.getError());
        }
    }

    // ----- drawing the current face -----

    /** While editing, remember what is typed on the side that is showing before it goes away. */
    private void captureVisibleText() {
        if (!editing) {
            return;
        }
        if (showingBack) {
            draftAnswer = textPane.getText();
        } else {
            draftQuestion = textPane.getText();
        }
    }

    private void showFace() {
        String text;
        if (editing) {
            text = showingBack ? draftAnswer : draftQuestion;
        } else if (selectedCardId == null) {
            text = "No card selected";
        } else {
            text = showingBack ? answer : question;
        }
        loadingText = true;
        textPane.setText(text);
        StyledDocument doc = textPane.getStyledDocument();
        SimpleAttributeSet center = new SimpleAttributeSet();
        StyleConstants.setAlignment(center, StyleConstants.ALIGN_CENTER);
        doc.setParagraphAttributes(0, doc.getLength(), center, false);
        // a JTextPane ignores setFont for styled text, so set the look on the text itself (and on
        // new
        // typing)
        SimpleAttributeSet look = new SimpleAttributeSet();
        StyleConstants.setFontFamily(look, cardFont.getFamily());
        StyleConstants.setFontSize(look, cardFont.getSize());
        StyleConstants.setBold(look, true);
        StyleConstants.setForeground(look, Theme.cardText());
        doc.setCharacterAttributes(0, doc.getLength(), look, false);
        textPane.getInputAttributes().addAttributes(look);
        textPane.setEditable(editing);
        textPane.setCaretPosition(editing ? doc.getLength() : 0);
        loadingText = false;

        titleField.setVisible(editing && !showingBack);
        editButton.setText(editing ? "Save" : "Edit");
        updateChrome();
        layoutTextRegion();
        card.repaint();
    }

    /** Buttons and the "Card 2 of 5" line that depend on what is on screen. */
    private void updateChrome() {
        cancelButton.setVisible(editing);
        addButton.setVisible(
                !readOnly && !editing && addCardController != null && selectedDeckId != null);
        deleteButton.setVisible(
                !readOnly && !editing && deleteCardController != null && selectedCardId != null);
        editButton.setVisible(!readOnly);
        prevButton.setVisible(!editing && index > 0);
        nextButton.setVisible(!editing && index >= 0 && index < cards.size() - 1);
        if (creatingNew) {
            counterLabel.setText("New card");
        } else if (index >= 0 && !cards.isEmpty()) {
            counterLabel.setText("Card " + (index + 1) + " of " + cards.size());
        } else {
            counterLabel.setText(" ");
        }
    }

    private void layoutTextRegion() {
        int w = card.getWidth();
        int h = card.getHeight();
        int top = showingBack ? sc(22) : sc(54); // the front leaves room for the title and divider
        int bottom = sc(22);
        int side = sc(44);
        textRegion = new Rectangle(side, top, w - 2 * side, h - top - bottom);
        textScroll.setBounds(textRegion);
        recenterText();
    }

    /** Keeps short text vertically centred in its area by padding the top of the text pane. */
    private void recenterText() {
        if (textRegion.width <= 0) {
            return;
        }
        textPane.setBorder(BorderFactory.createEmptyBorder());
        View root = textPane.getUI().getRootView(textPane);
        root.setSize(textRegion.width, Integer.MAX_VALUE);
        int contentH = (int) Math.ceil(root.getPreferredSpan(View.Y_AXIS));
        int pad = Math.max(0, (textRegion.height - contentH) / 2);
        textPane.setBorder(BorderFactory.createEmptyBorder(pad, 0, 0, 0));
    }

    /**
     * Called from inside a document change. The text pane's own views have not caught up with the
     * change yet (our listener runs first), so measuring them now can loop forever. Wait until the
     * change has finished, and merge several changes into one update.
     */
    private void onTextEdited() {
        if (loadingText || recenterPending) {
            return;
        }
        recenterPending = true;
        SwingUtilities.invokeLater(
                () -> {
                    recenterPending = false;
                    recenterText();
                    card.repaint();
                });
    }

    private void applyTheme() {
        setBackground(Theme.background());
        titleFlash.setForeground(Theme.flashFill());
        titleFlash.setStrokeColor(Theme.flashStroke());
        messageLabel.setForeground(Theme.textColor());
        counterLabel.setForeground(Theme.textColor());
        textPane.setForeground(Theme.cardText());
        textPane.setCaretColor(Theme.cardText());
        textPane.setSelectionColor(new Color(255, 255, 255, 90));
        textPane.setSelectedTextColor(Theme.cardText());
        titleField.setForeground(Theme.cardText());
        titleField.setCaretColor(Theme.cardText());
        titleField.setSelectionColor(new Color(255, 255, 255, 90));
        titleField.setSelectedTextColor(Theme.cardText());
        repaint();
    }

    /** The rounded card: background, and on the front a title with a divider line under it. */
    private final class CardFace extends JPanel {
        CardFace() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(
                    RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();

            g2.setColor(Theme.cardFill());
            int arc = (int) (h * 0.8); // corner radius is about 40% of the height
            g2.fillRoundRect(0, 0, w, h, arc, arc);

            if (!showingBack) {
                if (!editing) { // while editing, the title field draws it
                    g2.setFont(titleFont);
                    FontMetrics fm = g2.getFontMetrics();
                    String t = fit(cardTitle, fm, w - 2 * sc(49));
                    g2.setColor(Theme.cardText());
                    g2.drawString(t, (w - fm.stringWidth(t)) / 2, sc(8) + fm.getAscent());
                }

                g2.setColor(new Color(0, 0, 0, 170));
                g2.setStroke(new BasicStroke(Math.max(1f, (float) s)));
                int lineY = sc(46);
                g2.drawLine(sc(49), lineY, w - sc(49), lineY);
            }
            g2.dispose();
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
