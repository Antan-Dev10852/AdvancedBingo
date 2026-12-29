package antan.advancedbingo.goal;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

public record Goal(GoalType type, ResourceLocation target, int count, Difficulty difficulty) {
    public static final Codec<Goal> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            GoalType.CODEC.fieldOf("type").forGetter(Goal::type),
            ResourceLocation.CODEC.fieldOf("target").forGetter(Goal::target),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 1).forGetter(Goal::count),
            Difficulty.CODEC.fieldOf("difficulty").forGetter(Goal::difficulty)
    ).apply(instance, Goal::new));

    public String key() {
        return type.getSerializedName() + "|" + target;
    }
}
