package interface_adapter.add_card;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

public class AddCardViewModel {
    public static final String CARD_ADDED = "cardAdded";
    public static final String ERROR = "error, unable to add card";
    private final PropertyChangeSupport support = new PropertyChangeSupport(this);

    private int cardId;
    private int deckId;
    private String title = "Card";
    private String question = "";
    private String answer = "";
    private String message = "";
    private String error = "";

    public void setSuccess(
            int cardId, int deckId, String title, String question, String answer, String message) {
        this.cardId = cardId;
        this.deckId = deckId;
        this.title = title;
        this.question = question;
        this.answer = answer;
        this.message = message;
        this.error = "";

        support.firePropertyChange(CARD_ADDED, null, null);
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

    public void setTitle(String title) {
        this.title = title;
    }

    public int getCardId() {
        return cardId;
    }

    public int getDeckId() {
        return deckId;
    }

    public String getTitle() {
        return title;
    }

    public String getQuestion() {
        return question;
    }

    public String getAnswer() {
        return answer;
    }

    public String getMessage() {
        return message;
    }

    public String getError() {
        return error;
    }
}
