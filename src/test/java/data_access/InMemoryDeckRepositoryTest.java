package data_access;

import use_case.add_card.AddCardPermissionException;
import use_case.edit_card.EditCardPermissionException;
import entity.Card;
import entity.Deck;
import entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.add_deck.AddDeckDataAccessInterfaceException;
import use_case.edit_card.EditCardException;
import use_case.edit_deck.EditDeckException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryDeckRepositoryTest {

    private Deck deck1; // owned by alice
    private Deck deck2; // owned by bob
    private InMemoryDeckRepository repo;

    @BeforeEach
    void setUp() {
        deck1 = new Deck(1, "One", "alice");
        deck1.add_card(new Card(4, "q4", "a4"));
        deck2 = new Deck(2, "Two", "bob");
        deck2.add_card(new Card(9, "q9", "a9"));
        repo = new InMemoryDeckRepository(List.of(deck1, deck2));
    }

    // ---- existence and ids ----

    @Test
    void deckExists_trueOnlyForKnownDecks() {
        assertTrue(repo.deckExists(1));
        assertTrue(repo.deckExists(2));
        assertFalse(repo.deckExists(3));
    }

    @Test
    void constructor_rejectsDuplicateDeckIds() {
        Deck dup = new Deck(1, "Dup", "x");
        assertThrows(
                IllegalArgumentException.class,
                () -> new InMemoryDeckRepository(List.of(deck1, dup)));
    }

    @Test
    void generateCardId_startsAboveHighestExistingId() {
        assertEquals(10, repo.generateCardId());
    }

    @Test
    void generateCardId_startsAtOneForEmptyRepository() {
        assertEquals(1, new InMemoryDeckRepository(List.of()).generateCardId());
    }

    @Test
    void generateCardId_neverRepeats() {
        int a = repo.generateCardId();
        int b = repo.generateCardId();
        assertEquals(a + 1, b);
    }

    @Test
    void generateDeckId_startsAboveHighestExistingId() {
        assertEquals(3, repo.generateDeckId());
        assertEquals(4, repo.generateDeckId());
    }

    @Test
    void generateDeckId_startsAtOneForEmptyRepository() {
        assertEquals(1, new InMemoryDeckRepository(List.of()).generateDeckId());
    }

    // ---- permissions ----

    @Test
    void canEditDeck_ownerCan() {
        assertTrue(repo.canEditDeck(1, "alice"));
    }

    @Test
    void canEditDeck_strangerCannot() {
        assertFalse(repo.canEditDeck(1, "bob"));
    }

    @Test
    void canEditDeck_listedEditorCan() {
        deck1.getEditors().add("carol");
        assertTrue(repo.canEditDeck(1, "carol"));
        assertFalse(repo.canEditDeck(2, "carol"));
    }

    @Test
    void canEditDeck_nullBlankOrUnknownDeckIsFalse() {
        assertFalse(repo.canEditDeck(1, null));
        assertFalse(repo.canEditDeck(1, "  "));
        assertFalse(repo.canEditDeck(99, "alice"));
    }

    // ---- saveCard ----

    @Test
    void saveCard_ownerAddsCardToCorrectDeck() {
        repo.saveCard(1, new Card(100, "q", "a"), "alice");
        assertEquals(2, deck1.getCards().size());
        assertEquals(1, deck2.getCards().size());
    }

    @Test
    void saveCard_editorMayAdd() {
        deck1.getEditors().add("carol");
        repo.saveCard(1, new Card(100, "q", "a"), "carol");
        assertEquals(2, deck1.getCards().size());
    }

    @Test
    void saveCard_withoutPermission_throwsAndLeavesDeckUnchanged() {
        assertThrows(
                AddCardPermissionException.class,
                () -> repo.saveCard(1, new Card(100, "q", "a"), "bob"));
        assertEquals(1, deck1.getCards().size());
    }

    @Test
    void saveCard_nullActingUser_isRejected() {
        assertThrows(
                AddCardPermissionException.class,
                () -> repo.saveCard(1, new Card(100, "q", "a"), null));
    }

    @Test
    void saveCard_toUnknownDeck_isRejectedAsNoPermission() {
        // permission is checked first, and nobody can edit a deck that does not exist
        assertThrows(
                AddCardPermissionException.class,
                () -> repo.saveCard(77, new Card(100, "q", "a"), "alice"));
    }

    @Test
    void saveCard_withIdUsedInAnyDeck_throws() {
        assertThrows(
                IllegalArgumentException.class,
                () -> repo.saveCard(1, new Card(9, "q", "a"), "alice"));
        assertEquals(1, deck1.getCards().size());
    }

    // ---- findCard ----

    @Test
    void findCard_returnsCopyOfStoredCard() {
        Optional<Card> found = repo.findCard(1, 4);
        assertTrue(found.isPresent());
        assertEquals("q4", found.get().getQuestion());

        found.get().updateContent("changed", "changed");
        assertEquals("q4", deck1.getCards().get(0).getQuestion());
    }

    @Test
    void findCard_unknownDeckOrCard_returnsEmpty() {
        assertTrue(repo.findCard(99, 4).isEmpty());
        assertTrue(repo.findCard(1, 999).isEmpty());
    }

    @Test
    void findCard_doesNotCrossDecks() {
        assertTrue(repo.findCard(1, 9).isEmpty());
    }

    // ---- updateCard ----

    @Test
    void updateCard_ownerChangesStoredContent() {
        repo.updateCard(1, new Card(4, "new q", "new a"), "alice");
        assertEquals("new q", deck1.getCards().get(0).getQuestion());
        assertEquals("new a", deck1.getCards().get(0).getAnswer());
    }

    @Test
    void updateCard_withoutPermission_throwsAndLeavesCardUnchanged() {
        assertThrows(
                EditCardPermissionException.class,
                () -> repo.updateCard(1, new Card(4, "hacked", "hacked"), "bob"));
        assertEquals("q4", deck1.getCards().get(0).getQuestion());
    }

    @Test
    void updateCard_unknownDeck_isRejectedAsNoPermission() {
        assertThrows(
                EditCardPermissionException.class,
                () -> repo.updateCard(99, new Card(4, "q", "a"), "alice"));
    }

    @Test
    void updateCard_unknownCard_throwsDataAccessExceptionAndDoesNotInsert() {
        assertThrows(
                EditCardException.class,
                () -> repo.updateCard(1, new Card(555, "q", "a"), "alice"));
        assertEquals(1, deck1.getCards().size());
    }

    // ---- saveDeck ----

    @Test
    void saveDeck_makesDeckAvailable() {
        Deck d = new Deck(repo.generateDeckId(), "Three", "carol");
        repo.saveDeck(d);
        assertTrue(repo.deckExists(d.getId()));
        assertTrue(repo.canEditDeck(d.getId(), "carol"));
    }

    @Test
    void saveDeck_withExistingId_throws() {
        assertThrows(
                AddDeckDataAccessInterfaceException.class,
                () -> repo.saveDeck(new Deck(1, "Clash", "x")));
    }

    // ---- findDeck / renameDeck ----

    @Test
    void findDeck_returnsIndependentSnapshot() {
        deck1.getEditors().add("carol");
        Deck copy = repo.findDeck(1).orElseThrow();

        assertEquals("One", copy.getName());
        assertEquals("alice", copy.getOwner());
        assertEquals(1, copy.getCards().size());
        assertEquals(1, copy.getEditors().size());

        copy.getCards().get(0).updateContent("changed", "changed");
        copy.rename("Renamed");
        assertEquals("q4", deck1.getCards().get(0).getQuestion());
        assertEquals("One", deck1.getName());
    }

    @Test
    void findDeck_unknownId_returnsEmpty() {
        assertTrue(repo.findDeck(99).isEmpty());
    }

    @Test
    void renameDeck_ownerCanRename() {
        repo.renameDeck(1, "Renamed", "alice");
        assertEquals("Renamed", deck1.getName());
    }

    @Test
    void renameDeck_nonOwnerIsRejected() {
        assertThrows(EditDeckException.class, () -> repo.renameDeck(1, "Renamed", "bob"));
        assertEquals("One", deck1.getName());
    }

    @Test
    void renameDeck_editorWhoIsNotOwnerIsRejected() {
        deck1.getEditors().add("carol");
        assertThrows(
                EditDeckException.class, () -> repo.renameDeck(1, "Renamed", "carol"));
    }

    @Test
    void renameDeck_unknownDeckIsRejected() {
        assertThrows(EditDeckException.class, () -> repo.renameDeck(99, "X", "alice"));
    }
}
