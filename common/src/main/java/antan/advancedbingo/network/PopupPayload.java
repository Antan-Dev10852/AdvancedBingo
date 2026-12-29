package antan.advancedbingo.network;

import antan.advancedbingo.AdvancedBingo;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PopupPayload(int cell) implements CustomPacketPayload {
    public static final Type<PopupPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(AdvancedBingo.MOD_ID, "popup"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PopupPayload> CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeVarInt(payload.cell), buf -> new PopupPayload(buf.readVarInt()));

    @Override
    public Type<PopupPayload> type() {
        return TYPE;
    }
}
