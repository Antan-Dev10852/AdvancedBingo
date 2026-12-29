package antan.advancedbingo.goal;

import antan.advancedbingo.compat.cobblemon.CobblemonIds;
import antan.advancedbingo.compat.cobblemon.CobblemonSpeciesLookup;
import antan.advancedbingo.config.ServerConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class GoalPool {
    private GoalPool() {
    }

    public static List<Goal> collect(MinecraftServer server, ServerConfig config) {
        Map<String, Goal> goals = new LinkedHashMap<>();
        GoalManager.INSTANCE.lists().forEach((id, list) -> {
            if (config.goals.disabledLists.contains(id.toString()) || !allowed(list.dimension(), config)) {
                return;
            }
            for (Goal goal : list.goals()) {
                if (!config.goals.disabledTypes.contains(goal.type()) && exists(server, goal)) {
                    goals.put(goal.key(), goal);
                }
            }
        });
        return new ArrayList<>(goals.values());
    }

    private static boolean allowed(GoalDimension dimension, ServerConfig config) {
        return switch (dimension) {
            case OVERWORLD -> true;
            case NETHER -> config.gameplay.allowNether;
            case END -> config.gameplay.allowEnd;
        };
    }

    private static boolean exists(MinecraftServer server, Goal goal) {
        return switch (goal.type()) {
            case OBTAIN, CRAFT -> BuiltInRegistries.ITEM.containsKey(goal.target());
            case KILL -> BuiltInRegistries.ENTITY_TYPE.containsKey(goal.target());
            case BIOME -> server.registryAccess().registryOrThrow(Registries.BIOME).containsKey(goal.target());
            case ADVANCEMENT -> server.getAdvancements().get(goal.target()) != null;
            case CATCH -> CobblemonIds.loaded() && (goal.target().getPath().equals("any") || CobblemonSpeciesLookup.exists(goal.target()));
            case CATCH_TYPE, EVOLVE, BATTLE, APRICORN -> CobblemonIds.loaded();
        };
    }
}
