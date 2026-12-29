package antan.advancedbingo.network;

import antan.advancedbingo.AdvancedBingo;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public record LeaderboardPayload(List<Row> rows, Row own, int ranking) implements CustomPacketPayload {
    public static final Type<LeaderboardPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(AdvancedBingo.MOD_ID, "leaderboard"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LeaderboardPayload> CODEC = StreamCodec.of(
            (buf, payload) -> payload.write(buf), LeaderboardPayload::read);

    public record Row(String name, int wins, int games, int squares, int fastest) {
    }

    private static void writeRow(FriendlyByteBuf buf, Row row) {
        buf.writeUtf(row.name());
        buf.writeVarInt(row.wins());
        buf.writeVarInt(row.games());
        buf.writeVarInt(row.squares());
        buf.writeVarInt(row.fastest());
    }

    private static Row readRow(FriendlyByteBuf buf) {
        return new Row(buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeCollection(rows, (out, row) -> writeRow(out, row));
        writeRow(buf, own);
        buf.writeVarInt(ranking);
    }

    private static LeaderboardPayload read(FriendlyByteBuf buf) {
        return new LeaderboardPayload(buf.readList(in -> readRow(in)), readRow(buf), buf.readVarInt());
    }

    @Override
    public Type<LeaderboardPayload> type() {
        return TYPE;
    }
}
