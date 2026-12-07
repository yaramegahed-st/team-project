package use_case.ask_assistant;

import entity.Deck;

import java.util.List;
import java.util.Optional;

public interface AskAssistantDataAccessInterface {
  /**
   * Sends one question to the assistant.
   *
   * @param prompt                 the user's question
   * @param previousConversationId the id from the previous reply, or null to start a new
   *                               conversation
   * @param deckContext            the cards of the deck the question is about, written as text;
   *                               null if the question is not about a deck
   * @throws AskAssistantException if no answer could be obtained
   */
  AssistantReply ask(String prompt, String previousConversationId, String deckContext);

  /**
   * The decks this user owns, edits or has joined.
   */
  List<Deck> findDecksVisibleTo(String username);

  /**
   * The deck with this id, or empty if there is none.
   */
  Optional<Deck> findDeck(int deckId);
}
