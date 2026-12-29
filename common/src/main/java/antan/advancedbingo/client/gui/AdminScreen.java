package antan.advancedbingo.client.gui;

import antan.advancedbingo.network.ActionPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

public final class AdminScreen extends BingoScreen {
    private static final int[] MIXES = {-1, 0, 25, 50, 75, 100};
    private String seed = "";

    public AdminScreen() {
        super("screen.advancedbingo.admin");
    }

    @Override
    protected void init() {
        super.init();
        EditBox box = new EditBox(font, left + 12, top + 40, 216, 20, Component.translatable("screen.advancedbingo.seed"));
        box.setMaxLength(20);
        box.setFilter(text -> text.matches("-?[0-9]*"));
        box.setValue(seed);
        box.setResponder(text -> seed = text);
        addRenderableWidget(box);
        button(12, 66, 108, "start", () -> send(ActionPayload.Action.START, seed, 0));
        button(120, 66, 108, "preview", () -> send(ActionPayload.Action.PREVIEW, seed, 0));
        button(12, 92, 108, "stop", () -> send(ActionPayload.Action.STOP, "", 0));
        button(120, 92, 108, "reload", () -> send(ActionPayload.Action.RELOAD, "", 0));
        for (int i = 0; i < MIXES.length; i++) {
            int value = MIXES[i];
            Component label = value < 0 ? Component.translatable("screen.advancedbingo.mix_natural") : Component.literal(value + "%");
            addRenderableWidget(new BingoButton(left + 12 + i % 3 * 72, top + 138 + i / 3 * 24, 72, label,
                    () -> send(ActionPayload.Action.MIX, "", value)));
        }
        button(156, 208, 72, "back", () -> minecraft.setScreen(new MenuScreen()));
    }

    private void button(int x, int y, int width, String key, Runnable run) {
        addRenderableWidget(new BingoButton(left + x, top + y, width, Component.translatable("screen.advancedbingo." + key), run));
    }

    @Override
    public void tick() {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, top + 12, BingoTextures.ACCENT);
        graphics.drawString(font, Component.translatable("screen.advancedbingo.seed"), left + 12, top + 29, BingoTextures.TEXT);
        graphics.drawString(font, Component.translatable("screen.advancedbingo.mix"), left + 12, top + 126, BingoTextures.TEXT);
    }
}
