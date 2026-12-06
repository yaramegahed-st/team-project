package use_case.delete_card;

import entity.Card;

import java.util.Optional;

public interface DeleteCardDataAccessInterface {
  boolean deckExists(int deckId);

  /**
   * True if the user owns the deck, edits it, or joined it with its permission.
   */
  boolean canEditDeck(int deckId, String username);

  Optional<Card> findCard(int deckId, int cardId);

  /**
   * Permanently removes the card from the deck.
   */
  void deleteCard(int deckId, int cardId, String actingUsername);
}
