package interface_adapter.delete_account;

import interface_adapter.ViewManagerModel;
import interface_adapter.logged_in.LoggedInState;
import interface_adapter.logged_in.LoggedInViewModel;
import interface_adapter.login.LoginState;
import interface_adapter.login.LoginViewModel;
import use_case.delete_account.DeleteAccountOutputBoundary;
import use_case.delete_account.DeleteAccountOutputData;

/**
 * The Presenter for the Delete Account Use Case.
 */
public class DeleteAccountPresenter implements DeleteAccountOutputBoundary {
  private final ViewManagerModel viewManagerModel;
  private final LoggedInViewModel loggedInViewModel;
  private final LoginViewModel loginViewModel;
  private final DeleteAccountViewModel deleteAccountViewModel;

  public DeleteAccountPresenter(
      ViewManagerModel viewManagerModel,
      LoggedInViewModel loggedInViewModel,
      LoginViewModel loginViewModel,
      DeleteAccountViewModel deleteAccountViewModel) {
    this.viewManagerModel = viewManagerModel;
    this.loggedInViewModel = loggedInViewModel;
    this.loginViewModel = loginViewModel;
    this.deleteAccountViewModel = deleteAccountViewModel;
  }

  @Override
  public void prepareSuccessView(DeleteAccountOutputData outputData) {
    // nobody is signed in anymore: this also clears the home screen
    final LoggedInState loggedInState = loggedInViewModel.getState();
    loggedInState.setUsername("");
    loggedInViewModel.notifyStateChanged();

    // the login form starts empty (the account it would have filled in no longer exists)
    final LoginState loginState = loginViewModel.getState();
    loginState.setUsername("");
    loginState.setPassword("");
    loginViewModel.notifyStateChanged();

    viewManagerModel.setState(LoginViewModel.VIEW_NAME);
    viewManagerModel.notifyViewChanged();

    deleteAccountViewModel.setSuccess(
        "The account \"" + outputData.getUsername() + "\" was deleted.");
  }

  @Override
  public void prepareFailView(String error) {
    deleteAccountViewModel.setError(error);
  }
}
