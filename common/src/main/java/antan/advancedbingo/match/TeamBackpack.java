package antan.advancedbingo.match;

import antan.advancedbingo.AdvancedBingo;
import antan.advancedbingo.world.MatchWorlds;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;

public final class TeamBackpack extends SimpleContainer {
    private boolean closed;

    public TeamBackpack() {
        super(27);
    }

    public void close() {
        closed = true;
    }

    @Override
    public boolean stillValid(Player player) {
        return !closed && MatchWorlds.isMatch(player.level().dimension());
    }

    public String save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.put("items", createTag(registries));
        return tag.toString();
    }

    public void load(String data, HolderLookup.Provider registries) {
        try {
            fromTag(TagParser.parseTag(data).getList("items", Tag.TAG_COMPOUND), registries);
        } catch (CommandSyntaxException exception) {
            AdvancedBingo.LOGGER.error("Could not restore a team backpack", exception);
        }
    }
}
