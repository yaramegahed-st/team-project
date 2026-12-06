package data_access;

import entity.Deck;

import java.util.List;
import java.util.Optional;

import use_case.ask_assistant.AskAssistantDataAccessInterface;
import use_case.ask_assistant.AssistantReply;

/**
 * Data access for the Ask Assistant use case: questions go to Gemini, deck lookups go to the deck
 * repository.
 */
public class AskAssistantDataAccessObject implements AskAssistantDataAccessInterface {
  private final GeminiAssistantGateway gateway;
  private final FileDeckRepository deckRepository;

  public AskAssistantDataAccessObject(
      GeminiAssistantGateway gateway, FileDeckRepository deckRepository) {
    this.gateway = gateway;
    this.deckRepository = deckRepository;
  }

  @Override
  public AssistantReply ask(String prompt, String previousConversationId, String deckContext) {
    return gateway.ask(prompt, previousConversationId, deckContext);
  }

  @Override
  public List<Deck> findDecksVisibleTo(String username) {
    return deckRepository.findDecksVisibleTo(username);
  }

  @Override
  public Optional<Deck> findDeck(int deckId) {
    return deckRepository.findDeck(deckId);
  }
}
