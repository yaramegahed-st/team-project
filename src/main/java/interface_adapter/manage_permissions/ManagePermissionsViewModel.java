package interface_adapter.manage_permissions;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;

public class ManagePermissionsViewModel {
  public static final String VIEW_NAME = "manage_permissions";
  public static final String ROWS_CHANGED = "permissionRows";

  private final PropertyChangeSupport support = new PropertyChangeSupport(this);
  private List<RowInfo> rows = new ArrayList<>();
  private String error = "";

  /**
   * One line of the list, already formatted for display.
   */
  public static class RowInfo {
    public final int deckId;
    public final boolean isPublic;
    public final boolean canChange; // true only for the deck's owner
    public final String deckName;
    public final String location; // "Home" or a folder name
    public final String role; // "Owner", "Editor" or "Member"
    public final String
        permission; // "Public", or the permission typed when the deck was created

    public RowInfo(
        int deckId,
        boolean isPublic,
        boolean canChange,
        String deckName,
        String location,
        String role,
        String permission) {
      this.deckId = deckId;
      this.isPublic = isPublic;
      this.canChange = canChange;
      this.deckName = deckName;
      this.location = location;
      this.role = role;
      this.permission = permission;
    }
  }

  public void setRows(List<RowInfo> rows) {
    this.rows = rows;
    this.error = "";
    support.firePropertyChange(ROWS_CHANGED, null, rows); // old value null so it always fires
  }

  public void setError(String error) {
    this.rows = new ArrayList<>();
    this.error = error;
    support.firePropertyChange(ROWS_CHANGED, null, rows);
  }

  public List<RowInfo> getRows() {
    return rows;
  }

  public String getError() {
    return error;
  }

  public void addPropertyChangeListener(PropertyChangeListener listener) {
    support.addPropertyChangeListener(listener);
  }
}
