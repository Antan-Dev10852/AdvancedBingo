package antan.advancedbingo.neoforge.client;

import antan.advancedbingo.AdvancedBingo;
import antan.advancedbingo.client.AdvancedBingoClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

@Mod(value = AdvancedBingo.MOD_ID, dist = Dist.CLIENT)
public final class AdvancedBingoNeoForgeClient {
    public AdvancedBingoNeoForgeClient() {
        AdvancedBingoClient.init();
    }
}
