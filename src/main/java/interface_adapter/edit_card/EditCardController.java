package interface_adapter.edit_card;

import java.util.function.Supplier;

import use_case.edit_card.EditCardInputBoundary;
import use_case.edit_card.EditCardInputData;

public class EditCardController {
  private final EditCardInputBoundary interactor;
  private final Supplier<String> currentUsername;

  public EditCardController(EditCardInputBoundary interactor, Supplier<String> currentUsername) {
    this.interactor = interactor;
    this.currentUsername = currentUsername;
  }

  public void execute(int deckId, int cardId, String title, String question, String answer) {
    interactor.execute(
        new EditCardInputData(currentUsername.get(), deckId, cardId, title, question, answer));
  }
}
