package antan.advancedbingo.client.gui;

import antan.advancedbingo.network.ActionPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

public final class ToolsScreen extends BingoScreen {
    private String draft = "";

    public ToolsScreen() {
        super("screen.advancedbingo.tools");
    }

    @Override
    protected void init() {
        super.init();
        EditBox message = new EditBox(font, left + 12, top + 30, 216, 20, Component.translatable("screen.advancedbingo.message"));
        message.setMaxLength(200);
        message.setValue(draft);
        message.setResponder(text -> draft = text);
        addRenderableWidget(message);
        addRenderableWidget(new BingoButton(left + 12, top + 56, 216, Component.translatable("screen.advancedbingo.send"), () -> {
            if (!draft.isBlank()) {
                send(ActionPayload.Action.CHAT, draft, 0);
                draft = "";
                rebuildWidgets();
            }
        }));
        action(0, "ping", ActionPayload.Action.PING);
        action(1, "backpack", ActionPayload.Action.BACKPACK);
        action(2, "reroll", ActionPayload.Action.REROLL);
        action(3, "draw", ActionPayload.Action.DRAW);
        addRenderableWidget(new BingoButton(left + 156, top + 208, 72, Component.translatable("gui.back"), () -> minecraft.setScreen(new MenuScreen())));
    }

    private void action(int row, String key, ActionPayload.Action action) {
        addRenderableWidget(new BingoButton(left + 12, top + 90 + row * 26, 216, Component.translatable("screen.advancedbingo." + key), () -> {
            onClose();
            send(action, "", 0);
        }));
    }

    @Override
    public void tick() {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, top + 12, BingoTextures.ACCENT);
    }
}
