package use_case.add_card;

public class AddCardInputData {
  private final String username;
  private final int deckId;
  private final String title;
  private final String question;
  private final String answer;

  public AddCardInputData(
      String username, int deckId, String title, String question, String answer) {
    this.username = username;
    this.deckId = deckId;
    this.title = title;
    this.question = question;
    this.answer = answer;
  }

  /**
   * The signed-in user adding the card (null or blank if nobody is signed in).
   */
  public String getUsername() {
    return username;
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
}
