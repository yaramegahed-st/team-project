package use_case.edit_card;

/**
 * Thrown by the data layer when the user is not allowed to edit cards in the deck.
 */
public class EditCardPermissionException extends RuntimeException {
  public EditCardPermissionException(String message) {
    super(message);
  }
}
