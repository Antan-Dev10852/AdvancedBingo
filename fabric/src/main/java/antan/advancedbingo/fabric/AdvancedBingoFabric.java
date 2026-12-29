package antan.advancedbingo.fabric;

import antan.advancedbingo.AdvancedBingo;
import antan.advancedbingo.world.MatchWorlds;
import net.fabricmc.api.ModInitializer;

public final class AdvancedBingoFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        MatchWorlds.setHooks(new FabricWorldHooks());
        AdvancedBingo.init();
    }
}
