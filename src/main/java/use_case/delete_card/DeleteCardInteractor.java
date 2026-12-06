package use_case.delete_card;

public class DeleteCardInteractor implements DeleteCardInputBoundary {
  private final DeleteCardDataAccessInterface dataAccess;
  private final DeleteCardOutputBoundary presenter;

  public DeleteCardInteractor(
      DeleteCardDataAccessInterface dataAccess, DeleteCardOutputBoundary presenter) {
    this.dataAccess = dataAccess;
    this.presenter = presenter;
  }

  @Override
  public void execute(DeleteCardInputData inputData) {
    String username = inputData.getUsername();
    if (username == null || username.isBlank()) {
      presenter.prepareFailView("Please sign in before deleting cards.");
      return;
    }

    if (!dataAccess.deckExists(inputData.getDeckId())) {
      presenter.prepareFailView("Deck does not exist.");
      return;
    }

    if (!dataAccess.canEditDeck(inputData.getDeckId(), username)) {
      presenter.prepareFailView("You do not have permission to edit this deck.");
      return;
    }

    if (dataAccess.findCard(inputData.getDeckId(), inputData.getCardId()).isEmpty()) {
      presenter.prepareFailView("Card does not exist in this deck.");
      return;
    }

    try {
      dataAccess.deleteCard(inputData.getDeckId(), inputData.getCardId(), username);
    } catch (DeleteCardPermissionException exception) {
      presenter.prepareFailView(exception.getMessage());
      return;
    } catch (DeleteCardException exception) {
      presenter.prepareFailView("Unable to delete card.");
      return;
    }

    presenter.prepareSuccessView(
        new DeleteCardOutputData(inputData.getDeckId(), inputData.getCardId()));
  }
}
