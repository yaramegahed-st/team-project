package use_case.add_card;

import entity.Card;

public interface AddCardDataAccessInterface {

  /**
   * Checks whether a deck exists.
   *
   * @param deckId the ID of the deck to look for
   * @return true if the deck exists, false otherwise
   */
  boolean deckExists(int deckId);

  /**
   * Checks whether a user may add, edit and delete cards in a deck.
   *
   * @param deckId   the ID of the deck
   * @param username the user asking
   * @return true if the user owns the deck, edits it, or joined it with its permission
   */
  boolean canEditDeck(int deckId, String username);

  /**
   * Creates a new, unused card ID.
   *
   * @return an ID that no other card has
   */
  int generateCardId();

  /**
   * Saves the card to the database.
   *
   * @param deckId         the ID of the deck to which the card belongs
   * @param card           the card to be saved
   * @param actingUsername the user adding the card; must have permission to edit the deck
   * @throws AddCardPermissionException if the user may not edit the deck
   */
  void saveCard(int deckId, Card card, String actingUsername);
}
