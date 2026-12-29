package antan.advancedbingo.network;

import antan.advancedbingo.config.MatchMode;
import antan.advancedbingo.config.ServerConfig;
import antan.advancedbingo.config.WinCondition;
import net.minecraft.network.FriendlyByteBuf;

public record MatchOptions(boolean teamMode, int boardSize, WinCondition winCondition, int linesToWin,
                           int timeLimitMinutes, int countdownSeconds, boolean lockout, boolean sharedCard, MatchMode mode) {
    public static MatchOptions from(ServerConfig.Match match) {
        return new MatchOptions(match.teamMode, match.boardSize, match.winCondition, match.linesToWin,
                match.timeLimitMinutes, match.countdownSeconds, match.lockout, match.sharedCard, match.mode);
    }

    public void applyTo(ServerConfig.Match match) {
        match.teamMode = teamMode;
        match.boardSize = boardSize;
        match.winCondition = winCondition;
        match.linesToWin = linesToWin;
        match.timeLimitMinutes = timeLimitMinutes;
        match.countdownSeconds = countdownSeconds;
        match.lockout = lockout;
        match.sharedCard = sharedCard;
        match.mode = mode;
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeBoolean(teamMode);
        buf.writeVarInt(boardSize);
        buf.writeEnum(winCondition);
        buf.writeVarInt(linesToWin);
        buf.writeVarInt(timeLimitMinutes);
        buf.writeVarInt(countdownSeconds);
        buf.writeBoolean(lockout);
        buf.writeBoolean(sharedCard);
        buf.writeEnum(mode);
    }

    public static MatchOptions read(FriendlyByteBuf buf) {
        return new MatchOptions(buf.readBoolean(), buf.readVarInt(), buf.readEnum(WinCondition.class), buf.readVarInt(),
                buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), buf.readBoolean(), buf.readEnum(MatchMode.class));
    }
}
