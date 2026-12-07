package view;

import interface_adapter.ViewManagerModel;
import interface_adapter.ask_assistant.AskAssistantController;
import interface_adapter.ask_assistant.AskAssistantViewModel;
import interface_adapter.ask_assistant.ChatBubble;
import interface_adapter.home.HomeViewModel;
import interface_adapter.settings.SettingsViewModel;
import view.components.ChatTranscript;
import view.components.LabelHoverZoom;
import view.components.OutlinedLabel;
import view.components.PromptBar;
import view.components.SpinningIconButton;
import view.style.FontLoader;
import view.style.IconLoader;
import view.style.Theme;

import javax.swing.*;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * The assistant screen. Before the first question it shows a heading, the prompt bar and a few
 * suggestions; once a conversation starts the heading goes away, the conversation fills the screen
 * and the prompt bar moves to the bottom, like an AI chat app.
 */
public class ChatbotPanel extends JPanel {
  private static final double BASE_W = 651.0;
  private static final double BASE_H = 394.0;

  /**
   * Suggestions under the prompt bar when no deck is chosen: the label on the chip, and what it
   * asks.
   */
  private static final String[][] GENERAL_SUGGESTIONS = {
      {"Quiz me", "Quiz me on a topic of your choice, one question at a time."},
      {"Study tips", "Give me practical tips for studying with flashcards."},
      {"Explain something", "Explain spaced repetition like I'm new to it."},
  };

  /**
   * Suggestions once a deck is chosen.
   */
  private static final String[][] DECK_SUGGESTIONS = {
      {
          "Quiz me on this deck",
          "Quiz me on this deck, one card at a time. Wait for my answer before revealing it."
      },
      {"Summarize it", "Summarize the main ideas covered in this deck."},
      {
          "Hardest cards",
          "Which cards in this deck are the hardest to remember, and how can I remember them"
              + " better?"
      },
  };

  private final double dim;
  private final int width;
  private final int height;

  private final OutlinedLabel titleFlash;
  private final OutlinedLabel heading;
  private final SpinningIconButton settingsButton;
  private final PromptBar promptBar;
  private final JLabel cardsLabel;
  private final ChatTranscript transcript;
  private final JScrollPane transcriptScroll;
  private final RoundedButton newChatButton;
  private final RoundedButton deckButton;
  private final Font chipFont;
  private final int chipsY;
  private final List<RoundedButton> chips = new ArrayList<>();
  private final int barY; // where the prompt bar sits in the empty screen
  private final int dockedBarY; // where it sits once a conversation has started

  private AskAssistantController controller;
  private AskAssistantViewModel viewModel;
  // the decks the user can choose from
  private List<AskAssistantViewModel.OptionInfo> decks = new ArrayList<>();
  private Integer selectedDeckId; // the deck the questions are about; null = general chat
  private boolean waiting; // the assistant is working on an answer
  private boolean chatScreen; // the conversation screen (true) or the empty screen (false)
  private int shownMessages; // how many of the view model's messages the transcript shows
  private int shownGeneration = -1; // which "chat" those messages belong to

  private int sc(double v) {
    return (int) Math.round(v * dim);
  }

  private void styleAndFit(
      OutlinedLabel label, double strokeW, Font f, int shadowX, int shadowY) {
    label.setFont(f);
    label.setStrokeWidth((float) (strokeW * dim));
    label.setShadowColor(new Color(0, 20, 40, 150));
    label.setShadowOffset(sc(shadowX), sc(shadowY));
    FontMetrics fm = label.getFontMetrics(f);
    int pad = sc(8);
    label.setSize(fm.stringWidth(label.getText()) + 2 * pad, fm.getHeight() + 2 * pad);
  }

