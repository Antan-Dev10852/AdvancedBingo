package antan.advancedbingo.client.gui;

import antan.advancedbingo.client.ClientMatchState;
import antan.advancedbingo.match.MatchState;
import antan.advancedbingo.match.TeamColors;
import antan.advancedbingo.network.ActionPayload;
import antan.advancedbingo.network.MatchSyncPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public final class CardScreen extends BingoScreen {
    private static final int CELL = 18;
    private int viewed = -1;

    public CardScreen() {
        super("screen.advancedbingo.card");
    }

    @Override
    protected void init() {
        super.init();
        int y = top + 212;
        addRenderableWidget(new BingoButton(left + 12, y, 72, Component.translatable("screen.advancedbingo.teams"), () -> minecraft.setScreen(new TeamScreen())));
        addRenderableWidget(new BingoButton(left + 84, y, 72, Component.translatable("screen.advancedbingo.challenge"), () -> minecraft.setScreen(new ChallengeScreen())));
        addRenderableWidget(new BingoButton(left + 156, y, 72, Component.translatable("screen.advancedbingo.vote"), () -> send(
                ClientMatchState.match().state() == MatchState.COUNTDOWN ? ActionPayload.Action.REROLL : ActionPayload.Action.DRAW, "", 0)));
        addRenderableWidget(new BingoButton(left + 8, top + 6, 20, Component.literal("<"), () -> cycle(-1)));
        addRenderableWidget(new BingoButton(left + 212, top + 6, 20, Component.literal(">"), () -> cycle(1)));
    }

    private void cycle(int step) {
        MatchSyncPayload match = ClientMatchState.match();
        int count = match.teams().size();
        int current = shown(match);
        for (int i = 1; i <= count; i++) {
            int next = Math.floorMod(current + step * i, count);
            if (match.teams().get(next).cardIndex() >= 0) {
                viewed = next;
                return;
            }
        }
    }

    private int shown(MatchSyncPayload match) {
        boolean valid = viewed >= 0 && viewed < match.teams().size() && match.teams().get(viewed).cardIndex() >= 0;
        return valid ? viewed : CardRenderer.defaultTeam(match);
    }

    private int cellAt(MatchSyncPayload match, double mouseX, double mouseY) {
        int grid = match.size() * CELL;
        int x = (int) Math.floor(mouseX) - (left + (BingoTextures.PANEL_WIDTH - grid) / 2);
        int y = (int) Math.floor(mouseY) - (top + 30);
        if (x < 0 || y < 0 || x >= grid || y >= grid) {
            return -1;
        }
        return y / CELL * match.size() + x / CELL;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        MatchSyncPayload match = ClientMatchState.match();
        int team = shown(match);
        if (team < 0) {
            graphics.drawCenteredString(font, Component.translatable("screen.advancedbingo.no_match"), width / 2, top + 112, BingoTextures.TEXT);
            return;
        }
        MatchSyncPayload.TeamView view = match.teams().get(team);
        Component header = Component.translatable("screen.advancedbingo.header", view.name(), view.squares(), view.lines());
        graphics.drawCenteredString(font, header, width / 2, top + 12, TeamColors.rgb(team));
        CardRenderer.draw(graphics, match, team, left + (BingoTextures.PANEL_WIDTH - match.size() * CELL) / 2, top + 30, CELL);
        int cell = cellAt(match, mouseX, mouseY);
        if (cell >= 0) {
            graphics.renderTooltip(font, GoalDisplay.name(match.cards().get(view.cardIndex()).get(cell)), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        MatchSyncPayload match = ClientMatchState.match();
        int team = shown(match);
        if (button == 0 && team >= 0 && match.state() != MatchState.ENDED && match.teams().get(team).name().equals(match.ownTeam())) {
            int cell = cellAt(match, mouseX, mouseY);
            if (cell >= 0) {
                send(ActionPayload.Action.SUBMIT, "", cell);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
