package entity;

// how to ensure our card id is unique each time?

import java.util.ArrayList;

public class Deck {
    private final int deckId;
    private String deckName;
    private String owner;
    private ArrayList<String> editors;
    private ArrayList<Card> cards;
    private ArrayList<String>
            members; // users who entered the deck's permission: they can open and study it
    private boolean isPublic; // shown on the Explore Decks page when true
    private String permission = ""; // code needed to access a private deck
    private Integer folderId; // null = the home screen, otherwise the id of a Folder

    public Deck(int deckId, String deckName, String owner) {
        this.deckId = deckId;
        rename(deckName);
        this.owner = owner;
        this.editors = new ArrayList<>();
        this.cards = new ArrayList<>();
        this.members = new ArrayList<>();
    }

    public int getId() {
        return this.deckId;
    }

    public String getName() {
        return this.deckName;
    }

    public String getOwner() {
        return this.owner;
    }

    public ArrayList<String> getEditors() {
        return this.editors;
    }

    public void addEditors(String editor) {
        this.editors.add(editor);
    }

    public ArrayList<Card> getCards() {
        return this.cards;
    }

    public ArrayList<String> getMembers() {
        return this.members;
    }

    public void addMember(String member) {
        this.members.add(member);
    }

    public boolean isPublic() {
        return this.isPublic;
    }

    public String getPermission() {
        return this.permission;
    }

    public void setAccess(boolean isPublic, String permission) {
        this.isPublic = isPublic;
        this.permission = permission == null ? "" : permission;
    }

    public Integer getFolderId() {
        return this.folderId;
    }

    public void setFolderId(Integer folderId) {
        this.folderId = folderId;
    }

    public void add_card(Card card) {
        this.cards.add(card);
    }

    // Remove card logic
    public void remove_card(int id) {

        for (int i = 0; i < cards.size(); i++) {
            if (cards.get(i).getId() == id) {
                cards.remove(i);
                break;
            }
        } // end of for loop checking each card

        // if card not found silently return, add error message here
        return;
    }

    // add edit features
    public void rename(String newName) {
        if (newName == null || newName.trim().isEmpty()) {
            throw new IllegalArgumentException("Deck name cannot be blank");
        }
        this.deckName = newName;
    }
}
