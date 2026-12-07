package use_case.delete_card;

/**
 * Thrown by the data layer when a card cannot be deleted.
 */
public class DeleteCardException extends RuntimeException {
  public DeleteCardException(String message) {
    super(message);
  }
}
