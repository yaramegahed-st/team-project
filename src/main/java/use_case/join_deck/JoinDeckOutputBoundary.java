package use_case.join_deck;

public interface JoinDeckOutputBoundary {
  void prepareSuccessView(JoinDeckOutputData outputData);

  void prepareFailView(String error);
}
