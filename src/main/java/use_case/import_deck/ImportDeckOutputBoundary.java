package use_case.import_deck;

public interface ExportDeckOutputBoundary {
  void prepareSuccessView(ExportDeckOutputData outputData);

  void prepareFailView(String error);
}
