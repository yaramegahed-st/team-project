package use_case.manage_permissions;

import java.util.List;

public class ManagePermissionsOutputData {
  private final List<Row> rows;

  public ManagePermissionsOutputData(List<Row> rows) {
    this.rows = rows;
  }

  public List<Row> getRows() {
    return rows;
  }

  /**
   * How the signed-in user can reach a deck.
   */
  public enum Role {
    OWNER,
    EDITOR,
    MEMBER
  }

  /**
   * One deck and how the signed-in user can reach it. Plain data, no entities.
   */
  public static class Row {
    private final int deckId;
    private final String deckName;
    private final String folderName; // null = the home screen
    private final Role role;
    private final boolean isPublic;
    private final String permission; // null unless the user owns this private deck

    public Row(
        int deckId,
        String deckName,
        String folderName,
        Role role,
        boolean isPublic,
        String permission) {
      this.deckId = deckId;
      this.deckName = deckName;
      this.folderName = folderName;
      this.role = role;
      this.isPublic = isPublic;
      this.permission = permission;
    }

    public int getDeckId() {
      return deckId;
    }

    public String getDeckName() {
      return deckName;
    }

    public String getFolderName() {
      return folderName;
    }

    public Role getRole() {
      return role;
    }

    public boolean isPublic() {
      return isPublic;
    }

    public String getPermission() {
      return permission;
    }
  }
}
