package use_case.ask_assistant;

/**
 * Thrown by the data access layer when the assistant cannot answer. The message is safe to show to
 * the user.
 */
public class AskAssistantException extends RuntimeException {
  public AskAssistantException(String message) {
    super(message);
  }

  public AskAssistantException(String message, Throwable cause) {
    super(message, cause);
  }
}
