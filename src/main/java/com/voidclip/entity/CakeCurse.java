package com.voidclip.entity;

import com.voidclip.level.BackroomsLevel;
import com.voidclip.registry.ModAttachments;
import com.voidclip.registry.ModBlocks;
import com.voidclip.registry.ModDamageTypes;
import com.voidclip.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.state.BlockState;

/**
 * You ate the cake. For the next minute you are turning into one. Leave Level Fun before it finishes and it stops;
 * don't, and there is one more cake at the party. Being killed by a Partygoer ends the same way.
 */
public final class CakeCurse {
    public static final int TICKS = 20 * 60;
    private static final String[] LINES = {
            "you ate the cake! :D", "you look delicious =)", "stay! =)", "almost done =)", "frosting suits you :D", "=)"
    };

    private CakeCurse() {}

    public static int remaining(ServerPlayer p) {
        return p.getData(ModAttachments.CAKE_CURSE);
    }

    public static void start(ServerPlayer p) {
        if (remaining(p) > 0) return; // it's already happening
        p.setData(ModAttachments.CAKE_CURSE, TICKS);
        say(p, LINES[0]);
        p.level().playSound(null, p.getX(), p.getEyeY(), p.getZ(), ModSounds.PARTYGOER_GIGGLE.get(), SoundSource.HOSTILE, 1f, 0.9f);
    }

    public static void tick(ServerPlayer p) {
        if (remaining(p) <= 0) return;
        boolean atTheParty = BackroomsLevel.isBackrooms(p.level()) && BackroomsLevel.at(p.getX()) == BackroomsLevel.LEVEL_FUN;
        if (!atTheParty || !p.isAlive()) {
            p.setData(ModAttachments.CAKE_CURSE, 0);
            if (p.isAlive()) p.displayClientMessage(Component.literal("the frosting stops spreading").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        step(p);
    }

    /** One tick of it, wherever the player is. Public so the GameTests can run it outside the backrooms. */
    public static void step(ServerPlayer p) {
        int left = remaining(p) - 1;
        p.setData(ModAttachments.CAKE_CURSE, Math.max(0, left));
        if (left <= 0) {
            p.hurt(ModDamageTypes.source(p.level(), ModDamageTypes.CAKED, null), Float.MAX_VALUE);
            return;
        }
        if (left % 20 == 0) {
            p.displayClientMessage(Component.literal("frosting… " + left / 20).withStyle(ChatFormatting.YELLOW), true);
        }
        if (left % 200 == 0) say(p, LINES[1 + p.getRandom().nextInt(LINES.length - 1)]);
        // Heavier, sweeter, slower.
        if (left < TICKS * 2 / 3 && left % 40 == 0) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, left < TICKS / 3 ? 2 : 0, false, false));
        if (left < TICKS / 3 && left % 40 == 0) p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, false, false));
    }

    /** Where they stood, there's a cake now. */
    public static void leaveCake(ServerPlayer p) {
        if (!(p.level() instanceof ServerLevel level)) return;
        BlockState cake = ModBlocks.PARTY_CAKE.get().defaultBlockState();
        BlockPos at = p.blockPosition();
        for (int dy = 0; dy <= 2; dy++) {
            BlockPos q = at.above(dy);
            if (level.getBlockState(q).canBeReplaced() && cake.canSurvive(level, q)) {
                level.setBlockAndUpdate(q, cake);
                return;
            }
        }
    }

    private static void say(ServerPlayer p, String line) {
        p.sendSystemMessage(Component.literal("<=)> ").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(line).withStyle(ChatFormatting.WHITE)));
    }
}
