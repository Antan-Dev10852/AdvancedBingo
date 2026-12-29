package antan.advancedbingo.client.gui;

import antan.advancedbingo.client.ClientMatchState;
import antan.advancedbingo.network.ActionPayload;
import antan.advancedbingo.network.LobbyPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

public final class TeamScreen extends BingoScreen {
    private static final int PER_PAGE = 6;
    private int page;
    private String draft = "";

    public TeamScreen() {
        super("screen.advancedbingo.teams");
    }

    @Override
    protected void init() {
        super.init();
        LobbyPayload lobby = ClientMatchState.lobby();
        if (lobby == null) {
            return;
        }
        if (!lobby.options().teamMode()) {
            addRenderableWidget(new BingoButton(left + 12, top + 204, 108, Component.translatable("screen.advancedbingo.join_solo"), () -> send(ActionPayload.Action.SOLO, "", 0)));
        } else {
            EditBox name = new EditBox(font, left + 12, top + 180, 108, 20, Component.translatable("screen.advancedbingo.team_name"));
            name.setMaxLength(16);
            name.setFilter(text -> text.matches("[A-Za-z0-9_]*"));
            name.setValue(draft);
            name.setResponder(text -> draft = text);
            addRenderableWidget(name);
            addRenderableWidget(new BingoButton(left + 156, top + 180, 72, Component.translatable("screen.advancedbingo.create"), () -> send(ActionPayload.Action.CREATE_TEAM, draft, 0)));
            page = Math.clamp(page, 0, Math.max(0, (lobby.teams().size() - 1) / PER_PAGE));
            for (int row = 0; row < PER_PAGE && page * PER_PAGE + row < lobby.teams().size(); row++) {
                String team = lobby.teams().get(page * PER_PAGE + row).name();
                addRenderableWidget(new BingoButton(left + 156, top + 26 + row * 24, 72, Component.translatable("screen.advancedbingo.join"), () -> send(ActionPayload.Action.JOIN_TEAM, team, 0)));
            }
            addRenderableWidget(new BingoButton(left + 12, top + 204, 20, Component.literal("<"), () -> turn(-1)));
            addRenderableWidget(new BingoButton(left + 36, top + 204, 20, Component.literal(">"), () -> turn(1)));
        }
        addRenderableWidget(new BingoButton(left + 156, top + 204, 72, Component.translatable("screen.advancedbingo.leave"), () -> send(ActionPayload.Action.LEAVE_TEAM, "", 0)));
    }

    private void turn(int step) {
        page += step;
        rebuildWidgets();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, top + 10, BingoTextures.ACCENT);
        LobbyPayload lobby = ClientMatchState.lobby();
        if (lobby == null) {
            return;
        }
        for (int row = 0; row < PER_PAGE && page * PER_PAGE + row < lobby.teams().size(); row++) {
            LobbyPayload.Team team = lobby.teams().get(page * PER_PAGE + row);
            String text = team.name() + " (" + team.members().size() + "): " + String.join(", ", team.members());
            graphics.drawString(font, font.plainSubstrByWidth(text, 138), left + 12, top + 32 + row * 24, BingoTextures.TEXT);
        }
    }
}
