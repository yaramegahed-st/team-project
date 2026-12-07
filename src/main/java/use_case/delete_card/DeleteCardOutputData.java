package use_case.delete_card;

public class DeleteCardOutputData {
  private final int deckId;
  private final int cardId;

  public DeleteCardOutputData(int deckId, int cardId) {
    this.deckId = deckId;
    this.cardId = cardId;
  }

  public int getDeckId() {
    return deckId;
  }

  public int getCardId() {
    return cardId;
  }
}
