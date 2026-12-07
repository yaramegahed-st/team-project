package use_case.export_deck;

public class ExportDeckInputData {
  private final String username;
  private final int deckId;
  private final String filePath;

  public ExportDeckInputData(String username, int deckId, String filePath) {
    this.username = username;
    this.deckId = deckId;
    this.filePath = filePath;
  }

  /**
   * The signed-in user exporting the deck (null or blank if nobody is signed in).
   */
  public String getUsername() {
    return username;
  }

  public int getDeckId() {
    return deckId;
  }

  public String getFilePath() {
    return filePath;
  }
}
