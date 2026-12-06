package interface_adapter.ask_assistant;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;

import java.util.List;

/**
 * The conversation shown on the assistant screen. The presenter changes it from a background thread
 * and the view reads it on the UI thread, so every access to the state goes through the lock.
 */
public class AskAssistantViewModel {
  public static final String CHAT_CHANGED = "assistantChatChanged";

  private final PropertyChangeSupport support = new PropertyChangeSupport(this);

  private final List<ChatBubble> messages = new ArrayList<>();
  private final List<OptionInfo> options = new ArrayList<>();
  private boolean waiting;
  private int chatGeneration; // bumped when the conversation is cleared
  private int version;

  public void addMessage(ChatBubble message) {
    synchronized (this) {
      messages.add(message);
    }
    fireChanged();
  }

  public void setWaiting(boolean waiting) {
    synchronized (this) {
      this.waiting = waiting;
    }
    fireChanged();
  }

  public void setOptions(List<OptionInfo> newOptions) {
    synchronized (this) {
      options.clear();
      options.addAll(newOptions);
    }
    fireChanged();
  }

  /**
   * The decks the user can choose to ask about.
   */
  public synchronized List<OptionInfo> getOptions() {
    return new ArrayList<>(options);
  }

  public void clear() {
    synchronized (this) {
      messages.clear();
      waiting = false;
      chatGeneration++;
    }
    fireChanged();
  }

  /**
   * A copy of the messages so far, oldest first.
   */
  public synchronized List<ChatBubble> getMessages() {
    return new ArrayList<>(messages);
  }

  /**
   * True while the assistant is working on an answer.
   */
  public synchronized boolean isWaiting() {
    return waiting;
  }

  /**
   * Changes each time the conversation is cleared, so the view can tell "new chat" from "new
   * message".
   */
  public synchronized int getChatGeneration() {
    return chatGeneration;
  }

  public void addPropertyChangeListener(PropertyChangeListener listener) {
    support.addPropertyChangeListener(listener);
  }

  public void removePropertyChangeListener(PropertyChangeListener listener) {
    support.removePropertyChangeListener(listener);
  }

  private void fireChanged() {
    final int newVersion;
    synchronized (this) {
      newVersion = ++version;
    }
    support.firePropertyChange(CHAT_CHANGED, null, newVersion); // old value null: always fires
  }

  /**
   * One entry in the chooser: a deck the user can ask about.
   */
  public static class OptionInfo {
    private final int id;
    private final String name;
    private final int cardCount;

    public OptionInfo(int id, String name, int cardCount) {
      this.id = id;
      this.name = name;
      this.cardCount = cardCount;
    }

    public int getId() {
      return id;
    }

    public String getName() {
      return name;
    }

    public int getCardCount() {
      return cardCount;
    }
  }
}
