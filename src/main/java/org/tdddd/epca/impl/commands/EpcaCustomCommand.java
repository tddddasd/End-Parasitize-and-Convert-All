package org.tdddd.epca.impl.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import org.tdddd.epca.impl.overworld.data.WorldDifficultyData;
import org.tdddd.epca.impl.overworld.difficulty.DifficultyLevel;
import org.tdddd.epca.impl.epca;

@net.neoforged.fml.common.EventBusSubscriber(modid = epca.MODID)
public class EpcaCustomCommand {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(
                Commands.literal("epca_custom")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("difficulty")
                                .then(Commands.argument("level", StringArgumentType.word())
                                        .suggests((ctx, builder) -> {
                                            builder.suggest("easy");
                                            builder.suggest("normal");
                                            builder.suggest("expert");
                                            builder.suggest("master");
                                            return builder.buildFuture();
                                        })
                                        .executes(EpcaCustomCommand::setCustomDifficulty)))
                        .then(Commands.literal("spawnrate")
                                .then(Commands.argument("rate", FloatArgumentType.floatArg(0, 5))
                                        .executes(EpcaCustomCommand::setCustomSpawnRate)))
                        .then(Commands.literal("reward")
                                .then(Commands.argument("enabled", BoolArgumentType.bool())
                                        .executes(EpcaCustomCommand::setCustomReward)))
                        .executes(EpcaCustomCommand::showHelp)
        );
    }

    private static int setCustomDifficulty(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        String levelName = StringArgumentType.getString(ctx, "level");
        DifficultyLevel newBase = switch (levelName) {
            case "easy" -> DifficultyLevel.EASY;
            case "normal" -> DifficultyLevel.NORMAL;
            case "expert" -> DifficultyLevel.EXPERT;
            case "master" -> DifficultyLevel.MASTER;
            default -> null;
        };
        if (newBase == null) {
            ctx.getSource().sendFailure(Component.translatable("commands.epca.custom.invalid_difficulty"));
            return 0;
        }

        ServerLevel level = ctx.getSource().getLevel();
        WorldDifficultyData data = WorldDifficultyData.get(level);
        if (data.getDifficulty() != DifficultyLevel.CUSTOM) {
            ctx.getSource().sendFailure(Component.translatable("commands.epca.custom.not_custom"));
            return 0;
        }

        data.setCustomBaseDifficulty(newBase);
        ctx.getSource().sendSuccess(() -> Component.translatable(
                "commands.epca.custom.difficulty_set", newBase.getName()), true);
        return 1;
    }

    private static int setCustomSpawnRate(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        float rate = FloatArgumentType.getFloat(ctx, "rate");
        ServerLevel level = ctx.getSource().getLevel();
        WorldDifficultyData data = WorldDifficultyData.get(level);
        if (data.getDifficulty() != DifficultyLevel.CUSTOM) {
            ctx.getSource().sendFailure(Component.translatable("commands.epca.custom.not_custom"));
            return 0;
        }

        data.setCustomSpawnRate(rate);
        ctx.getSource().sendSuccess(() -> Component.translatable(
                "commands.epca.custom.spawnrate_set", rate), true);
        return 1;
    }

    private static int setCustomReward(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        boolean enabled = BoolArgumentType.getBool(ctx, "enabled");
        ServerLevel level = ctx.getSource().getLevel();
        WorldDifficultyData data = WorldDifficultyData.get(level);
        if (data.getDifficulty() != DifficultyLevel.CUSTOM) {
            ctx.getSource().sendFailure(Component.translatable("commands.epca.custom.not_custom"));
            return 0;
        }

        data.setCustomRewardEnabled(enabled);
        ctx.getSource().sendSuccess(() -> Component.translatable(enabled
                ? "commands.epca.custom.reward_enabled"
                : "commands.epca.custom.reward_disabled"), true);
        return 1;
    }

    private static int showHelp(CommandContext<CommandSourceStack> ctx) {
        ctx.getSource().sendSuccess(() -> Component.translatable("commands.epca.custom.help"), false);
        return 1;
    }
}
