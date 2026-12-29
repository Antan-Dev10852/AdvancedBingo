package antan.advancedbingo.config;

import antan.advancedbingo.goal.Difficulty;
import antan.advancedbingo.goal.GoalType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ServerConfig implements BingoConfig {
    public static final int MIN_BOARD_SIZE = 3;
    public static final int MAX_BOARD_SIZE = 10;

    public Match match = new Match();
    public Gameplay gameplay = new Gameplay();
    public Multiplayer multiplayer = new Multiplayer();
    public Goals goals = new Goals();
    public Lobby lobby = new Lobby();

    public static final class Lobby {
        public boolean autoStart = false;
        public int minReadyPlayers = 2;
        public int autoStartDelaySeconds = 10;
        public int maxRerolls = 1;
    }
    public CobblemonRules cobblemon = new CobblemonRules();

    public static final class CobblemonRules {
        public boolean freshParty = true;
        public int cardPercent = -1;
        public int startingPokeBalls = 10;
        public boolean giveStarter = true;
        public int starterLevel = 5;
        public List<String> starters = new ArrayList<>(List.of("cobblemon:bulbasaur", "cobblemon:charmander", "cobblemon:squirtle"));
    }

    public static final class Match {
        public boolean teamMode = false;
        public MatchMode mode = MatchMode.NORMAL;
        public int rotateMinutes = 5;
        public int boardSize = 5;
        public WinCondition winCondition = WinCondition.LINES;
        public int linesToWin = 1;
        public int timeLimitMinutes = 60;
        public int countdownSeconds = 10;
        public boolean lockout = false;
        public boolean sharedCard = true;
    }

    public static final class Gameplay {
        public boolean pvp = false;
        public boolean keepInventory = true;
        public boolean hunger = true;
        public boolean allowNether = true;
        public boolean allowEnd = true;
        public int teleportRadius = 2000;
        public boolean teamBackpack = true;
    }

    public static final class Multiplayer {
        public boolean showOpponentProgress = true;
        public boolean allowLateJoin = true;
        public boolean allowSpectators = true;
    }

    public static final class Goals {
        public int easyWeight = 50;
        public int mediumWeight = 35;
        public int hardWeight = 15;
        public Set<GoalType> disabledTypes = new HashSet<>();
        public Set<String> disabledLists = new HashSet<>();

        public Map<Difficulty, Integer> weights() {
            return Map.of(Difficulty.EASY, easyWeight, Difficulty.MEDIUM, mediumWeight, Difficulty.HARD, hardWeight);
        }
    }

    @Override
    public void validate() {
        if (lobby == null) {
            lobby = new Lobby();
        }
        lobby.maxRerolls = Math.clamp(lobby.maxRerolls, 0, 20);
        lobby.minReadyPlayers = Math.clamp(lobby.minReadyPlayers, 1, 500);
        lobby.autoStartDelaySeconds = Math.clamp(lobby.autoStartDelaySeconds, 0, 300);
        if (cobblemon == null) {
            cobblemon = new CobblemonRules();
        }
        if (cobblemon.starters == null) {
            cobblemon.starters = new ArrayList<>();
        }
        cobblemon.cardPercent = Math.clamp(cobblemon.cardPercent, -1, 100);
        cobblemon.startingPokeBalls = Math.clamp(cobblemon.startingPokeBalls, 0, 64);
        cobblemon.starterLevel = Math.clamp(cobblemon.starterLevel, 1, 100);
        if (goals == null) {
            goals = new Goals();
        }
        if (goals.disabledTypes == null) {
            goals.disabledTypes = new HashSet<>();
        }
        if (goals.disabledLists == null) {
            goals.disabledLists = new HashSet<>();
        }
        goals.easyWeight = Math.clamp(goals.easyWeight, 0, 1000);
        goals.mediumWeight = Math.clamp(goals.mediumWeight, 0, 1000);
        goals.hardWeight = Math.clamp(goals.hardWeight, 0, 1000);
        if (match == null) {
            match = new Match();
        }
        if (gameplay == null) {
            gameplay = new Gameplay();
        }
        if (multiplayer == null) {
            multiplayer = new Multiplayer();
        }
        if (match.winCondition == null) {
            match.winCondition = WinCondition.LINES;
        }
        if (match.mode == null) {
            match.mode = MatchMode.NORMAL;
        }
        match.rotateMinutes = Math.clamp(match.rotateMinutes, 1, 60);
        match.boardSize = Math.clamp(match.boardSize, MIN_BOARD_SIZE, MAX_BOARD_SIZE);
        match.linesToWin = Math.clamp(match.linesToWin, 1, match.boardSize * 2 + 2);
        match.timeLimitMinutes = Math.clamp(match.timeLimitMinutes, 0, 1440);
        match.countdownSeconds = Math.clamp(match.countdownSeconds, 0, 60);
        gameplay.teleportRadius = Math.clamp(gameplay.teleportRadius, 100, 100000);
    }
}
