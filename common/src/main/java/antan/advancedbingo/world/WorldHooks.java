package antan.advancedbingo.world;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

public interface WorldHooks {
    void loaded(MinecraftServer server, ServerLevel level);

    void unloaded(MinecraftServer server, ServerLevel level);

    void refresh(MinecraftServer server);
}
