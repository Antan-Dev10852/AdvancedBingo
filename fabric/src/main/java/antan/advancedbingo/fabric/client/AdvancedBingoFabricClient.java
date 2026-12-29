package antan.advancedbingo.fabric.client;

import antan.advancedbingo.client.AdvancedBingoClient;
import net.fabricmc.api.ClientModInitializer;

public final class AdvancedBingoFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        AdvancedBingoClient.init();
    }
}
