package interface_adapter.delete_account;

import use_case.delete_account.DeleteAccountInputBoundary;

/**
 * The controller for the Delete Account Use Case.
 */
public class DeleteAccountController {
  private final DeleteAccountInputBoundary interactor;

  public DeleteAccountController(DeleteAccountInputBoundary interactor) {
    this.interactor = interactor;
  }

  public void execute() {
    interactor.execute();
  }
}
