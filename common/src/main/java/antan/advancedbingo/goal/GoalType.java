package antan.advancedbingo.goal;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

public enum GoalType implements StringRepresentable {
    OBTAIN,
    CRAFT,
    KILL,
    BIOME,
    ADVANCEMENT,
    CATCH,
    CATCH_TYPE,
    EVOLVE,
    BATTLE,
    APRICORN;

    public static final Codec<GoalType> CODEC = StringRepresentable.fromEnum(GoalType::values);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
