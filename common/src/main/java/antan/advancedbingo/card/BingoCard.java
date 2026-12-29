package antan.advancedbingo.card;

import antan.advancedbingo.goal.Goal;

import java.util.List;

public record BingoCard(int size, long seed, List<Goal> goals) {
    public BingoCard {
        goals = List.copyOf(goals);
        if (goals.size() != size * size) {
            throw new IllegalArgumentException("Card needs " + size * size + " goals but got " + goals.size());
        }
    }

    public Goal goal(int row, int column) {
        return goals.get(row * size + column);
    }
}
