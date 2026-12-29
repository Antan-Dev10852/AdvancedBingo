package antan.advancedbingo.goal;

import antan.advancedbingo.AdvancedBingo;
import net.minecraft.resources.ResourceLocation;

public final class HiddenGoal {
    public static final Goal INSTANCE = new Goal(GoalType.OBTAIN,
            ResourceLocation.fromNamespaceAndPath(AdvancedBingo.MOD_ID, "hidden"), 1, Difficulty.EASY);

    private HiddenGoal() {
    }
}
