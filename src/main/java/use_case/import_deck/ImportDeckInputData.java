package use_case.import_deck;

public class ImportDeckInputData {
  private final String filePath;

  public ImportDeckInputData(String filePath) {
    this.filePath = filePath;
  }

  public String getFilePath() {
    return filePath;
  }
}
