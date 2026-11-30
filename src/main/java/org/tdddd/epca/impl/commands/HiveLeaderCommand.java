package org.tdddd.epca.impl.commands;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.tdddd.epca.impl.events.BiomassEventHandler;
import org.tdddd.epca.impl.overworld.data.HiveLeaderManager;

public class HiveLeaderCommand {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("epca_hiveleader")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("add")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> {
                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                    boolean success = HiveLeaderManager.addHiveLeader(target.getUUID());
                                    if (success) {
                                        ctx.getSource().sendSuccess(() ->
                                                Component.translatable("commands.epca.hiveleader.add.success",
                                                        target.getName()), true);
                                        BiomassEventHandler.syncBiomass(target);
                                    } else {
                                        ctx.getSource().sendFailure(Component.translatable(
                                                "commands.epca.hiveleader.add.failed"));
                                    }
                                    return success ? 1 : 0;
                                })))
                .then(Commands.literal("remove")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> {
                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                    boolean success = HiveLeaderManager.removeHiveLeader(target.getUUID());
                                    if (success) {
                                        ctx.getSource().sendSuccess(() ->
                                                Component.translatable("commands.epca.hiveleader.remove.success",
                                                        target.getName()), true);
                                        BiomassEventHandler.syncBiomass(target);
                                    } else {
                                        ctx.getSource().sendFailure(Component.translatable(
                                                "commands.epca.hiveleader.remove.failed"));
                                    }
                                    return success ? 1 : 0;
                                })))
        );
    }
}
