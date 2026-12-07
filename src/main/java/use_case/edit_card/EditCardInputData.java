package use_case.edit_card;

public class EditCardInputData {
  private final String username;
  private final int deckId;
  private final int cardId;
  private final String title;
  private final String question;
  private final String answer;

  public EditCardInputData(
      String username, int deckId, int cardId, String title, String question, String answer) {
    this.username = username;
    this.deckId = deckId;
    this.cardId = cardId;
    this.title = title;
    this.question = question;
    this.answer = answer;
  }

  /**
   * The signed-in user editing the card (null or blank if nobody is signed in).
   */
  public String getUsername() {
    return username;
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
