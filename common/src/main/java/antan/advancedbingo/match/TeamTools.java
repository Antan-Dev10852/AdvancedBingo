package antan.advancedbingo.match;

import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class TeamTools {
    private static final Map<UUID, Integer> COOLDOWNS = new HashMap<>();
    private static final List<Ping> PINGS = new ArrayList<>();

    private record Ping(ResourceKey<Level> dimension, Vec3 position, List<UUID> viewers, int expires) {
    }

    private TeamTools() {
    }

    public static void init() {
        TickEvent.SERVER_POST.register(TeamTools::tick);
        LifecycleEvent.SERVER_STOPPED.register(server -> {
            PINGS.clear();
            COOLDOWNS.clear();
        });
    }

    public static Component chat(ServerPlayer player, String message) {
        BingoTeam team = MatchManager.teamOf(player).orElse(null);
        if (team == null) {
            return Component.translatable("message.advancedbingo.no_team");
        }
        send(player.server, team, Component.translatable("message.advancedbingo.team_chat", player.getScoreboardName(), message));
        return Component.empty();
    }

    public static Component ping(ServerPlayer player) {
        BingoTeam team = MatchManager.teamOf(player).orElse(null);
        if (team == null || MatchManager.current().isEmpty() || player.isSpectator()) {
            return Component.translatable("message.advancedbingo.no_team");
        }
        int now = player.server.getTickCount();
        if (now < COOLDOWNS.getOrDefault(player.getUUID(), 0)) {
            return Component.empty();
        }
        HitResult hit = player.pick(128.0, 1.0F, false);
        if (hit.getType() == HitResult.Type.MISS) {
            return Component.translatable("message.advancedbingo.ping_miss");
        }
        COOLDOWNS.put(player.getUUID(), now + 40);
        Vec3 position = hit.getLocation();
        PINGS.add(new Ping(player.level().dimension(), position, List.copyOf(team.members()), now + 100));
        send(player.server, team, Component.translatable("message.advancedbingo.ping", player.getScoreboardName(),
                (int) Math.floor(position.x), (int) Math.floor(position.y), (int) Math.floor(position.z)));
        for (UUID id : team.members()) {
            ServerPlayer member = player.server.getPlayerList().getPlayer(id);
            if (member != null) {
                member.playNotifySound(SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 1.0F, 1.5F);
            }
        }
        return Component.empty();
    }

    private static void send(MinecraftServer server, BingoTeam team, Component message) {
        for (UUID id : team.members()) {
            ServerPlayer member = server.getPlayerList().getPlayer(id);
            if (member != null) {
                member.sendSystemMessage(message);
            }
        }
    }

    private static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        PINGS.removeIf(ping -> now >= ping.expires());
        if (now % 5 != 0) {
            return;
        }
        for (Ping ping : PINGS) {
            ServerLevel level = server.getLevel(ping.dimension());
            if (level == null) {
                continue;
            }
            for (UUID id : ping.viewers()) {
                ServerPlayer member = server.getPlayerList().getPlayer(id);
                if (member != null && member.level() == level) {
                    level.sendParticles(member, ParticleTypes.END_ROD, true,
                            ping.position().x, ping.position().y + 1.5, ping.position().z, 8, 0.1, 1.2, 0.1, 0.0);
                }
            }
        }
    }
}
