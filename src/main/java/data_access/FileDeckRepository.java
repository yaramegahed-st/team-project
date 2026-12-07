package data_access;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import entity.Card;
import entity.Deck;
import entity.Folder;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import use_case.add_card.AddCardDataAccessInterface;
import use_case.add_card.AddCardPermissionException;
import use_case.add_deck.AddDeckDataAccessInterface;
import use_case.add_deck.AddDeckDataAccessInterfaceException;
import use_case.delete_account.DeleteAccountDeckDataAccessInterface;
import use_case.delete_card.DeleteCardDataAccessInterface;
import use_case.delete_card.DeleteCardException;
import use_case.delete_card.DeleteCardPermissionException;
import use_case.edit_card.EditCardDataAccessInterface;
import use_case.edit_card.EditCardException;
import use_case.edit_card.EditCardPermissionException;
import use_case.edit_deck.EditDeckDataAccessInterface;
import use_case.edit_deck.EditDeckException;
import use_case.export_deck.ExportDeckDataAccessInterface;
import use_case.import_deck.ImportDeckDataAccessInterface;
import use_case.join_deck.JoinDeckDataAccessInterface;
import use_case.manage_permissions.ManagePermissionsDataAccessInterface;

/**
 * DAO for deck repository data implemented using a File to persist the data.
 */
