package com.voidclip.entity;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Level 8. No face. Watching anyway. Get close and there was never anything there. */
public class Faceling extends BackroomsMonster {
    public Faceling(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.MOVEMENT_SPEED, 0)
                .add(Attributes.FOLLOW_RANGE, 64);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 64f, 1f));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount % 5 == 0) {
            Player p = nearestTargetable(3.5);
            if (p != null) discard();
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return untouchable(source);
    }

    @Override
    public boolean isPushable() {
        return false;
    }
}
