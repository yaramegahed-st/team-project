package use_case.export_deck;

public class ExportDeckOutputData {
  private final String deckName;
  private final String filePath;
  private final int cardCount;

  public ExportDeckOutputData(String deckName, String filePath, int cardCount) {
    this.deckName = deckName;
    this.filePath = filePath;
    this.cardCount = cardCount;
  }

  public String getDeckName() {
    return deckName;
  }

  public String getFilePath() {
    return filePath;
  }

  public int getCardCount() {
    return cardCount;
  }
}
