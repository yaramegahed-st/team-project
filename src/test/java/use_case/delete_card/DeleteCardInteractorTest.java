package use_case.delete_card;

import entity.Card;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DeleteCardInteractorTest {

    private FakeDao dao;
    private FakePresenter presenter;
    private String currentUser;
    private Set<String> allowed;
    private int checkedDeckId = -1;
    private String checkedUser;
    private DeleteCardInteractor interactor;

    @BeforeEach
    void setUp() {
        dao = new FakeDao();
        dao.deckId = 1;
        dao.card = new Card(5, "q", "a");
        presenter = new FakePresenter();
        currentUser = "alice";
        allowed = new HashSet<>(Set.of("alice"));
        // the permission check now lives in the data access object (canEditDeck)
        dao.permissionCheck =
                (deckId, username) -> {
                    checkedDeckId = deckId;
                    checkedUser = username;
                    return allowed.contains(username);
                };
        interactor = new DeleteCardInteractor(dao, presenter);
    }

    @Test
    void validDelete_removesCardAndReportsSuccess() {
        interactor.execute(new DeleteCardInputData(currentUser, 1, 5));

        assertNull(presenter.error);
        assertNotNull(presenter.success);
        assertEquals(1, presenter.success.getDeckId());
        assertEquals(5, presenter.success.getCardId());
        assertEquals(1, dao.deleteCalls);
        assertEquals(1, dao.deletedDeckId);
        assertEquals(5, dao.deletedCardId);
    }

    @Test
    void validDelete_passesActingUsernameToDataAccess() {
        interactor.execute(new DeleteCardInputData(currentUser, 1, 5));
        assertEquals("alice", dao.actingUser);
    }

    @Test
    void memberWhoMayEdit_canDelete() {
        currentUser = "dave";
        allowed.add("dave");
        interactor.execute(new DeleteCardInputData(currentUser, 1, 5));

        assertNull(presenter.error);
        assertNotNull(presenter.success);
        assertEquals("dave", dao.actingUser);
    }

    @Test
    void permissionIsCheckedForTheRightDeckAndUser() {
        interactor.execute(new DeleteCardInputData(currentUser, 1, 5));
        assertEquals(1, checkedDeckId);
        assertEquals("alice", checkedUser);
    }

    @Test
    void nobodySignedIn_isRejected() {
        currentUser = null;
        interactor.execute(new DeleteCardInputData(currentUser, 1, 5));
        assertEquals("Please sign in before deleting cards.", presenter.error);
        assertNull(presenter.success);
        assertEquals(0, dao.deleteCalls);
    }

    @Test
    void blankUsername_isTreatedAsSignedOut() {
        currentUser = "";
        interactor.execute(new DeleteCardInputData(currentUser, 1, 5));
        assertEquals("Please sign in before deleting cards.", presenter.error);
        assertEquals(0, dao.deleteCalls);
    }

    @Test
    void unknownDeck_fails() {
        interactor.execute(new DeleteCardInputData(currentUser, 42, 5));
        assertEquals("Deck does not exist.", presenter.error);
        assertNull(presenter.success);
        assertEquals(0, dao.deleteCalls);
    }

    @Test
    void userWithoutEditPermission_isRejected() {
        allowed.clear();
        interactor.execute(new DeleteCardInputData(currentUser, 1, 5));
        assertEquals("You do not have permission to edit this deck.", presenter.error);
        assertNull(presenter.success);
        assertEquals(0, dao.deleteCalls);
    }

    @Test
    void unknownCard_fails() {
        interactor.execute(new DeleteCardInputData(currentUser, 1, 999));
        assertEquals("Card does not exist in this deck.", presenter.error);
        assertNull(presenter.success);
        assertEquals(0, dao.deleteCalls);
    }

    @Test
    void permissionExceptionFromDataAccess_isReportedWithItsMessage() {
        dao.failWithPermission = true;
        interactor.execute(new DeleteCardInputData(currentUser, 1, 5));
        assertEquals("Only the owner can do that.", presenter.error);
        assertNull(presenter.success);
    }

    @Test
    void dataAccessFailure_reportsUnableToDelete() {
        dao.failOnDelete = true;
        interactor.execute(new DeleteCardInputData(currentUser, 1, 5));
        assertEquals("Unable to delete card.", presenter.error);
        assertNull(presenter.success);
    }

    // ---- fakes ----

    private static class FakeDao implements DeleteCardDataAccessInterface {
        java.util.function.BiPredicate<Integer, String> permissionCheck;
        int deckId;
        Card card;
        int deleteCalls;
        int deletedDeckId;
        int deletedCardId;
        String actingUser;
        boolean failWithPermission;
        boolean failOnDelete;

        @Override
        public boolean deckExists(int id) {
            return id == deckId;
        }

        @Override
        public boolean canEditDeck(int id, String username) {
            return permissionCheck.test(id, username);
        }

        @Override
        public Optional<Card> findCard(int id, int cardId) {
            return (id == deckId && card.getId() == cardId) ? Optional.of(card) : Optional.empty();
        }

        @Override
        public void deleteCard(int id, int cardId, String actingUsername) {
            deleteCalls++;
            if (failWithPermission) {
                throw new DeleteCardPermissionException("Only the owner can do that.");
            }
            if (failOnDelete) {
                throw new DeleteCardException("boom");
            }
            deletedDeckId = id;
            deletedCardId = cardId;
            actingUser = actingUsername;
        }
    }

    private static class FakePresenter implements DeleteCardOutputBoundary {
        DeleteCardOutputData success;
        String error;

        @Override
        public void prepareSuccessView(DeleteCardOutputData d) {
            success = d;
        }

        @Override
        public void prepareFailView(String e) {
            error = e;
        }
    }
}
