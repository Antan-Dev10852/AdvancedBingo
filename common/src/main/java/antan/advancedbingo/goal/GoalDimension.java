package antan.advancedbingo.goal;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

public enum GoalDimension implements StringRepresentable {
    OVERWORLD,
    NETHER,
    END;

    public static final Codec<GoalDimension> CODEC = StringRepresentable.fromEnum(GoalDimension::values);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
