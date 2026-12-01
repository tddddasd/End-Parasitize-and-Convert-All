package org.tdddd.epca.impl.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import org.tdddd.epca.impl.overworld.data.EvolutionDataStorage;
import org.tdddd.epca.impl.overworld.data.EvolutionManager;

public class EvolutionCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("epca_evolution")
                .requires(source -> source.hasPermission(2))

                .then(Commands.literal("status")
                        .executes(context -> showStatus(context, null))
                        .then(Commands.argument("dimension", DimensionArgument.dimension())
                                .executes(context -> showStatus(context, DimensionArgument.getDimension(context, "dimension")))))

                .then(Commands.literal("setpoints")
                        .then(Commands.argument("points", IntegerArgumentType.integer(-100, 2100000000))
                                .executes(context -> setPoints(context, IntegerArgumentType.getInteger(context, "points"), null))
                                .then(Commands.argument("dimension", DimensionArgument.dimension())
                                        .executes(context -> setPoints(context,
                                                IntegerArgumentType.getInteger(context, "points"),
                                                DimensionArgument.getDimension(context, "dimension"))))))

                .then(Commands.literal("setstage")
                .then(Commands.argument("stage", IntegerArgumentType.integer(-2, 13))
                        .executes(context -> setStage(context, IntegerArgumentType.getInteger(context, "stage"), null))
                        .then(Commands.argument("dimension", DimensionArgument.dimension())
                                .executes(context -> setStage(context,
                                        IntegerArgumentType.getInteger(context, "stage"),
                                        DimensionArgument.getDimension(context, "dimension"))))))

                .then(Commands.literal("add")
                        .then(Commands.argument("points", IntegerArgumentType.integer())
                                .executes(context -> addPoints(context, IntegerArgumentType.getInteger(context, "points"), null))
                                .then(Commands.argument("dimension", DimensionArgument.dimension())
                                        .executes(context -> addPoints(context,
                                                IntegerArgumentType.getInteger(context, "points"),
                                                DimensionArgument.getDimension(context, "dimension"))))))

                .then(Commands.literal("reset")
                        .executes(context -> resetDimension(context, null))
                        .then(Commands.argument("dimension", DimensionArgument.dimension())
                                .executes(context -> resetDimension(context, DimensionArgument.getDimension(context, "dimension"))))
                        .then(Commands.literal("all")
                                .executes(context -> resetAllDimensions(context))))

                .then(Commands.literal("thresholds")
                        .executes(EvolutionCommand::showThresholds)));
    }

    private static int showStatus(CommandContext<CommandSourceStack> context, ServerLevel dimension) {
        ServerLevel targetLevel = dimension != null ? dimension : context.getSource().getLevel();
        EvolutionManager manager = new EvolutionManager(targetLevel,
                EvolutionDataStorage.get(targetLevel).getPointsForDimension(targetLevel.dimension()));

        int points = manager.getPoints();
        int stage = manager.getStage();

        Component message = stage >= 0
                ? Component.translatable("commands.epca.evolution.status.named",
                        manager.getDimensionName(), points, stage, EvolutionManager.getStageDisplayName(stage))
                : Component.translatable("commands.epca.evolution.status",
                        manager.getDimensionName(), points, stage);

        Component finalMessage = message;
        context.getSource().sendSuccess(() -> finalMessage, false);
        return 0;
    }

    private static int setPoints(CommandContext<CommandSourceStack> context, int points, ServerLevel dimension) {
        ServerLevel targetLevel = dimension != null ? dimension : context.getSource().getLevel();
        EvolutionManager manager = EvolutionManager.forDimension(targetLevel);
        int oldPoints = manager.getPoints();
        int oldStage = manager.getStage();

        manager.setPoints(points);
        int newStage = manager.getStage();

        Component message = Component.translatable("commands.epca.evolution.setpoints",
                manager.getDimensionName(), oldPoints, points);
        if (newStage != oldStage) {
            message = message.copy().append(Component.translatable(
                    "commands.epca.evolution.stage_changed", oldStage, newStage));
        }
        Component finalMessage = message;
        context.getSource().sendSuccess(() -> finalMessage, true);
        return 1;
    }

    private static int setStage(CommandContext<CommandSourceStack> context, int stage, ServerLevel dimension) {
        ServerLevel targetLevel = dimension != null ? dimension : context.getSource().getLevel();
        EvolutionManager manager = EvolutionManager.forDimension(targetLevel);

        if (stage >= 11) {
            manager.setOverriddenStage(stage);
            context.getSource().sendSuccess(() -> Component.translatable(
                            "commands.epca.evolution.setstage.forced", manager.getDimensionName(), stage),
                    true);
            return 0;
        } else {
            manager.clearOverriddenStage();
            int[] thresholds = EvolutionManager.STAGE_THRESHOLDS;
            int index = stage + 2;
            if (index < 0 || index >= thresholds.length) {
                context.getSource().sendFailure(Component.translatable(
                        "commands.epca.evolution.invalid_stage", stage));
                return 0;
            }
            int requiredPoints = thresholds[index];
            int oldStage = manager.getStage();
            manager.setPoints(requiredPoints);
            int newStage = manager.getStage();
            Component message = Component.translatable("commands.epca.evolution.setstage",
                    manager.getDimensionName(), stage, requiredPoints);
            if (newStage != oldStage) {
                message = message.copy().append(Component.translatable(
                        "commands.epca.evolution.stage_changed", oldStage, newStage));
            }
            Component finalMessage = message;
            context.getSource().sendSuccess(() -> finalMessage, true);
            return 0;
        }
    }

    private static int addPoints(CommandContext<CommandSourceStack> context, int points, ServerLevel dimension) {
        ServerLevel targetLevel = dimension != null ? dimension : context.getSource().getLevel();
        EvolutionManager manager = EvolutionManager.forDimension(targetLevel);
        int oldPoints = manager.getPoints();
        int oldStage = manager.getStage();

        manager.addPoints(points);
        int newStage = manager.getStage();

        String key = points >= 0
                ? "commands.epca.evolution.add"
                : "commands.epca.evolution.remove";
        Component message = Component.translatable(key,
                Math.abs(points), manager.getDimensionName(), oldPoints, manager.getPoints());
        if (newStage != oldStage) {
            message = message.copy().append(Component.translatable(
                    "commands.epca.evolution.stage_changed", oldStage, newStage));
        }
        Component finalMessage = message;
        context.getSource().sendSuccess(() -> finalMessage, true);
        return 0;
    }

    private static int resetDimension(CommandContext<CommandSourceStack> context, ServerLevel dimension) {
        ServerLevel targetLevel = dimension != null ? dimension : context.getSource().getLevel();
        EvolutionDataStorage storage = EvolutionDataStorage.get(targetLevel);
        storage.resetDimension(targetLevel.dimension());
        storage.clearOverriddenStage(targetLevel.dimension());
        context.getSource().sendSuccess(() -> Component.translatable(
                        "commands.epca.evolution.reset", EvolutionManager.getDimensionName(targetLevel)),
                true);
        return 0;
    }

    private static int resetAllDimensions(CommandContext<CommandSourceStack> context) {
        ServerLevel overworld = context.getSource().getServer().overworld();
        EvolutionDataStorage storage = EvolutionDataStorage.get(overworld);
        storage.resetAllDimensions();
        storage.getOverriddenDimensions().forEach(storage::clearOverriddenStage);
        context.getSource().sendSuccess(() -> Component.translatable("commands.epca.evolution.reset_all"),
                true);
        return 0;
    }

    private static int showThresholds(CommandContext<CommandSourceStack> context) {
        Component message = Component.translatable("commands.epca.evolution.thresholds.header");

        int[] thresholds = EvolutionManager.STAGE_THRESHOLDS;
        for (int i = 0; i < thresholds.length; i++) {
            int stage = i - 2;
            message = message.copy().append(Component.translatable(
                    "commands.epca.evolution.thresholds.line", stage, thresholds[i]));
        }

        Component finalMessage = message;
        context.getSource().sendSuccess(() -> finalMessage, false);
        return 0;
    }
}
