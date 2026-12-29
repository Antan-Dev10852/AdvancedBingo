package antan.advancedbingo.config;

public final class BingoConfigs {
    public static final ConfigFile<ServerConfig> SERVER = new ConfigFile<>("server.json", ServerConfig.class, ServerConfig::new);
    public static final ConfigFile<ClientConfig> CLIENT = new ConfigFile<>("client.json", ClientConfig.class, ClientConfig::new);

    private BingoConfigs() {
    }
}
