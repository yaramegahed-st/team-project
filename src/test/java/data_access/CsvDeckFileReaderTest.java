package data_access;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.import_deck.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class CsvDeckFileReaderTest {
    private ImportDeckFileReader reader;

    @BeforeEach
    void setUp() {
        reader = new CsvDeckFileReader();
    }

    @Test
    void validFile_succeeds() {
        String filePath = "src/test/resources/fixtures/test_exported_deck.csv";
        ImportedDeckFileData importedDeckData = reader.read(filePath);

        assertEquals("test_exported_deck", importedDeckData.getDeckName());
        assertEquals(2, importedDeckData.getCards().size());

        ImportedCardData c1 = importedDeckData.getCards().get(0);
        assertEquals("Add titles...", c1.getTitle());
        assertEquals("Bonjour", c1.getQuestion());
        assertEquals("Hello", c1.getAnswer());

        ImportedCardData c2 = importedDeckData.getCards().get(1);
        assertEquals("Add title here...", c2.getTitle());
        assertEquals("Bonsoir", c2.getQuestion());
        assertEquals("Good evening", c2.getAnswer());
    }

    @Test
    void invalidPath_throwsImportDeckExceptionWithMessage() throws IOException {
        ImportDeckException ex = assertThrows(
                ImportDeckException.class,
                () -> reader.read("   ")
        );
        assertEquals("Cannot read deck file.", ex.getMessage());
    }

    @Test
    void emptyFile_throwsImportDeckExceptionWithMessage() throws IOException {
        Path emptyCsv = Files.createTempFile("empty_deck", ".csv");

        ImportDeckException ex = assertThrows(
                ImportDeckException.class,
                () -> reader.read(emptyCsv.toString())
        );
        assertEquals("File is empty.", ex.getMessage());
    }

    @Test
    void deckWithNoCards_throwsImportDeckExceptionWithMessage() {
        String filePath = "src/test/resources/fixtures/test_empty_deck.csv";

        IllegalStateException  ex = assertThrows(
                IllegalStateException .class,
                () -> reader.read(filePath)
        );
        assertEquals("\"test_empty_deck.csv\" must have cards.", ex.getMessage());;
    }
}
