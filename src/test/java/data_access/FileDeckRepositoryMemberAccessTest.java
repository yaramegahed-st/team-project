package data_access;

import use_case.delete_card.DeleteCardPermissionException;
import use_case.edit_card.EditCardPermissionException;
import entity.Card;
import entity.Deck;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.delete_card.DeleteCardException;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Joining a deck with its permission code, editing/deleting as a member, and persistence of all of
 * it.
 */
class FileDeckRepositoryMemberAccessTest {

    @TempDir Path tempDir;

    private Path json;
    private FileDeckRepository repo;
    private int deckId;
    private int cardId;

    @BeforeEach
    void setUp() {
        json = tempDir.resolve("member_access.json");
        repo = new FileDeckRepository(json.toString());
        deckId = repo.generateDeckId();
        repo.saveDeck(new Deck(deckId, "Spanish", "owner"));
        cardId = repo.generateCardId();
        repo.saveCard(deckId, new Card(cardId, "Hola", "Say hello", "Hola"), "owner");
    }

    private FileDeckRepository reload() {
        return new FileDeckRepository(json.toString());
    }

    // ---- canEditDeck ----

    @Test
    void canEditDeck_memberCan_strangerCannot() {
        repo.addMember(deckId, "dave");
        assertTrue(repo.canEditDeck(deckId, "dave"));
        assertFalse(repo.canEditDeck(deckId, "erin"));
    }

    @Test
    void canEditDeck_memberOfOneDeckCannotEditAnother() {
        int otherId = repo.generateDeckId();
        repo.saveDeck(new Deck(otherId, "Other", "owner"));
        repo.addMember(deckId, "dave");
        assertFalse(repo.canEditDeck(otherId, "dave"));
    }

    @Test
    void addMember_persistsAndGrantsEditAfterReload() {
        repo.addMember(deckId, "dave");

        FileDeckRepository reloaded = reload();
        assertTrue(reloaded.canEditDeck(deckId, "dave"));
        assertEquals(List.of("dave"), reloaded.findDeck(deckId).orElseThrow().getMembers());
    }

    // ---- member edits ----

    @Test
    void saveCard_memberMayAdd_persistsToDisk() {
        repo.addMember(deckId, "dave");
        int newId = repo.generateCardId();
        repo.saveCard(deckId, new Card(newId, "Adios", "Say bye", "Adios"), "dave");

        Optional<Card> loaded = reload().findCard(deckId, newId);
        assertTrue(loaded.isPresent());
        assertEquals("Adios", loaded.get().getTitle());
    }

    @Test
    void updateCard_memberChangesContent_persistsToDisk() {
        repo.addMember(deckId, "dave");
        repo.updateCard(deckId, new Card(cardId, "Hola!", "New question", "New answer"), "dave");

        Card loaded = reload().findCard(deckId, cardId).orElseThrow();
        assertEquals("Hola!", loaded.getTitle());
        assertEquals("New question", loaded.getQuestion());
        assertEquals("New answer", loaded.getAnswer());
    }

    @Test
    void updateCard_nonMemberIsRejected_andCardUnchanged() {
        assertThrows(
                EditCardPermissionException.class,
                () -> repo.updateCard(deckId, new Card(cardId, "x", "x", "x"), "erin"));
        assertEquals("Say hello", reload().findCard(deckId, cardId).orElseThrow().getQuestion());
    }

    // ---- deleteCard ----

    @Test
    void deleteCard_memberRemovesCard_persistsToDisk() {
        repo.addMember(deckId, "dave");
        repo.deleteCard(deckId, cardId, "dave");

        assertTrue(repo.findCard(deckId, cardId).isEmpty());
        assertTrue(reload().findCard(deckId, cardId).isEmpty());
    }

    @Test
    void deleteCard_ownerRemovesCard_persistsToDisk() {
        repo.deleteCard(deckId, cardId, "owner");
        assertTrue(reload().findCard(deckId, cardId).isEmpty());
    }

    @Test
    void deleteCard_strangerIsRejected_andCardStays() {
        assertThrows(DeleteCardPermissionException.class, () -> repo.deleteCard(deckId, cardId, "erin"));
        assertTrue(reload().findCard(deckId, cardId).isPresent());
    }

