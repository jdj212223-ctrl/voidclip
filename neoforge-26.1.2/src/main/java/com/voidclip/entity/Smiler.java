package com.voidclip.entity;

import com.voidclip.registry.ModSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;

/** Level 1. Only the smile is visible. Shine a light on it and there's nothing there. */
public class Smiler extends BackroomsMonster {
    private boolean frozen;

    public Smiler(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.FOLLOW_RANGE, 48);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2, false));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    public void tick() {
        if (!level().isClientSide() && tickCount % 5 == 0) {
            if (level().getBrightness(LightLayer.BLOCK, blockPosition().above()) >= 8 || lightShinedOn()) {
                vanish();
                return;
            }
            frozen = observed(48, 0.9);
        }
        super.tick();
    }

    private boolean lightShinedOn() {
        for (Player p : level().players()) {
            if (p.distanceToSqr(this) < 14 * 14 && holdsLight(p) && isLookingAt(p, this, 0.85)) return true;
        }
        return false;
    }

    private void vanish() {
        level().playSound(null, blockPosition(), ModSounds.SMILER_VANISH.get(), SoundSource.HOSTILE, 1f, 1f);
        discard();
    }

    /** While you look, it doesn't move. It doesn't need to. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || frozen;
    }
}
