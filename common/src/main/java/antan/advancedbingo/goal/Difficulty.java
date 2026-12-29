package antan.advancedbingo.goal;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

public enum Difficulty implements StringRepresentable {
    EASY,
    MEDIUM,
    HARD;

    public static final Codec<Difficulty> CODEC = StringRepresentable.fromEnum(Difficulty::values);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
