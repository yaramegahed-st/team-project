package use_case.edit_card;

public class EditCardOutputData {
    private final int deckId;
    private final int cardId;
    private final String title;
    private final String question;
    private final String answer;

    public EditCardOutputData(
            int deckId, int cardId, String title, String question, String answer) {
        this.deckId = deckId;
        this.cardId = cardId;
        this.title = title;
        this.question = question;
        this.answer = answer;
    }

    public int getDeckId() {
        return deckId;
    }

    public int getCardId() {
        return cardId;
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
}
