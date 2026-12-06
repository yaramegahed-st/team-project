package use_case.ask_assistant;

import entity.Card;
import entity.Deck;

/**
 * Writes a deck out as plain text for the assistant to read.
 */
final class DeckContext {
  /**
   * About 7,000 words: plenty for a study deck, and small enough to stay within the free usage
   * limits.
   */
  static final int MAX_CHARS = 30_000;

  private static final int MAX_FIELD_CHARS = 1_000;

  private DeckContext() {
  }

  static String describe(Deck deck) {
    final int total = deck.getCards().size();
    final StringBuilder text = new StringBuilder();
    text.append("Deck name: ").append(deck.getName()).append('\n');
    text.append("Number of cards: ").append(total).append('\n');
    if (total == 0) {
      text.append("(This deck has no cards yet.)\n");
      return text.toString();
    }

    int shown = 0;
    for (Card card : deck.getCards()) {
      final String entry =
          "\nCard "
              + (shown + 1)
              + " - "
              + clip(card.getTitle())
              + "\n"
              + "Question: "
              + clip(card.getQuestion())
              + "\n"
              + "Answer: "
              + clip(card.getAnswer())
              + "\n";
      if (text.length() + entry.length() > MAX_CHARS) {
        break;
      }
      text.append(entry);
      shown++;
    }
    if (shown < total) {
      text.append("\n(Only the first ")
          .append(shown)
          .append(" of ")
          .append(total)
          .append(" cards are shown here because the deck is long.)\n");
    }
    return text.toString();
  }

  private static String clip(String value) {
    if (value == null) {
      return "";
    }
    final String trimmed = value.strip();
    return trimmed.length() <= MAX_FIELD_CHARS
        ? trimmed
        : trimmed.substring(0, MAX_FIELD_CHARS) + "...";
  }
}
