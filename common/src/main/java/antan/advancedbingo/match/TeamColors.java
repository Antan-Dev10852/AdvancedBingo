package antan.advancedbingo.match;

import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

public final class TeamColors {
    private static final String PREFIX = "ab_";
    private static final ChatFormatting[] COLORS = {
            ChatFormatting.RED, ChatFormatting.BLUE, ChatFormatting.GREEN, ChatFormatting.YELLOW,
            ChatFormatting.LIGHT_PURPLE, ChatFormatting.GOLD, ChatFormatting.AQUA, ChatFormatting.WHITE,
            ChatFormatting.DARK_RED, ChatFormatting.DARK_GREEN, ChatFormatting.DARK_PURPLE, ChatFormatting.GRAY
    };

    private TeamColors() {
    }

    public static ChatFormatting of(int index) {
        return COLORS[Math.floorMod(index, COLORS.length)];
    }

    public static int rgb(int index) {
        Integer color = of(index).getColor();
        return 0xFF000000 | (color == null ? 0xFFFFFF : color);
    }

    public static void apply(ServerPlayer player, String team, int index) {
        Scoreboard scoreboard = player.server.getScoreboard();
        PlayerTeam tag = scoreboard.getPlayerTeam(PREFIX + team);
        if (tag == null) {
            tag = scoreboard.addPlayerTeam(PREFIX + team);
        }
        tag.setColor(of(index));
        scoreboard.addPlayerToTeam(player.getScoreboardName(), tag);
    }

    public static void remove(ServerPlayer player) {
        Scoreboard scoreboard = player.server.getScoreboard();
        PlayerTeam tag = scoreboard.getPlayersTeam(player.getScoreboardName());
        if (tag != null && tag.getName().startsWith(PREFIX)) {
            scoreboard.removePlayerFromTeam(player.getScoreboardName(), tag);
            if (tag.getPlayers().isEmpty()) {
                scoreboard.removePlayerTeam(tag);
            }
        }
    }
}
