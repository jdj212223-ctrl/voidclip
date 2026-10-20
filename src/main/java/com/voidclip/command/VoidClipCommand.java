package com.voidclip.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.voidclip.data.TraumaData;
import com.voidclip.data.TraumaManager;
import com.voidclip.level.BackroomsLevel;
import com.voidclip.noclip.BackroomsTeleporter;
import com.voidclip.noclip.NoclipManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;

/** /voidclip noclip [level] | goto <level> | exit | trauma get|set|clear */
public final class VoidClipCommand {
    private static final SimpleCommandExceptionType UNKNOWN = new SimpleCommandExceptionType(Component.literal("No such level."));

    private VoidClipCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("voidclip").requires(s -> s.hasPermission(2))
                .then(Commands.literal("noclip")
                        .executes(c -> noclip(c, null))
                        .then(Commands.argument("level", StringArgumentType.string()).suggests(VoidClipCommand::levels)
                                .executes(c -> noclip(c, level(c)))))
                .then(Commands.literal("goto")
                        .then(Commands.argument("level", StringArgumentType.string()).suggests(VoidClipCommand::levels)
                                .executes(c -> {
                                    BackroomsTeleporter.sendTo(c.getSource().getPlayerOrException(), level(c));
                                    return 1;
                                })))
                .then(Commands.literal("exit").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    if (BackroomsLevel.isBackrooms(p.level())) BackroomsTeleporter.useExit(p);
                    return 1;
                }))
                .then(Commands.literal("trauma")
                        .then(Commands.literal("get").executes(c -> {
                            TraumaData t = TraumaManager.get(c.getSource().getPlayerOrException());
                            c.getSource().sendSuccess(() -> Component.literal("stacks=" + t.stacks + " bled=" + t.bled
                                    + " depth=" + t.depth + " ticksInside=" + t.backroomsTicks), false);
                            return t.stacks;
                        }))
                        .then(Commands.literal("set").then(Commands.argument("stacks", IntegerArgumentType.integer(0, TraumaData.MAX_STACKS))
                                .executes(c -> {
                                    TraumaManager.set(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "stacks"));
                                    return 1;
                                })))
                        .then(Commands.literal("clear").executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            TraumaData t = TraumaManager.get(p);
                            t.bled = false;
                            t.depth = -1;
                            t.backroomsTicks = 0;
                            t.stayStackedAt = 0;
                            TraumaManager.set(p, 0);
                            return 1;
                        }))));
    }

    private static int noclip(CommandContext<CommandSourceStack> c, BackroomsLevel level) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        NoclipManager.start(p, level != null ? level : NoclipManager.destination(p));
        return 1;
    }

    private static BackroomsLevel level(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        BackroomsLevel l = BackroomsLevel.byId(StringArgumentType.getString(c, "level"));
        if (l == null) throw UNKNOWN.create();
        return l;
    }

    private static java.util.concurrent.CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> levels(
            CommandContext<CommandSourceStack> c, com.mojang.brigadier.suggestion.SuggestionsBuilder b) {
        return SharedSuggestionProvider.suggest(Arrays.stream(BackroomsLevel.values())
                .map(l -> l == BackroomsLevel.LEVEL_END ? "end" : l.id()), b);
    }
}
