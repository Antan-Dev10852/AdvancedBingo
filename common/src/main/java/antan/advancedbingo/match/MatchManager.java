package antan.advancedbingo.match;

import antan.advancedbingo.AdvancedBingo;
import antan.advancedbingo.config.BingoConfigs;
import antan.advancedbingo.config.ServerConfig;
import antan.advancedbingo.goal.GoalPool;
import antan.advancedbingo.goal.GoalType;
import antan.advancedbingo.network.LeaderboardPayload;
import antan.advancedbingo.network.LobbyPayload;
import antan.advancedbingo.network.MatchOptions;
import antan.advancedbingo.network.MatchSyncPayload;
import antan.advancedbingo.persistence.JsonStore;
import antan.advancedbingo.persistence.SavedMatch;
import antan.advancedbingo.persistence.Statistics;
import antan.advancedbingo.world.Arena;
import antan.advancedbingo.world.MatchWorlds;
import dev.architectury.networking.NetworkManager;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class MatchManager {
    private static final Roster ROSTER = new Roster();
    private static final String SAVE_FILE = "match.json";
    private static BingoMatch match;
    private static final Set<UUID> READY = new HashSet<>();
    private static int autoTicks = -1;

    private MatchManager() {
    }

    public static void init() {
        TickEvent.SERVER_POST.register(MatchManager::tick);
        TickEvent.SERVER_POST.register(MatchManager::autoStart);
        PlayerEvent.PLAYER_QUIT.register(player -> READY.remove(player.getUUID()));
        LifecycleEvent.SERVER_STARTED.register(MatchManager::restore);
        LifecycleEvent.SERVER_STOPPING.register(MatchManager::save);
        PlayerEvent.PLAYER_JOIN.register(player -> {
            current().ifPresentOrElse(value -> {
                boolean returning = value.knows(player.getUUID());
                ROSTER.teamOf(player.getUUID()).ifPresentOrElse(team -> {
                    if (!returning || !MatchWorlds.isMatch(player.level().dimension())) {
                        Arena.enter(player, team.name(), 0);
                    }
                }, () -> Arena.spectate(player));
                value.prepare(player);
            }, () -> Arena.toLobby(player));
            sync(player);
        });
        LifecycleEvent.SERVER_STOPPED.register(server -> {
            match = null;
            ROSTER.clear();
            READY.clear();
            autoTicks = -1;
        });
        EntityEvent.LIVING_DEATH.register((entity, source) -> {
            if (match != null && source.getEntity() instanceof ServerPlayer player) {
                match.record(player, GoalType.KILL, Set.of(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType())));
            }
            return EventResult.pass();
        });
    }

    public static void record(ServerPlayer player, GoalType type, Set<ResourceLocation> targets) {
        current().ifPresent(value -> value.record(player, type, targets));
    }

    public static Optional<BingoMatch> current() {
        return Optional.ofNullable(match).filter(value -> value.state() != MatchState.ENDED);
    }

    public static Component join(ServerPlayer player, String name, boolean create, boolean solo) {
        ServerConfig config = BingoConfigs.SERVER.get();
        BingoMatch running = current().orElse(null);
        boolean soloMode = running == null ? !config.match.teamMode : running.solo();
        if (solo != soloMode) {
            return Component.translatable(soloMode ? "message.advancedbingo.solo_mode" : "message.advancedbingo.team_mode");
        }
        Optional<BingoTeam> target = ROSTER.team(name);
        if (solo && target.map(team -> team.members().contains(player.getUUID())).orElse(false)) {
            return Component.translatable("message.advancedbingo.joined", name);
        }
        if (create == target.isPresent()) {
            return Component.translatable(create ? "message.advancedbingo.team_exists" : "message.advancedbingo.team_missing");
        }
        if (running != null) {
            boolean allowed = config.multiplayer.allowLateJoin
                    && ROSTER.teamOf(player.getUUID()).isEmpty()
                    && (solo || !create && target.get().members().size() == ROSTER.smallestSize());
            if (!allowed) {
                return Component.translatable("message.advancedbingo.join_refused");
            }
        } else {
            ROSTER.leave(player.getUUID());
        }
        BingoTeam team = ROSTER.create(name);
        if (running != null && create && !running.addTeam(team)) {
            ROSTER.leave(player.getUUID());
            return Component.translatable("commands.advancedbingo.preview.not_enough");
        }
        team.members().add(player.getUUID());
        if (running != null) {
            Arena.enter(player, team.name(), 0);
            running.prepare(player);
        }
        syncAll(player.server);
        return Component.translatable("message.advancedbingo.joined", name);
    }

    public static Component configure(MinecraftServer server, MatchOptions options) {
        if (current().isPresent()) {
            return Component.translatable("message.advancedbingo.already_running");
        }
        ServerConfig config = BingoConfigs.SERVER.get();
        if (options.teamMode() != config.match.teamMode) {
            ROSTER.clear();
        }
        options.applyTo(config.match);
        READY.clear();
        BingoConfigs.SERVER.update();
        syncAll(server);
        return Component.translatable("message.advancedbingo.configured");
    }

    public static void sync(ServerPlayer player) {
        List<LobbyPayload.Team> teams = ROSTER.teams().stream()
                .map(team -> new LobbyPayload.Team(team.name(), team.members().stream()
                        .map(id -> player.server.getPlayerList().getPlayer(id))
                        .filter(member -> member != null)
                        .map(ServerPlayer::getScoreboardName)
                        .toList()))
                .toList();
        NetworkManager.sendToPlayer(player, new LobbyPayload(MatchOptions.from(BingoConfigs.SERVER.get().match), player.hasPermissions(2), teams,
                BingoConfigs.SERVER.get().lobby.autoStart, READY.size(), BingoConfigs.SERVER.get().lobby.minReadyPlayers, READY.contains(player.getUUID())));
        NetworkManager.sendToPlayer(player, match == null ? MatchSyncPayload.empty() : match.snapshot(player));
    }

    public static Component toggleReady(ServerPlayer player) {
        if (current().isPresent() || Arena.busy()) {
            return Component.translatable("message.advancedbingo.already_running");
        }
        if (ROSTER.teamOf(player.getUUID()).isEmpty()) {
            if (BingoConfigs.SERVER.get().match.teamMode) {
                return Component.translatable("message.advancedbingo.no_team");
            }
            join(player, player.getScoreboardName(), ROSTER.team(player.getScoreboardName()).isEmpty(), true);
        }
        boolean ready = READY.add(player.getUUID());
        if (!ready) {
            READY.remove(player.getUUID());
        }
        syncAll(player.server);
        return Component.translatable(ready ? "message.advancedbingo.ready" : "message.advancedbingo.unready");
    }

    public static void sendLeaderboard(ServerPlayer player) {
        sendLeaderboard(player, 0);
    }

    public static void sendLeaderboard(ServerPlayer player, int ranking) {
        Statistics.Ranking[] rankings = Statistics.Ranking.values();
        int index = Math.floorMod(ranking, rankings.length);
        List<LeaderboardPayload.Row> rows = Statistics.top(rankings[index]).stream().map(MatchManager::row).toList();
        NetworkManager.sendToPlayer(player, new LeaderboardPayload(rows, row(Statistics.of(player.getUUID())), index));
    }

    private static LeaderboardPayload.Row row(Statistics.Entry entry) {
        return new LeaderboardPayload.Row(entry.name, entry.wins, entry.games, entry.squares, entry.fastestWinSeconds);
    }

    private static void autoStart(MinecraftServer server) {
        ServerConfig.Lobby lobby = BingoConfigs.SERVER.get().lobby;
        boolean waiting = lobby.autoStart && current().isEmpty() && !Arena.busy()
                && READY.size() >= lobby.minReadyPlayers && ROSTER.balanced()
                && ROSTER.teams().stream().flatMap(team -> team.members().stream())
                .allMatch(id -> READY.contains(id) || server.getPlayerList().getPlayer(id) == null);
        if (!waiting) {
            autoTicks = -1;
            return;
        }
        if (autoTicks < 0) {
            autoTicks = lobby.autoStartDelaySeconds * 20;
            server.getPlayerList().broadcastSystemMessage(Component.translatable("message.advancedbingo.starting", lobby.autoStartDelaySeconds), false);
        }
        if (autoTicks-- == 0) {
            server.getPlayerList().broadcastSystemMessage(start(server, server.overworld().getRandom().nextLong()), false);
            if (current().isEmpty()) {
                READY.clear();
                syncAll(server);
            }
        }
    }

    private static void syncAll(MinecraftServer server) {
        server.getPlayerList().getPlayers().forEach(MatchManager::sync);
    }

    private static void save(MinecraftServer server) {
        Statistics.save(server);
        current().ifPresent(value -> {
            SavedMatch saved = value.save();
            saved.spawns = Arena.spawns();
            JsonStore.write(server, SAVE_FILE, saved);
        });
    }

    private static void restore(MinecraftServer server) {
        Statistics.load(server);
        Optional<SavedMatch> saved = JsonStore.read(server, SAVE_FILE, SavedMatch.class);
        if (saved.isEmpty()) {
            MatchWorlds.destroy(server);
            return;
        }
        try {
            SavedMatch data = saved.get();
            match = BingoMatch.restore(server, data, ROSTER, GoalPool.collect(server, data.config));
            Arena.resume(server, data.config, data.seed, data.spawns);
        } catch (IllegalArgumentException | NullPointerException exception) {
            AdvancedBingo.LOGGER.error("Could not restore the saved match", exception);
            match = null;
            ROSTER.clear();
            JsonStore.delete(server, SAVE_FILE);
            MatchWorlds.destroy(server);
        }
    }

    private static void tick(MinecraftServer server) {
        if (match == null) {
            return;
        }
        boolean wasActive = match.state() != MatchState.ENDED;
        match.tick();
        if (wasActive && match.state() == MatchState.ENDED) {
            Arena.close(server, 200);
            JsonStore.delete(server, SAVE_FILE);
            Statistics.save(server);
        } else if (match.state() != MatchState.ENDED && server.getTickCount() % 600 == 0) {
            save(server);
        }
        if (match.consumeDirty() || match.state() != MatchState.ENDED && server.getTickCount() % 200 == 0) {
            syncAll(server);
        }
    }

    public static Component leave(ServerPlayer player) {
        if (current().isPresent()) {
            return Component.translatable("message.advancedbingo.locked");
        }
        ROSTER.leave(player.getUUID());
        READY.remove(player.getUUID());
        syncAll(player.server);
        return Component.translatable("message.advancedbingo.left");
    }

    public static Component start(MinecraftServer server, long seed) {
        if (current().isPresent() || Arena.busy()) {
            return Component.translatable("message.advancedbingo.already_running");
        }
        ROSTER.teams().stream()
                .flatMap(team -> team.members().stream())
                .filter(id -> server.getPlayerList().getPlayer(id) == null)
                .toList()
                .forEach(ROSTER::leave);
        if (ROSTER.teams().isEmpty() || !ROSTER.balanced()) {
            return Component.translatable("message.advancedbingo.unbalanced");
        }
        ServerConfig config = BingoConfigs.SERVER.get();
        Optional<BingoMatch> created = BingoMatch.create(server, config, ROSTER, GoalPool.collect(server, config), seed);
        if (created.isEmpty()) {
            return Component.translatable("commands.advancedbingo.preview.not_enough");
        }
        match = created.get();
        READY.clear();
        Arena.open(server, config, seed);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ROSTER.teamOf(player.getUUID()).ifPresentOrElse(
                    team -> Arena.enter(player, team.name(), config.match.countdownSeconds * 20),
                    () -> Arena.spectate(player));
        }
        save(server);
        return Component.translatable("commands.advancedbingo.preview.seed", Long.toString(seed));
    }

    public static Component stop(MinecraftServer server) {
        current().ifPresent(BingoMatch::closeBackpacks);
        match = null;
        JsonStore.delete(server, SAVE_FILE);
        Statistics.save(server);
        Arena.close(server, 0);
        syncAll(server);
        return Component.translatable("message.advancedbingo.stopped");
    }

    public static Component card(ServerPlayer player) {
        BingoMatch running = current().orElse(null);
        Optional<BingoTeam> team = ROSTER.teamOf(player.getUUID());
        if (running == null || team.isEmpty()) {
            return Component.translatable("message.advancedbingo.not_running");
        }
        TeamProgress progress = running.progress(team.get());
        StringBuilder text = new StringBuilder();
        int size = progress.card().size();
        var visible = running.visibleGoals(progress);
        for (int cell = 0; cell < size * size; cell++) {
            var goal = visible.get(cell);
            text.append('\n')
                    .append(cell / size + 1).append(',').append(cell % size + 1).append(' ')
                    .append(progress.isComplete(cell) ? "[x] " : "[ ] ")
                    .append(goal.type().getSerializedName()).append(' ')
                    .append(goal.target()).append(' ')
                    .append(progress.submitted(cell)).append('/').append(goal.count());
        }
        return Component.literal(text.toString());
    }

    public static Component submit(ServerPlayer player, int row, int column) {
        BingoMatch running = current().orElse(null);
        Optional<BingoTeam> team = ROSTER.teamOf(player.getUUID());
        if (running == null || team.isEmpty()) {
            return Component.translatable("message.advancedbingo.not_running");
        }
        int size = running.progress(team.get()).card().size();
        if (row > size || column > size) {
            return Component.translatable("message.advancedbingo.unavailable");
        }
        return running.submit(player, (row - 1) * size + column - 1);
    }

    public static Component submit(ServerPlayer player, int cell) {
        return current().map(value -> value.submit(player, cell))
                .orElseGet(() -> Component.translatable("message.advancedbingo.not_running"));
    }

    public static Component reroll(ServerPlayer player) {
        return current().map(value -> value.voteReroll(player))
                .orElseGet(() -> Component.translatable("message.advancedbingo.not_running"));
    }

    public static Optional<BingoTeam> teamOf(ServerPlayer player) {
        return ROSTER.teamOf(player.getUUID());
    }

    public static Component backpack(ServerPlayer player) {
        return current().map(value -> value.openBackpack(player))
                .orElseGet(() -> Component.translatable("message.advancedbingo.not_running"));
    }

    public static Component draw(ServerPlayer player) {
        return current().map(value -> value.voteDraw(player))
                .orElseGet(() -> Component.translatable("message.advancedbingo.not_running"));
    }
}
