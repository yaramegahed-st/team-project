package interface_adapter.edit_deck;

import java.util.function.Supplier;

import use_case.edit_deck.EditDeckInputBoundary;
import use_case.edit_deck.EditDeckInputData;

public class EditDeckController {
  private final EditDeckInputBoundary interactor;
  private final Supplier<String> currentUsername;

  public EditDeckController(EditDeckInputBoundary interactor, Supplier<String> currentUsername) {
    this.interactor = interactor;
    this.currentUsername = currentUsername;
  }

  public void execute(int deckId, String name) {
    interactor.execute(new EditDeckInputData(currentUsername.get(), deckId, name));
  }
}
