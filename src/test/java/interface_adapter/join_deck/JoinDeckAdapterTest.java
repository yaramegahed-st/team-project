package interface_adapter.join_deck;

import org.junit.jupiter.api.Test;
import use_case.join_deck.JoinDeckInputData;
import use_case.join_deck.JoinDeckOutputData;

import java.beans.PropertyChangeEvent;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JoinDeckAdapterTest {

    @Test
    void controller_buildsInputDataAndCallsInteractor() {
        List<JoinDeckInputData> received = new ArrayList<>();
        new JoinDeckController(received::add, () -> "bob").execute("hola123");

        assertEquals(1, received.size());
        assertEquals("hola123", received.get(0).getPermission());
        assertEquals("bob", received.get(0).getUsername());
    }

    @Test
    void presenter_success_populatesViewModelAndFiresDeckAccessed() {
        JoinDeckViewModel vm = new JoinDeckViewModel();
        List<PropertyChangeEvent> events = new ArrayList<>();
        vm.addPropertyChangeListener(events::add);

        new JoinDeckPresenter(vm)
                .prepareSuccessView(new JoinDeckOutputData(7, "Spanish", false));

        assertEquals(7, vm.getDeckId());
        assertEquals("Spanish", vm.getDeckName());
        assertEquals("", vm.getError());
        assertEquals(1, events.size());
        assertEquals(JoinDeckViewModel.DECK_JOINED, events.get(0).getPropertyName());
    }

    @Test
    void presenter_failure_setsErrorAndFiresError() {
        JoinDeckViewModel vm = new JoinDeckViewModel();
        List<PropertyChangeEvent> events = new ArrayList<>();
        vm.addPropertyChangeListener(events::add);

        new JoinDeckPresenter(vm).prepareFailView("No deck was found with that permission.");

        assertEquals("No deck was found with that permission.", vm.getError());
        assertEquals(1, events.size());
        assertEquals(JoinDeckViewModel.ERROR, events.get(0).getPropertyName());
    }

    @Test
    void viewModel_successAfterError_clearsError() {
        JoinDeckViewModel vm = new JoinDeckViewModel();
        vm.setError("nope");
        vm.setSuccess(1, "Deck");
        assertEquals("", vm.getError());
    }
}
