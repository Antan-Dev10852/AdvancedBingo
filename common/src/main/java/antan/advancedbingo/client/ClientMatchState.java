package antan.advancedbingo.client;

import antan.advancedbingo.match.MatchState;
import antan.advancedbingo.network.LeaderboardPayload;
import antan.advancedbingo.network.LobbyPayload;
import antan.advancedbingo.network.MatchSyncPayload;
import antan.advancedbingo.network.SummaryPayload;

import java.util.List;

public final class ClientMatchState {
    private static MatchSyncPayload match = MatchSyncPayload.empty();
    private static LobbyPayload lobby;
    private static List<LeaderboardPayload.Row> leaderboard = List.of();
    private static int ticks;
    private static LeaderboardPayload stats;
    private static SummaryPayload summary;
    private static boolean pendingSummary;
    private static int popupCell = -1;
    private static int popupTicks;

    private ClientMatchState() {
    }

    public static MatchSyncPayload match() {
        return match;
    }

    public static LobbyPayload lobby() {
        return lobby;
    }

    public static List<LeaderboardPayload.Row> leaderboard() {
        return leaderboard;
    }

    static void update(LeaderboardPayload payload) {
        leaderboard = payload.rows();
        stats = payload;
    }

    public static SummaryPayload lastSummary() {
        return summary;
    }

    static void summary(SummaryPayload payload) {
        summary = payload;
        pendingSummary = true;
    }

    static boolean takePendingSummary() {
        boolean result = pendingSummary;
        pendingSummary = false;
        return result;
    }

    public static LeaderboardPayload stats() {
        return stats;
    }

    public static int popupCell() {
        return popupTicks > 0 ? popupCell : -1;
    }

    public static int secondsLeft() {
        if (match.secondsLeft() < 0) {
            return -1;
        }
        boolean counting = match.state() == MatchState.RUNNING;
        return Math.max(0, match.secondsLeft() - (counting ? ticks / 20 : 0));
    }

    static void update(MatchSyncPayload payload) {
        match = payload;
        ticks = 0;
    }

    static void update(LobbyPayload payload) {
        lobby = payload;
    }

    static void popup(int cell, int duration) {
        popupCell = cell;
        popupTicks = duration;
    }

    static void tick() {
        ticks++;
        if (popupTicks > 0) {
            popupTicks--;
        }
    }

    static void reset() {
        match = MatchSyncPayload.empty();
        lobby = null;
        stats = null;
        summary = null;
        pendingSummary = false;
        leaderboard = List.of();
        popupTicks = 0;
    }
}
