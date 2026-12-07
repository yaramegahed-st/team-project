package use_case.ask_assistant;

public class AskAssistantInputData {
  private final String username;
  private final String prompt;
  private final Integer deckId; // the deck the question is about, or null for a general question

  public AskAssistantInputData(String username, String prompt) {
    this(username, prompt, null);
  }

  public AskAssistantInputData(String username, String prompt, Integer deckId) {
    this.username = username;
    this.prompt = prompt;
    this.deckId = deckId;
  }

  /**
   * The signed-in user asking (null or blank if nobody is signed in).
   */
  public String getUsername() {
    return username;
  }

  public String getPrompt() {
    return prompt;
  }

  public Integer getDeckId() {
    return deckId;
  }
}
