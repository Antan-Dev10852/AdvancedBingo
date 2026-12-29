package antan.advancedbingo.network;

import antan.advancedbingo.AdvancedBingo;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record OptionsPayload(MatchOptions options) implements CustomPacketPayload {
    public static final Type<OptionsPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(AdvancedBingo.MOD_ID, "options"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OptionsPayload> CODEC = StreamCodec.of(
            (buf, payload) -> payload.options.write(buf), buf -> new OptionsPayload(MatchOptions.read(buf)));

    @Override
    public Type<OptionsPayload> type() {
        return TYPE;
    }
}
