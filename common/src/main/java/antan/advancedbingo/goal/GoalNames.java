package antan.advancedbingo.goal;

import antan.advancedbingo.compat.cobblemon.CobblemonIds;
import antan.advancedbingo.compat.cobblemon.CobblemonSpeciesLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

public final class GoalNames {
    private GoalNames() {
    }

    public static Component describe(MinecraftServer server, Goal goal) {
        String key = "goal.advancedbingo." + goal.type().getSerializedName();
        return switch (goal.type()) {
            case OBTAIN, CRAFT -> Component.translatable(key, BuiltInRegistries.ITEM.get(goal.target()).getDescription(), goal.count());
            case KILL -> Component.translatable(key, BuiltInRegistries.ENTITY_TYPE.get(goal.target()).getDescription(), goal.count());
            case BIOME -> Component.translatable(key, Component.translatable(goal.target().toLanguageKey("biome")));
            case ADVANCEMENT -> {
                var holder = server.getAdvancements().get(goal.target());
                Component title = holder != null && holder.value().display().isPresent()
                        ? holder.value().display().get().getTitle()
                        : Component.literal(goal.target().getPath());
                yield Component.translatable(key, title);
            }
            case CATCH -> Component.translatable(key, !CobblemonIds.loaded() || goal.target().getPath().equals("any")
                    ? Component.translatable("goal.advancedbingo.any_pokemon")
                    : CobblemonSpeciesLookup.name(goal.target()), goal.count());
            case CATCH_TYPE -> Component.translatable(key, Component.translatable("cobblemon.type." + goal.target().getPath()), goal.count());
            case EVOLVE, BATTLE, APRICORN -> Component.translatable(key, goal.count());
        };
    }
}
