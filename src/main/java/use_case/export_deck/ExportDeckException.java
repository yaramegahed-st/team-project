package use_case.export_deck;

public class ExportDeckException extends RuntimeException {
  public ExportDeckException(String message) {
    super(message);
  }

  public ExportDeckException(String message, Throwable cause) {
    super(message, cause);
  }
}
