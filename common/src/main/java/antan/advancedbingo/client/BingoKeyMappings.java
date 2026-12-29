package antan.advancedbingo.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.architectury.registry.client.keymappings.KeyMappingRegistry;
import net.minecraft.client.KeyMapping;

public final class BingoKeyMappings {
    private static final String CATEGORY = "key.categories.advancedbingo";

    public static final KeyMapping OPEN_CARD = create("open_card", InputConstants.KEY_B);
    public static final KeyMapping OPEN_MENU = create("open_menu", InputConstants.KEY_N);
    public static final KeyMapping TOGGLE_HUD = create("toggle_hud", InputConstants.KEY_H);
    public static final KeyMapping ENLARGE_HUD = create("enlarge_hud", InputConstants.KEY_J);

    public static final KeyMapping OPEN_LOBBY = create("open_lobby", InputConstants.KEY_L);

    public static final KeyMapping PING = create("ping", InputConstants.KEY_G);
    public static final KeyMapping BACKPACK = create("backpack", InputConstants.KEY_V);

    private BingoKeyMappings() {
    }

    private static KeyMapping create(String name, int key) {
        return new KeyMapping("key.advancedbingo." + name, InputConstants.Type.KEYSYM, key, CATEGORY);
    }

    public static void init() {
        KeyMappingRegistry.register(OPEN_CARD);
        KeyMappingRegistry.register(OPEN_MENU);
        KeyMappingRegistry.register(TOGGLE_HUD);
        KeyMappingRegistry.register(ENLARGE_HUD);
        KeyMappingRegistry.register(OPEN_LOBBY);
        KeyMappingRegistry.register(PING);
        KeyMappingRegistry.register(BACKPACK);
    }
}
