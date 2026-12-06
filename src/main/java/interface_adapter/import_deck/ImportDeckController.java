package interface_adapter.import_deck;

import use_case.import_deck.ImportDeckInputBoundary;
import use_case.import_deck.ImportDeckInputData;

public class ImportDeckController {
  private final ImportDeckInputBoundary interactor;

  public ImportDeckController(ImportDeckInputBoundary interactor) {
    this.interactor = interactor;
  }

  public void execute(String filePath) {
    interactor.execute(new ImportDeckInputData(filePath));
  }
}
