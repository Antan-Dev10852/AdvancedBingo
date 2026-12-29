package antan.advancedbingo;

import antan.advancedbingo.command.BingoCommands;
import antan.advancedbingo.compat.cobblemon.CobblemonHooks;
import antan.advancedbingo.compat.cobblemon.CobblemonIds;
import antan.advancedbingo.config.BingoConfigs;
import antan.advancedbingo.goal.GoalManager;
import antan.advancedbingo.match.MatchManager;
import antan.advancedbingo.match.TeamTools;
import antan.advancedbingo.network.BingoNetwork;
import antan.advancedbingo.registry.BingoSounds;
import antan.advancedbingo.world.Arena;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.registry.ReloadListenerRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AdvancedBingo {
    public static final String MOD_ID = "advancedbingo";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private AdvancedBingo() {
    }

    public static void init() {
        BingoSounds.init();
        MatchManager.init();
        Arena.init();
        TeamTools.init();
        if (CobblemonIds.loaded()) {
            CobblemonHooks.init();
        }
        BingoNetwork.init();
        ReloadListenerRegistry.register(PackType.SERVER_DATA, GoalManager.INSTANCE, ResourceLocation.fromNamespaceAndPath(MOD_ID, "goals"));
        LifecycleEvent.SERVER_BEFORE_START.register(server -> BingoConfigs.SERVER.load());
        CommandRegistrationEvent.EVENT.register((dispatcher, registry, selection) -> BingoCommands.register(dispatcher));
    }
}
