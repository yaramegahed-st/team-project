package use_case.manage_permissions;

public interface ManagePermissionsOutputBoundary {
  void prepareSuccessView(ManagePermissionsOutputData outputData);

  void prepareFailView(String error);
}
