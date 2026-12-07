package use_case.delete_account;

/**
 * Input Boundary for the delete account use case.
 */
public interface DeleteAccountInputBoundary {

  /**
   * Permanently deletes the account of the signed-in user, along with the
   * decks and folders that user owns. Afterward nobody is signed in.
   */
  void execute();
}
