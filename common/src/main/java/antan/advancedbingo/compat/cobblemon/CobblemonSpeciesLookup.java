package antan.advancedbingo.compat.cobblemon;

import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.item.PokemonItem;
import com.cobblemon.mod.common.pokemon.Species;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.Set;

public final class CobblemonSpeciesLookup {
    private CobblemonSpeciesLookup() {
    }

    public static boolean exists(ResourceLocation id) {
        Species species = PokemonSpecies.getByIdentifier(id);
        return species != null && species.getImplemented();
    }

    public static ItemStack icon(ResourceLocation id) {
        Species species = PokemonSpecies.getByIdentifier(id);
        return species == null ? ItemStack.EMPTY : PokemonItem.from(species, Set.of(), 1, null);
    }

    public static Component name(ResourceLocation id) {
        Species species = PokemonSpecies.getByIdentifier(id);
        return species == null ? Component.literal(id.getPath()) : species.getTranslatedName();
    }
}
