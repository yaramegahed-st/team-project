package interface_adapter.add_deck;

import java.util.function.Supplier;

import use_case.add_deck.AddDeckInputBoundary;
import use_case.add_deck.AddDeckInputData;

public class AddDeckController {
  private final AddDeckInputBoundary interactor;
  private final Supplier<String> currentUsername;

  public AddDeckController(AddDeckInputBoundary interactor, Supplier<String> currentUsername) {
    this.interactor = interactor;
    this.currentUsername = currentUsername;
  }

  public void execute(String name) {
    interactor.execute(new AddDeckInputData(currentUsername.get(), name));
  }
}
