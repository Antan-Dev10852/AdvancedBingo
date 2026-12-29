package antan.advancedbingo.network;

import antan.advancedbingo.card.BingoCard;
import antan.advancedbingo.card.CardGenerator;
import antan.advancedbingo.config.BingoConfigs;
import antan.advancedbingo.config.ServerConfig;
import antan.advancedbingo.goal.GoalPool;
import antan.advancedbingo.match.MatchManager;
import antan.advancedbingo.match.TeamTools;
import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;
import java.util.regex.Pattern;

public final class BingoNetwork {
    private static final Pattern TEAM_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");

    private BingoNetwork() {
    }

    public static void init() {
        if (Platform.getEnvironment() == Env.SERVER) {
            NetworkManager.registerS2CPayloadType(MatchSyncPayload.TYPE, MatchSyncPayload.CODEC);
            NetworkManager.registerS2CPayloadType(LobbyPayload.TYPE, LobbyPayload.CODEC);
            NetworkManager.registerS2CPayloadType(PopupPayload.TYPE, PopupPayload.CODEC);
            NetworkManager.registerS2CPayloadType(LeaderboardPayload.TYPE, LeaderboardPayload.CODEC);
            NetworkManager.registerS2CPayloadType(SummaryPayload.TYPE, SummaryPayload.CODEC);
            NetworkManager.registerS2CPayloadType(PreviewPayload.TYPE, PreviewPayload.CODEC);
        }
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, ActionPayload.TYPE, ActionPayload.CODEC, (payload, context) ->
                context.queue(() -> {
                    if (context.getPlayer() instanceof ServerPlayer player) {
                        handle(player, payload);
                    }
                }));
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, OptionsPayload.TYPE, OptionsPayload.CODEC, (payload, context) ->
                context.queue(() -> {
                    if (context.getPlayer() instanceof ServerPlayer player && player.hasPermissions(2)) {
                        player.sendSystemMessage(MatchManager.configure(player.server, payload.options()));
                    }
                }));
    }

    private static long seed(ServerPlayer player, String text) {
        if (!text.isEmpty()) {
            try {
                return Long.parseLong(text);
            } catch (NumberFormatException exception) {
                return text.hashCode();
            }
        }
        return player.serverLevel().getRandom().nextLong();
    }

    private static Component preview(ServerPlayer player, long seed) {
        ServerConfig config = BingoConfigs.SERVER.get();
        Optional<BingoCard> card = CardGenerator.generate(GoalPool.collect(player.server, config), config.match.boardSize, seed,
                config.goals.weights(), config.cobblemon.cardPercent);
        if (card.isEmpty()) {
            return Component.translatable("commands.advancedbingo.preview.not_enough");
        }
        NetworkManager.sendToPlayer(player, new PreviewPayload(seed, card.get().size(), card.get().goals()));
        return null;
    }

    private static Component reload(ServerPlayer player) {
        BingoConfigs.SERVER.load();
        MatchManager.sync(player);
        return Component.translatable("commands.advancedbingo.reload");
    }

    private static Component mix(ServerPlayer player, int percent) {
        BingoConfigs.SERVER.get().cobblemon.cardPercent = percent;
        BingoConfigs.SERVER.update();
        return Component.translatable("message.advancedbingo.configured");
    }

    private static void handle(ServerPlayer player, ActionPayload payload) {
        boolean operator = player.hasPermissions(2);
        boolean named = TEAM_NAME.matcher(payload.text()).matches();
        Component reply = switch (payload.action()) {
            case SUBMIT -> MatchManager.submit(player, payload.value());
            case SOLO -> MatchManager.join(player, player.getScoreboardName(), true, true);
            case CREATE_TEAM -> named ? MatchManager.join(player, payload.text(), true, false) : null;
            case JOIN_TEAM -> named ? MatchManager.join(player, payload.text(), false, false) : null;
            case LEAVE_TEAM -> MatchManager.leave(player);
            case DRAW -> MatchManager.draw(player);
            case START -> operator ? MatchManager.start(player.server, seed(player, payload.text())) : null;
            case STOP -> operator ? MatchManager.stop(player.server) : null;
            case READY -> MatchManager.toggleReady(player);
            case REROLL -> MatchManager.reroll(player);
            case PING -> TeamTools.ping(player);
            case BACKPACK -> MatchManager.backpack(player);
            case CHAT -> payload.text().isBlank() ? null : TeamTools.chat(player, payload.text().strip().replace("\u00a7", ""));
            case PREVIEW -> operator ? preview(player, seed(player, payload.text())) : null;
            case RELOAD -> operator ? reload(player) : null;
            case MIX -> operator ? mix(player, payload.value()) : null;
            case STATS -> {
                MatchManager.sendLeaderboard(player, payload.value());
                yield null;
            }
            case REQUEST_SYNC -> {
                MatchManager.sync(player);
                MatchManager.sendLeaderboard(player);
                yield null;
            }
        };
        if (reply != null && !reply.getString().isEmpty()) {
            player.sendSystemMessage(reply);
        }
    }
}
