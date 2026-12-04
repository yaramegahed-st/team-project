package interface_adapter.export_deck;

import use_case.export_deck.ExportDeckOutputBoundary;
import use_case.export_deck.ExportDeckOutputData;

public class ExportDeckPresenter implements ExportDeckOutputBoundary {
    private final ExportDeckViewModel viewModel;

    public ExportDeckPresenter(ExportDeckViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @Override
    public void prepareSuccessView(ExportDeckOutputData outputData) {
        int count = outputData.getCardCount();
        viewModel.setSuccess(
                "Exported \""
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
