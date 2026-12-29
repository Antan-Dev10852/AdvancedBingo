package antan.advancedbingo.client;

import antan.advancedbingo.config.BingoConfigs;

public final class AdvancedBingoClient {
    private AdvancedBingoClient() {
    }

    public static void init() {
        BingoConfigs.CLIENT.load();
        BingoKeyMappings.init();
        ClientNetwork.init();
        ClientInterface.init();
    }
}
