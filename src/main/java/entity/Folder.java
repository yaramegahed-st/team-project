package entity;

/** A home-screen folder. Belongs to one user and holds decks (see Deck.getFolderId()). */
public class Folder {
    private final int id;
    private final String owner;
    private String name;

    public Folder(int id, String owner, String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Folder name cannot be blank");
        }
        this.id = id;
        this.owner = owner;
        this.name = name.trim();
    }

    public int getId() {
        return id;
    }

    public String getOwner() {
        return owner;
    }

    public String getName() {
        return name;
    }
}
