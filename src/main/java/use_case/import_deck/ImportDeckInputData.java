package use_case.import_deck;

/**
 * The input of the Import Deck use case.
 */
public class ImportDeckInputData {
  private final String username;
  private final String filePath;

  /**
   * Creates the input data.
   *
   * @param username the signed-in user who will own the deck (null or blank if nobody is)
   * @param filePath where the file to import is
   */
  public ImportDeckInputData(String username, String filePath) {
    this.username = username;
    this.filePath = filePath;
  }

  public String getUsername() {
    return username;
  }

  public String getFilePath() {
    return filePath;
  }
}
