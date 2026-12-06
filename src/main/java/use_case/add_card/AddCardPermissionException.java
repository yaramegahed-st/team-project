package use_case.add_card;

/**
 * Thrown by the data layer when the user is not allowed to add cards to the deck.
 */
public class AddCardPermissionException extends RuntimeException {
  public AddCardPermissionException(String message) {
    super(message);
  }
}
