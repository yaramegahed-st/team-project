package interface_adapter.chatbot;

import java.util.ArrayList;
import java.util.List;

public class ChatbotState {
  /**
   * One line of the conversation, ready to display.
   */
  public static class Message {
    public final boolean fromUser;
    public final String text;
    public final boolean isError;

    public Message(boolean fromUser, String text, boolean isError) {
      this.fromUser = fromUser;
      this.text = text;
      this.isError = isError;
    }
  }

  private final List<Message> messages = new ArrayList<>();
  private boolean waiting = false; // true while the assistant is working

  public List<Message> getMessages() {
    return messages;
  }

  public void addMessage(boolean fromUser, String text, boolean isError) {
    messages.add(new Message(fromUser, text, isError));
  }

  public boolean isWaiting() {
    return waiting;
  }

  public void setWaiting(boolean waiting) {
    this.waiting = waiting;
  }
}
