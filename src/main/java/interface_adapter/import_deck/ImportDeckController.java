package interface_adapter.export_deck;

import use_case.export_deck.ExportDeckInputBoundary;
import use_case.export_deck.ExportDeckInputData;

public class ExportDeckController {
  private final ExportDeckInputBoundary interactor;

  public ExportDeckController(ExportDeckInputBoundary interactor) {
    this.interactor = interactor;
  }

  public void execute(int deckId, String filePath) {
    interactor.execute(new ExportDeckInputData(deckId, filePath));
  }
}
