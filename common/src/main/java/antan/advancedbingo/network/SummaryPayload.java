package antan.advancedbingo.network;

import antan.advancedbingo.AdvancedBingo;
import antan.advancedbingo.goal.Difficulty;
import antan.advancedbingo.goal.Goal;
import antan.advancedbingo.goal.GoalType;
import antan.advancedbingo.match.Completion;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public record SummaryPayload(String winner, int seconds, long seed, int size, List<Goal> card, long[] completed,
                             List<Completion> log) implements CustomPacketPayload {
    public static final Type<SummaryPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(AdvancedBingo.MOD_ID, "summary"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SummaryPayload> CODEC = StreamCodec.of(
            (buf, payload) -> payload.write(buf), SummaryPayload::read);

    static void writeGoal(FriendlyByteBuf buf, Goal goal) {
        buf.writeEnum(goal.type());
        buf.writeResourceLocation(goal.target());
        buf.writeVarInt(goal.count());
        buf.writeEnum(goal.difficulty());
    }

    static Goal readGoal(FriendlyByteBuf buf) {
        return new Goal(buf.readEnum(GoalType.class), buf.readResourceLocation(), buf.readVarInt(), buf.readEnum(Difficulty.class));
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeUtf(winner);
        buf.writeVarInt(seconds);
        buf.writeLong(seed);
        buf.writeVarInt(size);
        buf.writeCollection(card, (out, goal) -> writeGoal(out, goal));
        buf.writeLongArray(completed);
        buf.writeCollection(log, (out, entry) -> {
            out.writeUtf(entry.team());
            out.writeUtf(entry.player());
            writeGoal(out, entry.goal());
            out.writeVarInt(entry.seconds());
        });
    }

    private static SummaryPayload read(FriendlyByteBuf buf) {
        return new SummaryPayload(buf.readUtf(), buf.readVarInt(), buf.readLong(), buf.readVarInt(),
                buf.readList(in -> readGoal(in)), buf.readLongArray(),
                buf.readList(in -> new Completion(in.readUtf(), in.readUtf(), readGoal(in), in.readVarInt())));
    }

    @Override
    public Type<SummaryPayload> type() {
        return TYPE;
    }
}
