package interface_adapter.import_deck;

import use_case.import_deck.ImportDeckOutputBoundary;
import use_case.import_deck.ImportDeckOutputData;

public class ImportDeckPresenter implements ImportDeckOutputBoundary {
  private final ImportDeckViewModel viewModel;

  public ImportDeckPresenter(ImportDeckViewModel viewModel) {
    this.viewModel = viewModel;
  }

  @Override
  public void prepareSuccessView(ImportDeckOutputData outputData) {
    int count = outputData.getCardCount();
    viewModel.setSuccess(
        "Imported \""
            + outputData.getDeckName()
            + "\" ("
            + count
            + (count == 1 ? " card" : " cards")
            + ") to:\n"
            + outputData.getFilePath());
  }

  @Override
  public void prepareFailView(String error) {
    viewModel.setError(error);
  }
}
