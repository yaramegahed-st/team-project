package interface_adapter.add_deck;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

public class AddDeckViewModel {
  public static final String VIEW_NAME = "addDeck";
  public static final String DECK_ADDED = "deckAdded";
  public static final String ERROR = "error";

  private final PropertyChangeSupport support = new PropertyChangeSupport(this);

  private int deckId;
  private String name = "";
  private String owner = "";
  private String errorMessage = "";
  private String message = "";

  public void setSuccess(int deckId, String name, String owner, String message) {
    this.deckId = deckId;
    this.name = name;
    this.owner = owner;
    this.message = message;
    this.errorMessage = "";

    support.firePropertyChange(DECK_ADDED, null, deckId);
  }

  public void setError(String errorMessage) {
    this.errorMessage = errorMessage;
    this.message = "";

    support.firePropertyChange(ERROR, null, errorMessage);
  }

  public void addPropertyChangeListener(PropertyChangeListener listener) {
    support.addPropertyChangeListener(listener);
  }

  public void removePropertyChangeListener(PropertyChangeListener listener) {
    support.removePropertyChangeListener(listener);
  }

  public int getDeckId() {
    return deckId;
  }

  public String getName() {
    return name;
  }

  public String getOwner() {
    return owner;
  }

  public String getError() {
    return errorMessage;
  }

  public String getMessage() {
    return message;
  }
}
