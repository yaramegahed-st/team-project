package use_case.edit_deck;

/**
 * Thrown by the data layer when a deck cannot be renamed.
 */
public class EditDeckException extends RuntimeException {
  public EditDeckException(String message) {
    super(message);
  }
}
