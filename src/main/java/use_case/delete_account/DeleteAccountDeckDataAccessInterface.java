package use_case.delete_account;

/**
 * DAO interface for the deck data, used by the delete account use case.
 */
public interface DeleteAccountDeckDataAccessInterface {

  /**
   * Permanently removes everything that belongs to this user: the decks and folders
   * they own, and their access (editor or member) to other people's decks.
   */
  void deleteAllDataOf(String username);
}
