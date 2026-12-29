package antan.advancedbingo.client.gui;

import antan.advancedbingo.client.ClientMatchState;
import antan.advancedbingo.config.BingoConfigs;
import antan.advancedbingo.match.MatchState;
import antan.advancedbingo.network.MatchSyncPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public final class BingoHud {
    private static boolean enlarged;

    private BingoHud() {
    }

    public static void toggleSize() {
        enlarged = !enlarged;
    }

    public static void render(GuiGraphics graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        MatchSyncPayload match = ClientMatchState.match();
        int team = CardRenderer.defaultTeam(match);
        if (minecraft.options.hideGui || team < 0 || match.state() == MatchState.ENDED) {
            return;
        }
        popup(graphics, minecraft, match, team);
        if (!BingoConfigs.CLIENT.get().visual.showHud || minecraft.screen != null) {
            return;
        }
        int cell = enlarged ? 24 : 18;
        int margin = BingoConfigs.CLIENT.get().visual.hudMargin;
        int x = graphics.guiWidth() - margin - match.size() * cell;
        int y = graphics.guiHeight() - margin - match.size() * cell;
        CardRenderer.draw(graphics, match, team, x, y, cell);
        int seconds = ClientMatchState.secondsLeft();
        if (seconds >= 0) {
            String time = String.format("%d:%02d", seconds / 60, seconds % 60);
            graphics.drawString(minecraft.font, time, x, y - 11, BingoTextures.ACCENT);
        }
    }

    private static void popup(GuiGraphics graphics, Minecraft minecraft, MatchSyncPayload match, int team) {
        int cell = ClientMatchState.popupCell();
        int card = match.teams().get(team).cardIndex();
        if (cell < 0 || cell >= match.cards().get(card).size()) {
            return;
        }
        var goal = match.cards().get(card).get(cell);
        int x = (graphics.guiWidth() - 200) / 2;
        BingoTextures.draw(graphics, "popup", x, 24, 200, 32);
        graphics.renderItem(GoalDisplay.icon(goal), x + 8, 32);
        graphics.drawString(minecraft.font, Component.translatable("screen.advancedbingo.completed"), x + 32, 30, BingoTextures.ACCENT);
        graphics.drawString(minecraft.font, minecraft.font.plainSubstrByWidth(GoalDisplay.name(goal).getString(), 160), x + 32, 42, BingoTextures.TEXT);
    }
}
