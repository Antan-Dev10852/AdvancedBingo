package antan.advancedbingo.network;

import antan.advancedbingo.AdvancedBingo;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ActionPayload(Action action, String text, int value) implements CustomPacketPayload {
    public static final Type<ActionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(AdvancedBingo.MOD_ID, "action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ActionPayload> CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeEnum(payload.action);
                buf.writeUtf(payload.text, 200);
                buf.writeVarInt(payload.value);
            },
            buf -> new ActionPayload(buf.readEnum(Action.class), buf.readUtf(200), buf.readVarInt()));

    public enum Action {
        SUBMIT,
        SOLO,
        CREATE_TEAM,
        JOIN_TEAM,
        LEAVE_TEAM,
        DRAW,
        START,
        STOP,
        REQUEST_SYNC,
        READY,
        REROLL,
        PING,
        BACKPACK,
        CHAT,
        PREVIEW,
        RELOAD,
        MIX,
        STATS
    }

    @Override
    public Type<ActionPayload> type() {
        return TYPE;
    }
}
