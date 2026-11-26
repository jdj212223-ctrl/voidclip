package com.voidclip.entity;

import com.voidclip.registry.ModDamageTypes;
import com.voidclip.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Level Fun. Yellow, smiling, very glad you came. While you look at one it holds perfectly still, smiling.
 * Look away and it's closer. It talks to you in chat, under the name =). If it kills you, you become the cake.
 */
public class Partygoer extends BackroomsMonster {
    private static final String[] LINES = {
            "=)", "Hey! :D let's party!", "=)  =)  =)", "you're missing the cake =)", "don't go! :D",
            "it's your party =)", "happy birthday!!! :D", "we've been waiting for you =)", "come back =)", ":D"
    };
    private boolean frozen;
    private int talkIn = 100 + 20 * 10;

    public Partygoer(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 24)
                .add(Attributes.MOVEMENT_SPEED, 0.34)
                .add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.FOLLOW_RANGE, 48);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.25, false));
        goalSelector.addGoal(6, new RandomStrollGoal(this, 0.7, 240));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    public void tick() {
        if (!level().isClientSide()) {
            if (tickCount % 3 == 0) frozen = observed(48, 0.85);
            if (--talkIn <= 0) {
                talk();
                talkIn = 20 * (15 + random.nextInt(30));
            }
        }
        super.tick();
    }

    private void talk() {
        Player near = nearestTargetable(20);
        if (near == null) return;
        Component line = Component.literal("<=)> ").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(LINES[random.nextInt(LINES.length)]).withStyle(ChatFormatting.WHITE));
        for (Player p : level().players()) {
            if (p.distanceToSqr(this) < 24 * 24) p.sendSystemMessage(line);
        }
        level().playSound(null, getX(), getEyeY(), getZ(), ModSounds.PARTYGOER_GIGGLE.get(), SoundSource.HOSTILE, 0.8f,
                0.95f + random.nextFloat() * 0.15f);
    }

    /** Its hits are party damage: die of them and you stay for the party, as cake. */
    @Override
    public boolean doHurtTarget(net.minecraft.server.level.ServerLevel level, Entity target) {
        float dmg = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
        boolean hit = target.hurtServer(level, ModDamageTypes.source(level, ModDamageTypes.PARTY, this), dmg);
        if (hit) setLastHurtMob(target);
        return hit;
    }

    /** It doesn't move while you watch. It doesn't need to. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || frozen;
    }
}
