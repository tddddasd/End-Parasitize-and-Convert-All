package org.tdddd.epca.impl.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import org.tdddd.epca.impl.overworld.data.LikeBiome;
import org.tdddd.epca.impl.overworld.data.LikeBiomeManager;
import org.tdddd.epca.impl.overworld.data.LikeBiomeSavedData;

public final class LikeBiomeCommand {

    private LikeBiomeCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("epca_biome_like")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("set")
                        .then(Commands.argument("biome", StringArgumentType.string())
                                .executes(ctx -> set(ctx, true, false, LikeBiome.SPAWN_OVERRIDE))
                                .then(Commands.argument("colors", IntegerArgumentType.integer(0, 1))
                                        .executes(ctx -> set(ctx, flag(ctx, "colors"), false, LikeBiome.SPAWN_OVERRIDE))
                                        .then(Commands.argument("rain", IntegerArgumentType.integer(0, 1))
                                                .executes(ctx -> set(ctx, flag(ctx, "colors"), flag(ctx, "rain"),
                                                        LikeBiome.SPAWN_OVERRIDE))
                                                .then(Commands.argument("spawn", StringArgumentType.string())
                                                        .executes(ctx -> set(ctx, flag(ctx, "colors"), flag(ctx, "rain"),
                                                                spawnMode(StringArgumentType.getString(ctx, "spawn")))))))))
                .then(Commands.literal("stage")
                        .then(Commands.literal("inherit")
                                .executes(LikeBiomeCommand::stageInherit))
                        .then(Commands.argument("stage", IntegerArgumentType.integer(-2, 64))
                                .executes(ctx -> stage(ctx, IntegerArgumentType.getInteger(ctx, "stage")))))
                .then(Commands.literal("remove")
                        .executes(LikeBiomeCommand::remove))
                .then(Commands.literal("removeall")
                        .executes(LikeBiomeCommand::removeAll))
                .then(Commands.literal("info")
                        .executes(LikeBiomeCommand::info)));
    }

    private static boolean flag(CommandContext<CommandSourceStack> ctx, String name) {
        try {
            return IntegerArgumentType.getInteger(ctx, name) != 0;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static int spawnMode(String name) {
        return switch (name.toLowerCase(java.util.Locale.ROOT)) {
            case "coexist", "both", "add" -> LikeBiome.SPAWN_COEXIST;
            case "none", "off", "false" -> LikeBiome.SPAWN_NONE;
            default -> LikeBiome.SPAWN_OVERRIDE;
        };
    }

    private static String unitLabel(BlockPos pos) {
        return LikeBiomeManager.unitCoord(pos.getX()) + ", "
                + LikeBiomeManager.unitCoord(pos.getY()) + ", "
                + LikeBiomeManager.unitCoord(pos.getZ());
    }

    private static String blockLabel(BlockPos pos) {
        return (LikeBiomeManager.unitStart(LikeBiomeManager.unitCoord(pos.getX()))) + ", "
                + (LikeBiomeManager.unitStart(LikeBiomeManager.unitCoord(pos.getY()))) + ", "
                + (LikeBiomeManager.unitStart(LikeBiomeManager.unitCoord(pos.getZ())));
    }

    private static Component overrideLabel(boolean value) {
        return Component.translatable(value
                ? "commands.epca.likebiome.override"
                : "commands.epca.likebiome.keep");
    }

    private static Component yesNo(boolean value) {
        return Component.translatable(value
                ? "commands.epca.common.yes"
                : "commands.epca.common.no");
    }

    private static int set(CommandContext<CommandSourceStack> ctx, boolean colors, boolean rain, int spawn) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        BlockPos pos = BlockPos.containing(source.getPosition());

        ResourceLocation id = ResourceLocation.tryParse(StringArgumentType.getString(ctx, "biome"));
        if (id == null) {
            source.sendFailure(Component.translatable(
                    "commands.epca.likebiome.invalid_id", StringArgumentType.getString(ctx, "biome")));
            return 0;
        }

        if (LikeBiomeManager.resolve(level, id) == null) {
            source.sendFailure(Component.translatable("commands.epca.likebiome.missing", id));
            return 0;
        }

        LikeBiomeManager.set(level, pos, new LikeBiome(id, colors, rain, spawn));
        source.sendSuccess(() -> Component.translatable(
                "commands.epca.likebiome.set",
                id, unitLabel(pos), blockLabel(pos),
                overrideLabel(colors), overrideLabel(rain),
                LikeBiome.FULL_COLOR_STAGE, LikeBiome.FULL_COLOR_STAGE), true);
        return 1;
    }

    private static int stage(CommandContext<CommandSourceStack> ctx, int stage) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        BlockPos pos = BlockPos.containing(source.getPosition());
        long key = LikeBiomeManager.unitKey(pos);
        LikeBiomeSavedData data = LikeBiomeSavedData.get(level);
        LikeBiome current = data.atKey(key);
        if (current == null) {
            source.sendFailure(Component.translatable("commands.epca.likebiome.no_group", unitLabel(pos)));
            return 0;
        }
        data.set(key, current.withStage(stage));
        LikeBiomeManager.markUnitChanged(level, key);
        Component mode = Component.translatable(stage >= LikeBiome.FULL_COLOR_STAGE
                ? "commands.epca.likebiome.stage.full"
                : "commands.epca.likebiome.stage.water");
        source.sendSuccess(() -> Component.translatable(
                "commands.epca.likebiome.stage_set", unitLabel(pos), stage, mode), true);
        return 1;
    }

    private static int stageInherit(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        BlockPos pos = BlockPos.containing(source.getPosition());
        long key = LikeBiomeManager.unitKey(pos);
        LikeBiomeSavedData data = LikeBiomeSavedData.get(level);
        LikeBiome current = data.atKey(key);
        if (current == null) {
            source.sendFailure(Component.translatable("commands.epca.likebiome.no_group", unitLabel(pos)));
            return 0;
        }
        data.set(key, current.withStage(LikeBiome.STAGE_INHERIT));
        LikeBiomeManager.markUnitChanged(level, key);
        source.sendSuccess(() -> Component.translatable(
                "commands.epca.likebiome.stage_inherit",
                unitLabel(pos), LikeBiomeManager.dimensionStage(level)), true);
        return 1;
    }

    private static int remove(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos pos = BlockPos.containing(source.getPosition());
        boolean removed = LikeBiomeManager.remove(source.getLevel(), pos);
        source.sendSuccess(() -> Component.translatable(removed
                ? "commands.epca.likebiome.removed"
                : "commands.epca.likebiome.remove.none", unitLabel(pos)), false);
        return removed ? 1 : 0;
    }

    private static int removeAll(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        int count = LikeBiomeManager.removeAll(source.getLevel());
        source.sendSuccess(() -> Component.translatable(
                "commands.epca.likebiome.remove_all", count), true);
        return count;
    }

    private static int info(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        BlockPos pos = BlockPos.containing(source.getPosition());
        LikeBiomeSavedData data = LikeBiomeSavedData.get(level);
        long key = LikeBiomeManager.unitKey(pos);
        LikeBiome like = LikeBiomeManager.activeAt(level, pos);
        String realBiome = level.getBiome(pos).unwrapKey()
                .map(k -> k.location().toString()).orElse("?");
        int dimensionStage = LikeBiomeManager.dimensionStage(level);
        Component stageText;
        if (like == null) {
            stageText = Component.literal("-");
        } else if (like.hasExplicitStage()) {
            stageText = Component.translatable(
                    "commands.epca.likebiome.stage.fixed", like.erosionStage());
        } else {
            stageText = Component.translatable(
                    "commands.epca.likebiome.stage.inherit", dimensionStage);
        }
        Component group = like == null
                ? Component.translatable("commands.epca.likebiome.none")
                : Component.literal(like.biomeId().toString());
        boolean infested = Boolean.TRUE.equals(LikeBiomeManager.unitHasInfestedBlock(level, key));
        source.sendSuccess(() -> Component.translatable(
                "commands.epca.likebiome.info",
                realBiome, group, unitLabel(pos), stageText,
                yesNo(infested), yesNo(data.isManaged(key)), data.size()), false);
        return like == null ? 0 : 1;
    }
}
