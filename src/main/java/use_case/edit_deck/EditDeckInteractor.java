package use_case.edit_deck;

import entity.Deck;

import java.util.Optional;

public class EditDeckInteractor implements EditDeckInputBoundary {
  private final EditDeckDataAccessInterface dataAccess;
  private final EditDeckOutputBoundary presenter;

  public EditDeckInteractor(
      EditDeckDataAccessInterface dataAccess, EditDeckOutputBoundary presenter) {
    this.dataAccess = dataAccess;
    this.presenter = presenter;
  }

  @Override
  public void execute(EditDeckInputData inputData) {
    String username = inputData.getUsername();

    if (username == null || username.isEmpty()) {
      presenter.prepareFailureView("Please login first.");
      return;
    }

    Deck deck;

    try {
      Optional<Deck> result = dataAccess.findDeck(inputData.getDeckId());

      if (result.isEmpty()) {
        presenter.prepareFailureView("Deck does not exist.");
        return;
      }

      // initialize only after finding the deck to avoid null exception
      deck = result.get();

      if (!username.equals(deck.getOwner())) {
        presenter.prepareFailureView("Only the owner can rename this deck.");
        return;
      }

      if (extracted(inputData, deck)) {
        return;
      }

      dataAccess.renameDeck(deck.getId(), deck.getName(), username);
    } catch (EditDeckException exception) {
      presenter.prepareFailureView("Unable to rename the deck. Please try again.");
      return;
    }

    presenter.prepareSuccessView(
        new EditDeckOutputData(deck.getId(), deck.getName(), deck.getOwner()));
  }

  private boolean extracted(EditDeckInputData inputData, Deck deck) {
    try {
      deck.rename(inputData.getName());
    } catch (IllegalArgumentException exception) {
      presenter.prepareFailureView(exception.getMessage());
      return true;
    }
    return false;
  }
}
