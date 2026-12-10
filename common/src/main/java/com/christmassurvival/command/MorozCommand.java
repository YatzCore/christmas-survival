package com.christmassurvival.command;

import com.mojang.brigadier.CommandDispatcher;
import com.christmassurvival.season.MorozVisitManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

/** Level-0 command used by clickable chat buttons during Ded Moroz's Morozko trial. */
public final class MorozCommand {
    private MorozCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("moroz")
                .then(Commands.literal("answer")
                        .then(Commands.literal("warm")
                                .executes(ctx -> {
                                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                                    return MorozVisitManager.handleAnswer(sp, true) ? 1 : 0;
                                }))
                        .then(Commands.literal("cold")
                                .executes(ctx -> {
                                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                                    return MorozVisitManager.handleAnswer(sp, false) ? 1 : 0;
                                }))));
    }
}
