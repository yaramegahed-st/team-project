package data_access;

import entity.Card;
import entity.Deck;
import entity.Folder;

import use_case.add_card.AddCardDataAccessInterface;
import use_case.add_deck.AddDeckDataAccessInterfaceException;
import use_case.edit_card.EditCardDataAccessInterface;
import use_case.edit_card.EditCardDataAccessException;
import use_case.delete_card.DeleteCardDataAccessException;
import use_case.delete_card.DeleteCardDataAccessInterface;
import use_case.export_deck.ExportDeckDataAccessInterface;
import use_case.grant_editor.GrantEditorDataAccessInterface;

import use_case.add_deck.AddDeckDataAccessInterface;
import use_case.edit_deck.EditDeckDataAccessException;
import use_case.edit_deck.EditDeckDataAccessInterface;
import use_case.access_deck.DeckPermissionAccess;
import use_case.access_deck.AccessDeckDataAccessInterface;
import use_case.access_deck.DeckPermissionException;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.*;
import java.util.*;

/** DAO for deck repository data implemented using a File to persist the data. */
public class FileDeckRepository
        implements AddCardDataAccessInterface,
                EditCardDataAccessInterface,
                DeleteCardDataAccessInterface,
                ExportDeckDataAccessInterface,
                AddDeckDataAccessInterface,
                EditDeckDataAccessInterface,
                AccessDeckDataAccessInterface,
                DeckPermissionAccess {
    private final File jsonFile;
    private final Map<Integer, Deck> inmemoryDecks = new HashMap<>();
    private final Map<Integer, Folder> inmemoryFolders = new HashMap<>();

    private int nextCardId = 1;
    private int nextDeckId = 1;
    private int nextFolderId = 1;

    public FileDeckRepository(String jsonPath) {
        jsonFile = new File(jsonPath);

        if (jsonFile.length() == 0) {
            save();
        } else {
            try (Reader reader =
                    new InputStreamReader(
                            new FileInputStream(jsonFile),
                            java.nio.charset.StandardCharsets.UTF_8)) {
                DeckStoreDto root = gson.fromJson(reader, DeckStoreDto.class);
                if (root != null && root.decks != null) {
                    for (DeckDto deckDto : root.decks) {
                        Deck deck = toDeck(deckDto); // you’ll write this helper
                        if (inmemoryDecks.putIfAbsent(deck.getId(), deck) != null) {
                            throw new IllegalArgumentException("Duplicate deck id " + deck.getId());
                        }
                        // update nextCardId based on deck’s cards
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
    }

    // FileDeckRepo helper, recreating deck from stored Dtos.
    private Deck toDeck(DeckDto deckDto) {
        int deckId = deckDto.deckId;
        String deckName = deckDto.deckName;
        String owner = deckDto.owner;

        Deck deck = new Deck(deckId, deckName, owner);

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

        for (CardDto cardDto : deckDto.cards == null ? new ArrayList<CardDto>() : deckDto.cards) {
            int id = cardDto.id;
            String title = cardDto.title;
            String question = cardDto.question;
            String answer = cardDto.answer;
            Card card = new Card(id, title, question, answer);
            deck.add_card(card);
        }
        return deck;
    }

    private void save() {
        try (Writer writer =
                new OutputStreamWriter(
                        new FileOutputStream(jsonFile), java.nio.charset.StandardCharsets.UTF_8)) {

            ArrayList<DeckDto> deckStore = new ArrayList<>();

            for (Deck deck : inmemoryDecks.values()) {
                DeckDto deckDto = getDeckDto(deck);
                deckStore.add(deckDto);
            }

            ArrayList<FolderDto> folderStore = new ArrayList<>();
            for (Folder folder : inmemoryFolders.values()) {
                folderStore.add(new FolderDto(folder.getId(), folder.getOwner(), folder.getName()));
            }

            DeckStoreDto root = new DeckStoreDto(deckStore, folderStore);

            gson.toJson(root, writer);

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    // save method helper, creating one deckDto for each deck in memory.
    private static DeckDto getDeckDto(Deck deck) {
        int deckId = deck.getId();
        String deckName = deck.getName();
        String owner = deck.getOwner();

        ArrayList<String> editors = new ArrayList<>(deck.getEditors());

        ArrayList<CardDto> cardDtos = new ArrayList<>();
        for (Card card : deck.getCards()) {
            int id = card.getId();
            String title = card.getTitle();
            String question = card.getQuestion();
            String answer = card.getAnswer();
            CardDto cardDto = new CardDto(id, title, question, answer);
            cardDtos.add(cardDto);
        }

        DeckDto deckDto =
                new DeckDto(
                        deckId,
                        deckName,
                        owner,
                        editors,
                        cardDtos,
                        deck.isPublic(),
                        deck.getPermission(),
                        deck.getFolderId(),
                        new ArrayList<>(deck.getMembers()));
        return deckDto;
    }

    // Gson helper class, representing the entire deck repo.
    private static class DeckStoreDto {
        ArrayList<DeckDto> decks;
        ArrayList<FolderDto> folders;

        DeckStoreDto(ArrayList<DeckDto> decks, ArrayList<FolderDto> folders) {
            this.decks = decks;
            this.folders = folders;
        }
    }

    // Gson helper class, representing one home-screen folder.
    private static class FolderDto {
        int folderId;
        String owner;
        String name;

        FolderDto(int folderId, String owner, String name) {
            this.folderId = folderId;
            this.owner = owner;
            this.name = name;
        }
    }

    // Gson helper class, representing one deck in the entire deck repo.
    private static class DeckDto {
        int deckId;
        String deckName;
        String owner;
        ArrayList<String> editors;
        ArrayList<CardDto> cards;
        boolean isPublic;
        String permission;
        Integer folderId; // null = home screen
        ArrayList<String> members; // users who accessed the deck with its permission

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

    // Gson helper class, representing one card in a deck.
    private static class CardDto {
        int id;
        String title;
        String question;
        String answer;

        CardDto(int id, String title, String question, String answer) {
            this.id = id;
            this.title = title;
            this.question = question;
            this.answer = answer;
        }
    }

    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    // AddCardDaoInterface, EditCardDaoInterface, AddDeckDaoInterface methods
    @Override
    public boolean deckExists(int deckId) {
        return inmemoryDecks.containsKey(deckId);
    }

    // AddDeckDaoInterface methods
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

    public void grantEditor(int deckId, String editorUsername, String actingUsername) {
        Deck deck = inmemoryDecks.get(deckId);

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

    // EditDeckDaoInterface methods
    @Override
    public Optional<Deck> findDeck(int deckId) {
        Deck stored = inmemoryDecks.get(deckId);

        if (stored == null) {
            return Optional.empty();
        }

        Deck snapshot = new Deck(stored.getId(), stored.getName(), stored.getOwner());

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
    public void renameDeck(int deckId, String name, String actingUsername) {
        Deck stored = inmemoryDecks.get(deckId);

        if (stored == null) {
            throw new EditDeckDataAccessException("Deck no longer exists.");
        }

        // only the owner can rename a deck.
        if (!stored.getOwner().equals(actingUsername)) {
            throw new EditDeckDataAccessException("User is no longer allowed to rename this deck.");
        }

        stored.rename(name);
        save();
    }

    // ----- listing, access and folders (used by the home screen) -----

    /** Every stored deck, ordered by id. */
    public List<Deck> findAllDecks() {
        List<Deck> all = new ArrayList<>(inmemoryDecks.values());
        all.sort(Comparator.comparingInt(Deck::getId));
        return all;
    }

    /** Saves whether a deck is public, and the permission code if it is private. */
    public void setAccess(int deckId, boolean isPublic, String permission) {
        Deck stored = inmemoryDecks.get(deckId);
        if (stored == null) {
            throw new IllegalArgumentException("Deck with id " + deckId + " does not exist");
        }
        stored.setAccess(isPublic, permission);
        save();
    }

    /** Changes a deck's access (public, or private with a permission code). Only the owner may. */
    public void changeAccess(
            int deckId, boolean isPublic, String permission, String actingUsername) {
        Deck stored = inmemoryDecks.get(deckId);
        if (stored == null) {
            throw new IllegalArgumentException("This deck no longer exists.");
        }
        if (actingUsername == null || !actingUsername.equals(stored.getOwner())) {
            throw new DeckPermissionException(
                    "Only the owner can change who can access this deck.");
        }
        if (!isPublic && permissionInUse(permission, deckId)) {
            throw new IllegalArgumentException(PERMISSION_TAKEN);
        }
        stored.setAccess(isPublic, permission);
        save();
    }

    static final String PERMISSION_TAKEN =
            "That permission is already used by another deck. Choose a different one.";

    /**
     * True if a private deck other than exceptDeckId (may be null) already uses this permission.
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

    // AccessDeckDaoInterface methods
    @Override
    public List<Deck> findDecksByPermission(String permission) {
        List<Deck> matches = new ArrayList<>();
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
        Deck stored = inmemoryDecks.get(deckId);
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

    /** Saves which folder a deck is in (null = the home screen). */
    public void setDeckFolder(int deckId, Integer folderId) {
        Deck stored = inmemoryDecks.get(deckId);
        if (stored == null) {
            throw new IllegalArgumentException("Deck with id " + deckId + " does not exist");
        }
        if (folderId != null && !inmemoryFolders.containsKey(folderId)) {
            throw new IllegalArgumentException("Folder with id " + folderId + " does not exist");
        }
        stored.setFolderId(folderId);
        save();
    }

    /** Creates and saves a new folder for this user. */
    public Folder createFolder(String owner, String name) {
        Folder folder = new Folder(nextFolderId++, owner, name);
        inmemoryFolders.put(folder.getId(), folder);
        save();
        return folder;
    }

    /** Permanently deletes a deck. Only its owner may. A deck that is already gone is ignored. */
    public void deleteDeck(int deckId, String actingUsername) {
        Deck stored = inmemoryDecks.get(deckId);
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

    /** Permanently deletes a folder and every deck inside it. Only the folder's owner may. */
    public void deleteFolder(int folderId, String actingUsername) {
        Folder folder = inmemoryFolders.get(folderId);
        if (folder == null) {
            return;
        }
        if (actingUsername == null || !actingUsername.equals(folder.getOwner())) {
            throw new DeckPermissionException("Only the owner can delete this folder.");
        }
        inmemoryDecks
                .values()
                .removeIf(deck -> Integer.valueOf(folderId).equals(deck.getFolderId()));
        inmemoryFolders.remove(folderId);
        save();
    }

    /** The folders this user has created, ordered by id. */
    public List<Folder> findFoldersByOwner(String owner) {
        List<Folder> mine = new ArrayList<>();
        for (Folder folder : inmemoryFolders.values()) {
            if (folder.getOwner() != null && folder.getOwner().equals(owner)) {
                mine.add(folder);
            }
        }
        mine.sort(Comparator.comparingInt(Folder::getId));
        return mine;
    }

    // DeckPermissionDaoInterface methods, for adding and editing cards.
    @Override
    public boolean canEditDeck(int deckId, String username) {
        if (username == null || username.isBlank()) {
            return false;
        }

        Deck deck = inmemoryDecks.get(deckId);

        if (deck == null) {
            return false;
        }

        if (username.equals(deck.getOwner())) {
            return true;
        }

        // editors and people who opened the deck with its permission code can edit cards
        return deck.getEditors().contains(username) || deck.getMembers().contains(username);
    }

    // helper method for managing permission to add and edit cards in a deck.
    private void requireEditPermission(int deckId, String username) {
        if (!canEditDeck(deckId, username)) {
            throw new DeckPermissionException("You do not have permission to edit this deck.");
        }
    }

    // AddCardDaoInterface methods
    @Override
    public int generateCardId() {
        return nextCardId++;
    }

    @Override
    public void saveCard(int deckId, Card card, String actingUsername) {
        // check owner name is on edit list for deck
        requireEditPermission(deckId, actingUsername);
        Deck deck = inmemoryDecks.get(deckId);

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

    // EditCardDaoInterface methods
    @Override
    public void updateCard(int deckId, Card updatedCard, String actingUsername) {
        requireEditPermission(deckId, actingUsername);
        Deck deck = inmemoryDecks.get(deckId);

        if (deck == null) {
            throw new EditCardDataAccessException("Deck with id " + deckId + " not found");
        }

        for (Card existingCard : deck.getCards()) {
            if (existingCard.getId() == updatedCard.getId()) {
                existingCard.updateContent(
                        updatedCard.getTitle(), updatedCard.getQuestion(), updatedCard.getAnswer());
                save();
                return;
            }
        }
        throw new EditCardDataAccessException(
                "Card with id " + updatedCard.getId() + " not found in deck");
    }

    @Override
    public Optional<Card> findCard(int deckId, int cardId) {
        Deck deck = inmemoryDecks.get(deckId);

        if (deck == null) {
            return Optional.empty();
        }

        for (Card card : deck.getCards()) {
            if (card.getId() == cardId) {
                return Optional.of(
                        new Card(
                                card.getId(),
                                card.getTitle(),
                                card.getQuestion(),
                                card.getAnswer()));
            }
        }

        return Optional.empty();
    }

    // DeleteCardDaoInterface methods
    @Override
    public void deleteCard(int deckId, int cardId, String actingUsername) {
        requireEditPermission(deckId, actingUsername);
        Deck deck = inmemoryDecks.get(deckId);

        if (deck == null) {
            throw new DeleteCardDataAccessException("Deck with id " + deckId + " not found");
        }

        boolean removed = deck.getCards().removeIf(card -> card.getId() == cardId);
        if (!removed) {
            throw new DeleteCardDataAccessException(
                    "Card with id " + cardId + " not found in deck");
        }

        save();
    }
}
