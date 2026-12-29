package antan.advancedbingo.config;

import antan.advancedbingo.AdvancedBingo;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import dev.architectury.platform.Platform;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.Supplier;

public final class ConfigFile<T extends BingoConfig> {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final String fileName;
    private final Class<T> type;
    private final Supplier<T> defaults;
    private T value;

    public ConfigFile(String fileName, Class<T> type, Supplier<T> defaults) {
        this.fileName = fileName;
        this.type = type;
        this.defaults = defaults;
        this.value = defaults.get();
    }

    public T get() {
        return value;
    }

    public void update() {
        value.validate();
        save(Platform.getConfigFolder().resolve(AdvancedBingo.MOD_ID).resolve(fileName));
    }

    public void load() {
        Path path = Platform.getConfigFolder().resolve(AdvancedBingo.MOD_ID).resolve(fileName);
        T loaded = null;
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                loaded = GSON.fromJson(reader, type);
            } catch (IOException | JsonParseException exception) {
                AdvancedBingo.LOGGER.error("Could not read {}, using defaults", path, exception);
                backUp(path);
            }
        }
        value = loaded == null ? defaults.get() : loaded;
        value.validate();
        save(path);
    }

    private void backUp(Path path) {
        try {
            Files.copy(path, path.resolveSibling(fileName + ".bak"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            AdvancedBingo.LOGGER.error("Could not back up {}", path, exception);
        }
    }

    private void save(Path path) {
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(value), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            AdvancedBingo.LOGGER.error("Could not save {}", path, exception);
        }
    }
}
