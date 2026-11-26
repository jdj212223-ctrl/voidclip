package com.voidclip.entity;

import com.voidclip.level.BackroomsLevel;
import com.voidclip.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Level Brick. What was inside the Noob: black and white only, dithered, three blocks tall, six arms, and fast.
 * It can't fit through a door. If it loses sight of you for long enough it gives up, and if it can't find
 * anyone at all it comes apart.
 */
public class Dither extends BackroomsMonster {
    private static final int GIVE_UP = 20 * 6;
    private static final int DISSOLVE = 20 * 30;
    private int unseen;
    private int alone;

    public Dither(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 80)
                .add(Attributes.MOVEMENT_SPEED, 0.34)
                .add(Attributes.ATTACK_DAMAGE, 12)
                .add(Attributes.FOLLOW_RANGE, 96)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.25, true));
        goalSelector.addGoal(6, new RandomStrollGoal(this, 0.8, 40));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) return;
        if (getTarget() instanceof Player t && targetable(t) && t.level() == level()) {
            alone = 0;
            // Hiding works. Out of sight for a few seconds and it forgets which way you went.
            unseen = hasLineOfSight(t) ? 0 : unseen + 1;
            if (unseen > GIVE_UP) {
                setTarget(null);
                unseen = 0;
            }
            if (tickCount % 50 == 0) level().playSound(null, getX(), getEyeY(), getZ(), ModSounds.DITHER_CHASE.get(), SoundSource.HOSTILE, 1.6f, 0.9f + random.nextFloat() * 0.2f);
        } else {
            setTarget(null);
            // Peek out while it's looking your way and it has you again.
            if (tickCount % 10 == 0) {
                Player p = nearestTargetable(28);
                if (p != null && hasLineOfSight(p)) setTarget(p);
            }
            if (++alone > DISSOLVE || BackroomsLevel.at(getX()) != BackroomsLevel.LEVEL_BRICK && BackroomsLevel.isBackrooms(level())) dissolve();
        }
    }

    private void dissolve() {
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.ASH, getX(), getY() + 1.5, getZ(), 60, 0.4, 1.2, 0.4, 0.01);
            sl.playSound(null, getX(), getEyeY(), getZ(), ModSounds.DITHER_HATCH.get(), SoundSource.HOSTILE, 0.8f, 1.6f);
        }
        discard();
    }

    @Override
    public boolean isInvulnerableTo(net.minecraft.server.level.ServerLevel level, DamageSource source) {
        return untouchable(source);
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return false;
    }
}
