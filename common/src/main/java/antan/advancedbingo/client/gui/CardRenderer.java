package antan.advancedbingo.client.gui;

import antan.advancedbingo.goal.Goal;
import antan.advancedbingo.match.TeamColors;
import antan.advancedbingo.network.MatchSyncPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.BitSet;
import java.util.List;

public final class CardRenderer {
    private CardRenderer() {
    }

    public static int defaultTeam(MatchSyncPayload match) {
        for (int i = 0; i < match.teams().size(); i++) {
            if (match.teams().get(i).name().equals(match.ownTeam())) {
                return i;
            }
        }
        for (int i = 0; i < match.teams().size(); i++) {
            if (match.teams().get(i).cardIndex() >= 0) {
                return i;
            }
        }
        return -1;
    }

    public static void draw(GuiGraphics graphics, MatchSyncPayload match, int teamIndex, int x, int y, int cell) {
        MatchSyncPayload.TeamView team = match.teams().get(teamIndex);
        List<Goal> goals = match.cards().get(team.cardIndex());
        BitSet done = BitSet.valueOf(team.completed());
        BitSet claimed = claimed(match, team.cardIndex());
        boolean own = team.name().equals(match.ownTeam());
        for (int i = 0; i < goals.size(); i++) {
            int left = x + i % match.size() * cell;
            int top = y + i / match.size() * cell;
            String state = done.get(i) ? "cell_done_" : claimed.get(i) ? "cell_claimed_" : "cell_";
            BingoTextures.draw(graphics, state + cell, left, top, cell, cell);
            int owner = done.get(i) ? teamIndex : match.lockout() ? owner(match, i) : -1;
            if (owner >= 0) {
                graphics.renderOutline(left, top, cell, cell, TeamColors.rgb(owner));
            }
            Goal goal = goals.get(i);
            int offset = (cell - 16) / 2;
            graphics.renderItem(GoalDisplay.icon(goal), left + offset, top + offset);
            if (GoalDisplay.counted(goal) && !done.get(i)) {
                int remaining = goal.count() - (own && i < match.submitted().size() ? match.submitted().get(i) : 0);
                graphics.renderItemDecorations(Minecraft.getInstance().font, GoalDisplay.icon(goal), left + offset, top + offset, Integer.toString(remaining));
            }
        }
    }

    private static int owner(MatchSyncPayload match, int cell) {
        for (int i = 0; i < match.teams().size(); i++) {
            if (BitSet.valueOf(match.teams().get(i).completed()).get(cell)) {
                return i;
            }
        }
        return -1;
    }

    private static BitSet claimed(MatchSyncPayload match, int cardIndex) {
        BitSet result = new BitSet();
        if (match.lockout()) {
            match.teams().stream()
                    .filter(team -> team.cardIndex() == cardIndex)
                    .forEach(team -> result.or(BitSet.valueOf(team.completed())));
        }
        return result;
    }
}
