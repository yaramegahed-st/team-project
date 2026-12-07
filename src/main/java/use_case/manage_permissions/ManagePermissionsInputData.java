package use_case.manage_permissions;

public class ManagePermissionsInputData {
  private final String username;

  public ManagePermissionsInputData(String username) {
    this.username = username;
  }

  /**
   * The signed-in user (null or blank if nobody is signed in).
   */
  public String getUsername() {
    return username;
  }
}
