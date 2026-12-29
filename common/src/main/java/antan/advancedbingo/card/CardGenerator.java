package antan.advancedbingo.card;

import antan.advancedbingo.goal.Difficulty;
import antan.advancedbingo.goal.Goal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

public final class CardGenerator {
    private CardGenerator() {
    }

    public static Optional<BingoCard> generate(List<Goal> source, int size, long seed, Map<Difficulty, Integer> weights, int cobblemonPercent) {
        int cells = size * size;
        Random random = new Random(seed);
        List<Goal> picked = new ArrayList<>(cells);
        if (cobblemonPercent >= 0) {
            Map<Difficulty, List<Goal>> cobblemon = pools(source, true);
            Map<Difficulty, List<Goal>> others = pools(source, false);
            int wanted = Math.round(cells * cobblemonPercent / 100.0F);
            draw(cobblemon, weights, random, picked, wanted);
            draw(others, weights, random, picked, cells);
            if (cobblemonPercent > 0) {
                draw(cobblemon, weights, random, picked, cells);
            }
            Collections.shuffle(picked, random);
        } else {
            Map<Difficulty, List<Goal>> all = new EnumMap<>(Difficulty.class);
            source.stream().sorted(Comparator.comparing(Goal::key))
                    .forEach(goal -> all.computeIfAbsent(goal.difficulty(), key -> new ArrayList<>()).add(goal));
            draw(all, weights, random, picked, cells);
        }
        return picked.size() == cells ? Optional.of(new BingoCard(size, seed, picked)) : Optional.empty();
    }

    private static Map<Difficulty, List<Goal>> pools(List<Goal> source, boolean cobblemon) {
        Map<Difficulty, List<Goal>> pools = new EnumMap<>(Difficulty.class);
        source.stream()
                .filter(goal -> goal.target().getNamespace().equals("cobblemon") == cobblemon)
                .sorted(Comparator.comparing(Goal::key))
                .forEach(goal -> pools.computeIfAbsent(goal.difficulty(), key -> new ArrayList<>()).add(goal));
        return pools;
    }

    private static void draw(Map<Difficulty, List<Goal>> pools, Map<Difficulty, Integer> weights, Random random, List<Goal> picked, int target) {
        while (picked.size() < target) {
            Difficulty difficulty = roll(pools, weights, random);
            if (difficulty == null) {
                return;
            }
            List<Goal> pool = pools.get(difficulty);
            picked.add(pool.remove(random.nextInt(pool.size())));
        }
    }

    private static Difficulty roll(Map<Difficulty, List<Goal>> pools, Map<Difficulty, Integer> weights, Random random) {
        List<Difficulty> available = pools.keySet().stream()
                .filter(difficulty -> !pools.get(difficulty).isEmpty())
                .toList();
        if (available.isEmpty()) {
            return null;
        }
        int total = available.stream().mapToInt(difficulty -> weights.getOrDefault(difficulty, 0)).sum();
        if (total <= 0) {
            return available.get(random.nextInt(available.size()));
        }
        int value = random.nextInt(total);
        for (Difficulty difficulty : available) {
            value -= weights.getOrDefault(difficulty, 0);
            if (value < 0) {
                return difficulty;
            }
        }
        return available.getLast();
    }
}
