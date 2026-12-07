package data_access;

/**
 * Thrown by the deck repository when the user is not allowed to change a deck or folder. Use cases
 * with their own permission rules throw their own exceptions instead (for example {@code
 * AddCardPermissionException}).
 */
public class DeckPermissionException extends RuntimeException {
  public DeckPermissionException(String message) {
    super(message);
  }
}
