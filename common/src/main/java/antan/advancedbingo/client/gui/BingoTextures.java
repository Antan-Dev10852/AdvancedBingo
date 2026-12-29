package antan.advancedbingo.client.gui;

import antan.advancedbingo.AdvancedBingo;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

public final class BingoTextures {
    public static final int PANEL_WIDTH = 240;
    public static final int PANEL_HEIGHT = 236;
    public static final int TEXT = 0xFFE6F4F4;
    public static final int ACCENT = 0xFF40E0E0;

    private BingoTextures() {
    }

    public static void draw(GuiGraphics graphics, String name, int x, int y, int width, int height) {
        ResourceLocation texture = ResourceLocation.fromNamespaceAndPath(AdvancedBingo.MOD_ID, "textures/gui/" + name + ".png");
        graphics.blit(texture, x, y, 0.0F, 0.0F, width, height, width, height);
    }
}
