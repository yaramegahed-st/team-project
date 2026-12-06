package use_case.import_deck;

import entity.Card;
import entity.Deck;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.session.CurrentUserAccess;


import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class ImportDeckInteractorTest {

  private final String FAKE_PATH = "src/resources/fixtures/fake_deck_path";
  private Deck deck;
  private FakeReader reader;
  private FakePresenter presenter;
  private FakeDAO dao;
  private String currentUser;
  private ImportDeckInteractor interactor;

  @BeforeEach
  void setUp() {
    currentUser = "owner";
    dao = new FakeDAO();
    reader = new FakeReader();
    presenter = new FakePresenter();
    CurrentUserAccess currentUserAccess = () -> currentUser;
    interactor = new ImportDeckInteractor(dao, reader, presenter, currentUserAccess);
  }

  @Test
  void currentUser_importsDeck() {
    ImportDeckInputData input = new ImportDeckInputData(FAKE_PATH);

    interactor.execute(input);

    assertNull(presenter.error);
    assertNotNull(presenter.success);
    assertEquals("ImportedDeck", presenter.success.getDeckName());
    assertEquals(2, presenter.success.getCardCount());
    assertEquals(1, reader.readCalls);
    assertEquals(FAKE_PATH, reader.lastPath);

    Deck imported_deck = dao.inMemoryDeck;
    assertEquals(1, imported_deck.getId());
    assertEquals("ImportedDeck", imported_deck.getName());
    assertEquals(currentUser, imported_deck.getOwner());
    assertEquals(new ArrayList<String>(), imported_deck.getEditors());

    Card c1 = imported_deck.getCards().get(0);
    assertEquals(1, c1.getId());
    assertEquals("T1", c1.getTitle());
    assertEquals("Q1?", c1.getQuestion());
    assertEquals("A1!", c1.getAnswer());

    Card c2 = imported_deck.getCards().get(1);
    assertEquals(2, c2.getId());
    assertEquals("T2", c2.getTitle());
    assertEquals("Q2?", c2.getQuestion());
    assertEquals("A2!", c2.getAnswer());
  }

  @Test
  void nobodySignedIn_isRejected() {
    currentUser = null;

    ImportDeckInputData input = new ImportDeckInputData(FAKE_PATH);

    interactor.execute(input);
    assertEquals("Please sign in before importing a deck.", presenter.error);
    assertEquals(0, reader.readCalls);
  }

  @Test
  void blankFilePath_isRejected() {
    interactor.execute(new ImportDeckInputData("  "));
    assertEquals("Please provide the location of the file you want to import.", presenter.error);
    assertEquals(0, reader.readCalls);
  }

  @Test
  void readerFailure_isReportedWithItsMessage() {
      reader.fail = true;
      interactor.execute(new ImportDeckInputData(FAKE_PATH));
      assertEquals("Unable to import the file: disk full", presenter.error);
      assertNull(presenter.success);
  }

  // ---- fakes ----

  private static class FakeReader implements ImportDeckFileReader {
    int readCalls;
    String lastPath;
    boolean fail;

    @Override
    public ImportedDeckFileData read(String filePath) {
      readCalls++;
      if (fail) throw new ImportDeckException("disk full");
      lastPath = filePath;
      ArrayList<ImportedCardData> cards = new ArrayList<>();
      cards.add(new ImportedCardData("T1", "Q1?", "A1!"));
      cards.add(new ImportedCardData("T2", "Q2?", "A2!"));
      return new ImportedDeckFileData("ImportedDeck", cards);
    }
  }

  private static class FakePresenter implements ImportDeckOutputBoundary {
    ImportDeckOutputData success;
    String error;

    @Override
    public void prepareSuccessView(ImportDeckOutputData d) {
      success = d;
    }

    @Override
    public void prepareFailView(String e) {
      error = e;
    }
  }

  private static class FakeDAO implements ImportDeckDataAccessInterface {
    private Deck inMemoryDeck;
    private int nextCardId = 1;
    private int nextDeckId = 1;

    @Override
    public int generateDeckId() {
      return nextDeckId++;
    }

    @Override
    public int generateCardId() {
      return nextCardId++;
    }

    @Override
    public void saveDeck(Deck deck) {
      inMemoryDeck = deck;
    }
  }
}
