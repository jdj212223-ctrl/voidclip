package com.voidclip.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.voidclip.VoidConfig;
import com.voidclip.data.TraumaData;
import com.voidclip.data.TraumaManager;
import com.voidclip.entity.Mimicry;
import com.voidclip.level.BackroomsLevel;
import com.voidclip.noclip.BackroomsTeleporter;
import com.voidclip.noclip.NoclipManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;

/** /voidclip noclip [level] | goto <level> | exit | trauma get|set|clear (ops); /voidclip voicemimic [on|off] (anyone) */
public final class VoidClipCommand {
    private static final SimpleCommandExceptionType UNKNOWN = new SimpleCommandExceptionType(Component.literal("No such level."));

    private VoidClipCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("voidclip")
                // Anyone may refuse to lend a Skin-Stealer their voice. Everything else is for operators.
                .then(Commands.literal("voicemimic")
                        .executes(c -> voiceMimic(c, null))
                        .then(Commands.literal("on").executes(c -> voiceMimic(c, true)))
                        .then(Commands.literal("off").executes(c -> voiceMimic(c, false))))
                .then(Commands.literal("noclip").requires(VoidClipCommand::op)
                        .executes(c -> noclip(c, null))
                        .then(Commands.argument("level", StringArgumentType.string()).suggests(VoidClipCommand::levels)
                                .executes(c -> noclip(c, level(c)))))
                .then(Commands.literal("goto").requires(VoidClipCommand::op)
                        .then(Commands.argument("level", StringArgumentType.string()).suggests(VoidClipCommand::levels)
                                .executes(c -> {
                                    BackroomsTeleporter.sendTo(c.getSource().getPlayerOrException(), level(c));
                                    return 1;
                                })))
                .then(Commands.literal("exit").requires(VoidClipCommand::op).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    if (BackroomsLevel.isBackrooms(p.level())) BackroomsTeleporter.useExit(p);
                    return 1;
                }))
                .then(Commands.literal("trauma").requires(VoidClipCommand::op)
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

    private static boolean op(CommandSourceStack s) {
        return s.hasPermission(2);
    }

    private static int voiceMimic(CommandContext<CommandSourceStack> c, Boolean on) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        if (on != null) Mimicry.setOptedOut(p, !on);
        boolean server = VoidConfig.COMMON.skinStealerVoiceMimic.get();
        boolean mine = !Mimicry.optedOut(p);
        String msg = !server ? "Voice mimicry is turned off on this server."
                : mine ? "Skin-Stealers may borrow your voice (a few seconds, in memory only). /voidclip voicemimic off to refuse."
                : "Skin-Stealers will not use your voice. Nothing of it is kept.";
        c.getSource().sendSuccess(() -> Component.literal(msg), false);
        return mine && server ? 1 : 0;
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
