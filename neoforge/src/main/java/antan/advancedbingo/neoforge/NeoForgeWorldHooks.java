package antan.advancedbingo.neoforge;

import antan.advancedbingo.world.WorldHooks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;

public final class NeoForgeWorldHooks implements WorldHooks {
    @Override
    public void loaded(MinecraftServer server, ServerLevel level) {
        server.markWorldsDirty();
        NeoForge.EVENT_BUS.post(new LevelEvent.Load(level));
    }

    @Override
    public void unloaded(MinecraftServer server, ServerLevel level) {
        NeoForge.EVENT_BUS.post(new LevelEvent.Unload(level));
    }

    @Override
    public void refresh(MinecraftServer server) {
        server.markWorldsDirty();
    }
}
