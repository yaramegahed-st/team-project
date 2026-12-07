package view.style;

import java.awt.Font;
import java.awt.FontFormatException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class FontLoader {
  private static final Logger LOGGER = Logger.getLogger(FontLoader.class.getName());

  /**
   * Each font file is read once; callers then just ask for the size they need.
   */
  private static final Map<String, Font> LOADED = new ConcurrentHashMap<>();

  private FontLoader() {
  }

  public static Font loadDamion(float size) {
    return load("/fonts/Damion-Regular.ttf", size);
  }

  public static Font loadAdlam(float size) {
    return load("/fonts/ADLaMDisplay-Regular.ttf", size);
  }

  // shared loading logic
  private static Font load(String resourcePath, float size) {
    return LOADED.computeIfAbsent(resourcePath, FontLoader::readFont).deriveFont(size);
  }

  /**
   * Reads the font from the classpath (so it also works from a jar), or falls back to a serif font.
   */
  private static Font readFont(String resourcePath) {
    try (InputStream stream = FontLoader.class.getResourceAsStream(resourcePath)) {
      if (stream == null) {
        LOGGER.warning(
            "Font not found on the classpath: " + resourcePath + " (using a fallback font)"
        );
        return fallback();
      }
      return Font.createFont(Font.TRUETYPE_FONT, stream);
    } catch (FontFormatException | IOException exception) {
      LOGGER.log(Level.WARNING,
          "Could not read font " + resourcePath + " (using a fallback font)",
          exception);
      return fallback();
    }
  }

  private static Font fallback() {
    return new Font(Font.SERIF, Font.PLAIN, 1); // sized by deriveFont(size) in load()
  }
}

// have to change the way loading happens if we were to create a jar file
