package use_case.ask_assistant;

import java.util.List;

/**
 * What the user can pick to ask the assistant about (just what the chooser needs to show).
 */
public class AskAssistantOptionsOutputData {
  private final List<Option> options;

  public AskAssistantOptionsOutputData(List<Option> options) {
    this.options = options;
  }

  public List<Option> getOptions() {
    return options;
  }

  /**
   * One choice in the chooser.
   */
  public static class Option {
    private final int id;
    private final String name;
    private final int cardCount;

    public Option(int id, String name, int cardCount) {
      this.id = id;
      this.name = name;
      this.cardCount = cardCount;
    }

    public int getId() {
      return id;
    }

    public String getName() {
      return name;
    }

    public int getCardCount() {
      return cardCount;
    }
  }
}
