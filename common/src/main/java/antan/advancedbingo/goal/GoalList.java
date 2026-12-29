package antan.advancedbingo.goal;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;

public record GoalList(GoalDimension dimension, List<Goal> goals) {
    public static final Codec<GoalList> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            GoalDimension.CODEC.optionalFieldOf("dimension", GoalDimension.OVERWORLD).forGetter(GoalList::dimension),
            Goal.CODEC.listOf().fieldOf("goals").forGetter(GoalList::goals)
    ).apply(instance, GoalList::new));
}
