package interface_adapter.export_deck;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

public class ExportDeckViewModel {
    public static final String DECK_EXPORTED = "deckExported";
    public static final String ERROR = "exportDeckError";

    private final PropertyChangeSupport support = new PropertyChangeSupport(this);

    private String message = "";
    private String error = "";

    public void setSuccess(String message) {
        this.message = message;
        this.error = "";
        support.firePropertyChange(DECK_EXPORTED, null, message);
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

    public String getMessage() {
        return message;
    }

    public String getError() {
        return error;
    }
}
