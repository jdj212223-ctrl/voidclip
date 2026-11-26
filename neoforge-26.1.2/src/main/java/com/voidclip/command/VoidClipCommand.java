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
import com.voidclip.entity.SkinStealer;
import com.voidclip.entity.mimic.MovementHabits;
import com.voidclip.registry.ModEntities;
import com.voidclip.voice.SyntheticVoice;
import com.voidclip.level.BackroomsLevel;
import com.voidclip.noclip.BackroomsTeleporter;
import com.voidclip.noclip.NoclipManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;

/** /voidclip noclip [level] | goto <level> | exit | trauma get|set|clear | mimic spawn|info|testvoice (ops); /voidclip voicemimic [on|off] (anyone) */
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
                        })))
                // Trying the Skin-Stealer out: spawn one wearing you, see what it's learnt, hear it talk.
                .then(Commands.literal("mimic").requires(VoidClipCommand::op)
                        .then(Commands.literal("spawn").executes(VoidClipCommand::mimicSpawn))
                        .then(Commands.literal("info").executes(VoidClipCommand::mimicInfo))
                        .then(Commands.literal("testvoice").executes(VoidClipCommand::mimicTestVoice))));
    }

    private static boolean op(CommandSourceStack s) {
        return s.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER);
    }

    private static int voiceMimic(CommandContext<CommandSourceStack> c, Boolean on) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        if (on != null) Mimicry.setOptedOut(p, !on);
        boolean server = VoidConfig.COMMON.skinStealerVoiceMimic.get();
        boolean mine = !Mimicry.optedOut(p);
        String msg = !server ? "Voice mimicry is turned off on this server."
                : mine ? "Skin-Stealers may borrow your voice (up to ten seconds, in memory only, gone when you leave). /voidclip voicemimic off to refuse."
                : "Skin-Stealers will not use your voice. Nothing of it is kept.";
        c.getSource().sendSuccess(() -> Component.literal(msg), false);
        return mine && server ? 1 : 0;
    }

    @javax.annotation.Nullable
    private static SkinStealer nearestStealer(ServerPlayer p) {
        return p.level().getEntitiesOfClass(SkinStealer.class, p.getBoundingBox().inflate(64)).stream()
                .min(java.util.Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
    }

    private static int mimicSpawn(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        SkinStealer s = ModEntities.SKIN_STEALER.get().create(p.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        if (s == null) return 0;
        net.minecraft.world.phys.Vec3 at = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(6));
        s.snapTo(at.x, p.getY(), at.z, p.getYRot() + 180, 0);
        s.wear(p);
        p.level().addFreshEntity(s);
        c.getSource().sendSuccess(() -> Component.literal("A Skin-Stealer is wearing you, six blocks ahead."), false);
        return 1;
    }

    private static int mimicInfo(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        MovementHabits.Stats h = MovementHabits.stats(p.getUUID());
        String you = String.format("Your habits (%d ticks watched): moving %.0f%%, sprinting %.0f%%, strafing %.0f%%, %.2f jumps/s, "
                        + "stops ~%.0f ticks, walks ~%.0f ticks, head %.1f deg/tick; %d movement clips; %d voice phrases held.",
                h.samples, h.moveFrac * 100, h.sprintFrac * 100, h.strafeFrac * 100, h.jumpRate, h.pauseLen, h.walkLen,
                h.moveTurn, MovementHabits.clipCount(p.getUUID()), Mimicry.phrases(p.getUUID()));
        c.getSource().sendSuccess(() -> Component.literal(you), false);
        SkinStealer s = nearestStealer(p);
        if (s != null) {
            String it = String.format("Nearest Skin-Stealer: %.1f blocks, %s, doing %s, health %.0f/%.0f.", s.distanceTo(p),
                    s.revealed() ? "REVEALED" : "pretending", s.person() != null ? s.person().modeName() : "?", s.getHealth(), s.getMaxHealth());
            c.getSource().sendSuccess(() -> Component.literal(it), false);
        }
        return 1;
    }

    private static int mimicTestVoice(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        if (!Mimicry.available()) {
            c.getSource().sendFailure(Component.literal("Simple Voice Chat isn't running, so there's no voice to borrow."));
            return 0;
        }
        // A made-up voice, not yours: three phrases of it, as if you'd said them.
        for (int i = 0; i < 3; i++) Mimicry.inject(p.getUUID(), SyntheticVoice.phrase(1.2 + i * 0.6, 900 + i));
        SkinStealer s = nearestStealer(p);
        if (s == null) {
            c.getSource().sendSuccess(() -> Component.literal("Test phrases held. Spawn one with /voidclip mimic spawn and it may use them."), false);
            return 1;
        }
        if (s.mimic().isEmpty() || !s.mimic().get().equals(p.getUUID())) s.wear(p);
        boolean said = s.sayNow(s.hasLineOfSight(p) ? Mimicry.Moment.NEAR : Mimicry.Moment.CALL);
        c.getSource().sendSuccess(() -> Component.literal(said ? "It said one of them." : "It had nothing to say."), false);
        return said ? 1 : 0;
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
