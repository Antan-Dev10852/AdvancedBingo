package antan.advancedbingo.persistence;

import antan.advancedbingo.AdvancedBingo;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;

public final class JsonStore {
    private static final Gson GSON = new Gson();

    private JsonStore() {
    }

    private static Path path(MinecraftServer server, String name) {
        return server.getWorldPath(LevelResource.ROOT).resolve(AdvancedBingo.MOD_ID).resolve(name);
    }

    public static <T> Optional<T> read(MinecraftServer server, String name, Type type) {
        Path path = path(server, name);
        if (!Files.exists(path)) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable(GSON.fromJson(Files.readString(path, StandardCharsets.UTF_8), type));
        } catch (IOException | JsonParseException exception) {
            AdvancedBingo.LOGGER.error("Could not read {}", path, exception);
            move(path, path.resolveSibling(name + ".bak"));
            return Optional.empty();
        }
    }

    public static void write(MinecraftServer server, String name, Object value) {
        Path path = path(server, name);
        Path temporary = path.resolveSibling(name + ".tmp");
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(temporary, GSON.toJson(value), StandardCharsets.UTF_8);
            move(temporary, path);
        } catch (IOException exception) {
            AdvancedBingo.LOGGER.error("Could not save {}", path, exception);
        }
    }

    public static void delete(MinecraftServer server, String name) {
        try {
            Files.deleteIfExists(path(server, name));
        } catch (IOException exception) {
            AdvancedBingo.LOGGER.error("Could not delete {}", name, exception);
        }
    }

    private static void move(Path from, Path to) {
        try {
            Files.move(from, to, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            AdvancedBingo.LOGGER.error("Could not move {}", from, exception);
        }
    }
}
