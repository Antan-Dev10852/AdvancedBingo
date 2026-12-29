package antan.advancedbingo.network;

import antan.advancedbingo.AdvancedBingo;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public record LobbyPayload(MatchOptions options, boolean canManage, List<Team> teams,
                           boolean autoStart, int ready, int needed, boolean youReady) implements CustomPacketPayload {
    public static final Type<LobbyPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(AdvancedBingo.MOD_ID, "lobby"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LobbyPayload> CODEC = StreamCodec.of(
            (buf, payload) -> payload.write(buf), LobbyPayload::read);

    public record Team(String name, List<String> members) {
    }

    private void write(FriendlyByteBuf buf) {
        options.write(buf);
        buf.writeBoolean(canManage);
        buf.writeCollection(teams, (out, team) -> {
            out.writeUtf(team.name());
            out.writeCollection(team.members(), (inner, member) -> inner.writeUtf(member));
        });
        buf.writeBoolean(autoStart);
        buf.writeVarInt(ready);
        buf.writeVarInt(needed);
        buf.writeBoolean(youReady);
    }

    private static LobbyPayload read(FriendlyByteBuf buf) {
        MatchOptions options = MatchOptions.read(buf);
        boolean canManage = buf.readBoolean();
        List<Team> teams = buf.readList(in -> new Team(in.readUtf(), in.readList(inner -> inner.readUtf())));
        return new LobbyPayload(options, canManage, teams, buf.readBoolean(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean());
    }

    @Override
    public Type<LobbyPayload> type() {
        return TYPE;
    }
}
