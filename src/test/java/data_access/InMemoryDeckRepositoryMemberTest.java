package data_access;

import use_case.add_card.AddCardPermissionException;
import use_case.edit_card.EditCardPermissionException;
import entity.Card;
import entity.Deck;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Members (people who opened a deck with its permission code) can edit cards. */
class InMemoryDeckRepositoryMemberTest {

    private Deck deck1; // owned by alice, dave is a member
    private Deck deck2; // owned by bob
    private InMemoryDeckRepository repo;

    @BeforeEach
    void setUp() {
        deck1 = new Deck(1, "One", "alice");
        deck1.add_card(new Card(4, "q4", "a4"));
        deck1.addMember("dave");
        deck2 = new Deck(2, "Two", "bob");
        repo = new InMemoryDeckRepository(List.of(deck1, deck2));
    }

    @Test
    void canEditDeck_memberCan() {
        assertTrue(repo.canEditDeck(1, "dave"));
    }

    @Test
    void canEditDeck_memberOfOneDeckCannotEditAnother() {
        assertFalse(repo.canEditDeck(2, "dave"));
    }

    @Test
    void canEditDeck_nonMemberStillCannot() {
        assertFalse(repo.canEditDeck(1, "erin"));
    }

    @Test
    void saveCard_memberMayAdd() {
        repo.saveCard(1, new Card(100, "q", "a"), "dave");
        assertEquals(2, deck1.getCards().size());
    }

    @Test
    void updateCard_memberChangesContent() {
        repo.updateCard(1, new Card(4, "new q", "new a"), "dave");
        assertEquals("new q", deck1.getCards().get(0).getQuestion());
        assertEquals("new a", deck1.getCards().get(0).getAnswer());
    }

    @Test
    void saveCard_nonMemberStillRejected() {
        assertThrows(
                AddCardPermissionException.class,
                () -> repo.saveCard(1, new Card(100, "q", "a"), "erin"));
        assertEquals(1, deck1.getCards().size());
    }

    @Test
    void updateCard_nonMemberStillRejected() {
        assertThrows(
                EditCardPermissionException.class,
                () -> repo.updateCard(1, new Card(4, "hacked", "hacked"), "erin"));
        assertEquals("q4", deck1.getCards().get(0).getQuestion());
    }

    @Test
    void findDeck_snapshotKeepsMembers() {
        Deck copy = repo.findDeck(1).orElseThrow();
        assertEquals(List.of("dave"), copy.getMembers());
    }

    @Test
    void findDeck_snapshotMembersAreIndependentOfStoredDeck() {
        Deck copy = repo.findDeck(1).orElseThrow();
        copy.getMembers().add("mallory");
        assertFalse(repo.canEditDeck(1, "mallory"));
        assertEquals(List.of("dave"), deck1.getMembers());
    }
}
