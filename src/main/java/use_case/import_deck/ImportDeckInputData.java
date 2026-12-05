package use_case.import_deck;

public class ExportDeckInputData {
  private final int deckId;
  private final String filePath;

  public ExportDeckInputData(int deckId, String filePath) {
    this.deckId = deckId;
    this.filePath = filePath;
  }

  public int getDeckId() {
    return deckId;
  }

  public String getFilePath() {
    return filePath;
  }
}
