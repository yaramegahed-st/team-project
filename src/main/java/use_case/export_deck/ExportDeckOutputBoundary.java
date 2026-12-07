package use_case.export_deck;

public interface ExportDeckOutputBoundary {
  void prepareSuccessView(ExportDeckOutputData outputData);

  void prepareFailView(String error);
}
