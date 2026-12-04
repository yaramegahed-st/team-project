package use_case.export_deck;

import entity.Deck;

/** Writes a deck to a file. Implemented in the data access layer. */
public interface ExportDeckFileWriter {
    /**
     * @throws ExportDeckException if the file cannot be written
     */
    void write(Deck deck, String filePath);
}
