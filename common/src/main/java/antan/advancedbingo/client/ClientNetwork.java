package antan.advancedbingo.client;

import antan.advancedbingo.config.BingoConfigs;
import antan.advancedbingo.network.LeaderboardPayload;
import antan.advancedbingo.network.LobbyPayload;
import antan.advancedbingo.network.MatchSyncPayload;
import antan.advancedbingo.network.PopupPayload;
import antan.advancedbingo.network.PreviewPayload;
import antan.advancedbingo.client.gui.PreviewScreen;
import antan.advancedbingo.network.SummaryPayload;
import antan.advancedbingo.client.gui.SummaryScreen;
import antan.advancedbingo.world.MatchWorlds;
import antan.advancedbingo.registry.BingoSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import dev.architectury.event.events.client.ClientPlayerEvent;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.networking.NetworkManager;

public final class ClientNetwork {
    private ClientNetwork() {
    }

    public static void init() {
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, MatchSyncPayload.TYPE, MatchSyncPayload.CODEC,
                (payload, context) -> context.queue(() -> ClientMatchState.update(payload)));
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, LobbyPayload.TYPE, LobbyPayload.CODEC,
                (payload, context) -> context.queue(() -> ClientMatchState.update(payload)));
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, PopupPayload.TYPE, PopupPayload.CODEC,
                (payload, context) -> context.queue(() -> {
                    ClientMatchState.popup(payload.cell(), BingoConfigs.CLIENT.get().visual.popupSeconds * 20);
                    if (BingoConfigs.CLIENT.get().audio.playSounds) {
                        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(BingoSounds.SQUARE_COMPLETE.get(), 1.0F));
                    }
                }));
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, LeaderboardPayload.TYPE, LeaderboardPayload.CODEC,
                (payload, context) -> context.queue(() -> ClientMatchState.update(payload)));
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, SummaryPayload.TYPE, SummaryPayload.CODEC,
                (payload, context) -> context.queue(() -> ClientMatchState.summary(payload)));
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, PreviewPayload.TYPE, PreviewPayload.CODEC,
                (payload, context) -> context.queue(() -> Minecraft.getInstance().setScreen(new PreviewScreen(payload))));
        ClientTickEvent.CLIENT_POST.register(minecraft -> {
            ClientMatchState.tick();
            if (minecraft.screen == null && minecraft.level != null && minecraft.level.dimension() == MatchWorlds.LOBBY
                    && ClientMatchState.takePendingSummary()) {
                minecraft.setScreen(new SummaryScreen(ClientMatchState.lastSummary()));
            }
        });
        ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(player -> ClientMatchState.reset());
    }
}
