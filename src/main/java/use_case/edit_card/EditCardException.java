package use_case.edit_card;

/**
 * Thrown by the data layer when a card cannot be updated.
 */
public class EditCardException extends RuntimeException {
  public EditCardException(String message) {
    super(message);
  }
}
