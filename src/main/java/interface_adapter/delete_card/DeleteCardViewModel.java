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
    private String error = "";

    public void setSuccess(int deckId, int cardId, String message) {
        this.deckId = deckId;
        this.cardId = cardId;
        this.message = message;
        this.error = "";

        support.firePropertyChange(CARD_DELETED, null, cardId);
    }

    public void setError(String error) {
        this.error = error;
        this.message = "";

        support.firePropertyChange(ERROR, null, error);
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
        return error;
    }
}
