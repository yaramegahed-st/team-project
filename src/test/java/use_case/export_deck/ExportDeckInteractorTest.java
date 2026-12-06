package use_case.export_deck;

import entity.Card;
import entity.Deck;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ExportDeckInteractorTest {

    private Deck deck;
    private FakeWriter writer;
    private FakePresenter presenter;
    private String currentUser;
    private Set<String> allowed;
    private ExportDeckInteractor interactor;

    @BeforeEach
    void setUp() {
        deck = new Deck(1, "Spanish", "alice");
        deck.add_card(new Card(1, "q1", "a1"));
        deck.add_card(new Card(2, "q2", "a2"));
        writer = new FakeWriter();
        presenter = new FakePresenter();
        currentUser = "alice";
        allowed = new HashSet<>(Set.of("alice"));
        ExportDeckDataAccessInterface dao =
                new ExportDeckDataAccessInterface() {
                    public Optional<Deck> findDeck(int id) {
                        return id == 1 ? Optional.of(deck) : Optional.empty();
                    }

                    public boolean canEditDeck(int deckId, String username) {
                        return allowed.contains(username);
                    }
                };
        interactor = new ExportDeckInteractor(dao, writer, presenter);
    }

    @Test
    void owner_exportsDeck() {
        interactor.execute(new ExportDeckInputData(currentUser, 1, "/tmp/spanish.csv"));

        assertNull(presenter.error);
        assertNotNull(presenter.success);
        assertEquals("Spanish", presenter.success.getDeckName());
        assertEquals("/tmp/spanish.csv", presenter.success.getFilePath());
        assertEquals(2, presenter.success.getCardCount());
        assertEquals(1, writer.writeCalls);
        assertEquals("/tmp/spanish.csv", writer.lastPath);
    }

    /**
     * Pins current behavior: export is gated by canEditDeck, and members who joined with a
     * permission code now pass that check. Change this if export should stay owner/editor-only.
     */
    @Test
    void memberWhoMayEdit_canExport() {
        currentUser = "dave";
        allowed.add("dave");
        interactor.execute(new ExportDeckInputData(currentUser, 1, "/tmp/spanish.csv"));

        assertNull(presenter.error);
        assertNotNull(presenter.success);
        assertEquals(1, writer.writeCalls);
    }

    @Test
    void userWithoutEditPermission_isRejected() {
        currentUser = "erin";
        interactor.execute(new ExportDeckInputData(currentUser, 1, "/tmp/spanish.csv"));

        assertEquals("You do not have permission to export this deck.", presenter.error);
        assertNull(presenter.success);
        assertEquals(0, writer.writeCalls);
    }

    @Test
    void nobodySignedIn_isRejected() {
        currentUser = null;
        interactor.execute(new ExportDeckInputData(currentUser, 1, "/tmp/spanish.csv"));
        assertEquals("Please sign in before exporting a deck.", presenter.error);
        assertEquals(0, writer.writeCalls);
    }

    @Test
    void blankFilePath_isRejected() {
        interactor.execute(new ExportDeckInputData(currentUser, 1, "  "));
        assertEquals("Please choose where to save the file.", presenter.error);
        assertEquals(0, writer.writeCalls);
    }

    @Test
    void unknownDeck_fails() {
        interactor.execute(new ExportDeckInputData(currentUser, 99, "/tmp/x.csv"));
        assertEquals("Deck does not exist.", presenter.error);
        assertEquals(0, writer.writeCalls);
    }

    @Test
    void deckWithNoCards_fails() {
        deck.getCards().clear();
        interactor.execute(new ExportDeckInputData(currentUser, 1, "/tmp/x.csv"));
        assertEquals("\"Spanish\" has no cards to export yet.", presenter.error);
        assertNull(presenter.success);
        assertEquals(0, writer.writeCalls);
    }

    @Test
    void writerFailure_isReportedWithItsMessage() {
        writer.fail = true;
        interactor.execute(new ExportDeckInputData(currentUser, 1, "/tmp/x.csv"));
        assertEquals("Unable to save the file: disk full", presenter.error);
        assertNull(presenter.success);
    }

    // ---- fakes ----

    private static class FakeWriter implements ExportDeckFileWriter {
        int writeCalls;
        String lastPath;
        boolean fail;

        @Override
        public void write(Deck deck, String filePath) {
            writeCalls++;
            if (fail) {
                throw new ExportDeckException("disk full");
            }
            lastPath = filePath;
        }
    }

    private static class FakePresenter implements ExportDeckOutputBoundary {
        ExportDeckOutputData success;
        String error;

        @Override
        public void prepareSuccessView(ExportDeckOutputData d) {
            success = d;
        }

        @Override
        public void prepareFailView(String e) {
            error = e;
        }
    }
}
