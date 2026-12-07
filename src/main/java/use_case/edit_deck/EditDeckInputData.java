package use_case.edit_deck;

public class EditDeckInputData {
  private final String username;
  private final int deckId;
  private final String name;

  public EditDeckInputData(String username, int deckId, String name) {
    this.username = username;
    this.deckId = deckId;
    this.name = name;
  }

  /**
   * The signed-in user renaming the deck (null or blank if nobody is signed in).
   */
  public String getUsername() {
    return username;
  }

  public int getDeckId() {
    return deckId;
  }

  public String getName() {
    return name;
  }
}
