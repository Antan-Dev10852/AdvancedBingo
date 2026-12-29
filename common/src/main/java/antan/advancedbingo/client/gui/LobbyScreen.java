package antan.advancedbingo.client.gui;

import antan.advancedbingo.client.ClientMatchState;
import antan.advancedbingo.network.ActionPayload;
import antan.advancedbingo.network.LeaderboardPayload;
import antan.advancedbingo.network.LobbyPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

public final class LobbyScreen extends BingoScreen {
    private enum Tab {
        PLAY,
        LEADERS,
        HELP
    }

    private Tab tab = Tab.PLAY;

    public LobbyScreen() {
        super("screen.advancedbingo.lobby");
    }

    @Override
    protected void init() {
        super.init();
        for (Tab value : Tab.values()) {
            String key = "screen.advancedbingo.tab." + value.ordinal();
            BingoButton button = new BingoButton(left + 12 + value.ordinal() * 72, top + 24, 72, Component.translatable(key), () -> {
                tab = value;
                rebuildWidgets();
            });
            button.active = tab != value;
            addRenderableWidget(button);
        }
        LobbyPayload lobby = ClientMatchState.lobby();
        if (tab == Tab.LEADERS) {
            addRenderableWidget(new BingoButton(left + 12, top + 212, 108, Component.translatable("screen.advancedbingo.sort"), () -> {
                int ranking = ClientMatchState.stats() == null ? 0 : ClientMatchState.stats().ranking();
                send(ActionPayload.Action.STATS, "", ranking + 1);
            }));
            if (ClientMatchState.lastSummary() != null) {
                addRenderableWidget(new BingoButton(left + 120, top + 212, 108, Component.translatable("screen.advancedbingo.last_match"),
                        () -> minecraft.setScreen(new SummaryScreen(ClientMatchState.lastSummary()))));
            }
        }
        if (tab != Tab.PLAY || lobby == null) {
            return;
        }
        Component join = Component.translatable(lobby.options().teamMode() ? "screen.advancedbingo.teams" : "screen.advancedbingo.join_solo");
        addRenderableWidget(new BingoButton(left + 12, top + 180, 108, join, () -> {
            if (lobby.options().teamMode()) {
                minecraft.setScreen(new TeamScreen());
            } else {
                send(ActionPayload.Action.SOLO, "", 0);
            }
        }));
        Component ready = Component.translatable(lobby.youReady() ? "screen.advancedbingo.unready" : "screen.advancedbingo.ready");
        addRenderableWidget(new BingoButton(left + 120, top + 180, 108, ready, () -> send(ActionPayload.Action.READY, "", 0)));
        addRenderableWidget(new BingoButton(left + 12, top + 204, 216, Component.translatable("screen.advancedbingo.challenge"),
                () -> minecraft.setScreen(new ChallengeScreen())));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, top + 10, BingoTextures.ACCENT);
        LobbyPayload lobby = ClientMatchState.lobby();
        if (tab == Tab.HELP) {
            int y = top + 52;
            for (FormattedCharSequence line : font.split(Component.translatable("screen.advancedbingo.help"), 216)) {
                graphics.drawString(font, line, left + 12, y, BingoTextures.TEXT);
                y += 11;
            }
        } else if (tab == Tab.LEADERS) {
            LeaderboardPayload stats = ClientMatchState.stats();
            if (stats != null) {
                graphics.drawString(font, Component.translatable("screen.advancedbingo.ranking." + stats.ranking()), left + 12, top + 50, BingoTextures.ACCENT);
                int y = top + 63;
                for (LeaderboardPayload.Row row : stats.rows()) {
                    graphics.drawString(font, line(row), left + 12, y, BingoTextures.TEXT);
                    y += 13;
                }
                graphics.drawString(font, line(stats.own()), left + 12, top + 198, BingoTextures.ACCENT);
            }
        } else if (lobby != null) {
            int y = top + 56;
            graphics.drawString(font, Component.translatable("screen.advancedbingo.ready_count", lobby.ready(), lobby.needed()), left + 12, y, BingoTextures.ACCENT);
            graphics.drawString(font, Component.translatable(lobby.autoStart() ? "screen.advancedbingo.auto_on" : "screen.advancedbingo.auto_off"), left + 12, y + 14, BingoTextures.TEXT);
            int players = lobby.teams().stream().mapToInt(team -> team.members().size()).sum();
            graphics.drawString(font, Component.translatable("screen.advancedbingo.joined_count", players), left + 12, y + 28, BingoTextures.TEXT);
        }
    }

    private String line(LeaderboardPayload.Row row) {
        String fastest = row.fastest() == 0 ? "-" : String.format("%d:%02d", row.fastest() / 60, row.fastest() % 60);
        Component text = Component.translatable("screen.advancedbingo.leader", row.name(), row.wins(), row.games(), row.squares(), fastest);
        return font.plainSubstrByWidth(text.getString(), 216);
    }
}
