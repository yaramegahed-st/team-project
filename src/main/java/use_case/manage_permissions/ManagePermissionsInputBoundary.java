package use_case.manage_permissions;

public interface ManagePermissionsInputBoundary {
  /**
   * Lists the signed-in user's decks (including those inside folders) with their permissions.
   */
  void execute(ManagePermissionsInputData inputData);
}