    @Test
    void deleteCard_nullActingUserIsRejected() {
        assertThrows(DeleteCardPermissionException.class, () -> repo.deleteCard(deckId, cardId, null));
        assertTrue(repo.findCard(deckId, cardId).isPresent());
    }

    @Test
    void deleteCard_unknownCard_throwsDataAccessException() {
        assertThrows(
                DeleteCardException.class, () -> repo.deleteCard(deckId, 999, "owner"));
        assertEquals(1, repo.findDeck(deckId).orElseThrow().getCards().size());
    }

    @Test
    void deleteCard_unknownDeck_isRejectedAsNoPermission() {
        // nobody can edit a deck that does not exist, and permission is checked first
        assertThrows(DeleteCardPermissionException.class, () -> repo.deleteCard(99, cardId, "owner"));
    }

    @Test
    void deleteCard_doesNotTouchCardsInOtherDecks() {
        int otherId = repo.generateDeckId();
        repo.saveDeck(new Deck(otherId, "Other", "owner"));
        int otherCard = repo.generateCardId();
        repo.saveCard(otherId, new Card(otherCard, "q", "a"), "owner");

        assertThrows(
                DeleteCardException.class,
                () -> repo.deleteCard(deckId, otherCard, "owner"));
        assertTrue(repo.findCard(otherId, otherCard).isPresent());
    }

    // ---- addMember ----

    @Test
    void addMember_twiceDoesNotDuplicate() {
        repo.addMember(deckId, "dave");
        repo.addMember(deckId, "dave");
        assertEquals(List.of("dave"), repo.findDeck(deckId).orElseThrow().getMembers());
    }

    @Test
    void addMember_unknownDeck_throws() {
        assertThrows(IllegalArgumentException.class, () -> repo.addMember(99, "dave"));
    }

    @Test
    void addMember_nullOrBlankUsername_throws() {
        assertThrows(IllegalArgumentException.class, () -> repo.addMember(deckId, null));
        assertThrows(IllegalArgumentException.class, () -> repo.addMember(deckId, "  "));
        assertTrue(repo.findDeck(deckId).orElseThrow().getMembers().isEmpty());
    }

    // ---- findDecksByPermission ----

    @Test
    void findDecksByPermission_findsPrivateDeckWithExactCode() {
        repo.setAccess(deckId, false, "hola123");
        List<Deck> found = repo.findDecksByPermission("hola123");
        assertEquals(1, found.size());
        assertEquals(deckId, found.get(0).getId());
    }

    @Test
    void findDecksByPermission_isExactAndCaseSensitive() {
        repo.setAccess(deckId, false, "hola123");
        assertTrue(repo.findDecksByPermission("HOLA123").isEmpty());
        assertTrue(repo.findDecksByPermission("hola").isEmpty());
    }

    @Test
    void findDecksByPermission_ignoresPublicDecks() {
        repo.setAccess(deckId, true, "hola123");
        assertTrue(repo.findDecksByPermission("hola123").isEmpty());
    }

    @Test
    void findDecksByPermission_nullOrBlankReturnsEmpty() {
        repo.setAccess(deckId, false, "hola123");
        assertTrue(repo.findDecksByPermission(null).isEmpty());
        assertTrue(repo.findDecksByPermission("  ").isEmpty());
    }

    @Test
    void findDecksByPermission_returnsEveryDeckSharingTheCode() {
        int otherId = repo.generateDeckId();
        repo.saveDeck(new Deck(otherId, "Other", "someone"));
        repo.setAccess(deckId, false, "same");
        repo.setAccess(otherId, false, "same");
        assertEquals(2, repo.findDecksByPermission("same").size());
    }

    // ---- leaving a deck ----

    @Test
    void deleteDeck_byMember_justLeavesTheDeckAndLosesEditAccess() {
        repo.addMember(deckId, "dave");
        repo.deleteDeck(deckId, "dave");

        FileDeckRepository reloaded = reload();
        assertTrue(reloaded.deckExists(deckId));
        assertFalse(reloaded.canEditDeck(deckId, "dave"));
        assertTrue(reloaded.findCard(deckId, cardId).isPresent());
    }

    @Test
    void deleteDeck_byStranger_isRejected() {
        assertThrows(DeckPermissionException.class, () -> repo.deleteDeck(deckId, "erin"));
        assertTrue(repo.deckExists(deckId));
    }
}
