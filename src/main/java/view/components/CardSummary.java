package view.components;

/** Lightweight card data used by views. */
public class CardSummary {
    private final int id;
    private final String title;
    private final String question;
    private final String answer;

    public CardSummary(int id, String question, String answer) {
        this(id, "Card", question, answer);
    }

    public CardSummary(int id, String title, String question, String answer) {
        this.id = id;
        this.title = title == null ? "Card" : title;
        this.question = question == null ? "" : question;
        this.answer = answer == null ? "" : answer;
    }

    public int getId() {
        return id;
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
