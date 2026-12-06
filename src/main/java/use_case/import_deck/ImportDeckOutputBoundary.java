package use_case.import_deck;

public interface ImportDeckOutputBoundary {
  void prepareSuccessView(ImportDeckOutputData outputData);

  void prepareFailView(String error);
}
