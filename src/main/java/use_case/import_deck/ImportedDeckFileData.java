package use_case.import_deck;

import java.util.List;

public class ImportedDeckFileData {
    private String deckName;
    private List<ImportedCardData> cards;

    public ImportedDeckFileData(String deckName, List<ImportedCardData> cards) {
        this.deckName = deckName;
        this.cards = cards;
    }

    public String getDeckName() {return deckName;}

    public List<ImportedCardData> getCards() {return  cards;}

}
