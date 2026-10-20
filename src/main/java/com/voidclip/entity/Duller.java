package com.voidclip.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/** Level 4. Slow. Always slow. It noticed you an hour ago. It is still coming. */
public class Duller extends BackroomsMonster {
    public Duller(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 50)
                .add(Attributes.MOVEMENT_SPEED, 0.17)
                .add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.FOLLOW_RANGE, 256)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(6, new RandomStrollGoal(this, 0.6));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && getTarget() == null && tickCount % 20 == 0) {
            Player p = nearestTargetable(20);
            if (p != null && hasLineOfSight(p)) setTarget(p);
        }
    }

    /** Once it has you, it never lets the thought go. */
    @Override
    public void setTarget(@Nullable LivingEntity target) {
        LivingEntity current = getTarget();
        if (target == null && current instanceof Player p && targetable(p) && p.level() == level()) return;
        super.setTarget(target);
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return getTarget() == null && super.removeWhenFarAway(distSqr);
    }
}
