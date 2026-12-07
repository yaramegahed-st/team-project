package use_case.export_deck;

import entity.Deck;

import java.util.Optional;

public class ExportDeckInteractor implements ExportDeckInputBoundary {
  private final ExportDeckDataAccessInterface dataAccess;
  private final ExportDeckFileWriter fileWriter;
  private final ExportDeckOutputBoundary presenter;

  public ExportDeckInteractor(
      ExportDeckDataAccessInterface dataAccess,
      ExportDeckFileWriter fileWriter,
      ExportDeckOutputBoundary presenter) {
    this.dataAccess = dataAccess;
    this.fileWriter = fileWriter;
    this.presenter = presenter;
  }

  @Override
  public void execute(ExportDeckInputData inputData) {
    String username = inputData.getUsername();
    if (username == null || username.isBlank()) {
      presenter.prepareFailView("Please sign in before exporting a deck.");
      return;
    }

    String filePath = inputData.getFilePath();
    if (filePath == null || filePath.isBlank()) {
      presenter.prepareFailView("Please choose where to save the file.");
      return;
    }

    Optional<Deck> found = dataAccess.findDeck(inputData.getDeckId());
    if (found.isEmpty()) {
      presenter.prepareFailView("Deck does not exist.");
      return;
    }

    if (!dataAccess.canEditDeck(inputData.getDeckId(), username)) {
      presenter.prepareFailView("You do not have permission to export this deck.");
      return;
    }

    Deck deck = found.get();
    if (deck.getCards().isEmpty()) {
      presenter.prepareFailView("\"" + deck.getName() + "\" has no cards to export yet.");
      return;
    }

    try {
      fileWriter.write(deck, filePath);
    } catch (ExportDeckException exception) {
      presenter.prepareFailView("Unable to save the file: " + exception.getMessage());
      return;
    }

    presenter.prepareSuccessView(
        new ExportDeckOutputData(deck.getName(), filePath, deck.getCards().size()));
  }
}
