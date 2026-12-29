package antan.advancedbingo.world;

import antan.advancedbingo.AdvancedBingo;
import antan.advancedbingo.compat.cobblemon.CobblemonIds;
import antan.advancedbingo.compat.cobblemon.CobblemonParties;
import antan.advancedbingo.config.BingoConfigs;
import antan.advancedbingo.config.ServerConfig;
import antan.advancedbingo.match.TeamColors;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.HashMap;
import java.util.Map;

public final class Arena {
    private static final BlockPos LOBBY_SPAWN = new BlockPos(0, 64, 0);
    private static final Map<String, BlockPos> TEAM_SPAWNS = new HashMap<>();
    private static ServerConfig config;
    private static long matchSeed;
    private static Boolean previousKeepInventory;
    private static int returnTicks = -1;

    private Arena() {
    }

    public static void init() {
        LifecycleEvent.SERVER_STARTED.register(Arena::buildLobby);
        LifecycleEvent.SERVER_STOPPING.register(Arena::restoreRules);
        LifecycleEvent.SERVER_STOPPED.register(server -> {
            config = null;
            returnTicks = -1;
            TEAM_SPAWNS.clear();
        });
        TickEvent.SERVER_POST.register(Arena::tick);
        EntityEvent.LIVING_HURT.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayer victim) {
                boolean lobby = victim.level().dimension() == MatchWorlds.LOBBY;
                boolean pvp = config != null && !config.gameplay.pvp && source.getEntity() instanceof ServerPlayer
                        && source.getEntity() != victim && MatchWorlds.isMatch(victim.level().dimension());
                if (lobby || pvp) {
                    return EventResult.interruptFalse();
                }
            }
            return EventResult.pass();
        });
    }

    public static boolean busy() {
        return returnTicks >= 0;
    }

    public static void open(MinecraftServer server, ServerConfig value, long seed) {
        open(server, value, seed, true);
    }

    private static void open(MinecraftServer server, ServerConfig value, long seed, boolean fresh) {
        config = value;
        matchSeed = seed;
        TEAM_SPAWNS.clear();
        MatchWorlds.create(server, seed, value.gameplay.allowNether, value.gameplay.allowEnd, fresh);
        GameRules.BooleanValue rule = server.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
        previousKeepInventory = rule.get();
        rule.set(value.gameplay.keepInventory, server);
        if (fresh) {
            server.overworld().setDayTime(0);
            server.overworld().setWeatherParameters(24000, 0, false, false);
        }
    }

    public static void resume(MinecraftServer server, ServerConfig value, long seed, Map<String, Long> spawns) {
        open(server, value, seed, false);
        spawns.forEach((team, pos) -> TEAM_SPAWNS.put(team, BlockPos.of(pos)));
    }

    public static Map<String, Long> spawns() {
        Map<String, Long> values = new HashMap<>();
        TEAM_SPAWNS.forEach((team, pos) -> values.put(team, pos.asLong()));
        return values;
    }

    public static void enter(ServerPlayer player, String team, int freezeTicks) {
        ServerLevel level = player.server.getLevel(MatchWorlds.OVERWORLD);
        if (level == null) {
            return;
        }
        reset(player);
        BlockPos spawn = TEAM_SPAWNS.computeIfAbsent(team, key -> randomSpawn(level));
        move(player, level, spawn);
        if (CobblemonIds.loaded()) {
            CobblemonParties.enter(player, matchSeed);
            CobblemonParties.giveBalls(player);
        }
        player.setRespawnPosition(MatchWorlds.OVERWORLD, spawn, 0.0F, true, false);
        player.setGameMode(GameType.SURVIVAL);
        freeze(player, freezeTicks);
    }

    public static void freeze(ServerPlayer player, int ticks) {
        if (ticks > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 10, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, ticks, 10, false, false));
        }
    }

    public static void spectate(ServerPlayer player) {
        ServerLevel level = player.server.getLevel(MatchWorlds.OVERWORLD);
        if (level != null && config != null && config.multiplayer.allowSpectators && !MatchWorlds.isMatch(player.level().dimension())) {
            player.setGameMode(GameType.SPECTATOR);
            move(player, level, TEAM_SPAWNS.values().stream().findFirst().orElseGet(() -> randomSpawn(level)));
        }
    }

    public static void toLobby(ServerPlayer player) {
        ServerLevel lobby = player.server.getLevel(MatchWorlds.LOBBY);
        if (lobby == null) {
            AdvancedBingo.LOGGER.error("The lobby dimension is missing");
            return;
        }
        if (CobblemonIds.loaded()) {
            CobblemonParties.restore(player);
        }
        TeamColors.remove(player);
        boolean operator = player.hasPermissions(2);
        if (!operator || MatchWorlds.isMatch(player.level().dimension())) {
            reset(player);
        }
        move(player, lobby, LOBBY_SPAWN);
        player.setRespawnPosition(MatchWorlds.LOBBY, LOBBY_SPAWN, 0.0F, true, false);
        player.setGameMode(operator ? GameType.CREATIVE : GameType.ADVENTURE);
    }

    public static void close(MinecraftServer server, int delayTicks) {
        if (config != null) {
            returnTicks = delayTicks;
        }
    }

    private static void tick(MinecraftServer server) {
        if (returnTicks >= 0 && returnTicks-- == 0) {
            restoreRules(server);
            server.getPlayerList().getPlayers().forEach(Arena::toLobby);
            MatchWorlds.destroy(server);
            config = null;
        }
        boolean noHunger = config != null && !config.gameplay.hunger;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Level level = player.level();
            if (level.dimension() == MatchWorlds.LOBBY || noHunger && MatchWorlds.isMatch(level.dimension())) {
                player.getFoodData().setFoodLevel(20);
            }
            if (level.dimension() == MatchWorlds.LOBBY && player.getY() < 0) {
                move(player, (ServerLevel) level, LOBBY_SPAWN);
            }
        }
    }

    private static void restoreRules(MinecraftServer server) {
        if (previousKeepInventory != null) {
            server.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(previousKeepInventory, server);
            previousKeepInventory = null;
        }
    }

    private static void reset(ServerPlayer player) {
        player.closeContainer();
        player.getInventory().clearContent();
        player.removeAllEffects();
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.setExperienceLevels(0);
        player.setExperiencePoints(0);
        player.clearFire();
    }

    private static void move(ServerPlayer player, ServerLevel level, BlockPos pos) {
        player.stopRiding();
        player.fallDistance = 0;
        player.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.getYRot(), player.getXRot());
    }

    private static BlockPos randomSpawn(ServerLevel level) {
        int radius = BingoConfigs.SERVER.get().gameplay.teleportRadius;
        BlockPos.MutableBlockPos ground = new BlockPos.MutableBlockPos();
        for (int attempt = 0; attempt < 24; attempt++) {
            int x = level.getRandom().nextInt(radius * 2 + 1) - radius;
            int z = level.getRandom().nextInt(radius * 2 + 1) - radius;
            ChunkAccess chunk = level.getChunk(x >> 4, z >> 4);
            int top = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15);
            ground.set(x, top, z);
            if (top > level.getMinBuildHeight() && level.getFluidState(ground).isEmpty()
                    && !level.getBlockState(ground).getCollisionShape(level, ground).isEmpty()) {
                AdvancedBingo.LOGGER.info("Team spawn at {} {} {}", x, top + 1, z);
                return ground.above();
            }
        }
        BlockPos fallback = new BlockPos(0, level.getSeaLevel() + 20, 0);
        level.getChunk(0, 0);
        for (BlockPos pos : BlockPos.betweenClosed(fallback.offset(-2, -1, -2), fallback.offset(2, -1, 2))) {
            level.setBlockAndUpdate(pos, Blocks.OAK_PLANKS.defaultBlockState());
        }
        AdvancedBingo.LOGGER.warn("No safe ground found, using a platform at {}", fallback);
        return fallback;
    }

    private static void buildLobby(MinecraftServer server) {
        ServerLevel lobby = server.getLevel(MatchWorlds.LOBBY);
        if (lobby == null || !lobby.getBlockState(LOBBY_SPAWN.below()).isAir()) {
            return;
        }
        for (BlockPos pos : BlockPos.betweenClosed(LOBBY_SPAWN.offset(-10, -1, -10), LOBBY_SPAWN.offset(10, -1, 10))) {
            lobby.setBlockAndUpdate(pos, Blocks.SMOOTH_STONE.defaultBlockState());
        }
    }
}
