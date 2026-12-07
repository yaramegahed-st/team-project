package entity;

/**
 * One turn of the conversation with the assistant.
 */
public class ChatMessage {
  public enum Role {
    USER,
    ASSISTANT
  }

  private final Role role;
  private final String text;

  private ChatMessage(Role role, String text) {
    this.role = role;
    this.text = text;
  }

  public static ChatMessage user(String text) {
    return new ChatMessage(Role.USER, text);
  }

  public static ChatMessage assistant(String text) {
    return new ChatMessage(Role.ASSISTANT, text);
  }

  public Role getRole() {
    return role;
  }

  public String getText() {
    return text;
  }

  public boolean isFromUser() {
    return role == Role.USER;
  }
}
