package interface_adapter.delete_card;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

public class DeleteCardViewModel {
  public static final String CARD_DELETED = "cardDeleted";
  public static final String ERROR = "deleteCardError";

  private final PropertyChangeSupport support = new PropertyChangeSupport(this);

  private int deckId;
  private int cardId;
  private String message = "";
  private String errorMessage = "";

  public void setSuccess(int deckId, int cardId, String message) {
    this.deckId = deckId;
    this.cardId = cardId;
    this.message = message;
    this.errorMessage = "";

    support.firePropertyChange(CARD_DELETED, null, cardId);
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

  public int getCardId() {
    return cardId;
  }

  public String getMessage() {
    return message;
  }

  public String getError() {
    return errorMessage;
  }
}
