package use_case.delete_card;

/**
 * Thrown by the data layer when the user is not allowed to delete cards from the deck.
 */
public class DeleteCardPermissionException extends RuntimeException {
  public DeleteCardPermissionException(String message) {
    super(message);
  }
}
