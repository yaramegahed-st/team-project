package use_case.add_deck;

import entity.Deck;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AddDeckInteractorTest {

    private final List<Deck> saved = new ArrayList<>();
    private AddDeckOutputData success;
    private String error;
    private String currentUser;
    private boolean saveFails;
    private int nextId;
    private AddDeckInteractor interactor;

    @BeforeEach
    void setUp() {
        saved.clear();
        success = null;
        error = null;
        currentUser = "alice";
        saveFails = false;
        nextId = 7;

        AddDeckDataAccessInterface dao =
                new AddDeckDataAccessInterface() {
                    public boolean deckExists(int deckId) {
                        return false;
                    }

                    public int generateDeckId() {
                        return nextId++;
                    }

                    public void saveDeck(Deck deck) {
                        if (saveFails) {
                            throw new AddDeckDataAccessInterfaceException("disk full");
                        }
                        saved.add(deck);
                    }
                };
        AddDeckOutputBoundary presenter =
                new AddDeckOutputBoundary() {
                    public void prepareSuccessView(AddDeckOutputData d) {
                        success = d;
                    }

                    public void prepareFailureView(String e) {
                        error = e;
                    }
                };
        interactor = new AddDeckInteractor(dao, presenter);
    }

    @Test
    void validDeck_isSavedOwnedByCurrentUserAndReported() {
        interactor.execute(new AddDeckInputData(currentUser, "Biology"));

        assertNull(error);
        assertEquals(1, saved.size());
        assertEquals("Biology", saved.get(0).getName());
        assertEquals("alice", saved.get(0).getOwner());
        assertEquals(7, saved.get(0).getId());

        assertNotNull(success);
        assertEquals(7, success.getId());
        assertEquals("Biology", success.getName());
        assertEquals("alice", success.getOwner());
    }

    @Test
    void nobodySignedIn_isRejected() {
        currentUser = null;
        interactor.execute(new AddDeckInputData(currentUser, "Biology"));
        assertEquals("Please sign in before creating a deck.", error);
        assertNull(success);
        assertTrue(saved.isEmpty());
    }

    @Test
    void emptyUsername_isRejected() {
        currentUser = "";
        interactor.execute(new AddDeckInputData(currentUser, "Biology"));
        assertEquals("Please sign in before creating a deck.", error);
        assertTrue(saved.isEmpty());
    }

    @Test
    void blankDeckName_isRejectedWithReason() {
        interactor.execute(new AddDeckInputData(currentUser, "   "));
        assertEquals("Error creating deck: Deck name cannot be blank", error);
        assertNull(success);
        assertTrue(saved.isEmpty());
    }

    @Test
    void nullDeckName_isRejected() {
        interactor.execute(new AddDeckInputData(currentUser, null));
        assertNotNull(error);
        assertTrue(saved.isEmpty());
    }

    @Test
    void dataAccessFailure_reportsGenericSaveError() {
        saveFails = true;
        interactor.execute(new AddDeckInputData(currentUser, "Biology"));
        assertEquals("Unable to save deck, please try again later.", error);
        assertNull(success);
    }

    @Test
    void twoDecks_getDifferentIds() {
        interactor.execute(new AddDeckInputData(currentUser, "A"));
        interactor.execute(new AddDeckInputData(currentUser, "B"));
        assertNotEquals(saved.get(0).getId(), saved.get(1).getId());
    }
}
