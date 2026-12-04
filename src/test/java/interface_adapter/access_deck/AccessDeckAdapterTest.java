package interface_adapter.access_deck;

import org.junit.jupiter.api.Test;
import use_case.access_deck.AccessDeckInputData;
import use_case.access_deck.AccessDeckOutputData;

import java.beans.PropertyChangeEvent;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AccessDeckAdapterTest {

    @Test
    void controller_buildsInputDataAndCallsInteractor() {
        List<AccessDeckInputData> received = new ArrayList<>();
        new AccessDeckController(received::add).execute("hola123");

        assertEquals(1, received.size());
        assertEquals("hola123", received.get(0).getPermission());
    }

    @Test
    void presenter_success_populatesViewModelAndFiresDeckAccessed() {
        AccessDeckViewModel vm = new AccessDeckViewModel();
        List<PropertyChangeEvent> events = new ArrayList<>();
        vm.addPropertyChangeListener(events::add);

        new AccessDeckPresenter(vm)
                .prepareSuccessView(new AccessDeckOutputData(7, "Spanish", false));

        assertEquals(7, vm.getDeckId());
        assertEquals("Spanish", vm.getDeckName());
        assertEquals("", vm.getError());
        assertEquals(1, events.size());
        assertEquals(AccessDeckViewModel.DECK_ACCESSED, events.get(0).getPropertyName());
    }

    @Test
    void presenter_failure_setsErrorAndFiresError() {
        AccessDeckViewModel vm = new AccessDeckViewModel();
        List<PropertyChangeEvent> events = new ArrayList<>();
        vm.addPropertyChangeListener(events::add);

        new AccessDeckPresenter(vm).prepareFailView("No deck was found with that permission.");

        assertEquals("No deck was found with that permission.", vm.getError());
        assertEquals(1, events.size());
        assertEquals(AccessDeckViewModel.ERROR, events.get(0).getPropertyName());
    }

    @Test
    void viewModel_successAfterError_clearsError() {
        AccessDeckViewModel vm = new AccessDeckViewModel();
        vm.setError("nope");
        vm.setSuccess(1, "Deck");
        assertEquals("", vm.getError());
    }
}
