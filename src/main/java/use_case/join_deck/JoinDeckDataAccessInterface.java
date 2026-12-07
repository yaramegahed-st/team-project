package use_case.join_deck;

import entity.Deck;

import java.util.List;

public interface JoinDeckDataAccessInterface {
  /**
   * The private decks whose permission is exactly this text.
   */
  List<Deck> findDecksByPermission(String permission);

  /**
   * Gives the user access to the deck (they can open, study and edit its cards).
   */
  void addMember(int deckId, String username);
}
