package interface_adapter.manage_permissions;

import use_case.manage_permissions.ManagePermissionsOutputBoundary;
import use_case.manage_permissions.ManagePermissionsOutputData;

import java.util.ArrayList;
import java.util.List;

public class ManagePermissionsPresenter implements ManagePermissionsOutputBoundary {
  private final ManagePermissionsViewModel viewModel;

  public ManagePermissionsPresenter(ManagePermissionsViewModel viewModel) {
    this.viewModel = viewModel;
  }

  @Override
  public void prepareSuccessView(ManagePermissionsOutputData outputData) {
    List<ManagePermissionsViewModel.RowInfo> rows = new ArrayList<>();
    for (ManagePermissionsOutputData.Row row : outputData.getRows()) {
      rows.add(
          new ManagePermissionsViewModel.RowInfo(
              row.getDeckId(),
              row.isPublic(),
              row.getRole() == ManagePermissionsOutputData.Role.OWNER,
              row.getDeckName(),
              row.getFolderName() == null ? "Home" : row.getFolderName(),
              roleLabel(row.getRole()),
              permissionLabel(row)));
    }
    viewModel.setRows(rows);
  }

  @Override
  public void prepareFailView(String error) {
    viewModel.setError(error);
  }

  private static String roleLabel(ManagePermissionsOutputData.Role role) {
    switch (role) {
      case OWNER:
        return "Owner";
      case EDITOR:
        return "Editor";
      default:
        return "Member";
    }
  }

  private static String permissionLabel(ManagePermissionsOutputData.Row row) {
    if (row.isPublic()) {
      return "Public";
    }
    return row.getPermission() == null || row.getPermission().isBlank()
        ? "Private"
        : row.getPermission();
  }
}
