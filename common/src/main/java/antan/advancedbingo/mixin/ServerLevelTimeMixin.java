package antan.advancedbingo.mixin;

import antan.advancedbingo.world.MatchWorlds;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class ServerLevelTimeMixin {
    @Inject(method = "setDayTime", at = @At("HEAD"))
    private void advancedbingo$sharedTime(long time, CallbackInfo callback) {
        ServerLevel level = (ServerLevel) (Object) this;
        if (MatchWorlds.isMatch(level.dimension())) {
            level.getServer().overworld().setDayTime(time);
        }
    }
}
