package use_case.delete_account;

/**
 * Output Data for the delete account use case.
 */
public class DeleteAccountOutputData {
  private final String username;

  public DeleteAccountOutputData(String username) {
    this.username = username;
  }

  public String getUsername() {
    return username;
  }
}
