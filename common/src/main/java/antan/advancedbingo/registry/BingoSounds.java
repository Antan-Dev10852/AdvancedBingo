package antan.advancedbingo.registry;

import antan.advancedbingo.AdvancedBingo;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

public final class BingoSounds {
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(AdvancedBingo.MOD_ID, Registries.SOUND_EVENT);

    public static final RegistrySupplier<SoundEvent> SQUARE_COMPLETE = register("square_complete");
    public static final RegistrySupplier<SoundEvent> MATCH_WIN = register("match_win");

    private BingoSounds() {
    }

    private static RegistrySupplier<SoundEvent> register(String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(AdvancedBingo.MOD_ID, name);
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {
        SOUNDS.register();
    }
}
