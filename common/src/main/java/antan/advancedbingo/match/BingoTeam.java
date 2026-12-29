package antan.advancedbingo.match;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

public final class BingoTeam {
    private final String name;
    private final Set<UUID> members = new LinkedHashSet<>();

    public BingoTeam(String name) {
        this.name = name;
    }

    public String name() {
        return name;
    }

    public Set<UUID> members() {
        return members;
    }
}
