package interface_adapter.add_card;

import java.util.function.Supplier;

import use_case.add_card.AddCardInputBoundary;
import use_case.add_card.AddCardInputData;

public class AddCardController {
  private final AddCardInputBoundary interactor;
  private final Supplier<String> currentUsername;

  public AddCardController(AddCardInputBoundary interactor, Supplier<String> currentUsername) {
    this.interactor = interactor;
    this.currentUsername = currentUsername;
  }

  public void execute(int deckId, String title, String question, String answer) {
    interactor.execute(
        new AddCardInputData(currentUsername.get(), deckId, title, question, answer));
  }
}