  public ChatbotPanel(int width, ViewManagerModel viewManagerModel) {
    this.width = width;
    dim = width / BASE_W;
    this.height = sc(BASE_H);

    setLayout(null);
    setPreferredSize(new Dimension(width, height));

    int margin = sc(10);
    int settingsSlot = sc(40);
    int lift = sc(8);

    // --- Flash title (top-left) ---
    titleFlash = new OutlinedLabel("FlashShare");
    Font f1 = FontLoader.loadDamion((float) (26f * dim));
    styleAndFit(titleFlash, 0.9, f1, 2, 3);
    titleFlash.setLocation(0, 0);
    LabelHoverZoom.attach(
        titleFlash,
        f1,
        (float) (0.9 * dim),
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

    // --- "New chat" (top-right, left of settings; only shown during a conversation) ---
    newChatButton = new RoundedButton("New chat", FontLoader.loadAdlam((float) (11f * dim)));
    newChatButton.sizeToText(sc(16), sc(30));
    newChatButton.setLocation(
        settingsButton.getX() - sc(12) - newChatButton.getWidth(),
        settingsButton.getY() + (settingsSlot - newChatButton.getHeight()) / 2);
    newChatButton.addActionListener(
        e -> {
          if (controller != null) {
            controller.startNewChat();
          }
        });

    // --- Deck chooser (top bar; sits beside "New chat" during a conversation) ---
    deckButton = new RoundedButton("Choose a deck", FontLoader.loadAdlam((float) (11f * dim)));
    deckButton.setChevron(true);
    deckButton.setToolTipText("Ask about the cards in one of your decks");
    deckButton.addActionListener(e -> showDeckMenu());

    // --- Heading ---
    heading = new OutlinedLabel("What can I help you with today?");
    styleAndFit(heading, 1.0, FontLoader.loadAdlam((float) (26f * dim)), 1, 2);
    heading.setLocation((width - heading.getWidth()) / 2, (int) (height * 0.17));

    // --- Prompt bar ---
    int barW = (int) Math.round(width * 0.62);
    int barH = (int) Math.round(height * 0.17);
    promptBar =
        new PromptBar(
            barW, barH, FontLoader.loadAdlam((float) (14f * dim)), "Ask Anything....");
    barY = heading.getY() + heading.getHeight() + sc(18);
    dockedBarY = height - barH - sc(16);
    promptBar.setLocation((width - barW) / 2, barY);
    promptBar.setOnSubmit(this::submit);
    promptBar.setOnAttach(() -> System.out.println("Attach clicked")); // replace later

    // --- Suggestions (empty screen only) ---
    chipFont = FontLoader.loadAdlam((float) (11f * dim));
    chipsY = barY + barH + sc(14);
    for (int i = 0; i < GENERAL_SUGGESTIONS.length; i++) {
      RoundedButton chip = new RoundedButton("", chipFont);
      final int index = i;
      chip.addActionListener(e -> submit(currentSuggestions()[index][1]));
      chips.add(chip);
    }
    updateChips();
    updateDeckButton();

    // --- Conversation (chat screen only) ---
    int scrollW = barW + sc(14);
    transcript = new ChatTranscript(FontLoader.loadAdlam((float) (12f * dim)), dim, scrollW);
    transcriptScroll =
        new JScrollPane(
            transcript,
            JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
            JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
    transcriptScroll.setBorder(null);
    transcriptScroll.setOpaque(false);
    transcriptScroll.getViewport().setOpaque(false);
    transcriptScroll.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
    transcriptScroll.getVerticalScrollBar().setUI(new ThinScrollBarUI());
    transcriptScroll.getVerticalScrollBar().setPreferredSize(new Dimension(sc(8), 0));
    transcriptScroll.getVerticalScrollBar().setOpaque(false);
    int scrollTop = titleFlash.getY() + titleFlash.getHeight();
    transcriptScroll.setBounds(
        (width - scrollW) / 2, scrollTop, scrollW, dockedBarY - sc(8) - scrollTop);

    // --- Cards image (bottom-right, empty screen only) ---
    ImageIcon cardsRaw = IconLoader.load("cards2.jpeg");
    int cardsW = (int) Math.round(width * 0.14);
    int cardsH = cardsRaw.getIconHeight() * cardsW / cardsRaw.getIconWidth();
    Image cardsScaled =
        cardsRaw.getImage().getScaledInstance(cardsW, cardsH, Image.SCALE_SMOOTH);
    cardsLabel = new JLabel(new ImageIcon(cardsScaled));
    cardsLabel.setSize(cardsW, cardsH);
    cardsLabel.setLocation(width - sc(30) - cardsW, height - sc(30) - cardsH);

    add(titleFlash);
    add(settingsButton);
    add(newChatButton);
    add(deckButton);
    add(heading);
    add(transcriptScroll);
    add(promptBar);
    for (RoundedButton chip : chips) {
      add(chip);
    }
    add(cardsLabel);

    showMode(false);

    // put the cursor in the prompt bar whenever this screen is shown
    addHierarchyListener(
        e -> {
          if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing()) {
            SwingUtilities.invokeLater(promptBar::focusInput);
            if (controller != null) {
              controller.loadDecks();
            } // decks may have changed since last time
          }
        });

    Theme.addListener(this::applyTheme);
    applyTheme();
  }

  /**
   * Connects the screen to the Ask Assistant use case (called by AppBuilder).
   */
  public void setAssistant(AskAssistantController controller, AskAssistantViewModel viewModel) {
    this.controller = controller;
    this.viewModel = viewModel;
    ChatTranscript.warmUp();
    // the presenter changes the view model on a background thread, so hop to the UI thread to
    // redraw
    viewModel.addPropertyChangeListener(
        e -> SwingUtilities.invokeLater(this::refreshFromViewModel));
    controller.loadDecks();
  }

  /**
   * Sends a question, exactly as if it had been typed in the prompt bar and submitted.
   */
  public void submit(String text) {
    final String prompt = text == null ? "" : text.trim();
    if (prompt.isEmpty() || waiting) {
      return; // one question at a time
    }
    if (controller == null) {
      transcript.addError("The assistant isn't connected yet.");
      showMode(true);
      return;
    }
    waiting = true;
    promptBar.clear();
    controller.execute(
        prompt,
        selectedDeckId); // returns at once; the answer comes back through the view model
    promptBar.focusInput();
  }

  private void refreshFromViewModel() {
    final List<ChatBubble> messages = viewModel.getMessages();
    final boolean isWaiting = viewModel.isWaiting();
    final int generation = viewModel.getChatGeneration();
    decks = viewModel.getOptions();
    if (selectedDeckId != null && findDeck(selectedDeckId) == null) {
      selectedDeckId = null; // the chosen deck was deleted or is no longer available
      updateChips();
    }
    updateDeckButton();

    if (generation != shownGeneration || messages.size() < shownMessages) {
      transcript.clear(); // "New chat": start the screen over
      shownMessages = 0;
      shownGeneration = generation;
    }
    for (int i = shownMessages; i < messages.size(); i++) {
      final ChatBubble message = messages.get(i);
      switch (message.getRole()) {
        case USER:
          transcript.addUser(message.getText());
          break;
        case ASSISTANT:
          transcript.addAssistant(message.getText(), true);
          break;
        default:
          transcript.addError(message.getText());
          break;
      }
    }
    shownMessages = messages.size();

    waiting = isWaiting;
    transcript.setThinking(isWaiting);
    showMode(transcript.getEntryCount() > 0 || isWaiting);
    if (!isWaiting) {
      promptBar.focusInput();
    }
  }

  /**
   * chat = false: the empty screen; chat = true: the conversation screen.
   */
  private void showMode(boolean chat) {
    chatScreen = chat;
    heading.setVisible(!chat);
    cardsLabel.setVisible(!chat);
    for (RoundedButton chip : chips) {
      chip.setVisible(!chat);
    }
    transcriptScroll.setVisible(chat);
    newChatButton.setVisible(chat);
    positionDeckButton(chat);
    promptBar.setLocation(promptBar.getX(), chat ? dockedBarY : barY);
    repaint();
  }

  // ----- choosing a deck -----

  private String[][] currentSuggestions() {
    return selectedDeckId == null ? GENERAL_SUGGESTIONS : DECK_SUGGESTIONS;
  }

  /**
   * Relabels the three suggestion chips for the current choice (general or a deck) and centres
   * them.
   */
  private void updateChips() {
    final String[][] set = currentSuggestions();
    final int gap = sc(10);
    int total = -gap;
    for (int i = 0; i < chips.size(); i++) {
      RoundedButton chip = chips.get(i);
      chip.setText(set[i][0]);
      chip.sizeToText(sc(18), sc(34));
      total += chip.getWidth() + gap;
    }
    int x = (width - total) / 2;
    for (RoundedButton chip : chips) {
      chip.setLocation(x, chipsY);
      x += chip.getWidth() + gap;
    }
    repaint();
  }

  private AskAssistantViewModel.OptionInfo findDeck(int deckId) {
    for (AskAssistantViewModel.OptionInfo deck : decks) {
      if (deck.getId() == deckId) {
        return deck;
      }
    }
    return null;
  }

  private void updateDeckButton() {
    final AskAssistantViewModel.OptionInfo deck =
        selectedDeckId == null ? null : findDeck(selectedDeckId);
    String name = deck == null ? "" : deck.getName();
    if (name.length() > 16) {
      name = name.substring(0, 15).trim() + "...";
    }
    deckButton.setText(deck == null ? "Choose a deck" : "Deck: " + name);
    deckButton.sizeToText(sc(16), sc(30));
    positionDeckButton(chatScreen);
  }

  /**
   * The deck chooser sits in the top bar: next to "New chat" during a conversation, otherwise by
   * the settings icon.
   */
  private void positionDeckButton(boolean chat) {
    final int rightEdge = chat ? newChatButton.getX() - sc(10) : settingsButton.getX() - sc(12);
    deckButton.setLocation(rightEdge - deckButton.getWidth(), newChatButton.getY());
    deckButton.repaint();
  }

  private void showDeckMenu() {
    final JPopupMenu menu = new JPopupMenu();
    final JMenuItem general = new JMenuItem("No deck (general chat)");
    general.addActionListener(e -> selectDeck(null));
    menu.add(general);
    menu.addSeparator();
    if (decks.isEmpty()) {
      final JMenuItem none = new JMenuItem("You don't have any decks yet");
      none.setEnabled(false);
      menu.add(none);
    }
    for (AskAssistantViewModel.OptionInfo deck : decks) {
      final String cards =
          deck.getCardCount() == 1 ? "1 card" : deck.getCardCount() + " cards";
      final JMenuItem item = new JMenuItem(deck.getName() + "  (" + cards + ")");
      if (selectedDeckId != null && selectedDeckId == deck.getId()) {
        item.setFont(item.getFont().deriveFont(Font.BOLD));
      }
      item.addActionListener(e -> selectDeck(deck.getId()));
      menu.add(item);
    }
    menu.show(deckButton, 0, deckButton.getHeight() + sc(4));
  }

  /**
   * Makes the questions be about this deck's cards (null = a general chat). A different deck is a
   * different conversation, so a chat in progress is cleared.
   */
  public void selectDeck(Integer deckId) {
    if (java.util.Objects.equals(deckId, selectedDeckId)) {
      return;
    }
    selectedDeckId = deckId;
    updateChips();
    updateDeckButton();
    if (controller != null && (transcript.getEntryCount() > 0 || waiting)) {
      controller.startNewChat();
    }
    promptBar.focusInput();
  }

  private void applyTheme() {
    setBackground(Theme.background());
    titleFlash.setForeground(Theme.flashFill());
    titleFlash.setStrokeColor(Theme.flashStroke());
    heading.setForeground(Theme.headingFill());
    heading.setStrokeColor(Theme.headingStroke());
    transcript.repaint();
    repaint();
  }

  /**
   * A small fully rounded button in the container colours (used for the suggestions and "New
   * chat").
   */
  private static class RoundedButton extends JButton {
    private boolean hovering;
    private boolean chevron; // draw a small "drop-down" triangle after the text

    RoundedButton(String text, Font font) {
      super(text);
      setFont(font);
      setContentAreaFilled(false);
      setBorderPainted(false);
      setFocusPainted(false);
      setFocusable(false); // keep the cursor in the prompt bar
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

    void setChevron(boolean chevron) {
      this.chevron = chevron;
    }

    private int triangleWidth(int h) {
      return (int) (h * 0.30);
    }

    private int triangleGap(int h) {
      return (int) (h * 0.22);
    }

    void sizeToText(int padX, int h) {
      int content = getFontMetrics(getFont()).stringWidth(getText());
      if (chevron) {
        content += triangleGap(h) + triangleWidth(h);
      }
      setSize(content + 2 * padX, h);
    }

    @Override
    protected void paintComponent(Graphics g) {
      final Graphics2D g2 = (Graphics2D) g.create();
      g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g2.setRenderingHint(
          RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      final int w = getWidth();
      final int h = getHeight();

      g2.setColor(Theme.containerFill());
      g2.fillRoundRect(0, 0, w - 1, h - 1, h, h);
      if (hovering) {
        g2.setColor(new Color(255, 255, 255, 70));
        g2.fillRoundRect(0, 0, w - 1, h - 1, h, h);
      }
      g2.setColor(Theme.containerBorder());
      g2.drawRoundRect(0, 0, w - 1, h - 1, h, h);

      final FontMetrics fm = g2.getFontMetrics(getFont());
      g2.setFont(getFont());
      g2.setColor(Theme.isDark() ? Theme.pillText() : Theme.inputText());
      final int textW = fm.stringWidth(getText());
      final int triW = chevron ? triangleWidth(h) : 0;
      final int triGap = chevron ? triangleGap(h) : 0;
      final int startX = (w - (textW + triGap + triW)) / 2;
      g2.drawString(getText(), startX, (h - fm.getHeight()) / 2 + fm.getAscent());
      if (chevron) {
        final int tx = startX + textW + triGap;
        final int triH = Math.max(3, (int) (triW * 0.6));
        final int ty = (h - triH) / 2;
        g2.fillPolygon(
            new int[]{tx, tx + triW, tx + triW / 2}, new int[]{ty, ty, ty + triH}, 3);
      }
      g2.dispose();
    }
  }

  /**
   * A slim scroll bar with no arrow buttons: just a rounded thumb.
   */
  private static class ThinScrollBarUI extends BasicScrollBarUI {
    @Override
    protected JButton createDecreaseButton(int orientation) {
      return zeroButton();
    }

    @Override
    protected JButton createIncreaseButton(int orientation) {
      return zeroButton();
    }

    private static JButton zeroButton() {
      JButton b = new JButton();
      b.setPreferredSize(new Dimension(0, 0));
      b.setMinimumSize(new Dimension(0, 0));
      b.setMaximumSize(new Dimension(0, 0));
      return b;
    }

    @Override
    protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
      // no track: the thumb floats over the background
    }

    @Override
    protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
      if (r.isEmpty() || !scrollbar.isEnabled()) {
        return;
      }
      Graphics2D g2 = (Graphics2D) g.create();
      g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      Color c0 = Theme.isDark() ? new Color(0x8AD1D1) : Theme.containerBorder();
      g2.setColor(new Color(c0.getRed(), c0.getGreen(), c0.getBlue(), 150));
      int inset = 2;
      g2.fillRoundRect(r.x + inset, r.y, r.width - 2 * inset, r.height, r.width, r.width);
      g2.dispose();
    }
  }
}
