package use_case.manage_permissions;

import entity.Deck;
import entity.Folder;

import java.util.List;

public interface ManagePermissionsDataAccessInterface {
  /**
   * Every deck this user owns, edits, or opened with a permission code, wherever it is stored
   * (home or any folder).
   */
  List<Deck> findDecksVisibleTo(String username);

  /**
   * The folders this user created (used to turn a deck's folder id into a folder name).
   */
  List<Folder> findFoldersByOwner(String owner);
}
