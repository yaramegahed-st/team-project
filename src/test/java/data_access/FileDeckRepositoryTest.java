package data_access;

import use_case.add_card.AddCardPermissionException;
import use_case.edit_card.EditCardPermissionException;
import entity.Card;
import entity.Deck;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.edit_deck.EditDeckException;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

public class FileDeckRepositoryTest {

    @TempDir Path tempDir;

    private Path json;

    @BeforeEach
    void setUp() {
        json = tempDir.resolve("test_deckrepo.json");
    }

    @Test
    void saveDeck_persistsDeckToDisk() throws IOException {
        // arrange: first instance, add a deck using saveDeck
        FileDeckRepository repo0 = new FileDeckRepository(json.toString());
        int deckId = repo0.generateDeckId();
        Deck deck = new Deck(deckId, "Test deck", "owner");
        repo0.saveDeck(deck);

        // act: new instance reading the same file
        FileDeckRepository repo1 = new FileDeckRepository(json.toString());

        // assert: deck exists and is present with same data
        assertTrue(repo1.deckExists(deckId));
        Optional<Deck> loaded = repo1.findDeck(deckId);
        assertTrue(loaded.isPresent());
        assertEquals("Test deck", loaded.get().getName());
        assertEquals("owner", loaded.get().getOwner());
    }

    @Test
    void saveCard_allowedUsers_persistsCardToDisk() throws IOException {
        // arrange: first instance, add a deck (with a coworker editor) using saveDeck
        FileDeckRepository repo0 = new FileDeckRepository(json.toString());
        int deckId = repo0.generateDeckId();
        Deck deck = new Deck(deckId, "Test deck", "owner");
        deck.addEditors("coworker");
        repo0.saveDeck(deck);

        // act: owner adds a card (should not throw)
        int cardId1 = repo0.generateCardId();
        Card card1 = new Card(cardId1, "Q1?", "A1!");
        repo0.saveCard(deckId, card1, "owner");

        // act: new instance reading the same file
        FileDeckRepository repo1 = new FileDeckRepository(json.toString());

        // assert: owner can edit deck
        assertTrue(repo1.canEditDeck(deckId, "owner"));

        // assert: owner's added card is persisted
        assertTrue(repo1.deckExists(deckId));
        Optional<Card> loaded1 = repo1.findCard(deckId, cardId1);
        assertTrue(loaded1.isPresent());
        // default title is "Card"
        assertEquals("Card", loaded1.get().getTitle());
        assertEquals("Q1?", loaded1.get().getQuestion());
        assertEquals("A1!", loaded1.get().getAnswer());

        // act: coworker is added as an editor
        repo1.grantEditor(deckId, "coworker", "owner");
        repo1 =
                new FileDeckRepository(
                        json.toString()); // reload repo to ensure changes are persisted

        // assert: coworker can now edit the deck
        assertTrue(repo1.canEditDeck(deckId, "coworker"));
        assertFalse(repo1.canEditDeck(deckId, "stranger"));

        // act: coworker adds a card (should not throw)
        int cardId2 = repo1.generateCardId();
        Card card2 = new Card(cardId2, "T", "Q2?", "A2!");
        repo1.saveCard(deckId, card2, "coworker");

        // act: new instance reading the same file
        FileDeckRepository repo2 = new FileDeckRepository(json.toString());

        // assert: coworker's added card is persisted
        assertTrue(repo2.deckExists(deckId));
        Optional<Card> loaded2 = repo2.findCard(deckId, cardId2);
        assertTrue(loaded2.isPresent());
        assertEquals("T", loaded2.get().getTitle());
        assertEquals("Q2?", loaded2.get().getQuestion());
        assertEquals("A2!", loaded2.get().getAnswer());

        // assert: the owner's earlier card is still there
        assertTrue(repo2.findCard(deckId, cardId1).isPresent());
    }