public class FileDeckRepository
    implements AddCardDataAccessInterface,
    EditCardDataAccessInterface,
    DeleteCardDataAccessInterface,
    ExportDeckDataAccessInterface,
    ImportDeckDataAccessInterface,
    AddDeckDataAccessInterface,
    EditDeckDataAccessInterface,
    JoinDeckDataAccessInterface,
    DeleteAccountDeckDataAccessInterface,
    ManagePermissionsDataAccessInterface {

  static final String PERMISSION_TAKEN =
      "That permission is already used by another deck. Choose a different one.";

  private static final String NO_EDIT_PERMISSION =
      "You do not have permission to edit this deck.";

  private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
  private final File jsonFile;
  private final Map<Integer, Deck> inmemoryDecks = new HashMap<>();
  private final Map<Integer, Folder> inmemoryFolders = new HashMap<>();

  private int nextCardId = 1;
  private int nextDeckId = 1;
  private int nextFolderId = 1;

  /**
   * Opens (or creates) the repository stored in the JSON file at this path.
   *
   * @param jsonPath where the decks and folders are saved
   */
  public FileDeckRepository(String jsonPath) {
    jsonFile = new File(jsonPath);

    if (jsonFile.length() == 0) {
      save();
    } else {
      load();
    }
  }

  // ----- loading and saving -----

  private void load() {
    try (Reader reader =
             new InputStreamReader(new FileInputStream(jsonFile), StandardCharsets.UTF_8)) {
      final DeckStoreDto root = gson.fromJson(reader, DeckStoreDto.class);
      if (root != null && root.decks != null) {
        for (DeckDto deckDto : root.decks) {
          final Deck deck = toDeck(deckDto);
          if (inmemoryDecks.putIfAbsent(deck.getId(), deck) != null) {
            throw new IllegalArgumentException("Duplicate deck id " + deck.getId());
          }
          for (Card card : deck.getCards()) {
            nextCardId = Math.max(nextCardId, card.getId() + 1);
          }
          nextDeckId = Math.max(nextDeckId, deck.getId() + 1);
        }
      }
      if (root != null && root.folders != null) {
        for (FolderDto folderDto : root.folders) {
          inmemoryFolders.put(
              folderDto.folderId,
              new Folder(folderDto.folderId, folderDto.owner, folderDto.name));
          nextFolderId = Math.max(nextFolderId, folderDto.folderId + 1);
        }
      }
    } catch (IOException ex) {
      throw new RuntimeException(ex);
    }
  }

  // recreates a deck from its stored Dto
  private Deck toDeck(DeckDto deckDto) {
    final Deck deck = new Deck(deckDto.deckId, deckDto.deckName, deckDto.owner);

    deck.setAccess(deckDto.isPublic, deckDto.permission);
    deck.setFolderId(deckDto.folderId);

    if (deckDto.editors != null) {
      for (String username : deckDto.editors) {
        deck.addEditors(username);
      }
    }
    if (deckDto.members != null) {
      for (String username : deckDto.members) {
        deck.addMember(username);
      }
    }
    if (deckDto.cards != null) {
      for (CardDto cardDto : deckDto.cards) {
        deck.add_card(new Card(cardDto.id, cardDto.title, cardDto.question, cardDto.answer));
      }
    }
    return deck;
  }

  private void save() {
    try (Writer writer =
             new OutputStreamWriter(new FileOutputStream(jsonFile), StandardCharsets.UTF_8)) {

      final ArrayList<DeckDto> deckStore = new ArrayList<>();
      for (Deck deck : inmemoryDecks.values()) {
        deckStore.add(toDeckDto(deck));
      }

      final ArrayList<FolderDto> folderStore = new ArrayList<>();
      for (Folder folder : inmemoryFolders.values()) {
        folderStore.add(new FolderDto(folder.getId(), folder.getOwner(), folder.getName()));
      }

      gson.toJson(new DeckStoreDto(deckStore, folderStore), writer);
    } catch (IOException ex) {
      throw new RuntimeException(ex);
    }
  }

  // creates the Dto that is stored for one deck
  private static DeckDto toDeckDto(Deck deck) {
    final ArrayList<CardDto> cardDtos = new ArrayList<>();
    for (Card card : deck.getCards()) {
      cardDtos.add(
          new CardDto(card.getId(), card.getTitle(), card.getQuestion(), card.getAnswer()));
    }

    return new DeckDto(
        deck.getId(),
        deck.getName(),
        deck.getOwner(),
        new ArrayList<>(deck.getEditors()),
        cardDtos,
        deck.isPublic(),
        deck.getPermission(),
        deck.getFolderId(),
        new ArrayList<>(deck.getMembers()));
  }

  // ----- Gson helper classes -----

  // the entire repository
  private static class DeckStoreDto {
    private ArrayList<DeckDto> decks;
    private ArrayList<FolderDto> folders;

    DeckStoreDto(ArrayList<DeckDto> decks, ArrayList<FolderDto> folders) {
      this.decks = decks;
      this.folders = folders;
    }
  }

  // one home-screen folder
  private static class FolderDto {
    private int folderId;
    private String owner;
    private String name;

    FolderDto(int folderId, String owner, String name) {
      this.folderId = folderId;
      this.owner = owner;
      this.name = name;
    }
  }

  // one deck
  private static class DeckDto {
    private int deckId;
    private String deckName;
    private String owner;
    private ArrayList<String> editors;
    private ArrayList<CardDto> cards;
    private boolean isPublic;
    private String permission;
    private Integer folderId; // null = home screen
    private ArrayList<String> members; // users who accessed the deck with its permission

    DeckDto(
        int deckId,
        String deckName,
        String owner,
        ArrayList<String> editors,
        ArrayList<CardDto> cards,
        boolean isPublic,
        String permission,
        Integer folderId,
        ArrayList<String> members) {
      this.deckId = deckId;
      this.deckName = deckName;
      this.owner = owner;
      this.editors = editors;
      this.cards = cards;
      this.isPublic = isPublic;
      this.permission = permission;
      this.folderId = folderId;
      this.members = members;
    }
  }

  // one card
  private static class CardDto {
    private int id;
    private String title;
    private String question;
    private String answer;

    CardDto(int id, String title, String question, String answer) {
      this.id = id;
      this.title = title;
      this.question = question;
      this.answer = answer;
    }
  }

  // ----- decks: add, import, find, rename -----

  @Override
  public boolean deckExists(int deckId) {
    return inmemoryDecks.containsKey(deckId);
  }

  @Override
  public int generateDeckId() {
    return nextDeckId++;
  }

  @Override
  public void saveDeck(Deck deck) {
    if (inmemoryDecks.containsKey(deck.getId())) {
      throw new AddDeckDataAccessInterfaceException("id " + deck.getId() + " already exists");
    }
    inmemoryDecks.put(deck.getId(), deck);

    save();
  }

  /**
   * Lets another user edit a deck. Only the owner may.
   *
   * @param deckId the deck
   * @param editorUsername the user who gets editing access
   * @param actingUsername the user making the change
   */
  public void grantEditor(int deckId, String editorUsername, String actingUsername) {
    final Deck deck = inmemoryDecks.get(deckId);

    if (deck == null) {
      throw new IllegalArgumentException("Deck does not exist.");
    }
    if (actingUsername == null || !actingUsername.equals(deck.getOwner())) {
      throw new DeckPermissionException("Only the owner can grant editing access.");
    }
    if (editorUsername == null || editorUsername.isBlank()) {
      throw new IllegalArgumentException("Editor username cannot be blank.");
    }

    // The owner already has access. Repeated grants are harmless.
    if (editorUsername.equals(deck.getOwner()) || deck.getEditors().contains(editorUsername)) {
      return;
    }

    deck.addEditors(editorUsername);

    try {
      save();
    } catch (RuntimeException exception) {
      // Undo this change in memory if saving fails.
      deck.getEditors().remove(editorUsername);
      throw exception;
    }
  }

  @Override
  public Optional<Deck> findDeck(int deckId) {
    final Deck stored = inmemoryDecks.get(deckId);

    if (stored == null) {
      return Optional.empty();
    }

    final Deck snapshot = new Deck(stored.getId(), stored.getName(), stored.getOwner());

    for (Card card : stored.getCards()) {
      snapshot.add_card(
          new Card(card.getId(), card.getTitle(), card.getQuestion(), card.getAnswer()));
    }

    snapshot.getEditors().addAll(stored.getEditors());
    snapshot.getMembers().addAll(stored.getMembers());
    snapshot.setAccess(stored.isPublic(), stored.getPermission());
    snapshot.setFolderId(stored.getFolderId());

    return Optional.of(snapshot);
  }

  @Override
  public List<Deck> findDecksVisibleTo(String username) {
    final List<Deck> result = new ArrayList<>();
    if (username == null || username.isBlank()) {
      return result;
    }
    for (Deck deck : findAllDecks()) {
      if (username.equals(deck.getOwner())
          || deck.getEditors().contains(username)
          || deck.getMembers().contains(username)) {
        findDeck(deck.getId()).ifPresent(result::add); // snapshot copy
      }
    }
    return result;
  }

  @Override
  public void renameDeck(int deckId, String name, String actingUsername) {
    final Deck stored = inmemoryDecks.get(deckId);

    if (stored == null) {
      throw new EditDeckException("Deck no longer exists.");
    }

    // only the owner can rename a deck.
    if (!stored.getOwner().equals(actingUsername)) {
      throw new EditDeckException("User is no longer allowed to rename this deck.");
    }

    stored.rename(name);
    save();
  }

  // ----- listing, access and folders (used by the home screen) -----

  /**
   * Every stored deck, ordered by id.
   *
   * @return all decks
   */
  public List<Deck> findAllDecks() {
    final List<Deck> all = new ArrayList<>(inmemoryDecks.values());
    all.sort(Comparator.comparingInt(Deck::getId));
    return all;
  }

  /**
   * Saves whether a deck is public, and the permission code if it is private.
   *
   * @param deckId the deck
   * @param isPublic true if the deck is public
   * @param permission the permission code of a private deck
   */
  public void setAccess(int deckId, boolean isPublic, String permission) {
    final Deck stored = inmemoryDecks.get(deckId);
    if (stored == null) {
      throw new IllegalArgumentException("Deck with id " + deckId + " does not exist");
    }
    stored.setAccess(isPublic, permission);
    save();
  }

  /**
   * Changes a deck's access (public, or private with a permission code). Only the owner may.
   *
   * @param deckId the deck
   * @param isPublic true if the deck becomes public
   * @param permission the permission code of a private deck
   * @param actingUsername the user making the change
   */
  public void changeAccess(
      int deckId, boolean isPublic, String permission, String actingUsername) {
    final Deck stored = inmemoryDecks.get(deckId);
    if (stored == null) {
      throw new IllegalArgumentException("This deck no longer exists.");
    }
    if (actingUsername == null || !actingUsername.equals(stored.getOwner())) {
      throw new DeckPermissionException("Only the owner can change who can access this deck.");
    }
    if (!isPublic && permissionInUse(permission, deckId)) {
      throw new IllegalArgumentException(PERMISSION_TAKEN);
    }
    stored.setAccess(isPublic, permission);
    save();
  }

  /**
   * True if a private deck other than exceptDeckId (may be null) already uses this permission.
   *
   * @param permission the permission code to look for
   * @param exceptDeckId a deck to ignore, or null
   * @return whether another private deck already uses the code
   */
  public boolean permissionInUse(String permission, Integer exceptDeckId) {
    if (permission == null || permission.isBlank()) {
      return false;
    }
    for (Deck deck : inmemoryDecks.values()) {
      if (!deck.isPublic()
          && permission.equals(deck.getPermission())
          && (exceptDeckId == null || deck.getId() != exceptDeckId)) {
        return true;
      }
    }
    return false;
  }

  @Override
  public List<Deck> findDecksByPermission(String permission) {
    final List<Deck> matches = new ArrayList<>();
    if (permission == null || permission.isBlank()) {
      return matches;
    }
    for (Deck deck : inmemoryDecks.values()) {
      if (!deck.isPublic() && permission.equals(deck.getPermission())) {
        findDeck(deck.getId()).ifPresent(matches::add);
      }
    }
    return matches;
  }

  @Override
  public void addMember(int deckId, String username) {
    final Deck stored = inmemoryDecks.get(deckId);
    if (stored == null) {
      throw new IllegalArgumentException("Deck with id " + deckId + " does not exist");
    }
    if (username == null || username.isBlank()) {
      throw new IllegalArgumentException("A username is required");
    }
    if (!stored.getMembers().contains(username)) {
      stored.addMember(username);
      save();
    }
  }

  /**
   * Saves which folder a deck is in (null = the home screen).
   *
   * @param deckId the deck
   * @param folderId the folder, or null for the home screen
   */
  public void setDeckFolder(int deckId, Integer folderId) {
    final Deck stored = inmemoryDecks.get(deckId);
    if (stored == null) {
      throw new IllegalArgumentException("Deck with id " + deckId + " does not exist");
    }
    if (folderId != null && !inmemoryFolders.containsKey(folderId)) {
      throw new IllegalArgumentException("Folder with id " + folderId + " does not exist");
    }
    stored.setFolderId(folderId);
    save();
  }

  /**
   * Creates and saves a new folder for this user.
   *
   * @param owner the folder's owner
   * @param name the folder's name
   * @return the new folder
   */
  public Folder createFolder(String owner, String name) {
    final Folder folder = new Folder(nextFolderId++, owner, name);
    inmemoryFolders.put(folder.getId(), folder);
    save();
    return folder;
  }

  /**
   * Permanently deletes a deck. Only its owner may. A deck that is already gone is ignored.
   *
   * @param deckId the deck
   * @param actingUsername the user deleting it
   */
  public void deleteDeck(int deckId, String actingUsername) {
    final Deck stored = inmemoryDecks.get(deckId);
    if (stored == null) {
      return;
    }
    if (actingUsername != null && actingUsername.equals(stored.getOwner())) {
      inmemoryDecks.remove(deckId);
      save();
      return;
    }
    // someone who opened the deck with its permission just removes it from their own list
    if (actingUsername != null && stored.getMembers().remove(actingUsername)) {
      save();
      return;
    }
    throw new DeckPermissionException("Only the owner can delete this deck.");
  }

  /**
   * Permanently deletes a folder and every deck inside it. Only the folder's owner may.
   *
   * @param folderId the folder
   * @param actingUsername the user deleting it
   */
  public void deleteFolder(int folderId, String actingUsername) {
    final Folder folder = inmemoryFolders.get(folderId);
    if (folder == null) {
      return;
    }
    if (actingUsername == null || !actingUsername.equals(folder.getOwner())) {
      throw new DeckPermissionException("Only the owner can delete this folder.");
    }
    inmemoryDecks.values().removeIf(deck -> Integer.valueOf(folderId).equals(deck.getFolderId()));
    inmemoryFolders.remove(folderId);
    save();
  }

  @Override
  public List<Folder> findFoldersByOwner(String owner) {
    final List<Folder> mine = new ArrayList<>();
    for (Folder folder : inmemoryFolders.values()) {
      if (folder.getOwner() != null && folder.getOwner().equals(owner)) {
        mine.add(folder);
      }
    }
    mine.sort(Comparator.comparingInt(Folder::getId));
    return mine;
  }

  // ----- cards -----

  // Who may add, edit, delete and export cards (part of several data access interfaces).
  @Override
  public boolean canEditDeck(int deckId, String username) {
    if (username == null || username.isBlank()) {
      return false;
    }

    final Deck deck = inmemoryDecks.get(deckId);
    if (deck == null) {
      return false;
    }
    if (username.equals(deck.getOwner())) {
      return true;
    }

    // editors and people who opened the deck with its permission code can edit cards
    return deck.getEditors().contains(username) || deck.getMembers().contains(username);
  }

  @Override
  public int generateCardId() {
    return nextCardId++;
  }

  @Override
  public void saveCard(int deckId, Card card, String actingUsername) {
    if (!canEditDeck(deckId, actingUsername)) {
      throw new AddCardPermissionException(NO_EDIT_PERMISSION);
    }
    final Deck deck = inmemoryDecks.get(deckId);

    if (deck == null) {
      throw new IllegalArgumentException("Deck with id " + deckId + " does not exist");
    }

    for (Deck existingDeck : inmemoryDecks.values()) {
      for (Card existingCard : existingDeck.getCards()) {
        if (existingCard.getId() == card.getId()) {
          throw new IllegalArgumentException("Duplicate card id " + card.getId());
        }
      }
    }

    deck.add_card(card);

    save();
  }

  @Override
  public void updateCard(int deckId, Card updatedCard, String actingUsername) {
    if (!canEditDeck(deckId, actingUsername)) {
      throw new EditCardPermissionException(NO_EDIT_PERMISSION);
    }
    final Deck deck = inmemoryDecks.get(deckId);

    if (deck == null) {
      throw new EditCardException("Deck with id " + deckId + " not found");
    }

    for (Card existingCard : deck.getCards()) {
      if (existingCard.getId() == updatedCard.getId()) {
        existingCard.updateContent(
            updatedCard.getTitle(), updatedCard.getQuestion(), updatedCard.getAnswer());
        save();
        return;
      }
    }
    throw new EditCardException("Card with id " + updatedCard.getId() + " not found in deck");
  }

  @Override
  public Optional<Card> findCard(int deckId, int cardId) {
    final Deck deck = inmemoryDecks.get(deckId);

    if (deck == null) {
      return Optional.empty();
    }

    for (Card card : deck.getCards()) {
      if (card.getId() == cardId) {
        return Optional.of(
            new Card(card.getId(), card.getTitle(), card.getQuestion(), card.getAnswer()));
      }
    }

    return Optional.empty();
  }

  @Override
  public void deleteCard(int deckId, int cardId, String actingUsername) {
    if (!canEditDeck(deckId, actingUsername)) {
      throw new DeleteCardPermissionException(NO_EDIT_PERMISSION);
    }
    final Deck deck = inmemoryDecks.get(deckId);

    if (deck == null) {
      throw new DeleteCardException("Deck with id " + deckId + " not found");
    }

    final boolean removed = deck.getCards().removeIf(card -> card.getId() == cardId);
    if (!removed) {
      throw new DeleteCardException("Card with id " + cardId + " not found in deck");
    }

    save();
  }

  // ----- accounts -----

  @Override
  public void deleteAllDataOf(String username) {
    if (username == null || username.isBlank()) {
      return;
    }
    inmemoryDecks.values().removeIf(deck -> username.equals(deck.getOwner()));

    final Set<Integer> removedFolderIds = new HashSet<>();
    for (Folder folder : new ArrayList<>(inmemoryFolders.values())) {
      if (username.equals(folder.getOwner())) {
        removedFolderIds.add(folder.getId());
        inmemoryFolders.remove(folder.getId());
      }
    }
    for (Deck deck : inmemoryDecks.values()) {
      deck.getEditors().remove(username);
      deck.getMembers().remove(username);
      if (deck.getFolderId() != null && removedFolderIds.contains(deck.getFolderId())) {
        deck.setFolderId(null);
      }
    }
    save();
  }
}
