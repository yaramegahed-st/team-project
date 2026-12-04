package view.components;

/**
 * Called when the user changes a deck's access from its tile menu. May throw to refuse the change.
 */
public interface DeckAccessHandler {
    void accessChanged(int deckId, boolean isPublic, String permission);
}
