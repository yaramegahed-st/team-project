package use_case.access_deck;

import entity.Deck;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AccessDeckInteractorTest {

    private FakeDao dao;
    private FakePresenter presenter;
    private String currentUser;
    private Deck deck;
    private AccessDeckInteractor interactor;

    @BeforeEach
    void setUp() {
        deck = new Deck(7, "Spanish", "alice");
        dao = new FakeDao();
        dao.decks.add(deck);
        presenter = new FakePresenter();
        currentUser = "bob";
        interactor = new AccessDeckInteractor(dao, presenter, () -> currentUser);
    }

    @Test
    void newUser_isAddedAsMemberAndSucceeds() {
        interactor.execute(new AccessDeckInputData("hola123"));

        assertNull(presenter.error);
        assertNotNull(presenter.success);
        assertEquals(7, presenter.success.getDeckId());
        assertEquals("Spanish", presenter.success.getDeckName());
        assertFalse(presenter.success.hadAccessBefore());
        assertEquals(1, dao.addCalls);
        assertEquals(7, dao.addedDeckId);
        assertEquals("bob", dao.addedUser);
    }

    @Test
    void permissionIsTrimmedBeforeLookup() {
        interactor.execute(new AccessDeckInputData("  hola123  "));
        assertEquals("hola123", dao.lastPermission);
        assertNotNull(presenter.success);
    }

    @Test
    void existingMember_succeedsWithoutAddingAgain() {
        deck.addMember("bob");
        interactor.execute(new AccessDeckInputData("hola123"));

        assertNotNull(presenter.success);
        assertTrue(presenter.success.hadAccessBefore());
        assertEquals(0, dao.addCalls);
    }

    @Test
    void existingEditor_succeedsWithoutAddingAsMember() {
        deck.addEditors("bob");
        interactor.execute(new AccessDeckInputData("hola123"));

        assertNotNull(presenter.success);
        assertTrue(presenter.success.hadAccessBefore());
        assertEquals(0, dao.addCalls);
    }

    @Test
    void nobodySignedIn_isRejectedWithoutLookingUpTheDeck() {
        currentUser = null;
        interactor.execute(new AccessDeckInputData("hola123"));

        assertEquals("Please sign in before accessing a deck.", presenter.error);
        assertNull(presenter.success);
        assertEquals(0, dao.lookups);
        assertEquals(0, dao.addCalls);
    }

    @Test
    void blankUsername_isTreatedAsSignedOut() {
        currentUser = "  ";
        interactor.execute(new AccessDeckInputData("hola123"));
        assertEquals("Please sign in before accessing a deck.", presenter.error);
        assertEquals(0, dao.lookups);
    }

    @Test
    void blankPermission_isRejected() {
        interactor.execute(new AccessDeckInputData("   "));
        assertEquals("Please enter a deck permission.", presenter.error);
        assertNull(presenter.success);
        assertEquals(0, dao.lookups);
    }

    @Test
    void nullPermission_isRejected() {
        interactor.execute(new AccessDeckInputData(null));
        assertEquals("Please enter a deck permission.", presenter.error);
        assertEquals(0, dao.lookups);
    }

    @Test
    void noDeckWithThatPermission_fails() {
        dao.decks.clear();
        interactor.execute(new AccessDeckInputData("nope"));
        assertEquals("No deck was found with that permission.", presenter.error);
        assertNull(presenter.success);
        assertEquals(0, dao.addCalls);
    }

    @Test
    void permissionUsedByMoreThanOneDeck_fails() {
        dao.decks.add(new Deck(8, "French", "carol"));
        interactor.execute(new AccessDeckInputData("hola123"));
        assertEquals(
                "More than one deck uses that permission. Ask the owner to choose a different one.",
                presenter.error);
        assertNull(presenter.success);
        assertEquals(0, dao.addCalls);
    }

    @Test
    void ownerEnteringTheirOwnCode_isRejected() {
        currentUser = "alice";
        interactor.execute(new AccessDeckInputData("hola123"));
        assertEquals("You already own this deck. Open it from your home screen.", presenter.error);
        assertNull(presenter.success);
        assertEquals(0, dao.addCalls);
    }

    @Test
    void dataAccessRejectsTheMember_reportsUnableToAccess() {
        dao.failOnAdd = true;
        interactor.execute(new AccessDeckInputData("hola123"));
        assertEquals("Unable to access this deck.", presenter.error);
        assertNull(presenter.success);
    }

    // ---- fakes ----

    private static class FakeDao implements AccessDeckDataAccessInterface {
        final List<Deck> decks = new ArrayList<>();
        String lastPermission;
        int lookups;
        int addCalls;
        int addedDeckId = -1;
        String addedUser;
        boolean failOnAdd;

        @Override
        public List<Deck> findDecksByPermission(String permission) {
            lookups++;
            lastPermission = permission;
            return new ArrayList<>(decks);
        }

        @Override
        public void addMember(int deckId, String username) {
            addCalls++;
            if (failOnAdd) {
                throw new IllegalArgumentException("boom");
            }
            addedDeckId = deckId;
            addedUser = username;
        }
    }

    private static class FakePresenter implements AccessDeckOutputBoundary {
        AccessDeckOutputData success;
        String error;

        @Override
        public void prepareSuccessView(AccessDeckOutputData outputData) {
            success = outputData;
        }

        @Override
        public void prepareFailView(String error) {
            this.error = error;
        }
    }
}
