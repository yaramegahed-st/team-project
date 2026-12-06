package use_case.join_deck;

public class JoinDeckInputData {
  private final String username;
  private final String permission;

  public JoinDeckInputData(String username, String permission) {
    this.username = username;
    this.permission = permission;
  }

  /**
   * The signed-in user joining the deck (null or blank if nobody is signed in).
   */
  public String getUsername() {
    return username;
  }

  public String getPermission() {
    return permission;
  }
}
