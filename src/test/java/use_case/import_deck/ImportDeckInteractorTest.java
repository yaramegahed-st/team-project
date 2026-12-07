package use_case.import_deck;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import entity.Card;
import entity.Deck;
import java.util.ArrayList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class ImportDeckInteractorTest {

  private static final String FAKE_PATH = "src/resources/fixtures/fake_deck_path";
  private static final String OWNER = "owner";

  private FakeReader reader;
  private FakePresenter presenter;
  private FakeDao dao;
  private ImportDeckInteractor interactor;

  @BeforeEach
  void setUp() {
    dao = new FakeDao();
    reader = new FakeReader();
    presenter = new FakePresenter();
    interactor = new ImportDeckInteractor(dao, reader, presenter);
  }

  @Test
  void currentUser_importsDeck() {
    interactor.execute(new ImportDeckInputData(OWNER, FAKE_PATH));

    assertNull(presenter.error);
    assertNotNull(presenter.success);
    assertEquals("ImportedDeck", presenter.success.getDeckName());
    assertEquals(2, presenter.success.getCardCount());
    assertEquals(1, reader.readCalls);
    assertEquals(FAKE_PATH, reader.lastPath);

    final Deck importedDeck = dao.inMemoryDeck;
    assertEquals(1, importedDeck.getId());
    assertEquals("ImportedDeck", importedDeck.getName());
    assertEquals(OWNER, importedDeck.getOwner());
    assertEquals(new ArrayList<String>(), importedDeck.getEditors());

    final Card first = importedDeck.getCards().get(0);
    assertEquals(1, first.getId());
    assertEquals("T1", first.getTitle());
    assertEquals("Q1?", first.getQuestion());
    assertEquals("A1!", first.getAnswer());

    final Card second = importedDeck.getCards().get(1);
    assertEquals(2, second.getId());
    assertEquals("T2", second.getTitle());
    assertEquals("Q2?", second.getQuestion());
    assertEquals("A2!", second.getAnswer());
  }

  @Test
  void nobodySignedIn_isRejected() {
    interactor.execute(new ImportDeckInputData(null, FAKE_PATH));

    assertEquals("Please sign in before importing a deck.", presenter.error);
    assertEquals(0, reader.readCalls);
  }

  @Test
  void blankUsername_isRejected() {
    interactor.execute(new ImportDeckInputData("  ", FAKE_PATH));

    assertEquals("Please sign in before importing a deck.", presenter.error);
    assertEquals(0, reader.readCalls);
  }

  @Test
  void blankFilePath_isRejected() {
    interactor.execute(new ImportDeckInputData(OWNER, "  "));

    assertEquals("Please provide the location of the file you want to import.", presenter.error);
    assertEquals(0, reader.readCalls);
  }

  @Test
  void readerFailure_isReportedWithItsMessage() {
    reader.fail = true;

    interactor.execute(new ImportDeckInputData(OWNER, FAKE_PATH));

    assertEquals("Unable to import the file: disk full", presenter.error);
    assertNull(presenter.success);
  }

  @Test
  void saveFailure_isReported() {
    dao.failOnSave = true;

    interactor.execute(new ImportDeckInputData(OWNER, FAKE_PATH));

    assertEquals("Unable to import deck, please try again later.", presenter.error);
    assertNull(presenter.success);
  }

  // ---- fakes ----

  private static class FakeReader implements ImportDeckFileReader {
    private int readCalls;
    private String lastPath;
    private boolean fail;

    @Override
    public ImportedDeckFileData read(String filePath) {
      readCalls++;
      if (fail) {
        throw new ImportDeckException("disk full");
      }
      lastPath = filePath;
      final ArrayList<ImportedCardData> cards = new ArrayList<>();
      cards.add(new ImportedCardData("T1", "Q1?", "A1!"));
      cards.add(new ImportedCardData("T2", "Q2?", "A2!"));
      return new ImportedDeckFileData("ImportedDeck", cards);
    }
  }

  private static class FakePresenter implements ImportDeckOutputBoundary {
    private ImportDeckOutputData success;
    private String error;

    @Override
    public void prepareSuccessView(ImportDeckOutputData data) {
      success = data;
    }

    @Override
    public void prepareFailView(String message) {
      error = message;
    }
  }

  private static class FakeDao implements ImportDeckDataAccessInterface {
    private Deck inMemoryDeck;
    private boolean failOnSave;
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
      if (failOnSave) {
        throw new IllegalStateException("disk error");
      }
      inMemoryDeck = deck;
    }
  }
}
