package interface_adapter.export_deck;

import java.util.function.Supplier;

import use_case.export_deck.ExportDeckInputBoundary;
import use_case.export_deck.ExportDeckInputData;

public class ExportDeckController {
  private final ExportDeckInputBoundary interactor;
  private final Supplier<String> currentUsername;

  public ExportDeckController(
      ExportDeckInputBoundary interactor, Supplier<String> currentUsername) {
    this.interactor = interactor;
    this.currentUsername = currentUsername;
  }

  public void execute(int deckId, String filePath) {
    interactor.execute(new ExportDeckInputData(currentUsername.get(), deckId, filePath));
  }
}
