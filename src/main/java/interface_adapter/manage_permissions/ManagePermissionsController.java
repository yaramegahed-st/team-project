package interface_adapter.manage_permissions;

import java.util.function.Supplier;

import use_case.manage_permissions.ManagePermissionsInputBoundary;
import use_case.manage_permissions.ManagePermissionsInputData;

public class ManagePermissionsController {
  private final ManagePermissionsInputBoundary interactor;
  private final Supplier<String> currentUsername;

  public ManagePermissionsController(
      ManagePermissionsInputBoundary interactor, Supplier<String> currentUsername) {
    this.interactor = interactor;
    this.currentUsername = currentUsername;
  }

  public void execute() {
    interactor.execute(new ManagePermissionsInputData(currentUsername.get()));
  }
}
