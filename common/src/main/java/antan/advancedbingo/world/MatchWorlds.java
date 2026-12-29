package antan.advancedbingo.world;

import antan.advancedbingo.AdvancedBingo;
import antan.advancedbingo.mixin.MinecraftServerAccessor;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import net.minecraft.world.level.levelgen.PatrolSpawner;
import net.minecraft.world.level.levelgen.PhantomSpawner;
import net.minecraft.world.level.storage.DerivedLevelData;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

public final class MatchWorlds {
    public static final ResourceKey<Level> LOBBY = key("lobby");
    public static final ResourceKey<Level> OVERWORLD = key("match_overworld");
    public static final ResourceKey<Level> NETHER = key("match_nether");
    public static final ResourceKey<Level> END = key("match_end");

    private static final Map<ResourceKey<Level>, Long> SEEDS = new ConcurrentHashMap<>();
    private static WorldHooks hooks;

    private MatchWorlds() {
    }

    public static void setHooks(WorldHooks value) {
        hooks = value;
    }

    private static ResourceKey<Level> key(String name) {
        return ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(AdvancedBingo.MOD_ID, name));
    }

    public static OptionalLong seed(ResourceKey<Level> key) {
        Long seed = SEEDS.get(key);
        return seed == null ? OptionalLong.empty() : OptionalLong.of(seed);
    }

    public static boolean isMatch(ResourceKey<Level> key) {
        return key == OVERWORLD || key == NETHER || key == END;
    }

    public static ResourceKey<Level> vanillaKey(ResourceKey<Level> key) {
        if (key == OVERWORLD) {
            return Level.OVERWORLD;
        }
        if (key == NETHER) {
            return Level.NETHER;
        }
        return key == END ? Level.END : key;
    }

    public static ResourceKey<Level> counterpart(ResourceKey<Level> source, ResourceKey<Level> target) {
        if (!isMatch(source)) {
            return target;
        }
        if (target == Level.NETHER) {
            return NETHER;
        }
        return target == Level.END ? END : OVERWORLD;
    }

    public static void create(MinecraftServer server, long seed, boolean nether, boolean end, boolean fresh) {
        if (fresh) {
            server.getWorldData().setEndDragonFightData(EndDragonFight.Data.DEFAULT);
        }
        create(server, OVERWORLD, LevelStem.OVERWORLD, seed);
        if (nether) {
            create(server, NETHER, LevelStem.NETHER, seed);
        }
        if (end) {
            create(server, END, LevelStem.END, seed);
        }
    }

    private static void create(MinecraftServer server, ResourceKey<Level> key, ResourceKey<LevelStem> stemKey, long seed) {
        MinecraftServerAccessor accessor = (MinecraftServerAccessor) server;
        LevelStem stem = server.registryAccess().registryOrThrow(Registries.LEVEL_STEM).getOrThrow(stemKey);
        SEEDS.put(key, seed);
        ServerLevel level = new ServerLevel(server, accessor.advancedbingo$executor(), accessor.advancedbingo$storage(),
                new DerivedLevelData(server.getWorldData(), server.getWorldData().overworldData()), key, stem,
                accessor.advancedbingo$progressFactory().create(11), false, BiomeManager.obfuscateSeed(seed),
                key == OVERWORLD ? List.of(new PhantomSpawner(), new PatrolSpawner()) : List.of(), false, null);
        accessor.advancedbingo$levels().put(key, level);
        hooks.loaded(server, level);
    }

    public static void destroy(MinecraftServer server) {
        MinecraftServerAccessor accessor = (MinecraftServerAccessor) server;
        for (ResourceKey<Level> key : List.of(OVERWORLD, NETHER, END)) {
            ServerLevel level = accessor.advancedbingo$levels().get(key);
            if (level != null) {
                hooks.unloaded(server, level);
                accessor.advancedbingo$levels().remove(key);
                hooks.refresh(server);
                level.noSave = true;
                try {
                    level.close();
                } catch (IOException exception) {
                    AdvancedBingo.LOGGER.error("Could not close {}", key.location(), exception);
                }
            }
            delete(accessor.advancedbingo$storage().getDimensionPath(key));
            SEEDS.remove(key);
        }
    }

    private static void delete(Path directory) {
        if (!Files.exists(directory)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(directory)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(path);
            }
        } catch (IOException exception) {
            AdvancedBingo.LOGGER.error("Could not delete {}", directory, exception);
        }
    }
}
