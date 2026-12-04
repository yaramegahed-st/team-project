package integration;

import data_access.FileDeckRepository;
import entity.Deck;
import interface_adapter.access_deck.AccessDeckController;
import interface_adapter.access_deck.AccessDeckPresenter;
import interface_adapter.access_deck.AccessDeckViewModel;
import interface_adapter.add_card.AddCardController;
import interface_adapter.add_card.AddCardPresenter;
import interface_adapter.add_card.AddCardViewModel;
import interface_adapter.delete_card.DeleteCardController;
import interface_adapter.delete_card.DeleteCardPresenter;
import interface_adapter.delete_card.DeleteCardViewModel;
import interface_adapter.edit_card.EditCardController;
import interface_adapter.edit_card.EditCardPresenter;
import interface_adapter.edit_card.EditCardViewModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.access_deck.AccessDeckInteractor;
import use_case.add_card.AddCardInteractor;
import use_case.delete_card.DeleteCardInteractor;
import use_case.edit_card.EditCardInteractor;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Real interactors, presenters and file-backed data access: join a deck by code, then edit and
 * delete cards.
 */
class MemberAccessIntegrationTest {

    @TempDir Path tempDir;

    private Path json;
    private FileDeckRepository repo;
    private String currentUser;

    private AccessDeckViewModel accessVm;
    private AddCardViewModel addVm;
    private EditCardViewModel editVm;
    private DeleteCardViewModel deleteVm;

    private AccessDeckController access;
    private AddCardController add;
    private EditCardController edit;
    private DeleteCardController delete;

    private int deckId;
    private int cardId;

    @BeforeEach
    void setUp() {
        json = tempDir.resolve("members.json");
        repo = new FileDeckRepository(json.toString());
        currentUser = "alice";

        accessVm = new AccessDeckViewModel();
        addVm = new AddCardViewModel();
        editVm = new EditCardViewModel();
        deleteVm = new DeleteCardViewModel();

        access =
                new AccessDeckController(
                        new AccessDeckInteractor(
                                repo, new AccessDeckPresenter(accessVm), () -> currentUser));
        add =
                new AddCardController(
                        new AddCardInteractor(
                                repo, new AddCardPresenter(addVm), () -> currentUser, repo));
        edit =
                new EditCardController(
                        new EditCardInteractor(
                                repo, new EditCardPresenter(editVm), () -> currentUser, repo));
        delete =
                new DeleteCardController(
                        new DeleteCardInteractor(
                                repo, new DeleteCardPresenter(deleteVm), () -> currentUser, repo));

        // alice makes a private deck with one card
        deckId = repo.generateDeckId();
        repo.saveDeck(new Deck(deckId, "Spanish", "alice"));
        repo.setAccess(deckId, false, "hola123");
        add.execute(deckId, "Hola", "Say hello", "Hola");
        assertEquals("", addVm.getError());
        cardId = addVm.getCardId();
    }

    @Test
    void joinWithCode_thenEditCard_changesAliceDeck() {
        currentUser = "bob";
        access.execute("hola123");
        assertEquals("", accessVm.getError());
        assertEquals(deckId, accessVm.getDeckId());
        assertEquals("Spanish", accessVm.getDeckName());

        edit.execute(deckId, cardId, "Hola", "Say hello (informal)", "Hola!");
        assertEquals("", editVm.getError());

        var card = new FileDeckRepository(json.toString()).findCard(deckId, cardId).orElseThrow();
        assertEquals("Say hello (informal)", card.getQuestion());
        assertEquals("Hola!", card.getAnswer());
    }

    @Test
    void joinWithCode_thenDeleteCard_removesItFromAliceDeck() {
        currentUser = "bob";
        access.execute("hola123");

        delete.execute(deckId, cardId);
        assertEquals("", deleteVm.getError());
        assertEquals(cardId, deleteVm.getCardId());

        assertTrue(new FileDeckRepository(json.toString()).findCard(deckId, cardId).isEmpty());
    }

    @Test
    void joinWithCode_thenAddCard_worksToo() {
        currentUser = "bob";
        access.execute("hola123");

        add.execute(deckId, "Adios", "Say bye", "Adios");
        assertEquals("", addVm.getError());
        assertEquals(2, repo.findDeck(deckId).orElseThrow().getCards().size());
    }

    @Test
    void userWhoNeverEnteredTheCode_cannotEditOrDelete() {
        currentUser = "carol";

        edit.execute(deckId, cardId, "Hacked", "Hacked", "Hacked");
        assertTrue(editVm.getError().contains("permission"));

        delete.execute(deckId, cardId);
        assertTrue(deleteVm.getError().contains("permission"));

        var card = repo.findCard(deckId, cardId).orElseThrow();
        assertEquals("Say hello", card.getQuestion());
    }

    @Test
    void wrongCode_doesNotGrantAccess() {
        currentUser = "bob";
        access.execute("wrong");
        assertEquals("No deck was found with that permission.", accessVm.getError());

        delete.execute(deckId, cardId);
        assertTrue(deleteVm.getError().contains("permission"));
        assertTrue(repo.findCard(deckId, cardId).isPresent());
    }

    @Test
    void member_whoLeavesTheDeck_losesEditAccess() {
        currentUser = "bob";
        access.execute("hola123");
        repo.deleteDeck(deckId, "bob"); // what "delete" means for a non-owner: just leave

        delete.execute(deckId, cardId);
        assertTrue(deleteVm.getError().contains("permission"));
        assertTrue(repo.deckExists(deckId));
        assertTrue(repo.findCard(deckId, cardId).isPresent());
    }

    @Test
    void joiningTwice_isHarmless() {
        currentUser = "bob";
        access.execute("hola123");
        access.execute("hola123");
        assertEquals("", accessVm.getError());
        assertEquals(1, repo.findDeck(deckId).orElseThrow().getMembers().size());
    }

    @Test
    void ownerEnteringOwnCode_isToldToUseHomeScreen() {
        access.execute("hola123");
        assertEquals(
                "You already own this deck. Open it from your home screen.", accessVm.getError());
    }
}
