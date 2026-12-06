package use_case.delete_card;

public class DeleteCardInputData {
  private final String username;
  private final int deckId;
  private final int cardId;

  public DeleteCardInputData(String username, int deckId, int cardId) {
    this.username = username;
    this.deckId = deckId;
    this.cardId = cardId;
  }

  /**
   * The signed-in user deleting the card (null or blank if nobody is signed in).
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
}
