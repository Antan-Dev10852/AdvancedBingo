package antan.advancedbingo.compat.cobblemon;

import antan.advancedbingo.AdvancedBingo;
import antan.advancedbingo.config.BingoConfigs;
import antan.advancedbingo.config.ServerConfig;
import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.api.storage.party.PartyPosition;
import com.cobblemon.mod.common.api.storage.party.PlayerPartyStore;
import com.cobblemon.mod.common.api.storage.pc.PCPosition;
import com.cobblemon.mod.common.api.storage.pc.PCStore;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.pokemon.Species;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class CobblemonParties {
    private CobblemonParties() {
    }

    public static void enter(ServerPlayer player, long seed) {
        ServerConfig.CobblemonRules rules = BingoConfigs.SERVER.get().cobblemon;
        if (!rules.freshParty) {
            return;
        }
        Path file = file(player, ".dat");
        try {
            if (Files.exists(file)) {
                if (NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()).getLong("seed") == seed) {
                    return;
                }
                restore(player);
                if (Files.exists(file)) {
                    return;
                }
            }
            stopBattle(player);
            save(player, file, seed);
        } catch (IOException exception) {
            AdvancedBingo.LOGGER.error("Could not store the Pokémon of {}, leaving them untouched", player.getScoreboardName(), exception);
            return;
        }
        clear(player);
        if (rules.giveStarter) {
            giveStarter(player, rules, seed);
        }
        sync(player);
    }

    public static void giveBalls(ServerPlayer player) {
        ServerConfig.CobblemonRules rules = BingoConfigs.SERVER.get().cobblemon;
        if (rules.startingPokeBalls > 0 && rules.cardPercent != 0) {
            player.getInventory().add(new ItemStack(BuiltInRegistries.ITEM.get(CobblemonIds.id("poke_ball")), rules.startingPokeBalls));
        }
    }

    public static void restore(ServerPlayer player) {
        Path file = file(player, ".dat");
        if (!Files.exists(file)) {
            return;
        }
        boolean complete = true;
        try {
            CompoundTag data = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
            stopBattle(player);
            clear(player);
            PlayerPartyStore party = party(player);
            for (Tag tag : data.getList("party", Tag.TAG_COMPOUND)) {
                CompoundTag entry = (CompoundTag) tag;
                try {
                    party.set(new PartyPosition(entry.getInt("slot")), load(player, entry));
                } catch (Exception exception) {
                    complete = false;
                    AdvancedBingo.LOGGER.error("Could not restore a party Pokémon", exception);
                }
            }
            PCStore pc = pc(player);
            for (Tag tag : data.getList("pc", Tag.TAG_COMPOUND)) {
                CompoundTag entry = (CompoundTag) tag;
                try {
                    pc.set(new PCPosition(entry.getInt("box"), entry.getInt("slot")), load(player, entry));
                } catch (Exception exception) {
                    complete = false;
                    AdvancedBingo.LOGGER.error("Could not restore a PC Pokémon", exception);
                }
            }
            String suffix = complete ? ".restored.dat" : ".failed-" + System.currentTimeMillis() + ".dat";
            Files.move(file, file(player, suffix), StandardCopyOption.REPLACE_EXISTING);
            sync(player);
        } catch (IOException exception) {
            AdvancedBingo.LOGGER.error("Could not restore the Pokémon of {}", player.getScoreboardName(), exception);
        }
    }

    private static Pokemon load(ServerPlayer player, CompoundTag entry) {
        return Pokemon.Companion.loadFromNBT(player.registryAccess(), entry.getCompound("pokemon"));
    }

    private static void save(ServerPlayer player, Path file, long seed) throws IOException {
        ListTag partyList = new ListTag();
        PlayerPartyStore party = party(player);
        for (int slot = 0; slot < party.size(); slot++) {
            Pokemon pokemon = party.get(slot);
            if (pokemon != null) {
                CompoundTag entry = new CompoundTag();
                entry.putInt("slot", slot);
                entry.put("pokemon", pokemon.saveToNBT(player.registryAccess(), new CompoundTag()));
                partyList.add(entry);
            }
        }
        ListTag pcList = new ListTag();
        for (Pokemon pokemon : pc(player)) {
            var coordinates = pokemon.getStoreCoordinates().get();
            if (coordinates == null || !(coordinates.getPosition() instanceof PCPosition position)) {
                throw new IOException("A PC Pokémon has no position");
            }
            CompoundTag entry = new CompoundTag();
            entry.putInt("box", position.getBox());
            entry.putInt("slot", position.getSlot());
            entry.put("pokemon", pokemon.saveToNBT(player.registryAccess(), new CompoundTag()));
            pcList.add(entry);
        }
        CompoundTag data = new CompoundTag();
        data.putLong("seed", seed);
        data.put("party", partyList);
        data.put("pc", pcList);
        Files.createDirectories(file.getParent());
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        NbtIo.writeCompressed(data, temporary);
        Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
    }

    private static void clear(ServerPlayer player) {
        PlayerPartyStore party = party(player);
        List<Pokemon> inParty = new ArrayList<>();
        party.forEach(inParty::add);
        inParty.forEach(party::remove);
        PCStore pc = pc(player);
        List<Pokemon> inPc = new ArrayList<>();
        pc.forEach(inPc::add);
        inPc.forEach(pc::remove);
    }

    private static void giveStarter(ServerPlayer player, ServerConfig.CobblemonRules rules, long seed) {
        if (rules.starters.isEmpty()) {
            return;
        }
        String name = rules.starters.get(new Random(seed).nextInt(rules.starters.size()));
        ResourceLocation id = ResourceLocation.tryParse(name);
        Species species = id == null ? null : PokemonSpecies.getByIdentifier(id);
        if (species == null) {
            AdvancedBingo.LOGGER.warn("Unknown starter species {}", name);
            return;
        }
        party(player).add(species.create(rules.starterLevel));
    }

    private static void stopBattle(ServerPlayer player) {
        var battle = BattleRegistry.getBattleByParticipatingPlayer(player);
        if (battle != null) {
            battle.stop();
        }
    }

    private static void sync(ServerPlayer player) {
        party(player).sendTo(player);
        pc(player).sendTo(player);
    }

    private static PlayerPartyStore party(ServerPlayer player) {
        return Cobblemon.INSTANCE.getStorage().getParty(player);
    }

    private static PCStore pc(ServerPlayer player) {
        return Cobblemon.INSTANCE.getStorage().getPC(player);
    }

    private static Path file(ServerPlayer player, String suffix) {
        return player.server.getWorldPath(LevelResource.ROOT)
                .resolve(AdvancedBingo.MOD_ID).resolve("pokemon").resolve(player.getUUID() + suffix);
    }
}
