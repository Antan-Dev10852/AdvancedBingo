package antan.advancedbingo.compat.cobblemon;

import antan.advancedbingo.goal.GoalType;
import antan.advancedbingo.match.MatchManager;
import antan.advancedbingo.world.MatchWorlds;
import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.battles.BattleVictoryEvent;
import com.cobblemon.mod.common.api.events.farming.ApricornHarvestEvent;
import com.cobblemon.mod.common.api.events.pokemon.PokemonCapturedEvent;
import com.cobblemon.mod.common.api.events.pokemon.evolution.EvolutionCompleteEvent;
import com.cobblemon.mod.common.api.events.starter.StarterChosenEvent;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.pokemon.Species;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

public final class CobblemonHooks {
    private static final ResourceLocation ANY = CobblemonIds.id("any");
    private static final ResourceLocation WILD = CobblemonIds.id("wild");

    private CobblemonHooks() {
    }

    public static void init() {
        CobblemonEvents.POKEMON_CAPTURED.subscribe(Priority.NORMAL, (Consumer<PokemonCapturedEvent>) CobblemonHooks::captured);
        CobblemonEvents.EVOLUTION_COMPLETE.subscribe(Priority.NORMAL, (Consumer<EvolutionCompleteEvent>) CobblemonHooks::evolved);
        CobblemonEvents.BATTLE_VICTORY.subscribe(Priority.NORMAL, (Consumer<BattleVictoryEvent>) CobblemonHooks::won);
        CobblemonEvents.STARTER_CHOSEN.subscribe(Priority.HIGHEST, (Consumer<StarterChosenEvent>) event -> {
            if (MatchWorlds.isMatch(event.getPlayer().level().dimension())) {
                event.cancel();
            }
        });
        CobblemonEvents.APRICORN_HARVESTED.subscribe(Priority.NORMAL, (Consumer<ApricornHarvestEvent>) CobblemonHooks::harvested);
    }

    private static void captured(PokemonCapturedEvent event) {
        Species species = event.getPokemon().getSpecies();
        Set<ResourceLocation> types = new HashSet<>();
        for (ElementalType type : species.getTypes()) {
            types.add(CobblemonIds.id(type.getShowdownId()));
        }
        MatchManager.record(event.getPlayer(), GoalType.CATCH, Set.of(ANY, species.getResourceIdentifier()));
        MatchManager.record(event.getPlayer(), GoalType.CATCH_TYPE, types);
    }

    private static void evolved(EvolutionCompleteEvent event) {
        ServerPlayer player = event.getPokemon().getOwnerPlayer();
        if (player != null) {
            MatchManager.record(player, GoalType.EVOLVE, Set.of(ANY));
        }
    }

    private static void won(BattleVictoryEvent event) {
        boolean wild = event.getLosers().stream().anyMatch(actor -> "WILD".equals(actor.getType().name()));
        if (!wild || event.getWasWildCapture()) {
            return;
        }
        var server = dev.architectury.utils.GameInstance.getServer();
        if (server == null) {
            return;
        }
        event.getWinners().forEach(actor -> {
            for (UUID id : actor.getPlayerUUIDs()) {
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                if (player != null) {
                    MatchManager.record(player, GoalType.BATTLE, Set.of(WILD));
                }
            }
        });
    }

    private static void harvested(ApricornHarvestEvent event) {
        MatchManager.record(event.getPlayer(), GoalType.APRICORN, Set.of(ANY));
    }
}
