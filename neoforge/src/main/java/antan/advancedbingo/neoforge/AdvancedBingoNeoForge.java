package antan.advancedbingo.neoforge;

import antan.advancedbingo.AdvancedBingo;
import antan.advancedbingo.world.MatchWorlds;
import net.neoforged.fml.common.Mod;

@Mod(AdvancedBingo.MOD_ID)
public final class AdvancedBingoNeoForge {
    public AdvancedBingoNeoForge() {
        MatchWorlds.setHooks(new NeoForgeWorldHooks());
        AdvancedBingo.init();
    }
}
