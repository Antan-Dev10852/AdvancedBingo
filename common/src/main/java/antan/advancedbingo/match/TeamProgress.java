package antan.advancedbingo.match;

import antan.advancedbingo.card.BingoCard;
import antan.advancedbingo.goal.Goal;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

public final class TeamProgress {
    private BingoCard card;
    private final BitSet completed = new BitSet();
    private final int[] submitted;

    public TeamProgress(BingoCard card) {
        this.card = card;
        this.submitted = new int[card.goals().size()];
    }

    public void restore(long[] done, int[] amounts) {
        completed.clear();
        completed.or(BitSet.valueOf(done));
        System.arraycopy(amounts, 0, submitted, 0, Math.min(amounts.length, submitted.length));
    }

    public int[] submittedAll() {
        return submitted.clone();
    }

    public void replace(int cell, Goal goal) {
        List<Goal> goals = new ArrayList<>(card.goals());
        goals.set(cell, goal);
        card = new BingoCard(card.size(), card.seed(), goals);
    }

    public BingoCard card() {
        return card;
    }

    public boolean isComplete(int cell) {
        return completed.get(cell);
    }

    public void complete(int cell) {
        completed.set(cell);
    }

    public int submitted(int cell) {
        return submitted[cell];
    }

    public void addSubmitted(int cell, int amount) {
        submitted[cell] += amount;
    }

    public long[] completedBits() {
        return completed.toLongArray();
    }

    public int squares() {
        return completed.cardinality();
    }

    public int lines() {
        int size = card.size();
        int lines = 0;
        for (int i = 0; i < size; i++) {
            if (isLine(i * size, 1)) {
                lines++;
            }
            if (isLine(i, size)) {
                lines++;
            }
        }
        if (isLine(0, size + 1)) {
            lines++;
        }
        if (isLine(size - 1, size - 1)) {
            lines++;
        }
        return lines;
    }

    private boolean isLine(int start, int step) {
        for (int i = 0; i < card.size(); i++) {
            if (!completed.get(start + i * step)) {
                return false;
            }
        }
        return true;
    }
}
