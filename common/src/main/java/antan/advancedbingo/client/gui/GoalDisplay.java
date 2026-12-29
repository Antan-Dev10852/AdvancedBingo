package antan.advancedbingo.client.gui;

import antan.advancedbingo.compat.cobblemon.CobblemonIds;
import antan.advancedbingo.compat.cobblemon.CobblemonSpeciesLookup;
import antan.advancedbingo.goal.Goal;
import antan.advancedbingo.goal.GoalType;
import antan.advancedbingo.goal.HiddenGoal;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;

public final class GoalDisplay {
    private GoalDisplay() {
    }

    public static ItemStack icon(Goal goal) {
        if (goal.equals(HiddenGoal.INSTANCE)) {
            return new ItemStack(Items.GRAY_STAINED_GLASS_PANE);
        }
        return switch (goal.type()) {
            case OBTAIN, CRAFT -> new ItemStack(BuiltInRegistries.ITEM.get(goal.target()));
            case KILL -> mob(BuiltInRegistries.ENTITY_TYPE.get(goal.target()));
            case BIOME -> new ItemStack(GoalIcons.biome(goal.target()));
            case ADVANCEMENT -> new ItemStack(GoalIcons.advancement(goal.target()));
            case CATCH -> goal.target().getPath().equals("any") ? item("poke_ball") : CobblemonSpeciesLookup.icon(goal.target());
            case CATCH_TYPE -> item("great_ball");
            case EVOLVE -> item("fire_stone");
            case BATTLE -> item("ultra_ball");
            case APRICORN -> item("red_apricorn");
        };
    }

    private static ItemStack item(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.get(CobblemonIds.id(path)));
    }

    private static ItemStack mob(EntityType<?> type) {
        if (type == EntityType.ENDER_DRAGON) {
            return new ItemStack(Items.DRAGON_HEAD);
        }
        SpawnEggItem egg = SpawnEggItem.byId(type);
        return new ItemStack(egg == null ? Items.IRON_SWORD : egg);
    }

    public static Component name(Goal goal) {
        if (goal.equals(HiddenGoal.INSTANCE)) {
            return Component.translatable("goal.advancedbingo.hidden");
        }
        Component target = switch (goal.type()) {
            case OBTAIN, CRAFT -> BuiltInRegistries.ITEM.get(goal.target()).getDescription();
            case KILL -> BuiltInRegistries.ENTITY_TYPE.get(goal.target()).getDescription();
            case BIOME -> Component.translatable(goal.target().toLanguageKey("biome"));
            case ADVANCEMENT -> advancement(goal);
            case CATCH -> goal.target().getPath().equals("any")
                    ? Component.translatable("goal.advancedbingo.any_pokemon")
                    : CobblemonSpeciesLookup.name(goal.target());
            case CATCH_TYPE -> Component.translatable("cobblemon.type." + goal.target().getPath());
            case EVOLVE, BATTLE, APRICORN -> Component.empty();
        };
        String key = "goal.advancedbingo." + goal.type().getSerializedName();
        return switch (goal.type()) {
            case EVOLVE, BATTLE, APRICORN -> Component.translatable(key, goal.count());
            default -> Component.translatable(key, target, goal.count());
        };
    }

    private static Component advancement(Goal goal) {
        var connection = Minecraft.getInstance().getConnection();
        var holder = connection == null ? null : connection.getAdvancements().get(goal.target());
        if (holder != null && holder.value().display().isPresent()) {
            return holder.value().display().get().getTitle();
        }
        return Component.literal(goal.target().getPath().replace('/', ' ').replace('_', ' '));
    }

    public static boolean counted(Goal goal) {
        return goal.count() > 1 && goal.type() != GoalType.BIOME && goal.type() != GoalType.ADVANCEMENT;
    }
}
