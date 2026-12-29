package antan.advancedbingo.match;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class Roster {
    private final Map<String, BingoTeam> teams = new LinkedHashMap<>();

    public Optional<BingoTeam> teamOf(UUID player) {
        return teams.values().stream().filter(team -> team.members().contains(player)).findFirst();
    }

    public Optional<BingoTeam> team(String name) {
        return Optional.ofNullable(teams.get(name));
    }

    public List<BingoTeam> teams() {
        return new ArrayList<>(teams.values());
    }

    public BingoTeam create(String name) {
        return teams.computeIfAbsent(name, BingoTeam::new);
    }

    public void leave(UUID player) {
        teams.values().forEach(team -> team.members().remove(player));
        teams.values().removeIf(team -> team.members().isEmpty());
    }

    public boolean balanced() {
        return teams.values().stream().mapToInt(team -> team.members().size()).distinct().count() == 1;
    }

    public int smallestSize() {
        return teams.values().stream().mapToInt(team -> team.members().size()).min().orElse(0);
    }

    public void clear() {
        teams.clear();
    }
}
