package interface_adapter.join_deck;

import use_case.join_deck.JoinDeckOutputBoundary;
import use_case.join_deck.JoinDeckOutputData;

public class JoinDeckPresenter implements JoinDeckOutputBoundary {
  private final JoinDeckViewModel viewModel;

  public JoinDeckPresenter(JoinDeckViewModel viewModel) {
    this.viewModel = viewModel;
  }

  @Override
  public void prepareSuccessView(JoinDeckOutputData outputData) {
    viewModel.setSuccess(outputData.getDeckId(), outputData.getDeckName());
  }

  @Override
  public void prepareFailView(String error) {
    viewModel.setError(error);
  }
}
