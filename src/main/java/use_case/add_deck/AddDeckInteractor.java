package use_case.add_deck;

import entity.Deck;

public class AddDeckInteractor implements AddDeckInputBoundary {
  private final AddDeckDataAccessInterface dataAccess;
  private final AddDeckOutputBoundary presenter;

  public AddDeckInteractor(
      AddDeckDataAccessInterface dataAccess, AddDeckOutputBoundary presenter) {
    this.dataAccess = dataAccess;
    this.presenter = presenter;
  }

  @Override
  public void execute(AddDeckInputData inputData) {
    String owner = inputData.getUsername();

    if (owner == null || owner.isEmpty()) {
      presenter.prepareFailureView("Please sign in before creating a deck.");
      return;
    }

    // save our new deck if valid
    Deck deck;

    try {
      int deckId = dataAccess.generateDeckId();

      // notify presenter new deck was un successful
      deck = getDeck(inputData, deckId, owner);
      if (deck == null) {
        return;
      }

      dataAccess.saveDeck(deck);
    } catch (AddDeckDataAccessInterfaceException exception) {
      presenter.prepareFailureView("Unable to save deck, please try again later.");
      return;
    }
    // notify presenter new deck was updated

    presenter.prepareSuccessView(
        new AddDeckOutputData(deck.getId(), deck.getName(), deck.getOwner()));
  }

  private Deck getDeck(AddDeckInputData inputData, int deckId, String owner) {
    Deck deck;
    try {
      deck = new Deck(deckId, inputData.getDeckName(), owner);
    } catch (IllegalArgumentException exception) {
      presenter.prepareFailureView("Error creating deck: " + exception.getMessage());
      return null;
    }
    return deck;
  }
}
