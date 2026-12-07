package use_case.import_deck;

import entity.Deck;

import java.util.ArrayList;

/** Read a deck from a file. Implemented in the data access layer. */
public interface ImportDeckFileReader {
  /**
   * @throws ImportDeckException if the file cannot be read
   */
  ImportedDeckFileData read(String filePath);
}
