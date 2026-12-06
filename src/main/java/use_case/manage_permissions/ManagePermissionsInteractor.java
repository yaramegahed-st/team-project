package use_case.manage_permissions;

import entity.AccessRole;
import entity.Deck;
import entity.Folder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds the "Manage permissions" list: every deck the signed-in user can reach, whether it sits on
 * the home screen or inside one of their folders, with their role and the deck's permission.
 */
public class ManagePermissionsInteractor implements ManagePermissionsInputBoundary {
  private final ManagePermissionsDataAccessInterface dataAccess;
  private final ManagePermissionsOutputBoundary presenter;

  public ManagePermissionsInteractor(
      ManagePermissionsDataAccessInterface dataAccess,
      ManagePermissionsOutputBoundary presenter) {
    this.dataAccess = dataAccess;
    this.presenter = presenter;
  }

  @Override
  public void execute(ManagePermissionsInputData inputData) {
    String username = inputData.getUsername();
    if (username == null || username.isBlank()) {
      presenter.prepareFailView("Please sign in to manage permissions.");
      return;
    }

    // Only the user's own folders are shown by name; a deck that sits in someone else's folder
    // appears on this user's home screen, so it is listed as "Home".
    Map<Integer, String> folderNames = new HashMap<>();
    for (Folder folder : dataAccess.findFoldersByOwner(username)) {
      folderNames.put(folder.getId(), folder.getName());
    }

    List<ManagePermissionsOutputData.Row> rows = new ArrayList<>();
    for (Deck deck : dataAccess.findDecksVisibleTo(username)) {
      AccessRole role = roleOf(deck, username);
      // the code is the owner's to see and share; editors and members never see it here
      String permission =
          (role == AccessRole.OWNER && !deck.isPublic()) ? deck.getPermission() : null;
      String folderName =
          deck.getFolderId() == null ? null : folderNames.get(deck.getFolderId());
      rows.add(
          new ManagePermissionsOutputData.Row(
              deck.getId(),
              deck.getName(),
              folderName,
              toOutputRole(role),
              deck.isPublic(),
              permission));
    }

    rows.sort(
        Comparator.comparing(
                (ManagePermissionsOutputData.Row r) ->
                    r.getFolderName() != null) // home decks first
            .thenComparing(
                r ->
                    r.getFolderName() == null
                        ? ""
                        : r.getFolderName().toLowerCase())
            .thenComparing(r -> r.getDeckName().toLowerCase()));

    presenter.prepareSuccessView(new ManagePermissionsOutputData(rows));
  }

  private static ManagePermissionsOutputData.Role toOutputRole(AccessRole role) {
    switch (role) {
      case OWNER:
        return ManagePermissionsOutputData.Role.OWNER;
      case EDITOR:
        return ManagePermissionsOutputData.Role.EDITOR;
      default:
        return ManagePermissionsOutputData.Role.MEMBER;
    }
  }

  private static AccessRole roleOf(Deck deck, String username) {
    if (username.equals(deck.getOwner())) {
      return AccessRole.OWNER;
    }
    if (deck.getEditors().contains(username)) {
      return AccessRole.EDITOR;
    }
    return AccessRole.MEMBER;
  }
}
