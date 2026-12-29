package antan.advancedbingo.fabric;

import antan.advancedbingo.world.WorldHooks;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

public final class FabricWorldHooks implements WorldHooks {
    @Override
    public void loaded(MinecraftServer server, ServerLevel level) {
        ServerWorldEvents.LOAD.invoker().onWorldLoad(server, level);
    }

    @Override
    public void unloaded(MinecraftServer server, ServerLevel level) {
        ServerWorldEvents.UNLOAD.invoker().onWorldUnload(server, level);
    }

    @Override
    public void refresh(MinecraftServer server) {
    }
}
