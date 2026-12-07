package use_case.import_deck;

import entity.Card;
import entity.Deck;

import java.util.List;

import use_case.add_deck.AddDeckDataAccessInterfaceException;
import use_case.session.CurrentUserAccess;

public class ImportDeckInteractor implements ImportDeckInputBoundary {
  private final ImportDeckDataAccessInterface dataAccess;
  private final ImportDeckFileReader fileReader;
  private final ImportDeckOutputBoundary presenter;
  private final CurrentUserAccess currentUserAccess;

  public ImportDeckInteractor(
      ImportDeckDataAccessInterface dataAccess,
      ImportDeckFileReader fileReader,
      ImportDeckOutputBoundary presenter,
      CurrentUserAccess currentUserAccess) {
    this.dataAccess = dataAccess;
    this.fileReader = fileReader;
    this.presenter = presenter;
    this.currentUserAccess = currentUserAccess;
  }

  @Override
  public void execute(ImportDeckInputData inputData) {
    String owner = currentUserAccess.getCurrentUserName();
    if (owner == null || owner.isBlank()) {
      presenter.prepareFailView("Please sign in before importing a deck.");
      return;
    }

    String filePath = inputData.getFilePath();
    if (filePath == null || filePath.isBlank()) {
      presenter.prepareFailView("Please provide the location of the file you want to import.");
      return;
    }

    ImportedDeckFileData importedDeckData;
    List<ImportedCardData> importedCardsData;

    try {
      importedDeckData = fileReader.read(filePath);
      importedCardsData = importedDeckData.getCards();

    } catch (ImportDeckException exception) {
      presenter.prepareFailView("Unable to import the file: " + exception.getMessage());
      return;
    }

    Deck importedDeck;

    try {
      int deckId = dataAccess.generateDeckId();
      importedDeck = new Deck(deckId, importedDeckData.getDeckName(), owner);

      for (ImportedCardData importedCardData : importedCardsData) {
        int cardId = dataAccess.generateCardId();
        importedDeck.add_card(
            new Card(
                cardId,
                importedCardData.getTitle(),
                importedCardData.getQuestion(),
                importedCardData.getAnswer()));
        }

      dataAccess.saveDeck(importedDeck);

    } catch (IllegalArgumentException | AddDeckDataAccessInterfaceException exception) {
      presenter.prepareFailView("Unable to import deck, please try again later.");
      return;
    }

    presenter.prepareSuccessView(
        new ImportDeckOutputData(importedDeck.getName(), filePath, importedDeck.getCards().size()));
  }
}
