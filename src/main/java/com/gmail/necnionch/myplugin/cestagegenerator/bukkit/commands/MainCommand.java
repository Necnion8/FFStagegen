package com.gmail.necnionch.myplugin.cestagegenerator.bukkit.commands;

import com.gmail.necnionch.myplugin.cestagegenerator.bukkit.game.Game;
import com.gmail.necnionch.myplugin.cestagegenerator.bukkit.game.GameManager;
import com.gmail.necnionch.myplugin.cestagegenerator.bukkit.gui.editors.GameEditPanel;
import com.gmail.necnionch.myplugin.cestagegenerator.bukkit.gui.editors.StageEditPanel;
import com.gmail.necnionch.myplugin.functionforge.bukkit.util.FFCommandSourceStack;
import com.gmail.necnionch.myplugin.functionforge.bukkit.util.FFUtil;
import com.gmail.necnionch.myplugin.functionforge.bukkit.util.FunctionArgumentType;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.LiteralMessage;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.EntitySelectorArgumentResolver;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ObjectiveArgument;
import net.minecraft.commands.arguments.ScoreHolderArgument;
import net.minecraft.world.scores.ScoreHolder;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.command.BlockCommandSender;
import org.bukkit.craftbukkit.CraftServer;
import org.bukkit.craftbukkit.command.VanillaCommandWrapper;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.logging.Level;

public class MainCommand {

    private static final SimpleCommandExceptionType UNAVAILABLE_PLUGIN = new SimpleCommandExceptionType(new LiteralMessage("プラグインが有効ではないか、古いコマンドです。"));
    public static final String SCORE_NAME = "ff_gamestage_state";
    public static final Component SCORE_DISPLAY_NAME = Component.text().append(Component.text("FF:", NamedTextColor.DARK_AQUA)).append(Component.text("GameStageState")).build();
    private @Nullable GameManager gameManager;

    public MainCommand(@Nullable GameManager gameManager) {
        this.gameManager = gameManager;
    }

    public void onEnable() {
        getTimerObjectiveOrCreate();
    }

    public void setGameManager(@Nullable GameManager gameManager) {
        this.gameManager = gameManager;
    }

    private Optional<Objective> getTimerObjective() {
        Scoreboard sb = Bukkit.getScoreboardManager().getMainScoreboard();
        return Optional.ofNullable(sb.getObjective(SCORE_NAME));
    }

    private Objective getTimerObjectiveOrCreate() {
        Scoreboard sb = Bukkit.getScoreboardManager().getMainScoreboard();
        return getTimerObjective().orElseGet(() -> sb.registerNewObjective(SCORE_NAME, Criteria.DUMMY, SCORE_DISPLAY_NAME));
    }

    // --------------------------------------------------
    // Command tree
    // --------------------------------------------------

