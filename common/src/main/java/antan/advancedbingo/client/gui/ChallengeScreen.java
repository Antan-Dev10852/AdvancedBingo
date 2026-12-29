package antan.advancedbingo.client.gui;

import antan.advancedbingo.client.ClientMatchState;
import antan.advancedbingo.config.MatchMode;
import antan.advancedbingo.config.ServerConfig;
import antan.advancedbingo.config.WinCondition;
import antan.advancedbingo.network.ActionPayload;
import antan.advancedbingo.network.LobbyPayload;
import antan.advancedbingo.network.MatchOptions;
import antan.advancedbingo.network.OptionsPayload;
import dev.architectury.networking.NetworkManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

public final class ChallengeScreen extends BingoScreen {
    public ChallengeScreen() {
        super("screen.advancedbingo.challenge");
    }

    @Override
    protected void init() {
        super.init();
        LobbyPayload lobby = ClientMatchState.lobby();
        if (lobby == null) {
            return;
        }
        MatchOptions options = lobby.options();
        option(0, "mode", Component.translatable(options.teamMode() ? "screen.advancedbingo.mode_teams" : "screen.advancedbingo.mode_solo"),
                match -> match.teamMode = !match.teamMode);
        option(1, "size", Component.literal(options.boardSize() + "x" + options.boardSize()),
                match -> match.boardSize = match.boardSize >= ServerConfig.MAX_BOARD_SIZE ? ServerConfig.MIN_BOARD_SIZE : match.boardSize + 1);
        option(2, "win", Component.translatable("screen.advancedbingo.win." + options.winCondition().ordinal()),
                match -> match.winCondition = WinCondition.values()[(match.winCondition.ordinal() + 1) % WinCondition.values().length]);
        option(3, "lines", Component.literal(Integer.toString(options.linesToWin())),
                match -> match.linesToWin = match.linesToWin % (match.boardSize * 2 + 2) + 1);
        option(4, "time", Component.literal(Integer.toString(options.timeLimitMinutes())),
                match -> match.timeLimitMinutes = match.timeLimitMinutes >= 180 ? 0 : match.timeLimitMinutes + 15);
        option(5, "countdown", Component.literal(Integer.toString(options.countdownSeconds())),
                match -> match.countdownSeconds = match.countdownSeconds >= 60 ? 0 : match.countdownSeconds + 5);
        option(6, "lockout", onOff(options.lockout()), match -> match.lockout = !match.lockout);
        option(7, "shared", onOff(options.sharedCard()), match -> match.sharedCard = !match.sharedCard);
        option(8, "style", Component.translatable("screen.advancedbingo.style." + options.mode().ordinal()),
                match -> match.mode = MatchMode.values()[(match.mode.ordinal() + 1) % MatchMode.values().length]);

        BingoButton start = new BingoButton(left + 12, top + 208, 108, Component.translatable("screen.advancedbingo.start"), () -> send(ActionPayload.Action.START, "", 0));
        BingoButton stop = new BingoButton(left + 120, top + 208, 108, Component.translatable("screen.advancedbingo.stop"), () -> send(ActionPayload.Action.STOP, "", 0));
        start.active = lobby.canManage();
        stop.active = lobby.canManage();
        addRenderableWidget(start);
        addRenderableWidget(stop);
    }

    private static Component onOff(boolean value) {
        return Component.translatable(value ? "options.on" : "options.off");
    }

    private void option(int row, String key, Component value, Consumer<ServerConfig.Match> change) {
        Component label = Component.translatable("screen.advancedbingo.option." + key, value);
        BingoButton button = new BingoButton(left + 12, top + 24 + row * 20, 216, label, () -> {
            ServerConfig.Match match = new ServerConfig.Match();
            ClientMatchState.lobby().options().applyTo(match);
            change.accept(match);
            NetworkManager.sendToServer(new OptionsPayload(MatchOptions.from(match)));
        });
        button.active = ClientMatchState.lobby().canManage();
        addRenderableWidget(button);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, top + 10, BingoTextures.ACCENT);
    }
}
