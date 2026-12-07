package use_case.delete_card;

public interface DeleteCardOutputBoundary {
  void prepareSuccessView(DeleteCardOutputData outputData);

  void prepareFailView(String error);
}
