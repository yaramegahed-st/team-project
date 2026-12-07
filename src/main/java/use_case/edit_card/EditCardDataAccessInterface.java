package use_case.edit_card;

import entity.Card;

import java.util.Optional;

public interface EditCardDataAccessInterface {
  boolean deckExists(int deckId);

  /**
   * True if the user owns the deck, edits it, or joined it with its permission.
   */
  boolean canEditDeck(int deckId, String username);

  // if card is not found
  Optional<Card> findCard(int deckId, int cardId);

  void updateCard(int deckId, Card card, String actingUsername);
}
