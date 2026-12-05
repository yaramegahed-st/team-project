package use_case.import_deck;

public class ImportDeckException extends RuntimeException {
  public ImportDeckException(String message) {
    super(message);
  }

  public ImportDeckException(String message, Throwable cause) {
    super(message, cause);
  }
}
