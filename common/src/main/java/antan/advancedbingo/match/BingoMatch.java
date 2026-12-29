package antan.advancedbingo.match;

import antan.advancedbingo.card.BingoCard;
import antan.advancedbingo.card.CardGenerator;
import antan.advancedbingo.config.BingoConfigs;
import antan.advancedbingo.config.MatchMode;
import antan.advancedbingo.config.ServerConfig;
import antan.advancedbingo.config.WinCondition;
import antan.advancedbingo.goal.Difficulty;
import antan.advancedbingo.goal.Goal;
import antan.advancedbingo.goal.GoalNames;
import antan.advancedbingo.goal.GoalType;
import antan.advancedbingo.goal.HiddenGoal;
import antan.advancedbingo.network.MatchSyncPayload;
import antan.advancedbingo.network.PopupPayload;
import antan.advancedbingo.network.SummaryPayload;
import antan.advancedbingo.persistence.SavedMatch;
import antan.advancedbingo.persistence.Statistics;
import antan.advancedbingo.registry.BingoSounds;
import antan.advancedbingo.world.Arena;
import antan.advancedbingo.world.MatchWorlds;
import dev.architectury.networking.NetworkManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public final class BingoMatch {
    private final MinecraftServer server;
    private final ServerConfig config;
    private final Roster roster;
    private final List<Goal> pool;
    private final long seed;
    private final boolean solo;
    private final boolean lockout;
    private final boolean sharedCard;
    private final WinCondition winCondition;
    private final MatchMode mode;
    private final Map<BingoTeam, TeamProgress> progress = new LinkedHashMap<>();
    private final Map<UUID, PlayerBaseline> baselines = new HashMap<>();
    private final Set<BingoTeam> contenders = new HashSet<>();
    private final Set<BingoTeam> drawVotes = new HashSet<>();
    private MatchState state = MatchState.COUNTDOWN;
    private final List<Completion> log = new ArrayList<>();
    private final Set<UUID> rerollVotes = new HashSet<>();
    private long cardSeed;
    private int rerolls;
    private String actor = "";
    private final Map<BingoTeam, TeamBackpack> backpacks = new HashMap<>();
    private int countdown;
    private int elapsed;
    private boolean dirty = true;

    private BingoMatch(MinecraftServer server, ServerConfig config, Roster roster, List<Goal> pool, long seed) {
        this.server = server;
        this.config = config;
        this.roster = roster;
        this.pool = pool;
        this.seed = seed;
        this.cardSeed = seed;
        this.solo = !config.match.teamMode;
        this.mode = config.match.mode;
        boolean blackout = mode == MatchMode.BLACKOUT;
        this.winCondition = blackout ? WinCondition.FULL_CARD : config.match.winCondition;
        this.lockout = !blackout && (config.match.lockout || winCondition == WinCondition.LOCKOUT_MAJORITY);
        this.sharedCard = blackout || config.match.sharedCard || lockout;
        this.countdown = config.match.countdownSeconds * 20;
    }

    public static Optional<BingoMatch> create(MinecraftServer server, ServerConfig config, Roster roster, List<Goal> pool, long seed) {
        BingoMatch match = new BingoMatch(server, config, roster, pool, seed);
        for (BingoTeam team : roster.teams()) {
            if (!match.addTeam(team)) {
                return Optional.empty();
            }
        }
        match.players().forEach(match::prepare);
        return Optional.of(match);
    }

    public MatchState state() {
        return state;
    }

    public boolean solo() {
        return solo;
    }

    public TeamProgress progress(BingoTeam team) {
        return progress.get(team);
    }

    public boolean consumeDirty() {
        boolean result = dirty;
        dirty = false;
        return result;
    }

    public MatchSyncPayload snapshot(ServerPlayer viewer) {
        BingoTeam own = roster.teamOf(viewer.getUUID()).filter(progress::containsKey).orElse(null);
        if (own == null && !config.multiplayer.allowSpectators) {
            return MatchSyncPayload.empty();
        }
        List<List<Goal>> cards = new ArrayList<>();
        List<MatchSyncPayload.TeamView> views = new ArrayList<>();
        progress.forEach((team, value) -> {
            boolean visible = own == null || own == team || config.multiplayer.showOpponentProgress;
            int index = -1;
            long[] completed = new long[0];
            if (visible) {
                List<Goal> goals = visibleGoals(value);
                index = cards.indexOf(goals);
                if (index < 0) {
                    index = cards.size();
                    cards.add(goals);
                }
                completed = value.completedBits();
            }
            views.add(new MatchSyncPayload.TeamView(team.name(), value.squares(), value.lines(), index, completed));
        });
        List<Integer> submitted = new ArrayList<>();
        if (own != null) {
            TeamProgress value = progress.get(own);
            for (int cell = 0; cell < value.card().goals().size(); cell++) {
                submitted.add(value.submitted(cell));
            }
        }
        int limit = timeLimit();
        int seconds = limit > 0 ? Math.max(0, limit * 60 - elapsed / 20) : -1;
        return new MatchSyncPayload(state, seconds, own == null ? "" : own.name(), config.match.boardSize, lockout, cards, views, submitted);
    }

    private int timeLimit() {
        int limit = config.match.timeLimitMinutes;
        return limit == 0 && winCondition == WinCondition.MOST_SQUARES ? 60 : limit;
    }

    public boolean addTeam(BingoTeam team) {
        long teamSeed = sharedCard ? cardSeed : new Random(cardSeed + progress.size()).nextLong();
        Optional<BingoCard> card = CardGenerator.generate(pool, config.match.boardSize, teamSeed, config.goals.weights(), config.cobblemon.cardPercent);
        card.ifPresent(value -> progress.put(team, new TeamProgress(value)));
        dirty = true;
        return card.isPresent();
    }

    private int index(BingoTeam team) {
        return new ArrayList<>(progress.keySet()).indexOf(team);
    }

    private Component label(BingoTeam team) {
        return Component.literal(team.name()).withStyle(TeamColors.of(index(team)));
    }

    public void prepare(ServerPlayer player) {
        roster.teamOf(player.getUUID()).filter(progress::containsKey)
                .ifPresent(team -> TeamColors.apply(player, team.name(), index(team)));
        roster.teamOf(player.getUUID()).map(progress::get).ifPresent(team ->
                baselines.computeIfAbsent(player.getUUID(), id -> {
                    Statistics.played(player);
                    return PlayerBaseline.capture(player, team.card().goals());
                }));
    }

    public boolean knows(UUID player) {
        return baselines.containsKey(player);
    }

    public ServerConfig config() {
        return config;
    }

    public long seed() {
        return seed;
    }

    public SavedMatch save() {
        SavedMatch saved = new SavedMatch();
        saved.config = config;
        saved.seed = seed;
        saved.state = state;
        saved.elapsed = elapsed;
        saved.countdown = countdown;
        saved.cardSeed = cardSeed;
        saved.rerolls = rerolls;
        saved.log.addAll(log);
        backpacks.forEach((team, backpack) -> saved.backpacks.put(team.name(), backpack.save(server.registryAccess())));
        progress.forEach((team, value) -> {
            SavedMatch.Team data = new SavedMatch.Team();
            data.name = team.name();
            team.members().forEach(id -> data.members.add(id.toString()));
            value.card().goals().forEach(goal -> data.goals.add(new SavedMatch.SavedGoal(
                    goal.type().name(), goal.target().toString(), goal.count(), goal.difficulty().name())));
            data.cardSeed = value.card().seed();
            data.completed = value.completedBits();
            data.submitted = value.submittedAll();
            saved.teams.add(data);
        });
        baselines.forEach((id, baseline) -> saved.baselines.put(id.toString(), baseline.save()));
        contenders.forEach(team -> saved.contenders.add(team.name()));
        drawVotes.forEach(team -> saved.drawVotes.add(team.name()));
        return saved;
    }

    public static BingoMatch restore(MinecraftServer server, SavedMatch saved, Roster roster, List<Goal> pool) {
        roster.clear();
        saved.config.validate();
        saved.teams.forEach(data -> {
            BingoTeam team = roster.create(data.name);
            data.members.forEach(id -> team.members().add(UUID.fromString(id)));
        });
        BingoMatch match = new BingoMatch(server, saved.config, roster, pool, saved.seed);
        for (SavedMatch.Team data : saved.teams) {
            List<Goal> goals = data.goals.stream().map(goal -> new Goal(GoalType.valueOf(goal.type()),
                    ResourceLocation.parse(goal.target()), goal.count(), Difficulty.valueOf(goal.difficulty()))).toList();
            TeamProgress value = new TeamProgress(new BingoCard(saved.config.match.boardSize, data.cardSeed, goals));
            value.restore(data.completed, data.submitted);
            match.progress.put(roster.create(data.name), value);
        }
        saved.baselines.forEach((id, values) -> match.baselines.put(UUID.fromString(id), PlayerBaseline.load(values)));
        saved.contenders.forEach(name -> roster.team(name).ifPresent(match.contenders::add));
        saved.drawVotes.forEach(name -> roster.team(name).ifPresent(match.drawVotes::add));
        match.state = saved.state;
        match.elapsed = saved.elapsed;
        match.countdown = saved.countdown;
        match.cardSeed = saved.cardSeed == null ? saved.seed : saved.cardSeed;
        match.rerolls = saved.rerolls;
        if (saved.backpacks != null) {
            saved.backpacks.forEach((name, data) -> roster.team(name)
                    .ifPresent(team -> match.backpack(team).load(data, server.registryAccess())));
        }
        if (saved.log != null) {
            match.log.addAll(saved.log);
        }
        return match;
    }

    public void tick() {
        if (state == MatchState.COUNTDOWN) {
            if (countdown <= 0) {
                state = MatchState.RUNNING;
                dirty = true;
                title(Component.translatable("message.advancedbingo.go"));
                return;
            }
            if (countdown % 20 == 0) {
                title(Component.literal(Integer.toString(countdown / 20)));
            }
            countdown--;
            return;
        }
        if (state == MatchState.ENDED) {
            return;
        }
        elapsed++;
        if (elapsed % 20 == 0) {
            if (mode == MatchMode.ROTATING && elapsed % (config.match.rotateMinutes * 1200) == 0) {
                rotate();
            }
            players().forEach(this::checkAutomatic);
            int limit = timeLimit();
            if (state == MatchState.RUNNING && limit > 0 && elapsed >= limit * 1200) {
                timeUp();
            }
        }
    }

    public void record(ServerPlayer player, GoalType type, Set<ResourceLocation> targets) {
        forEachOpenCell(player, (team, cell, goal) -> {
            if (goal.type() == type && targets.contains(goal.target())) {
                team.getValue().addSubmitted(cell, 1);
                dirty = true;
                if (team.getValue().submitted(cell) >= goal.count()) {
                    complete(team.getKey(), cell);
                }
            }
        });
    }

    private void checkAutomatic(ServerPlayer player) {
        forEachOpenCell(player, (team, cell, goal) -> {
            boolean done = switch (goal.type()) {
                case BIOME -> !player.isSpectator() && player.level().getBiome(player.blockPosition()).is(goal.target());
                case ADVANCEMENT -> {
                    var holder = server.getAdvancements().get(goal.target());
                    yield enteredMatchDimension(player, goal.target())
                            || holder != null && player.getAdvancements().getOrStartProgress(holder).isDone();
                }
                default -> false;
            };
            if (done) {
                complete(team.getKey(), cell);
            }
        });
    }

    private static boolean enteredMatchDimension(ServerPlayer player, ResourceLocation advancement) {
        return switch (advancement.toString()) {
            case "minecraft:story/enter_the_nether" -> player.level().dimension() == MatchWorlds.NETHER;
            case "minecraft:story/enter_the_end" -> player.level().dimension() == MatchWorlds.END;
            default -> false;
        };
    }

    public Component submit(ServerPlayer player, int cell) {
        if (!active()) {
            return Component.translatable("message.advancedbingo.not_running");
        }
        BingoTeam team = roster.teamOf(player.getUUID()).filter(progress::containsKey).orElse(null);
        if (team == null) {
            return Component.translatable("message.advancedbingo.no_team");
        }
        actor = player.getScoreboardName();
        TeamProgress own = progress.get(team);
        if (cell < 0 || cell >= own.card().goals().size() || own.isComplete(cell) || claimed(cell) || !revealed(own, cell)) {
            return Component.translatable("message.advancedbingo.unavailable");
        }
        Goal goal = own.card().goals().get(cell);
        if (goal.type() != GoalType.OBTAIN && goal.type() != GoalType.CRAFT) {
            return Component.translatable("message.advancedbingo.automatic");
        }
        Item item = BuiltInRegistries.ITEM.get(goal.target());
        int wanted = goal.count() - own.submitted(cell);
        if (goal.type() == GoalType.CRAFT) {
            wanted = Math.min(wanted, craftedByTeam(team, item) - spentCrafted(own, goal));
        }
        int taken = take(player.getInventory(), item, wanted);
        if (taken == 0) {
            return Component.translatable("message.advancedbingo.nothing");
        }
        own.addSubmitted(cell, taken);
        dirty = true;
        int total = own.submitted(cell);
        if (total >= goal.count()) {
            complete(team, cell);
        }
        return Component.translatable("message.advancedbingo.submitted", total, goal.count());
    }

    private int craftedByTeam(BingoTeam team, Item item) {
        int total = 0;
        for (UUID id : team.members()) {
            ServerPlayer member = server.getPlayerList().getPlayer(id);
            PlayerBaseline baseline = baselines.get(id);
            if (member != null && baseline != null) {
                total += baseline.craftedSince(member, item);
            }
        }
        return total;
    }

    private int spentCrafted(TeamProgress own, Goal goal) {
        int spent = 0;
        for (int i = 0; i < own.card().goals().size(); i++) {
            Goal other = own.card().goals().get(i);
            if (other.type() == GoalType.CRAFT && other.target().equals(goal.target())) {
                spent += own.submitted(i);
            }
        }
        return spent;
    }

    private static int take(Inventory inventory, Item item, int wanted) {
        int taken = 0;
        for (int slot = 0; slot < inventory.getContainerSize() && taken < wanted; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(item)) {
                int amount = Math.min(stack.getCount(), wanted - taken);
                stack.shrink(amount);
                taken += amount;
            }
        }
        if (taken > 0) {
            inventory.setChanged();
        }
        return taken;
    }

    public Component voteDraw(ServerPlayer player) {
        BingoTeam team = roster.teamOf(player.getUUID()).orElse(null);
        if (state != MatchState.SUDDEN_DEATH || team == null || !contenders.contains(team)) {
            return Component.translatable("message.advancedbingo.no_draw");
        }
        drawVotes.add(team);
        broadcast(Component.translatable("message.advancedbingo.draw_vote", label(team), drawVotes.size(), contenders.size()));
        if (drawVotes.containsAll(contenders)) {
            end(null);
        }
        return Component.empty();
    }

    private void complete(BingoTeam team, int cell) {
        if (!active() || claimed(cell)) {
            return;
        }
        progress.get(team).complete(cell);
        log.add(new Completion(team.name(), actor, progress.get(team).card().goals().get(cell), elapsed / 20));
        Statistics.square(team.members());
        dirty = true;
        for (UUID id : team.members()) {
            ServerPlayer member = server.getPlayerList().getPlayer(id);
            if (member != null) {
                NetworkManager.sendToPlayer(member, new PopupPayload(cell));
            }
        }
        broadcast(Component.translatable("message.advancedbingo.completed", label(team), GoalNames.describe(server, progress.get(team).card().goals().get(cell))));
        if (state == MatchState.SUDDEN_DEATH) {
            if (contenders.contains(team)) {
                end(team);
            }
            return;
        }
        checkWin(team);
    }

    private void checkWin(BingoTeam team) {
        TeamProgress own = progress.get(team);
        int cells = own.card().goals().size();
        boolean won = switch (winCondition) {
            case LINES -> own.lines() >= config.match.linesToWin;
            case FULL_CARD, MOST_SQUARES -> own.squares() == cells;
            case LOCKOUT_MAJORITY -> false;
        };
        if (won) {
            end(team);
        } else if (lockout) {
            checkMajority(cells);
        }
    }

    private void checkMajority(int cells) {
        int remaining = cells - progress.values().stream().mapToInt(TeamProgress::squares).sum();
        List<BingoTeam> leaders = leaders();
        if (winCondition == WinCondition.LOCKOUT_MAJORITY && leaders.size() == 1) {
            BingoTeam leader = leaders.getFirst();
            int second = progress.entrySet().stream()
                    .filter(entry -> entry.getKey() != leader)
                    .mapToInt(entry -> entry.getValue().squares())
                    .max().orElse(0);
            if (progress.get(leader).squares() > second + remaining) {
                end(leader);
                return;
            }
        }
        if (remaining == 0) {
            end(leaders.size() == 1 ? leaders.getFirst() : null);
        }
    }

    private List<BingoTeam> leaders() {
        int best = progress.values().stream().mapToInt(TeamProgress::squares).max().orElse(0);
        return new ArrayList<>(progress.keySet().stream().filter(team -> progress.get(team).squares() == best).toList());
    }

    private void timeUp() {
        List<BingoTeam> leaders = leaders();
        if (leaders.size() == 1) {
            end(leaders.getFirst());
            return;
        }
        state = MatchState.SUDDEN_DEATH;
        dirty = true;
        contenders.addAll(leaders);
        title(Component.translatable("message.advancedbingo.sudden_death"));
        broadcast(Component.translatable("message.advancedbingo.draw_hint"));
    }

    private void end(BingoTeam winner) {
        state = MatchState.ENDED;
        closeBackpacks();
        dirty = true;
        Component message = winner == null
                ? Component.translatable("message.advancedbingo.draw")
                : Component.translatable("message.advancedbingo.winner", label(winner));
        title(message);
        broadcast(message);
        sendSummary(winner);
        if (winner != null) {
            Statistics.won(winner.members(), elapsed / 20);
            play(BingoSounds.MATCH_WIN.get(), winner);
        }
    }

    private void sendSummary(BingoTeam winner) {
        BingoTeam shown = winner != null ? winner : progress.keySet().stream().findFirst().orElse(null);
        if (shown == null) {
            return;
        }
        TeamProgress value = progress.get(shown);
        SummaryPayload payload = new SummaryPayload(winner == null ? "" : winner.name(), elapsed / 20, cardSeed,
                value.card().size(), value.card().goals(), value.completedBits(),
                List.copyOf(log.subList(Math.max(0, log.size() - 200), log.size())));
        players().forEach(player -> NetworkManager.sendToPlayer(player, payload));
    }

    public Component voteReroll(ServerPlayer player) {
        if (state != MatchState.COUNTDOWN || roster.teamOf(player.getUUID()).isEmpty()) {
            return Component.translatable("message.advancedbingo.no_reroll");
        }
        if (rerolls >= BingoConfigs.SERVER.get().lobby.maxRerolls) {
            return Component.translatable("message.advancedbingo.reroll_limit");
        }
        rerollVotes.add(player.getUUID());
        List<ServerPlayer> voters = players().stream().filter(value -> roster.teamOf(value.getUUID()).isPresent()).toList();
        long votes = voters.stream().filter(value -> rerollVotes.contains(value.getUUID())).count();
        int needed = voters.size() / 2 + 1;
        broadcast(Component.translatable("message.advancedbingo.reroll_vote", player.getScoreboardName(), votes, needed));
        if (votes >= needed) {
            reroll(voters);
        }
        return Component.empty();
    }

    private void reroll(List<ServerPlayer> voters) {
        List<BingoTeam> teams = new ArrayList<>(progress.keySet());
        Map<BingoTeam, TeamProgress> previous = new LinkedHashMap<>(progress);
        long previousSeed = cardSeed;
        cardSeed = new Random(cardSeed).nextLong();
        progress.clear();
        for (BingoTeam team : teams) {
            if (!addTeam(team)) {
                cardSeed = previousSeed;
                progress.clear();
                progress.putAll(previous);
                return;
            }
        }
        rerolls++;
        rerollVotes.clear();
        countdown = Math.max(10, config.match.countdownSeconds) * 20;
        dirty = true;
        for (ServerPlayer player : voters) {
            roster.teamOf(player.getUUID()).ifPresent(team -> {
                baselines.put(player.getUUID(), PlayerBaseline.capture(player, progress.get(team).card().goals()));
                Arena.freeze(player, countdown);
            });
        }
        broadcast(Component.translatable("message.advancedbingo.rerolled"));
    }

    private TeamBackpack backpack(BingoTeam team) {
        return backpacks.computeIfAbsent(team, key -> new TeamBackpack());
    }

    public void closeBackpacks() {
        backpacks.values().forEach(TeamBackpack::close);
    }

    public Component openBackpack(ServerPlayer player) {
        BingoTeam team = roster.teamOf(player.getUUID()).filter(progress::containsKey).orElse(null);
        if (!config.gameplay.teamBackpack || !active() || team == null || player.isSpectator()) {
            return Component.translatable("message.advancedbingo.no_backpack");
        }
        TeamBackpack backpack = backpack(team);
        player.openMenu(new SimpleMenuProvider((id, inventory, viewer) -> ChestMenu.threeRows(id, inventory, backpack),
                Component.translatable("container.advancedbingo.backpack")));
        return Component.empty();
    }

    private boolean revealed(TeamProgress team, int cell) {
        if (mode != MatchMode.HIDDEN) {
            return true;
        }
        int size = team.card().size();
        int row = cell / size;
        int column = cell % size;
        boolean corner = (row == 0 || row == size - 1) && (column == 0 || column == size - 1);
        boolean center = row == size / 2 && column == size / 2;
        return corner || center || team.isComplete(cell)
                || row > 0 && done(team, cell - size) || row < size - 1 && done(team, cell + size)
                || column > 0 && done(team, cell - 1) || column < size - 1 && done(team, cell + 1);
    }

    private boolean done(TeamProgress team, int cell) {
        return team.isComplete(cell) || claimed(cell);
    }

    public List<Goal> visibleGoals(TeamProgress team) {
        List<Goal> goals = new ArrayList<>(team.card().goals());
        for (int cell = 0; cell < goals.size(); cell++) {
            if (!revealed(team, cell)) {
                goals.set(cell, HiddenGoal.INSTANCE);
            }
        }
        return goals;
    }

    private void rotate() {
        Random random = new Random(cardSeed + elapsed);
        int size = config.match.boardSize;
        List<Integer> open = new ArrayList<>();
        for (int cell = 0; cell < size * size; cell++) {
            int index = cell;
            if (progress.values().stream().noneMatch(team -> team.isComplete(index) || team.submitted(index) > 0)) {
                open.add(cell);
            }
        }
        Collections.shuffle(open, random);
        for (int cell : open.subList(0, Math.min(size, open.size()))) {
            Goal shared = null;
            for (TeamProgress team : progress.values()) {
                Goal next = sharedCard && shared != null ? shared : replacement(team.card(), cell, random);
                if (next != null) {
                    team.replace(cell, next);
                    shared = next;
                }
            }
        }
        dirty = true;
        broadcast(Component.translatable("message.advancedbingo.rotated"));
    }

    private Goal replacement(BingoCard card, int cell, Random random) {
        Goal old = card.goals().get(cell);
        Set<String> used = new HashSet<>();
        card.goals().forEach(goal -> used.add(goal.key()));
        List<Goal> options = pool.stream()
                .filter(goal -> goal.type() != GoalType.ADVANCEMENT && !used.contains(goal.key()))
                .filter(goal -> goal.difficulty() == old.difficulty()
                        && goal.target().getNamespace().equals("cobblemon") == old.target().getNamespace().equals("cobblemon"))
                .toList();
        return options.isEmpty() ? null : options.get(random.nextInt(options.size()));
    }

    private boolean active() {
        return state == MatchState.RUNNING || state == MatchState.SUDDEN_DEATH;
    }

    private boolean claimed(int cell) {
        return lockout && progress.values().stream().anyMatch(team -> team.isComplete(cell));
    }

    private void forEachOpenCell(ServerPlayer player, CellAction action) {
        BingoTeam team = roster.teamOf(player.getUUID()).filter(progress::containsKey).orElse(null);
        if (team == null) {
            return;
        }
        actor = player.getScoreboardName();
        Map.Entry<BingoTeam, TeamProgress> entry = Map.entry(team, progress.get(team));
        List<Goal> goals = entry.getValue().card().goals();
        for (int cell = 0; cell < goals.size() && active(); cell++) {
            if (!entry.getValue().isComplete(cell) && !claimed(cell) && revealed(entry.getValue(), cell)) {
                action.accept(entry, cell, goals.get(cell));
            }
        }
    }

    private List<ServerPlayer> players() {
        return server.getPlayerList().getPlayers();
    }

    private void broadcast(Component message) {
        server.getPlayerList().broadcastSystemMessage(message, false);
    }

    private void title(Component message) {
        players().forEach(player -> player.connection.send(new ClientboundSetTitleTextPacket(message)));
    }

    private void play(SoundEvent sound, BingoTeam team) {
        for (UUID id : team.members()) {
            ServerPlayer member = server.getPlayerList().getPlayer(id);
            if (member != null) {
                member.playNotifySound(sound, SoundSource.PLAYERS, 1.0F, 1.0F);
            }
        }
    }

    private interface CellAction {
        void accept(Map.Entry<BingoTeam, TeamProgress> team, int cell, Goal goal);
    }
}
