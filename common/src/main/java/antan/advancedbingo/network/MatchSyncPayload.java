package antan.advancedbingo.network;

import antan.advancedbingo.AdvancedBingo;
import antan.advancedbingo.goal.Difficulty;
import antan.advancedbingo.goal.Goal;
import antan.advancedbingo.goal.GoalType;
import antan.advancedbingo.match.MatchState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public record MatchSyncPayload(MatchState state, int secondsLeft, String ownTeam, int size, boolean lockout,
                               List<List<Goal>> cards, List<TeamView> teams, List<Integer> submitted) implements CustomPacketPayload {
    public static final Type<MatchSyncPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(AdvancedBingo.MOD_ID, "match_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MatchSyncPayload> CODEC = StreamCodec.of(
            (buf, payload) -> payload.write(buf), MatchSyncPayload::read);

    public record TeamView(String name, int squares, int lines, int cardIndex, long[] completed) {
    }

    public static MatchSyncPayload empty() {
        return new MatchSyncPayload(MatchState.ENDED, -1, "", 0, false, List.of(), List.of(), List.of());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeEnum(state);
        buf.writeInt(secondsLeft);
        buf.writeUtf(ownTeam);
        buf.writeVarInt(size);
        buf.writeBoolean(lockout);
        buf.writeCollection(cards, (out, card) -> out.writeCollection(card, (inner, goal) -> {
            inner.writeEnum(goal.type());
            inner.writeResourceLocation(goal.target());
            inner.writeVarInt(goal.count());
            inner.writeEnum(goal.difficulty());
        }));
        buf.writeCollection(teams, (out, team) -> {
            out.writeUtf(team.name());
            out.writeVarInt(team.squares());
            out.writeVarInt(team.lines());
            out.writeInt(team.cardIndex());
            out.writeLongArray(team.completed());
        });
        buf.writeCollection(submitted, (out, value) -> out.writeVarInt(value));
    }

    private static MatchSyncPayload read(FriendlyByteBuf buf) {
        MatchState state = buf.readEnum(MatchState.class);
        int secondsLeft = buf.readInt();
        String ownTeam = buf.readUtf();
        int size = buf.readVarInt();
        boolean lockout = buf.readBoolean();
        List<List<Goal>> cards = buf.readList(in -> in.readList(inner -> new Goal(
                inner.readEnum(GoalType.class), inner.readResourceLocation(), inner.readVarInt(), inner.readEnum(Difficulty.class))));
        List<TeamView> teams = buf.readList(in -> new TeamView(
                in.readUtf(), in.readVarInt(), in.readVarInt(), in.readInt(), in.readLongArray()));
        List<Integer> submitted = buf.readList(in -> in.readVarInt());
        return new MatchSyncPayload(state, secondsLeft, ownTeam, size, lockout, cards, teams, submitted);
    }

    @Override
    public Type<MatchSyncPayload> type() {
        return TYPE;
    }
}
