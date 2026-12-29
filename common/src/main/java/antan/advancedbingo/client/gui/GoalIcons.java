package antan.advancedbingo.client.gui;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.Map;

public final class GoalIcons {
    private static final Map<String, Item> BIOMES = Map.ofEntries(
            Map.entry("plains", Items.SHORT_GRASS), Map.entry("forest", Items.OAK_SAPLING),
            Map.entry("river", Items.WATER_BUCKET), Map.entry("beach", Items.SAND),
            Map.entry("desert", Items.DEAD_BUSH), Map.entry("taiga", Items.SPRUCE_SAPLING),
            Map.entry("swamp", Items.LILY_PAD), Map.entry("savanna", Items.ACACIA_SAPLING),
            Map.entry("jungle", Items.JUNGLE_SAPLING), Map.entry("snowy_plains", Items.SNOWBALL),
            Map.entry("badlands", Items.RED_SAND), Map.entry("mushroom_fields", Items.RED_MUSHROOM),
            Map.entry("cherry_grove", Items.CHERRY_SAPLING), Map.entry("deep_dark", Items.SCULK),
            Map.entry("lush_caves", Items.FLOWERING_AZALEA));

    private static final Map<String, Item> ADVANCEMENTS = Map.ofEntries(
            Map.entry("story/mine_stone", Items.WOODEN_PICKAXE), Map.entry("story/upgrade_tools", Items.STONE_PICKAXE),
            Map.entry("story/smelt_iron", Items.IRON_INGOT), Map.entry("story/iron_tools", Items.IRON_PICKAXE),
            Map.entry("story/lava_bucket", Items.LAVA_BUCKET), Map.entry("story/enter_the_nether", Items.FLINT_AND_STEEL),
            Map.entry("story/enter_the_end", Items.ENDER_EYE), Map.entry("adventure/sleep_in_bed", Items.RED_BED),
            Map.entry("adventure/trade", Items.EMERALD), Map.entry("adventure/shoot_arrow", Items.BOW),
            Map.entry("husbandry/plant_seed", Items.WHEAT), Map.entry("husbandry/breed_an_animal", Items.HAY_BLOCK),
            Map.entry("husbandry/tame_an_animal", Items.LEAD), Map.entry("husbandry/fishy_business", Items.FISHING_ROD),
            Map.entry("nether/find_fortress", Items.NETHER_BRICKS), Map.entry("nether/find_bastion", Items.POLISHED_BLACKSTONE_BRICKS));

    private GoalIcons() {
    }

    public static Item biome(ResourceLocation id) {
        return BIOMES.getOrDefault(id.getPath(), Items.COMPASS);
    }

    public static Item advancement(ResourceLocation id) {
        return ADVANCEMENTS.getOrDefault(id.getPath(), Items.KNOWLEDGE_BOOK);
    }
}
