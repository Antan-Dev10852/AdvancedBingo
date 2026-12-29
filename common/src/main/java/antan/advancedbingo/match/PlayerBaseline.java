package antan.advancedbingo.match;

import antan.advancedbingo.goal.Goal;
import antan.advancedbingo.goal.GoalType;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class PlayerBaseline {
    private final Map<Item, Integer> crafted = new HashMap<>();

    public static PlayerBaseline capture(ServerPlayer player, Iterable<Goal> goals) {
        PlayerBaseline baseline = new PlayerBaseline();
        for (Goal goal : goals) {
            if (goal.type() == GoalType.CRAFT) {
                Item item = BuiltInRegistries.ITEM.get(goal.target());
                baseline.crafted.put(item, player.getStats().getValue(Stats.ITEM_CRAFTED.get(item)));
            } else if (goal.type() == GoalType.ADVANCEMENT) {
                revoke(player, goal);
            }
        }
        return baseline;
    }

    public Map<String, Integer> save() {
        Map<String, Integer> values = new HashMap<>();
        crafted.forEach((item, count) -> values.put(BuiltInRegistries.ITEM.getKey(item).toString(), count));
        return values;
    }

    public static PlayerBaseline load(Map<String, Integer> values) {
        PlayerBaseline baseline = new PlayerBaseline();
        values.forEach((id, count) -> baseline.crafted.put(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)), count));
        return baseline;
    }

    public int craftedSince(ServerPlayer player, Item item) {
        int current = player.getStats().getValue(Stats.ITEM_CRAFTED.get(item));
        return current - crafted.computeIfAbsent(item, key -> current);
    }

    private static void revoke(ServerPlayer player, Goal goal) {
        AdvancementHolder holder = player.server.getAdvancements().get(goal.target());
        if (holder == null) {
            return;
        }
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(holder);
        List<String> criteria = new ArrayList<>();
        progress.getCompletedCriteria().forEach(criteria::add);
        criteria.forEach(criterion -> player.getAdvancements().revoke(holder, criterion));
    }
}
