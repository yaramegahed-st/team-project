package data_access;

import entity.Card;
import entity.Deck;
import use_case.export_deck.ExportDeckException;
import use_case.export_deck.ExportDeckFileWriter;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * Writes a deck as a CSV file (UTF-8): a table with three columns, Title, Front and Back. The first
 * row is the header, then there is one row per card (so a deck of 5 cards gives 5 rows under the
 * header). Fields with commas, quotes or line breaks are quoted, with quotes doubled (RFC 4180), so
 * the file opens correctly in spreadsheets and can be read back in later.
 */
public class CsvDeckFileWriter implements ExportDeckFileWriter {
    private static final String NEWLINE = "\r\n";

    @Override
    public void write(Deck deck, String filePath) {
        try (Writer writer = Files.newBufferedWriter(Paths.get(filePath), StandardCharsets.UTF_8)) {
            writer.write("Title,Front,Back" + NEWLINE);
            for (Card card : deck.getCards()) {
                writer.write(
                        field(card.getTitle())
                                + ","
                                + field(card.getQuestion())
                                + ","
                                + field(card.getAnswer())
                                + NEWLINE);
            }
        } catch (IOException | RuntimeException exception) {
            throw new ExportDeckException(exception.getMessage(), exception);
        }
    }

    static String field(String value) {
        String text = value == null ? "" : value;
        if (text.contains(",")
                || text.contains("\"")
                || text.contains("\n")
                || text.contains("\r")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }
}
