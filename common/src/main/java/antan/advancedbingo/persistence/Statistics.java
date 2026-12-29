package antan.advancedbingo.persistence;

import com.google.gson.reflect.TypeToken;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class Statistics {
    private static final String FILE = "stats.json";
    private static Map<String, Entry> entries = new HashMap<>();

    private Statistics() {
    }

    public static final class Entry {
        public String name = "?";
        public int wins;
        public int games;
        public int squares;
        public int fastestWinSeconds;
    }

    public enum Ranking {
        WINS,
        SQUARES,
        FASTEST
    }

    public static void load(MinecraftServer server) {
        entries = JsonStore.<Map<String, Entry>>read(server, FILE, new TypeToken<HashMap<String, Entry>>() {
        }.getType()).orElseGet(HashMap::new);
    }

    public static void save(MinecraftServer server) {
        JsonStore.write(server, FILE, entries);
    }

    private static Entry entry(UUID id) {
        return entries.computeIfAbsent(id.toString(), key -> new Entry());
    }

    public static void played(ServerPlayer player) {
        Entry entry = entry(player.getUUID());
        entry.name = player.getScoreboardName();
        entry.games++;
    }

    public static void square(Collection<UUID> members) {
        members.forEach(id -> entry(id).squares++);
    }

    public static void won(Collection<UUID> members, int seconds) {
        for (UUID id : members) {
            Entry entry = entry(id);
            entry.wins++;
            if (entry.fastestWinSeconds == 0 || seconds < entry.fastestWinSeconds) {
                entry.fastestWinSeconds = seconds;
            }
        }
    }

    public static Entry of(UUID id) {
        return entries.getOrDefault(id.toString(), new Entry());
    }

    public static List<Entry> top(Ranking ranking) {
        Comparator<Entry> order = switch (ranking) {
            case WINS -> Comparator.<Entry>comparingInt(entry -> entry.wins).reversed();
            case SQUARES -> Comparator.<Entry>comparingInt(entry -> entry.squares).reversed();
            case FASTEST -> Comparator.comparingInt(entry -> entry.fastestWinSeconds);
        };
        return entries.values().stream()
                .filter(entry -> ranking != Ranking.FASTEST || entry.fastestWinSeconds > 0)
                .sorted(order)
                .limit(10)
                .toList();
    }
}
