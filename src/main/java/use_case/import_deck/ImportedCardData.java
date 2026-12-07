package use_case.import_deck;

public class ImportedCardData {
    private String title;
    private String question;
    private String answer;

    public ImportedCardData(String title, String question, String answer) {
        this.title = title;
        this.question = question;
        this.answer = answer;
    }

    public String getTitle() {return title;}

    public String getQuestion() {return question;}

    public String getAnswer() {return answer;}
}
