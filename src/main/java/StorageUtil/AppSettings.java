
package StorageUtil;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class AppSettings {

    private static final Path SETTINGS_PATH =
            Path.of("config.properties");

    private static final String LAST_FILE_KEY = "lastCsvFile";

    public static String getLastFile() {

        Properties properties = new Properties();

        if (!Files.exists(SETTINGS_PATH)) {
            return null;
        }

        try (InputStream input = Files.newInputStream(SETTINGS_PATH)) {
            properties.load(input);
            return properties.getProperty(LAST_FILE_KEY);
        } catch (IOException ex) {
            return null;
        }
    }

    public static void saveLastFile(String filePath) {

        Properties properties = new Properties();
        properties.setProperty(LAST_FILE_KEY, filePath);

        try (OutputStream output = Files.newOutputStream(SETTINGS_PATH)) {
            properties.store(output, "Room Reservation settings");
        } catch (IOException ex) {
            throw new RuntimeException("Не удалось сохранить настройки", ex);
        }
    }
}

