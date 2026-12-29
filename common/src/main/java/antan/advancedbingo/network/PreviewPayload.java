package antan.advancedbingo.network;

import antan.advancedbingo.AdvancedBingo;
import antan.advancedbingo.goal.Goal;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public record PreviewPayload(long seed, int size, List<Goal> goals) implements CustomPacketPayload {
    public static final Type<PreviewPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(AdvancedBingo.MOD_ID, "preview"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PreviewPayload> CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeLong(payload.seed);
                buf.writeVarInt(payload.size);
                buf.writeCollection(payload.goals, (out, goal) -> SummaryPayload.writeGoal(out, goal));
            },
            buf -> new PreviewPayload(buf.readLong(), buf.readVarInt(), buf.readList(in -> SummaryPayload.readGoal(in))));

    @Override
    public Type<PreviewPayload> type() {
        return TYPE;
    }
}
