package use_case.add_deck;

public class AddDeckInputData {
  private final String username;
  private final String deckName;

  public AddDeckInputData(String username, String deckName) {
    this.username = username;
    this.deckName = deckName;
  }

  /**
   * The signed-in user creating the deck (null or blank if nobody is signed in).
   */
  public String getUsername() {
    return username;
  }

  public String getDeckName() {
    return deckName;
  }
}
