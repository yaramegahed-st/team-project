package interface_adapter.delete_card;

import org.junit.jupiter.api.Test;
import use_case.delete_card.DeleteCardInputData;
import use_case.delete_card.DeleteCardOutputData;

import java.beans.PropertyChangeEvent;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DeleteCardAdapterTest {

    @Test
    void controller_buildsInputDataAndCallsInteractor() {
        List<DeleteCardInputData> received = new ArrayList<>();
        new DeleteCardController(received::add, () -> "alice").execute(3, 8);

        assertEquals(1, received.size());
        assertEquals("alice", received.get(0).getUsername());
        assertEquals(3, received.get(0).getDeckId());
        assertEquals(8, received.get(0).getCardId());
    }

    @Test
    void presenter_success_populatesViewModelAndFiresCardDeleted() {
        DeleteCardViewModel vm = new DeleteCardViewModel();
        List<PropertyChangeEvent> events = new ArrayList<>();
        vm.addPropertyChangeListener(events::add);

        new DeleteCardPresenter(vm).prepareSuccessView(new DeleteCardOutputData(3, 8));

        assertEquals(3, vm.getDeckId());
        assertEquals(8, vm.getCardId());
        assertEquals("Card deleted.", vm.getMessage());
        assertEquals("", vm.getError());
        assertEquals(1, events.size());
        assertEquals(DeleteCardViewModel.CARD_DELETED, events.get(0).getPropertyName());
    }

    @Test
    void presenter_failure_setsErrorClearsMessageAndFiresError() {
        DeleteCardViewModel vm = new DeleteCardViewModel();
        vm.setSuccess(3, 8, "Card deleted.");
        List<PropertyChangeEvent> events = new ArrayList<>();
        vm.addPropertyChangeListener(events::add);

        new DeleteCardPresenter(vm).prepareFailView("nope");

        assertEquals("nope", vm.getError());
        assertEquals("", vm.getMessage());
        assertEquals(1, events.size());
        assertEquals(DeleteCardViewModel.ERROR, events.get(0).getPropertyName());
        assertEquals("nope", events.get(0).getNewValue());
    }

    @Test
    void viewModel_successAfterError_clearsError() {
        DeleteCardViewModel vm = new DeleteCardViewModel();
        vm.setError("nope");
        vm.setSuccess(1, 2, "Card deleted.");
        assertEquals("", vm.getError());
    }

    @Test
    void viewModel_removedListenerNoLongerHearsEvents() {
        DeleteCardViewModel vm = new DeleteCardViewModel();
        List<PropertyChangeEvent> events = new ArrayList<>();
        java.beans.PropertyChangeListener listener = events::add;
        vm.addPropertyChangeListener(listener);
        vm.removePropertyChangeListener(listener);

        vm.setError("x");
        assertTrue(events.isEmpty());
    }
}
