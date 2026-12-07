package interface_adapter.delete_card;

import use_case.delete_card.DeleteCardOutputBoundary;
import use_case.delete_card.DeleteCardOutputData;

public class DeleteCardPresenter implements DeleteCardOutputBoundary {
  private final DeleteCardViewModel viewModel;

  public DeleteCardPresenter(DeleteCardViewModel viewModel) {
    this.viewModel = viewModel;
  }

  @Override
  public void prepareSuccessView(DeleteCardOutputData outputData) {
    viewModel.setSuccess(outputData.getDeckId(), outputData.getCardId(), "Card deleted.");
  }

  @Override
  public void prepareFailView(String error) {
    viewModel.setError(error);
  }
}
