package antan.advancedbingo.mixin;

import antan.advancedbingo.world.MatchWorlds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    @Inject(method = "getSeed", at = @At("HEAD"), cancellable = true)
    private void advancedbingo$matchSeed(CallbackInfoReturnable<Long> callback) {
        MatchWorlds.seed(((Level) (Object) this).dimension()).ifPresent(callback::setReturnValue);
    }
}
