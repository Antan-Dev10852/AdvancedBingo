package antan.advancedbingo.compat.cobblemon;

import dev.architectury.platform.Platform;
import net.minecraft.resources.ResourceLocation;

public final class CobblemonIds {
    public static final String MOD_ID = "cobblemon";

    private CobblemonIds() {
    }

    public static boolean loaded() {
        return Platform.isModLoaded(MOD_ID);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
