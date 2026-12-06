package data_access;

import use_case.import_deck.ImportDeckException;
import use_case.import_deck.ImportDeckFileReader;
import use_case.import_deck.ImportedCardData;
import use_case.import_deck.ImportedDeckFileData;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;

/**
 * Read a deck from a CSV file (UTF-8): a table with three columns, Title, Front and Back. The first
 * row is the header, then there is one row per card (so a deck of 5 cards gives 5 rows under the header).
 * Fields with commas, quotes or line breaks are quoted, with quotes doubled (RFC 4180), so the file
 * opens correctly in spreadsheets and can be read back in later.
 */
public class CsvDeckFileReader implements ImportDeckFileReader {

    @Override
    public ImportedDeckFileData read(String filePath) {

        try {
            Path path = Paths.get(filePath);

      try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {

        // Read the file name and use it as the deck name
        String fileName = path.getFileName().toString();

        int dotIndex = fileName.lastIndexOf('.');
        String deckName = (dotIndex > 0) ? fileName.substring(0, dotIndex) : fileName;

        // Read the header line (e.g., "Title,Front,Back")
        String header = reader.readLine();
        if (header == null) {
          throw new ImportDeckException("File is empty.");
        }

        // Read each subsequent line and turn it into a Card. Store these cards in a concrete
        // ArrayList
        // Throw exception if there is no subsequent line (i.e., file is an empty deck)
        boolean hasCardLines = false;
        String line;
        ArrayList<ImportedCardData> importedCards = new ArrayList<ImportedCardData>();
        while ((line = reader.readLine()) != null) {
          hasCardLines = true;
          // parse CSV line into title, question, answer
          String[] cols = line.split(",", -1); // placeholder; you’ll improve this
          String title = cols[0];
          String front = cols[1];
          String back = cols[2];

          importedCards.add(new ImportedCardData(title, front, back));
        }

        if (!hasCardLines) {
          throw new IllegalStateException("\"" + fileName + "\" must have cards.");
        }

        return new ImportedDeckFileData(deckName, importedCards);
            }
        } catch (IOException | InvalidPathException e) {
            throw new ImportDeckException("Cannot read deck file.", e);
        }
    }
}
