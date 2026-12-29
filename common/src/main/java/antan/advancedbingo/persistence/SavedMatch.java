package antan.advancedbingo.persistence;

import antan.advancedbingo.config.ServerConfig;
import antan.advancedbingo.match.MatchState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class SavedMatch {
    public ServerConfig config;
    public long seed;
    public MatchState state;
    public int elapsed;
    public int countdown;
    public Long cardSeed;
    public int rerolls;
    public Map<String, String> backpacks = new HashMap<>();
    public List<antan.advancedbingo.match.Completion> log = new ArrayList<>();
    public List<Team> teams = new ArrayList<>();
    public Map<String, Map<String, Integer>> baselines = new HashMap<>();
    public List<String> contenders = new ArrayList<>();
    public List<String> drawVotes = new ArrayList<>();
    public Map<String, Long> spawns = new HashMap<>();

    public static final class Team {
        public String name;
        public List<String> members = new ArrayList<>();
        public List<SavedGoal> goals = new ArrayList<>();
        public long cardSeed;
        public long[] completed;
        public int[] submitted;
    }

    public record SavedGoal(String type, String target, int count, String difficulty) {
    }
}
