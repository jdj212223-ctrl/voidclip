package com.voidclip.entity;

import com.voidclip.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;

import javax.annotation.Nullable;

/** Level 5. Fast in the dark. Look straight at it and it locks up mid-stride. Don't blink. */
public class Hound extends BackroomsMonster {
    public static final EntityDataAccessor<Boolean> FROZEN = SynchedEntityData.defineId(Hound.class, EntityDataSerializers.BOOLEAN);

    public Hound(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 30)
                .add(Attributes.MOVEMENT_SPEED, 0.42)
                .add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.FOLLOW_RANGE, 48);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FROZEN, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.3, false));
        goalSelector.addGoal(6, new RandomStrollGoal(this, 0.8));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, 10, false, false,
                (p, lvl) -> p.level().getBrightness(LightLayer.BLOCK, p.blockPosition()) < 9));
    }

    public boolean isFrozen() {
        return entityData.get(FROZEN);
    }

    @Override
    public void tick() {
        if (!level().isClientSide() && tickCount % 2 == 0) {
            boolean f = observed(64, 0.93);
            entityData.set(FROZEN, f);
            if (f) setDeltaMovement(0, getDeltaMovement().y, 0);
        }
        super.tick();
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isFrozen();
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isFrozen() ? null : ModSounds.HOUND_GROWL.get();
    }
}
