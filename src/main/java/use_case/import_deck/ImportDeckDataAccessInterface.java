package use_case.import_deck;

import entity.Deck;

public interface ImportDeckDataAccessInterface {

  int generateDeckId();

  int generateCardId();

  void saveDeck(Deck deck);
}