    @Test
    void saveCard_notEditors_isRejected() throws IOException {
        // arrange: first instance, add a deck using saveDeck
        FileDeckRepository repo0 = new FileDeckRepository(json.toString());
        int deckId = repo0.generateDeckId();
        Deck deck = new Deck(deckId, "Test deck", "owner");
        repo0.saveDeck(deck);

        // act: others adds a card (should throw)
        int cardId = repo0.generateCardId();
        Card card = new Card(cardId, "Q?", "A!");
        assertThrows(AddCardPermissionException.class, () -> repo0.saveCard(deckId, card, "others"));

        // act: new instance reading the same file
        FileDeckRepository repo1 = new FileDeckRepository(json.toString());

        // assert: deck should exist
        assertTrue(repo1.deckExists(deckId));
        Optional<Card> loaded1 = repo1.findCard(deckId, cardId);
        // assert: card should not be added
        assertFalse(loaded1.isPresent());
    }

    @Test
    void nextDeckId_isUpdated() {
        FileDeckRepository repo = new FileDeckRepository(json.toString());

        // assert: nextDeckId is 1 by default
        int initialDeckId = repo.generateDeckId();
        assertEquals(1, initialDeckId);

        // act: save one deck with nextDeckId
        Deck deck = new Deck(initialDeckId, "Test deck", "owner");
        repo.saveDeck(deck);

        // assert: nextDeckId is advanced
        assertEquals(2, new FileDeckRepository(json.toString()).generateDeckId());
    }

    @Test
    void nextCardId_isUpdated() {
        FileDeckRepository repo = new FileDeckRepository(json.toString());

        // assert: nextCardId is 1 by default
        int initialCardId = repo.generateCardId();
        assertEquals(1, initialCardId);

        // act: save one deck with default nextDeckId and then add a card with initialCardId
        Deck deck = new Deck(repo.generateDeckId(), "Test deck", "owner");
        deck.add_card(new Card(initialCardId, "Q?", "A!"));
        repo.saveDeck(deck);

        // assert: nextCardId is advanced
        assertEquals(2, new FileDeckRepository(json.toString()).generateCardId());
    }

    @Test
    void renameDeck_owner_persistsDeckToDisk() throws IOException {
        // arrange: first instance, add a deck using saveDeck
        FileDeckRepository repo0 = new FileDeckRepository(json.toString());
        int deckId = repo0.generateDeckId();
        Deck deck = new Deck(deckId, "Test deck", "owner");
        repo0.saveDeck(deck);

        // act: owner renames the deck
        repo0.renameDeck(deckId, "French Basics", "owner");

        // act: new instance reading the same file
        FileDeckRepository repo1 = new FileDeckRepository(json.toString());

        // assert: deck exists and is present with same data
        assertTrue(repo1.deckExists(deckId));
        Optional<Deck> loaded = repo1.findDeck(deckId);
        assertTrue(loaded.isPresent());
        assertEquals("French Basics", loaded.get().getName());
        assertEquals("owner", loaded.get().getOwner());
    }

    @Test
    void renameDeck_notOwner_isRejected() throws IOException {
        // arrange: first instance, add a deck using saveDeck
        FileDeckRepository repo0 = new FileDeckRepository(json.toString());
        int deckId = repo0.generateDeckId();
        Deck deck = new Deck(deckId, "Test deck", "owner");
        repo0.saveDeck(deck);

        // act: others rename the deck
        assertThrows(
                EditDeckException.class,
                () -> repo0.renameDeck(deckId, "French Basics", "others"));

        // act: new instance reading the same file
        FileDeckRepository repo1 = new FileDeckRepository(json.toString());

        // assert: deck exists and is present with same data, not renamed
        assertTrue(repo1.deckExists(deckId));
        Optional<Deck> loaded = repo1.findDeck(deckId);
        assertTrue(loaded.isPresent());
        assertEquals("Test deck", loaded.get().getName());
        assertEquals("owner", loaded.get().getOwner());
    }

    @Test
    void renameDeck_unknownDeck_isRejected() throws IOException {
        // arrange: first instance, add a deck using saveDeck
        FileDeckRepository repo0 = new FileDeckRepository(json.toString());
        int deckId = 999;

        // act: others rename the deck
        assertThrows(
                EditDeckException.class,
                () -> repo0.renameDeck(deckId, "French Basics", "others"));

        // act: new instance reading the same file
        FileDeckRepository repo1 = new FileDeckRepository(json.toString());

        // assert: deck exists and is present with same data, not renamed
        assertFalse(repo1.deckExists(deckId));
    }

