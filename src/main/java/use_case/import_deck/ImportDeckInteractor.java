package use_case.import_deck;

import entity.Card;
import entity.Deck;
import java.util.List;

/**
 * The Import Deck interactor: reads a deck from a file and saves it for the signed-in user.
 */
public class ImportDeckInteractor implements ImportDeckInputBoundary {
  private final ImportDeckDataAccessInterface dataAccess;
  private final ImportDeckFileReader fileReader;
  private final ImportDeckOutputBoundary presenter;

  /**
   * Creates the interactor.
   *
   * @param dataAccess where the imported deck is saved
   * @param fileReader reads the file that is imported
   * @param presenter shows the result
   */
  public ImportDeckInteractor(
      ImportDeckDataAccessInterface dataAccess,
      ImportDeckFileReader fileReader,
      ImportDeckOutputBoundary presenter) {
    this.dataAccess = dataAccess;
    this.fileReader = fileReader;
    this.presenter = presenter;
  }

  @Override
  public void execute(ImportDeckInputData inputData) {
    final String owner = inputData.getUsername();
    if (owner == null || owner.isBlank()) {
      presenter.prepareFailView("Please sign in before importing a deck.");
      return;
    }

    final String filePath = inputData.getFilePath();
    if (filePath == null || filePath.isBlank()) {
      presenter.prepareFailView("Please provide the location of the file you want to import.");
      return;
    }

    final ImportedDeckFileData importedDeckData;
    try {
      importedDeckData = fileReader.read(filePath);
    } catch (ImportDeckException exception) {
      presenter.prepareFailView("Unable to import the file: " + exception.getMessage());
      return;
    }

    final Deck importedDeck;
    try {
      importedDeck = new Deck(dataAccess.generateDeckId(), importedDeckData.getDeckName(), owner);
      final List<ImportedCardData> importedCardsData = importedDeckData.getCards();
      for (ImportedCardData importedCardData : importedCardsData) {
        importedDeck.add_card(
            new Card(
                dataAccess.generateCardId(),
                importedCardData.getTitle(),
                importedCardData.getQuestion(),
                importedCardData.getAnswer()));
      }
      dataAccess.saveDeck(importedDeck);
    } catch (RuntimeException exception) {
      // saving can fail for any storage reason; the use case does not need to know which
      presenter.prepareFailView("Unable to import deck, please try again later.");
      return;
    }

    presenter.prepareSuccessView(
        new ImportDeckOutputData(importedDeck.getName(), filePath, importedDeck.getCards().size()));
  }
}
