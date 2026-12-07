package use_case.delete_account;

/**
 * Output Boundary for the delete account use case.
 */
public interface DeleteAccountOutputBoundary {

  void prepareSuccessView(DeleteAccountOutputData outputData);

  void prepareFailView(String error);
}
