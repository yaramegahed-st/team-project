package use_case.delete_account;

/**
 * The Delete Account Interactor.
 */
public class DeleteAccountInteractor implements DeleteAccountInputBoundary {
  private final DeleteAccountUserDataAccessInterface userDataAccess;
  private final DeleteAccountDeckDataAccessInterface deckDataAccess;
  private final DeleteAccountOutputBoundary presenter;

  public DeleteAccountInteractor(DeleteAccountUserDataAccessInterface userDataAccess,
                                 DeleteAccountDeckDataAccessInterface deckDataAccess,
                                 DeleteAccountOutputBoundary presenter) {
    this.userDataAccess = userDataAccess;
    this.deckDataAccess = deckDataAccess;
    this.presenter = presenter;
  }

  @Override
  public void execute() {
    final String username = userDataAccess.getCurrentUsername();
    if (username == null || username.isBlank()) {
      presenter.prepareFailView("Please sign in before deleting your account.");
      return;
    }
    if (!userDataAccess.existsByName(username)) {
      presenter.prepareFailView("This account no longer exists.");
      return;
    }

    try {
      // decks first: if the account were removed first and this failed, the decks would be
      // left with an owner that no longer exists, and anyone who signs up with the same
      // username later would own them
      deckDataAccess.deleteAllDataOf(username);
      userDataAccess.deleteUser(username);
    } catch (RuntimeException exception) {
      presenter.prepareFailView("Unable to delete the account. Please try again.");
      return;
    }

    userDataAccess.setCurrentUsername(null);
    presenter.prepareSuccessView(new DeleteAccountOutputData(username));
  }
}
