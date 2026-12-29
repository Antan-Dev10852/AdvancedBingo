package antan.advancedbingo.match;

import antan.advancedbingo.goal.Goal;

public record Completion(String team, String player, Goal goal, int seconds) {
}