    @Test
    void updateCard_allowedUsers_persistsCardToDisk() throws IOException {
        // arrange: first instance, add a deck (with a coworker editor) using saveDeck
        FileDeckRepository repo0 = new FileDeckRepository(json.toString());
        int deckId = repo0.generateDeckId();
        Deck deck = new Deck(deckId, "Test deck", "owner");
        deck.addEditors("coworker");
        repo0.saveDeck(deck);

        // act: owner adds a card (should not throw)
        int cardId = repo0.generateCardId();
        Card card1 = new Card(cardId, "Q1?", "A1!");
        repo0.saveCard(deckId, card1, "owner");

        // act: owner modifies the card (should not throw)
        Card newCard1 = new Card(cardId, "P1?", "Q1!");
        repo0.updateCard(deckId, newCard1, "owner");

        // act: new instance reading the same file
        FileDeckRepository repo1 = new FileDeckRepository(json.toString());

        // assert: owner can edit deck
        assertTrue(repo1.canEditDeck(deckId, "owner"));

        // assert: owner's modification is persisted
        assertTrue(repo1.deckExists(deckId));
        Optional<Card> loaded1 = repo1.findCard(deckId, cardId);
        assertTrue(loaded1.isPresent());
        assertEquals("Card", loaded1.get().getTitle());
        assertEquals("P1?", loaded1.get().getQuestion());
        assertEquals("Q1!", loaded1.get().getAnswer());

        // act: coworker is added as an editor
        repo1.grantEditor(deckId, "coworker", "owner");
        repo1 =
                new FileDeckRepository(
                        json.toString()); // reload repo to ensure changes are persisted

        // assert: coworker can now edit the deck
        assertTrue(repo1.canEditDeck(deckId, "coworker"));

        // act: coworker modifies the same card (should not throw)
        Card newCard2 = new Card(cardId, "T", "P2?", "Q2!");
        repo1.updateCard(deckId, newCard2, "coworker");

        // act: new instance reading the same file
        FileDeckRepository repo2 = new FileDeckRepository(json.toString());

        // assert: coworker's modification is persisted
        assertTrue(repo2.deckExists(deckId));
        Optional<Card> loaded2 = repo2.findCard(deckId, cardId);
        assertTrue(loaded2.isPresent());
        assertEquals("T", loaded2.get().getTitle());
        assertEquals("P2?", loaded2.get().getQuestion());
        assertEquals("Q2!", loaded2.get().getAnswer());
    }

    @Test
    void updateCard_notEditors_isRejected() throws IOException {
        // arrange: first instance, add a deck using saveDeck
        FileDeckRepository repo0 = new FileDeckRepository(json.toString());
        int deckId = repo0.generateDeckId();
        Deck deck = new Deck(deckId, "Test deck", "owner");
        repo0.saveDeck(deck);

        // act: owner adds a card (should not throw)
        int cardId = repo0.generateCardId();
        Card card = new Card(cardId, "Q1?", "A1!");
        repo0.saveCard(deckId, card, "owner");

        // act: others modify the same card (should throw)
        Card card2 = new Card(cardId, "Malicious?", "Yes!");
        assertThrows(
                EditCardPermissionException.class, () -> repo0.updateCard(deckId, card2, "others"));

        // act: new instance reading the same file
        FileDeckRepository repo1 = new FileDeckRepository(json.toString());

        // assert: deck should exist
        assertTrue(repo1.deckExists(deckId));
        Optional<Card> loaded1 = repo1.findCard(deckId, cardId);
        // assert: card should exist but not modified
        assertTrue(loaded1.isPresent());
        assertEquals("Card", loaded1.get().getTitle());
        assertEquals("Q1?", loaded1.get().getQuestion());
        assertEquals("A1!", loaded1.get().getAnswer());
    }
}