    public void register(LiteralArgumentBuilder<CommandSourceStack> b) {
        b.then(Commands.literal("gamestage")
                .then(Commands.literal("create")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .executes(this::executeCreateGame)
                        )
                )
                .then(Commands.literal("delete")
                        .then(Commands.argument("game", StringArgumentType.word())
                                .suggests(this::suggestGameNames)
                                .executes(this::executeDeleteGame)
                        )
                )
                .then(Commands.literal("load")
                        .then(Commands.argument("game", StringArgumentType.word())
                                .suggests(this::suggestGameNames)
                                .then(Commands.argument("stage", StringArgumentType.word())
                                        .suggests(this::suggestStageNames)
                                        .executes(this::executeLoadStage)
                                        .then(FunctionArgumentType.argument("onload")
                                                .executes(this::executeLoadStageWithFunction)
                                        )
                                )
                        )
                )
                .then(Commands.literal("loadbyscore")
                        .then(Commands.argument("game", StringArgumentType.word())
                                .suggests(this::suggestGameNames)
                                .then(Commands.argument("objective", ObjectiveArgument.objective())
                                        .then(Commands.argument("name", ScoreHolderArgument.scoreHolder())
                                                .executes(this::executeLoadStageByScore)
                                                .then(FunctionArgumentType.argument("onload")
                                                        .executes(this::executeLoadStageByScoreWithFunction)
                                                )
                                        )
                                )
                        )
                )
                .then(Commands.literal("unload")
                        .then(Commands.argument("game", StringArgumentType.word())
                                .suggests(this::suggestGameNames)
                                .executes(this::executeUnloadStage)
                        )
                )
                .then(Commands.literal("editor")
                        .then(Commands.argument("game", StringArgumentType.word())
                                .suggests(this::suggestGameNames)
                                .executes(this::executeEditor)
                        )
                )
                .then(Commands.literal("save")
                        .then(Commands.argument("game", StringArgumentType.word())
                                .suggests(this::suggestGameNames)
                                .executes(this::executeSaveStage)
                        )
                )
                .then(Commands.literal("teleport")
                        .then(Commands.argument("game", StringArgumentType.word())
                                .suggests(this::suggestGameNames)
                                .executes(this::executeTeleport)
                                .then(Commands.argument("entities", ArgumentTypes.entities())
                                        .executes(this::executeTeleportTargets)
                                )
                        )
                )
        );
    }

    // --------------------------------------------------
    // Suggestions
    // --------------------------------------------------

    private CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> suggestGameNames(
            CommandContext<CommandSourceStack> context,
            com.mojang.brigadier.suggestion.SuggestionsBuilder builder) {

        for (String name : getGameNames()) {
            builder.suggest(name);
        }

        return builder.buildFuture();
    }

    private CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> suggestStageNames(
            CommandContext<CommandSourceStack> context,
            com.mojang.brigadier.suggestion.SuggestionsBuilder builder) {

        Game game = getGame(context);
        if (game == null) {
            return builder.buildFuture();
        }

        for (String name : game.stageNames()) {
            builder.suggest(name);
        }

        return builder.buildFuture();
    }

    private String[] getGameNames() {
        if (gameManager != null) {
            return gameManager.getGames().keySet().toArray(String[]::new);
        }
        return new String[0];
    }

    private Game getGame(CommandContext<CommandSourceStack> context) {
        if (gameManager == null) return null;

        String name = StringArgumentType.getString(context, "game");
        return gameManager.getGames().entrySet().stream()
                .filter(entry -> entry.getKey().equalsIgnoreCase(name))
                .map(java.util.Map.Entry::getValue)
                .findFirst()
                .orElse(null);
    }

    // --------------------------------------------------
    // Command source
    // --------------------------------------------------

    private FFCommandSourceStack getSource(CommandContext<CommandSourceStack> context) {
        return FFCommandSourceStack.of(context.getSource());
    }

    private void sendFailure(CommandContext<CommandSourceStack> context, String message) {
        getSource(context).sendFailure(Component.text(message));
    }

    private void sendSuccess(CommandContext<CommandSourceStack> context, String message) {
        getSource(context).sendSuccess(Component.text(message));
    }

    private GameManager getActiveGameManager() throws CommandSyntaxException{
        if (gameManager != null && gameManager.getPlugin().isEnabled())
            return gameManager;
        throw UNAVAILABLE_PLUGIN.create();
    }

    // --------------------------------------------------
    // Create game
    // --------------------------------------------------

    private int executeCreateGame(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        GameManager gameManager = getActiveGameManager();

        String gameName = StringArgumentType.getString(context, "name");

        if (gameManager.getGames().containsKey(gameName)) {
            sendFailure(context, "既に存在するゲーム名です");
            return 0;
        }

        Game game = gameManager.createGame(gameName);

        sendSuccess(context, "ゲーム " + game.getName() + " を作成しました");
        return Command.SINGLE_SUCCESS;
    }

    // --------------------------------------------------
    // Delete game
    // --------------------------------------------------

    private int executeDeleteGame(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        GameManager gameManager = getActiveGameManager();

        Game game = getGame(context);
        if (game == null) {
            return 0;
        }

        gameManager.deleteGame(game.getName());

        sendSuccess(context, "ゲーム " + game.getName() + " を削除しました");
        return Command.SINGLE_SUCCESS;
    }

    // --------------------------------------------------
    // Load stage
    // --------------------------------------------------

    private int executeLoadStage(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return executeLoadStage(context, null);
    }

    private int executeLoadStageWithFunction(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return executeLoadStage(context, FunctionArgumentType.getNamespacedKey(context, "onload"));
    }

    private int executeLoadStage(CommandContext<CommandSourceStack> context, @Nullable NamespacedKey functionId) throws CommandSyntaxException {
        GameManager gameManager = getActiveGameManager();

        Game game = getGame(context);
        if (game == null || game.getWorld() != null) {
            return 0;
        }

        String stageName = StringArgumentType.getString(context, "stage");
        if (!game.stageNames().contains(stageName)) {
            sendFailure(context, "ステージ " + game.getName() + "/" + stageName + " がありません");
            return 0;
        }

        if (!game.existsBackupWorldFolder(stageName)) {
            sendFailure(context, "ステージ " + game.getName() + "/" + stageName + " のデータがありません");
            return 0;
        }

        Score state = getTimerObjectiveOrCreate().getScore(game.getName());
        state.setScore(0);

        boolean async = (functionId != null) || context.getSource().getExecutor() instanceof BlockCommandSender;

        loadStage(game, stageName, async).whenComplete((world, ex) -> {

            if (world == null) {
                gameManager.getLogger().warning("Failed to load by command: " + game.getName() + "/" + stageName);
                sendFailure(context, "ステージ " + game.getName() + "/" + stageName + " をロードできませんでした");
            } else {
                sendSuccess(context, "ステージ " + game.getName() + "/" + stageName + " をロードしました");
            }

            if (ex != null) {
                if (ex instanceof IllegalArgumentException || ex instanceof IllegalStateException) {
                    gameManager.getLogger().warning("> " + ex.getMessage());
                } else {
                    gameManager.getLogger().log(Level.WARNING, ">", ex);
                }
            }

            state.setScore(world != null ? 1 : -1);

            if (functionId != null) {
                FFUtil.executeFunction(Bukkit.getConsoleSender(), functionId, b -> {
                    if (world != null) {
                        b.withWorld(game.getWorld());
                    }
                });
            }
        });

        return Command.SINGLE_SUCCESS;
    }

    // --------------------------------------------------
    // Load stage by score
    // --------------------------------------------------

    private int executeLoadStageByScore(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return executeLoadStageByScore(context, null);
    }

    private int executeLoadStageByScoreWithFunction(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return executeLoadStageByScore(context, FunctionArgumentType.getNamespacedKey(context, "onload"));
    }

    private int executeLoadStageByScore(CommandContext<CommandSourceStack> context, @Nullable NamespacedKey functionId) throws CommandSyntaxException {
        Game game = getGame(context);
        if (game == null) {
            return 0;
        }

        String objectiveName = context.getArgument("objective", String.class);
        String entry = getScoreHolderArgument(context, "name");

        Optional<Integer> score = Optional.of(Bukkit.getScoreboardManager().getMainScoreboard())
                .map(scoreboard -> scoreboard.getObjective(objectiveName))
                .map(objective -> objective.getScore(entry))
                .filter(Score::isScoreSet)
                .map(Score::getScore);

        if (score.isEmpty()) {
            sendFailure(context, "スコアが設定されていません");
            return 0;
        }

        String stageName;
        try {
            stageName = game.stageNames().get(score.get());
        } catch (IndexOutOfBoundsException e) {
            sendFailure(context, "指定されたステージ番号はありません");
            return 0;
        }

        if (functionId == null) {
            return executeLoadStage(context, null);
        }
        return executeLoadStageByScoreWithResolvedStage(context, game, stageName, functionId);
    }

    private int executeLoadStageByScoreWithResolvedStage(
            CommandContext<CommandSourceStack> context,
            Game game,
            String stageName,
            @Nullable NamespacedKey functionId) throws CommandSyntaxException {

        return executeLoadStageResolved(context, game, stageName, functionId);
    }

    private int executeLoadStageResolved(
            CommandContext<CommandSourceStack> context,
            Game game,
            String stageName,
            @Nullable NamespacedKey functionId) throws CommandSyntaxException {

        getActiveGameManager();
        if (game.getWorld() != null) {
            return 0;
        }

        if (!game.stageNames().contains(stageName)) {
            sendFailure(context, "ステージ " + game.getName() + "/" + stageName + " がありません");
            return 0;
        }

        if (!game.existsBackupWorldFolder(stageName)) {
            sendFailure(context, "ステージ " + game.getName() + "/" + stageName + " のデータがありません");
            return 0;
        }

        return loadStageByScoreResolved(context, game, stageName, functionId);
    }

    private int loadStageByScoreResolved(
            CommandContext<CommandSourceStack> context,
            Game game,
            String stageName,
            @Nullable NamespacedKey functionId) throws CommandSyntaxException {
        GameManager gameManager = getActiveGameManager();

        Score state = getTimerObjectiveOrCreate().getScore(game.getName());
        state.setScore(0);

        return loadStage(game, stageName, functionId != null)
                .thenApply(world -> world != null ? 1 : 0)
                .exceptionally(ex -> {
                    gameManager.getLogger().warning("Failed to load by command: " + game.getName() + "/" + stageName);
                    gameManager.getLogger().warning("> " + ex.getMessage());
                    return 0;
                }).join();
    }

    private String getScoreHolderArgument(CommandContext<CommandSourceStack> context, String name) throws CommandSyntaxException {
        ScoreHolderArgument.Result result = context.getArgument(name, ScoreHolderArgument.Result.class);

        net.minecraft.commands.CommandSourceStack css = VanillaCommandWrapper.getListener(context.getSource().getSender());
        net.minecraft.world.scores.Scoreboard nmsScoreboard = ((CraftServer) Bukkit.getServer()).getScoreboardManager().getMainScoreboard().getHandle();

        Collection<ScoreHolder> names = result.getNames(css, nmsScoreboard::getTrackedPlayers);
        if (names.isEmpty())
            throw EntityArgument.NO_ENTITIES_FOUND.create();

        return names.iterator().next().getScoreboardName();
    }

    // --------------------------------------------------
    // Unload stage
    // --------------------------------------------------

    private int executeUnloadStage(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        GameManager gameManager = getActiveGameManager();

        Game game = getGame(context);
        if (game == null) {
            return 0;
        }

        Supplier<Integer> task = () -> {
            if (game.getWorld() != null) {
                game.unloadWorld();

                try {
                    game.cleanOpenedWorld();
                } catch (IllegalStateException e) {
                    gameManager.getLogger().warning("Failed to clean world: " + e.getMessage());
                }

                sendSuccess(context, "ゲーム " + game.getName() + " ステージをアンロードしました");
                return Command.SINGLE_SUCCESS;
            }
            return 0;
        };

        if (context.getSource().getExecutor() instanceof BlockCommandSender) {
            Bukkit.getScheduler().runTask(gameManager.getPlugin(), task::get);
            return 0;
        }

        return task.get();
    }

    // --------------------------------------------------
    // Editor
    // --------------------------------------------------

    private int executeEditor(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        getActiveGameManager();

        if (!(context.getSource().getSender() instanceof Player player)) {
            return 0;
        }

        Game game = getGame(context);
        if (game == null) {
            return 0;
        }

        GameEditPanel editPanel = new GameEditPanel(player, game);
        if (game.getWorld() != null && game.getCurrentStageConfig() != null) {
            new StageEditPanel(player, game, game.getWorld(), game.getCurrentStageConfig().getStageName()).open(editPanel);
        } else {
            editPanel.open();
        }
        return 0;
    }

    // --------------------------------------------------
    // Save stage
    // --------------------------------------------------

    private int executeSaveStage(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        getActiveGameManager();

        Game game = getGame(context);
        if (game == null || game.getWorld() == null || game.getCurrentStageConfig() == null) {
            return 0;
        }

        String stageName = game.getCurrentStageConfig().getStageName();

        sendSuccess(context, "保存中･･･");
        game.saveWorld();

        Bukkit.getScheduler().runTaskLater(game.getManager().getPlugin(), () -> game.backupWorld(stageName).whenComplete((v, ex) -> {
            if (ex != null) {
                sendFailure(context, "ステージをバックアップできませんでした");
            } else {
                sendSuccess(context, "ステージ " + stageName + " を保存しました");
            }
        }), 2);

        return Command.SINGLE_SUCCESS;
    }

    // --------------------------------------------------
    // Teleport
    // --------------------------------------------------

    private int executeTeleport(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return executeTeleport(context, null);
    }

    private int executeTeleportTargets(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        EntitySelectorArgumentResolver resolver = context.getArgument("entities", EntitySelectorArgumentResolver.class);
        return executeTeleport(context, resolver.resolve(context.getSource()));
    }

    private int executeTeleport(CommandContext<CommandSourceStack> context, List<? extends Entity> entities) throws CommandSyntaxException {
        getActiveGameManager();

        Game game = getGame(context);
        if (game == null) {
            return 0;
        }

        if (entities == null && context.getSource().getExecutor() != null) {
            entities = List.of(context.getSource().getExecutor());
        }

        if (game.getWorld() == null || entities == null || entities.isEmpty()) {
            return 0;
        }

        Location location = game.getWorld().getSpawnLocation();

        entities.forEach(entity -> entity.teleport(location));
        return entities.size();
    }

    // --------------------------------------------------
    // World loading
    // --------------------------------------------------

    private CompletableFuture<World> loadStage(Game game, String stageName, boolean async) {
        if (async) {
            try {
                return game.restoreWorld(stageName)
                        .thenApply(v -> game.loadWorld(false));
            } catch (Throwable e) {
                return CompletableFuture.failedFuture(e);
            }
        }

        try {
            game.restoreWorldInCurrentThread(stageName);
            return CompletableFuture.completedFuture(game.loadWorld(false));
        } catch (Throwable e) {
            return CompletableFuture.failedFuture(e);
        }
    }

}
