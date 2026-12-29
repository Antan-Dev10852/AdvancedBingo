package antan.advancedbingo.client.gui;

import antan.advancedbingo.client.ClientMatchState;
import antan.advancedbingo.network.LobbyPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

public final class MenuScreen extends BingoScreen {
    public MenuScreen() {
        super("screen.advancedbingo.menu");
    }

    @Override
    protected void init() {
        super.init();
        entry(0, "lobby", LobbyScreen::new);
        entry(1, "card", CardScreen::new);
        entry(2, "teams", TeamScreen::new);
        entry(3, "challenge", ChallengeScreen::new);
        entry(4, "tools", ToolsScreen::new);
        BingoButton admin = entry(5, "admin", AdminScreen::new);
        LobbyPayload lobby = ClientMatchState.lobby();
        admin.active = lobby != null && lobby.canManage();
    }

    private BingoButton entry(int row, String key, Supplier<Screen> screen) {
        return addRenderableWidget(new BingoButton(left + 12, top + 30 + row * 26, 216,
                Component.translatable("screen.advancedbingo." + key), () -> minecraft.setScreen(screen.get())));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, top + 12, BingoTextures.ACCENT);
    }
}
