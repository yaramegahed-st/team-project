package interface_adapter.delete_card;

import java.util.function.Supplier;

import use_case.delete_card.DeleteCardInputBoundary;
import use_case.delete_card.DeleteCardInputData;

public class DeleteCardController {
  private final DeleteCardInputBoundary interactor;
  private final Supplier<String> currentUsername;

  public DeleteCardController(
      DeleteCardInputBoundary interactor, Supplier<String> currentUsername) {
    this.interactor = interactor;
    this.currentUsername = currentUsername;
  }

  public void execute(int deckId, int cardId) {
    interactor.execute(new DeleteCardInputData(currentUsername.get(), deckId, cardId));
  }
}
