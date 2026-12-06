package use_case.ask_assistant;

/**
 * Asks for the list of things the signed-in user can pick to ask the assistant about.
 */
public class AskAssistantOptionsInputData {
  private final String username;

  public AskAssistantOptionsInputData(String username) {
    this.username = username;
  }

  /**
   * The signed-in user (null or blank if nobody is signed in).
   */
  public String getUsername() {
    return username;
  }
}
