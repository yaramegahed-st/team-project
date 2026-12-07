package use_case.ask_assistant;

/**
 * What the assistant said, plus the id that continues the same conversation on the next question.
 */
public class AssistantReply {
  private final String text;
  private final String conversationId;

  public AssistantReply(String text, String conversationId) {
    this.text = text;
    this.conversationId = conversationId;
  }

  public String getText() {
    return text;
  }

  /**
   * May be null if the service did not return one (the next question then starts a fresh
   * conversation).
   */
  public String getConversationId() {
    return conversationId;
  }
}
