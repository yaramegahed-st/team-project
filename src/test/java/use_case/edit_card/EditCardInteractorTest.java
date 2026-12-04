package use_case.edit_card;

import entity.Card;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.access_deck.DeckPermissionException;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class EditCardInteractorTest {

    private FakeDao dao;
    private FakePresenter presenter;
    private String currentUser;
    private Set<String> editors;
    private EditCardInteractor interactor;

    @BeforeEach
    void setUp() {
        dao = new FakeDao();
        dao.deckId = 1;
        dao.card = new Card(5, "old q", "old a");
        presenter = new FakePresenter();
        currentUser = "alice";
        editors = new HashSet<>(Set.of("alice"));
        interactor =
                new EditCardInteractor(
                        dao,
                        presenter,
                        () -> currentUser,
                        (deckId, username) -> editors.contains(username));
    }

    @Test
    void validEdit_updatesCardAndReportsSuccess() {
        interactor.execute(new EditCardInputData(1, 5, "new t", "new q", "new a"));

        assertNull(presenter.error);
        assertNotNull(presenter.success);
        assertEquals(1, dao.updateCalls);
        assertEquals(5, dao.updated.getId());
        assertEquals("new t", dao.updated.getTitle());
        assertEquals("new q", dao.updated.getQuestion());
        assertEquals("new a", dao.updated.getAnswer());

        assertEquals(1, presenter.success.getDeckId());
        assertEquals(5, presenter.success.getCardId());
        assertEquals("new t", presenter.success.getTitle());
        assertEquals("new q", presenter.success.getQuestion());
        assertEquals("new a", presenter.success.getAnswer());
    }

    @Test
    void validEdit_passesActingUsernameToDataAccess() {
        interactor.execute(new EditCardInputData(1, 5, "t", "q", "a"));
        assertEquals("alice", dao.actingUser);
    }

    @Test
    void validEdit_trimsWhitespace() {
        interactor.execute(new EditCardInputData(1, 5, "  t  ", "  q ", " a  "));
        assertEquals("t", presenter.success.getTitle());
        assertEquals("q", presenter.success.getQuestion());
        assertEquals("a", presenter.success.getAnswer());
    }

    @Test
    void nobodySignedIn_isRejected() {
        currentUser = null;
        interactor.execute(new EditCardInputData(1, 5, "t", "q", "a"));
        assertEquals("Please sign in before editing cards.", presenter.error);
        assertNull(presenter.success);
        assertEquals(0, dao.updateCalls);
    }

    @Test
    void blankUsername_isTreatedAsSignedOut() {
        currentUser = "";
        interactor.execute(new EditCardInputData(1, 5, "t", "q", "a"));
        assertEquals("Please sign in before editing cards.", presenter.error);
        assertEquals(0, dao.updateCalls);
    }

    @Test
    void unknownDeck_fails() {
        interactor.execute(new EditCardInputData(42, 5, "t", "q", "a"));
        assertEquals("Deck does not exist", presenter.error);
        assertNull(presenter.success);
        assertEquals(0, dao.updateCalls);
    }

    @Test
    void userWithoutEditPermission_isRejected() {
        editors.clear();
        interactor.execute(new EditCardInputData(1, 5, "t", "q", "a"));
        assertEquals("You do not have permission to edit this deck.", presenter.error);
        assertNull(presenter.success);
        assertEquals(0, dao.updateCalls);
    }

    @Test
    void unknownCard_fails() {
        interactor.execute(new EditCardInputData(1, 999, "t", "q", "a"));
        assertEquals("Card does not exist in this deck", presenter.error);
        assertNull(presenter.success);
        assertEquals(0, dao.updateCalls);
    }

    @Test
    void blankQuestion_failsAndDoesNotUpdate() {
        interactor.execute(new EditCardInputData(1, 5, "T", " ", "a"));
        assertEquals("Question cannot be blank.", presenter.error);
        assertNull(presenter.success);
        assertEquals(0, dao.updateCalls);
    }

    @Test
    void blankAnswer_failsAndDoesNotUpdate() {
        interactor.execute(new EditCardInputData(1, 5, "t", "q", null));
        assertEquals("Answer cannot be blank.", presenter.error);
        assertNull(presenter.success);
        assertEquals(0, dao.updateCalls);
    }

    @Test
    void dataAccessFailure_reportsUnableToUpdate() {
        dao.failOnUpdate = true;
        interactor.execute(new EditCardInputData(1, 5, "t", "q", "a"));
        assertEquals("Unable to update card", presenter.error);
        assertNull(presenter.success);
    }

    @Test
    void permissionExceptionFromDataAccess_isReportedWithItsMessage() {
        dao.failWithPermission = true;
        interactor.execute(new EditCardInputData(1, 5, "t", "q", "a"));
        assertEquals("You do not have permission to edit this deck.", presenter.error);
        assertNull(presenter.success);
    }

    // ---- fakes ----
    private static class FakeDao implements EditCardDataAccessInterface {
        int deckId;
        Card card;
        Card updated;
        String actingUser;
        int updateCalls;
        boolean failOnUpdate;
        boolean failWithPermission;

        public boolean deckExists(int id) {
            return id == deckId;
        }

        public Optional<Card> findCard(int id, int cardId) {
            return (id == deckId && card.getId() == cardId) ? Optional.of(card) : Optional.empty();
        }

        public void updateCard(int id, Card c, String actingUsername) {
            updateCalls++;
            if (failWithPermission) {
                throw new DeckPermissionException("You do not have permission to edit this deck.");
            }
            if (failOnUpdate) {
                throw new EditCardDataAccessException("boom");
            }
            updated = c;
            actingUser = actingUsername;
        }
    }

    private static class FakePresenter implements EditCardOutputBoundary {
        EditCardOutputData success;
        String error;

        public void prepareSuccessView(EditCardOutputData d) {
            success = d;
        }

        public void prepareFailView(String e) {
            error = e;
        }
    }
}
