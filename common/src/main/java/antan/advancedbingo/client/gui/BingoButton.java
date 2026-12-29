package antan.advancedbingo.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

public final class BingoButton extends AbstractButton {
    private final Runnable action;

    public BingoButton(int x, int y, int width, Component message, Runnable action) {
        super(x, y, width, 20, message);
        this.action = action;
    }

    @Override
    public void onPress() {
        action.run();
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        String suffix = !active ? "_off" : isHoveredOrFocused() ? "_hover" : "";
        BingoTextures.draw(graphics, "button_" + width + suffix, getX(), getY(), width, height);
        graphics.drawCenteredString(Minecraft.getInstance().font, getMessage(), getX() + width / 2, getY() + 6, BingoTextures.TEXT);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
