package use_case.delete_account;

/**
 * DAO interface for the user accounts, used by the delete account use case.
 */
public interface DeleteAccountUserDataAccessInterface {

  String getCurrentUsername();

  void setCurrentUsername(String username);

  boolean existsByName(String username);

  /**
   * Permanently removes the account from storage.
   */
  void deleteUser(String username);
}
