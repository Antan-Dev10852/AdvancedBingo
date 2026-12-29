package antan.advancedbingo.command;

import antan.advancedbingo.card.BingoCard;
import antan.advancedbingo.card.CardGenerator;
import antan.advancedbingo.config.BingoConfigs;
import antan.advancedbingo.config.ServerConfig;
import antan.advancedbingo.goal.Goal;
import antan.advancedbingo.goal.GoalPool;
import antan.advancedbingo.match.MatchManager;
import antan.advancedbingo.match.TeamTools;
import antan.advancedbingo.network.MatchOptions;
import antan.advancedbingo.persistence.Statistics;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

public final class BingoCommands {
    private BingoCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("bingo")
                .then(Commands.literal("reload")
                        .requires(source -> source.hasPermission(2))
                        .executes(context -> {
                            BingoConfigs.SERVER.load();
                            context.getSource().sendSuccess(() -> Component.translatable("commands.advancedbingo.reload"), true);
                            return 1;
                        }))
                .then(Commands.literal("preview")
                        .requires(source -> source.hasPermission(2))
                        .executes(context -> preview(context.getSource(), context.getSource().getLevel().getRandom().nextLong()))
                        .then(Commands.argument("seed", LongArgumentType.longArg())
                                .executes(context -> preview(context.getSource(), LongArgumentType.getLong(context, "seed")))))
                .then(Commands.literal("start")
                        .requires(source -> source.hasPermission(2))
                        .executes(context -> reply(context.getSource(), MatchManager.start(context.getSource().getServer(), context.getSource().getLevel().getRandom().nextLong())))
                        .then(Commands.argument("seed", LongArgumentType.longArg())
                                .executes(context -> reply(context.getSource(), MatchManager.start(context.getSource().getServer(), LongArgumentType.getLong(context, "seed"))))))
                .then(Commands.literal("stop")
                        .requires(source -> source.hasPermission(2))
                        .executes(context -> reply(context.getSource(), MatchManager.stop(context.getSource().getServer()))))
                .then(Commands.literal("solo")
                        .executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            return reply(context.getSource(), MatchManager.join(player, player.getScoreboardName(), true, true));
                        }))
                .then(Commands.literal("team")
                        .then(Commands.literal("create")
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .executes(context -> join(context, true))))
                        .then(Commands.literal("join")
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .executes(context -> join(context, false))))
                        .then(Commands.literal("leave")
                                .executes(context -> reply(context.getSource(), MatchManager.leave(context.getSource().getPlayerOrException())))))
                .then(Commands.literal("mode")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("solo").executes(context -> mode(context.getSource(), false)))
                        .then(Commands.literal("teams").executes(context -> mode(context.getSource(), true))))
                .then(Commands.literal("stats")
                        .executes(context -> stats(context.getSource())))
                .then(Commands.literal("top")
                        .executes(context -> top(context.getSource(), Statistics.Ranking.WINS))
                        .then(Commands.literal("squares").executes(context -> top(context.getSource(), Statistics.Ranking.SQUARES)))
                        .then(Commands.literal("fastest").executes(context -> top(context.getSource(), Statistics.Ranking.FASTEST))))
                .then(Commands.literal("reroll")
                        .executes(context -> reply(context.getSource(), MatchManager.reroll(context.getSource().getPlayerOrException()))))
                .then(Commands.literal("chat")
                        .then(Commands.argument("message", StringArgumentType.greedyString())
                                .executes(context -> reply(context.getSource(), TeamTools.chat(context.getSource().getPlayerOrException(), StringArgumentType.getString(context, "message"))))))
                .then(Commands.literal("ping")
                        .executes(context -> reply(context.getSource(), TeamTools.ping(context.getSource().getPlayerOrException()))))
                .then(Commands.literal("backpack")
                        .executes(context -> reply(context.getSource(), MatchManager.backpack(context.getSource().getPlayerOrException()))))
                .then(Commands.literal("mix")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("percent", IntegerArgumentType.integer(-1, 100))
                                .executes(context -> {
                                    BingoConfigs.SERVER.get().cobblemon.cardPercent = IntegerArgumentType.getInteger(context, "percent");
                                    BingoConfigs.SERVER.update();
                                    return reply(context.getSource(), Component.translatable("message.advancedbingo.configured"));
                                })))
                .then(Commands.literal("card")
                        .executes(context -> reply(context.getSource(), MatchManager.card(context.getSource().getPlayerOrException()))))
                .then(Commands.literal("draw")
                        .executes(context -> reply(context.getSource(), MatchManager.draw(context.getSource().getPlayerOrException()))))
                .then(Commands.literal("submit")
                        .then(Commands.argument("row", IntegerArgumentType.integer(1, 10))
                                .then(Commands.argument("column", IntegerArgumentType.integer(1, 10))
                                        .executes(context -> reply(context.getSource(), MatchManager.submit(context.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(context, "row"), IntegerArgumentType.getInteger(context, "column"))))))));
    }

    private static int stats(CommandSourceStack source) throws CommandSyntaxException {
        Statistics.Entry entry = Statistics.of(source.getPlayerOrException().getUUID());
        return reply(source, line(entry));
    }

    private static int top(CommandSourceStack source, Statistics.Ranking ranking) {
        Statistics.top(ranking).forEach(entry -> reply(source, line(entry)));
        return 1;
    }

    private static Component line(Statistics.Entry entry) {
        String fastest = entry.fastestWinSeconds == 0 ? "-" : String.format("%d:%02d", entry.fastestWinSeconds / 60, entry.fastestWinSeconds % 60);
        return Component.translatable("commands.advancedbingo.stats", entry.name, entry.wins, entry.games, entry.squares, fastest);
    }

    private static int mode(CommandSourceStack source, boolean teams) {
        MatchOptions current = MatchOptions.from(BingoConfigs.SERVER.get().match);
        return reply(source, MatchManager.configure(source.getServer(), new MatchOptions(teams, current.boardSize(), current.winCondition(),
                current.linesToWin(), current.timeLimitMinutes(), current.countdownSeconds(), current.lockout(), current.sharedCard(), current.mode())));
    }

    private static int join(CommandContext<CommandSourceStack> context, boolean create) throws CommandSyntaxException {
        return reply(context.getSource(), MatchManager.join(context.getSource().getPlayerOrException(), StringArgumentType.getString(context, "name"), create, false));
    }

    private static int reply(CommandSourceStack source, Component message) {
        if (!message.getString().isEmpty()) {
            source.sendSuccess(() -> message, false);
        }
        return 1;
    }

    private static int preview(CommandSourceStack source, long seed) {
        ServerConfig config = BingoConfigs.SERVER.get();
        Optional<BingoCard> card = CardGenerator.generate(GoalPool.collect(source.getServer(), config), config.match.boardSize, seed, config.goals.weights(), config.cobblemon.cardPercent);
        if (card.isEmpty()) {
            source.sendFailure(Component.translatable("commands.advancedbingo.preview.not_enough"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.advancedbingo.preview.seed", Long.toString(seed)), false);
        for (Goal goal : card.get().goals()) {
            source.sendSuccess(() -> Component.literal(goal.type().getSerializedName() + " " + goal.target() + " x" + goal.count()), false);
        }
        return 1;
    }
}
