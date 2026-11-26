package com.voidclip.entity;

import com.voidclip.registry.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** Level 7. You can see through it. It can go through walls. It is a little faster than you, always. */
public class VoidPhantom extends BackroomsMonster {
    private int hitCooldown;

    public VoidPhantom(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.MOVEMENT_SPEED, 0)
                .add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.FOLLOW_RANGE, 64);
    }

    @Override
    public void tick() {
        noPhysics = true;
        super.tick();
        if (level().isClientSide()) return;
        if (tickCount > 20 * 60) {
            discard();
            return;
        }
        if (hitCooldown > 0) hitCooldown--;
        Player t = nearestTargetable(64);
        if (t == null) {
            setDeltaMovement(getDeltaMovement().scale(0.8));
            return;
        }
        Vec3 to = t.position().add(0, 0.4, 0).subtract(position());
        double dist = to.length();
        // Sprinting is ~0.28 blocks/tick. This is not.
        setDeltaMovement(to.scale(Math.min(0.42, dist) / Math.max(dist, 1e-3)));
        getLookControl().setLookAt(t);
        setYRot((float) Math.toDegrees(Math.atan2(-to.x, to.z)));
        yBodyRot = getYRot();
        if (dist < 1.3 && hitCooldown == 0) {
            doHurtTarget((net.minecraft.server.level.ServerLevel) level(), t);
            hitCooldown = 30;
        }
    }

    @Override
    public boolean isInvulnerableTo(net.minecraft.server.level.ServerLevel level, DamageSource source) {
        return untouchable(source);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.PHANTOM_WHISPER.get();
    }
}
