package interface_adapter.access_deck;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

public class AccessDeckViewModel {
    public static final String DECK_ACCESSED = "deckAccessed";
    public static final String ERROR = "accessDeckError";

    private final PropertyChangeSupport support = new PropertyChangeSupport(this);

    private int deckId;
    private String deckName = "";
    private String error = "";

    public void setSuccess(int deckId, String deckName) {
        this.deckId = deckId;
        this.deckName = deckName;
        this.error = "";
        support.firePropertyChange(DECK_ACCESSED, null, deckId);
    }

    public void setError(String error) {
        this.error = error;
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

    public String getDeckName() {
        return deckName;
    }

    public String getError() {
        return error;
    }
}
