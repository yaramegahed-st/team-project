package data_access;

import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

import entity.Deck;
import use_case.ask_assistant.AskAssistantDataAccessInterface;
import use_case.ask_assistant.AssistantReply;

public final class TimedAssistantGateway implements AskAssistantDataAccessInterface {

  private static final Logger LOGGER = Logger.getLogger(TimedAssistantGateway.class.getName());

  private final AskAssistantDataAccessInterface delegate;

  public TimedAssistantGateway(AskAssistantDataAccessInterface delegate) {
    this.delegate = delegate;
  }

  @Override
  public AssistantReply ask(
      String prompt,
      String previousConversationId,
      String deckContext) {

    final long start = System.nanoTime();

    try {
      return delegate.ask(prompt, previousConversationId, deckContext);
    } finally {
      final long elapsedMillis = (System.nanoTime() - start) / 1000000;

      LOGGER.info(
          "Assistant request finished in " + elapsedMillis + " ms"
      );
    }
  }

  @Override
  public List<Deck> findDecksVisibleTo(String username) {
    return delegate.findDecksVisibleTo(username);
  }

  @Override
  public Optional<Deck> findDeck(int deckId) {
    return delegate.findDeck(deckId);
  }
}

