package minesweeper;

import javax.swing.filechooser.FileSystemView;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Saves the player's settings to a small text file, so the game remembers them next time. */
public final class SettingConfig {

    private static final Path FILE = documentsFolder().resolve("HsMineS").resolve("settings.properties");

    /** The real "Documents" folder (also works when Windows moves it into OneDrive). */
    private static Path documentsFolder() {
        java.io.File documents = FileSystemView.getFileSystemView().getDefaultDirectory();
        if (documents != null && documents.isDirectory()) {
            return documents.toPath();
        }
        return Path.of(System.getProperty("user.home"));
    }

    private static final Properties values = new Properties();

    private SettingConfig() {
    }

    public static Path getFile() {
        return FILE;
    }

    // ================= LOAD / SAVE =================

    public static void load() {
        if (!Files.exists(FILE)) {
            System.out.println("[Settings] No saved settings yet, using defaults");
            return;
        }
        try (Reader reader = Files.newBufferedReader(FILE)) {
            values.load(reader);
            System.out.println("[Settings] Loaded from " + FILE);
        } catch (IOException e) {
            System.out.println("[Settings] Cannot read " + FILE + ": " + e.getMessage());
        }
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE)) {
                values.store(writer, GameInfo.TITLE + " " + GameInfo.VERSION + " settings");
            }
            System.out.println("[Settings] Saved to " + FILE);
        } catch (IOException e) {
            System.out.println("[Settings] Cannot save " + FILE + ": " + e.getMessage());
        }
    }

    // ================= READ =================

    public static int getInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(values.getProperty(key));
        } catch (NumberFormatException e) {   // missing or not a number
            return defaultValue;
        }
    }

    public static boolean getBoolean(String key, boolean defaultValue) {
        String value = values.getProperty(key);
        return value == null ? defaultValue : Boolean.parseBoolean(value);
    }

    public static String getString(String key, String defaultValue) {
        return values.getProperty(key, defaultValue);
    }

    public static boolean has(String key) {
        return values.containsKey(key);
    }

    // ================= WRITE =================

    public static void put(String key, Object value) {
        values.setProperty(key, String.valueOf(value));
    }

    public static void remove(String key) {
        values.remove(key);
    }
}