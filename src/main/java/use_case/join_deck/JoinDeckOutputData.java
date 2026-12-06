package use_case.join_deck;

public class JoinDeckOutputData {
  private final int deckId;
  private final String deckName;
  private final boolean alreadyHadAccess;

  public JoinDeckOutputData(int deckId, String deckName, boolean alreadyHadAccess) {
    this.deckId = deckId;
    this.deckName = deckName;
    this.alreadyHadAccess = alreadyHadAccess;
  }

  public int getDeckId() {
    return deckId;
  }

  public String getDeckName() {
    return deckName;
  }

  public boolean hadAccessBefore() {
    return alreadyHadAccess;
  }
}
