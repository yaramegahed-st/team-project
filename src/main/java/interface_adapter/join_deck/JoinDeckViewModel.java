package interface_adapter.join_deck;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

public class JoinDeckViewModel {
  public static final String DECK_JOINED = "deckJoined";
  public static final String ERROR = "joinDeckError";

  private final PropertyChangeSupport support = new PropertyChangeSupport(this);

  private int deckId;
  private String deckName = "";
  private String errorMessage = "";

  public void setSuccess(int deckId, String deckName) {
    this.deckId = deckId;
    this.deckName = deckName;
    this.errorMessage = "";
    support.firePropertyChange(DECK_JOINED, null, deckId);
  }

  public void setError(String errorMe) {
    this.errorMessage = errorMe;
    support.firePropertyChange(ERROR, null, errorMe);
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

  public String getDeckName() {
    return deckName;
  }

  public String getError() {
    return errorMessage;
  }
}
