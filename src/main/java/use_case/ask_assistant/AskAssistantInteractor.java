package use_case.ask_assistant;

import entity.Deck;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

public class AskAssistantInteractor implements AskAssistantInputBoundary {
  private static final Logger LOGGER = Logger.getLogger(AskAssistantInteractor.class.getName());

  private final AskAssistantDataAccessInterface dataAccess;
  private final AskAssistantOutputBoundary presenter;

  private final Object lock = new Object();
  private String
      conversationId; // the assistant's id for the chat so far; null means a fresh chat
  private int chatNumber; // bumped by startNewChat(), so a late answer to the old chat is dropped

  public AskAssistantInteractor(
      AskAssistantDataAccessInterface dataAccess, AskAssistantOutputBoundary presenter) {
    this.dataAccess = dataAccess;
    this.presenter = presenter;
  }

  @Override
  public void execute(AskAssistantInputData inputData) {
    final String prompt = inputData.getPrompt() == null ? "" : inputData.getPrompt().trim();
    if (prompt.isEmpty()) {
      return; // nothing to ask
    }

    final String previousId;
    final int chat;
    synchronized (lock) {
      previousId = conversationId;
      chat = chatNumber;
    }

    presenter.prepareThinkingView(prompt);
    try {
      final String deckContext =
          inputData.getDeckId() == null
              ? null
              : readDeck(inputData.getDeckId(), inputData.getUsername());
      final AssistantReply reply = dataAccess.ask(prompt, previousId, deckContext);
      synchronized (lock) {
        if (chat != chatNumber) {
          return; // the user started a new chat meanwhile: drop this answer
        }
        conversationId = reply.getConversationId();
      }
      presenter.prepareSuccessView(new AskAssistantOutputData(reply.getText()));
    } catch (AskAssistantException exception) {
      fail(chat, exception.getMessage());
    } catch (RuntimeException exception) {
      LOGGER.log(Level.SEVERE, "Unexpected error while asking the assistant", exception);
      fail(chat, "Something went wrong while asking the assistant. Please try again.");
    }
  }

  @Override
  public void startNewChat() {
    synchronized (lock) {
      conversationId = null;
      chatNumber++;
    }
    presenter.prepareNewChatView();
  }

  @Override
  public void loadOptions(AskAssistantOptionsInputData inputData) {
    final List<AskAssistantOptionsOutputData.Option> options = new ArrayList<>();
    final String username = inputData.getUsername();
    if (username != null && !username.isBlank()) {
      for (Deck deck : dataAccess.findDecksVisibleTo(username)) {
        options.add(
            new AskAssistantOptionsOutputData.Option(
                deck.getId(), deck.getName(), deck.getCards().size()));
      }
    }
    presenter.prepareOptionsView(new AskAssistantOptionsOutputData(options));
  }

  /**
   * The deck's cards as text, after checking that the user is allowed to use this deck.
   */
  private String readDeck(int deckId, String username) {
    final Optional<Deck> found = dataAccess.findDeck(deckId);
    if (found.isEmpty()) {
      throw new AskAssistantException(
          "That deck doesn't exist any more. Choose another deck and try again.");
    }
    final Deck deck = found.get();
    if (!deck.isPublic() && !canSee(deckId, username)) {
      throw new AskAssistantException("You don't have access to that deck.");
    }
    return DeckContext.describe(deck);
  }

  private boolean canSee(int deckId, String username) {
    if (username == null || username.isBlank()) {
      return false;
    }
    for (Deck deck : dataAccess.findDecksVisibleTo(username)) {
      if (deck.getId() == deckId) {
        return true;
      }
    }
    return false;
  }

  private void fail(int chat, String message) {
    synchronized (lock) {
      if (chat != chatNumber) {
        return;
      }
    }
    presenter.prepareFailView(message);
  }
}
