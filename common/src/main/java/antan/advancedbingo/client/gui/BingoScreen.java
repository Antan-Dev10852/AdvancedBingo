package antan.advancedbingo.client.gui;

import antan.advancedbingo.client.ClientMatchState;
import antan.advancedbingo.network.ActionPayload;
import antan.advancedbingo.network.LobbyPayload;
import dev.architectury.networking.NetworkManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public abstract class BingoScreen extends Screen {
    protected int left;
    protected int top;
    private LobbyPayload seenLobby;

    protected BingoScreen(String key) {
        super(Component.translatable(key));
    }

    public static void send(ActionPayload.Action action, String text, int value) {
        NetworkManager.sendToServer(new ActionPayload(action, text, value));
    }

    @Override
    protected void init() {
        left = (width - BingoTextures.PANEL_WIDTH) / 2;
        top = (height - BingoTextures.PANEL_HEIGHT) / 2;
        seenLobby = ClientMatchState.lobby();
    }

    @Override
    public void tick() {
        if (seenLobby != ClientMatchState.lobby()) {
            rebuildWidgets();
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        BingoTextures.draw(graphics, "panel", left, top, BingoTextures.PANEL_WIDTH, BingoTextures.PANEL_HEIGHT);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
