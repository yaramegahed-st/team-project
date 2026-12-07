package interface_adapter.import_deck;

import java.util.function.Supplier;
import use_case.import_deck.ImportDeckInputBoundary;
import use_case.import_deck.ImportDeckInputData;

/**
 * The controller for the Import Deck use case.
 */
public class ImportDeckController {
  private final ImportDeckInputBoundary interactor;
  private final Supplier<String> currentUsername;

  /**
   * Creates the controller.
   *
   * @param interactor the Import Deck interactor
   * @param currentUsername says who is signed in
   */
  public ImportDeckController(
      ImportDeckInputBoundary interactor, Supplier<String> currentUsername) {
    this.interactor = interactor;
    this.currentUsername = currentUsername;
  }

  /**
   * Imports the deck stored in a file.
   *
   * @param filePath where the file is
   */
  public void execute(String filePath) {
    interactor.execute(new ImportDeckInputData(currentUsername.get(), filePath));
  }
}
