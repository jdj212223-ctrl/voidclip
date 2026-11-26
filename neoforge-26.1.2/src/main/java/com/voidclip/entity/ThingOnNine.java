package com.voidclip.entity;

import com.voidclip.registry.ModDamageTypes;
import com.voidclip.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;

/** Level 9. */
public class ThingOnNine extends BackroomsMonster {
    private final Deque<Integer> steps = new ArrayDeque<>();
    private Vec3 lastTargetPos;
    private double stride;
    private int still;
    private double distance = 10;
    private boolean holding;

    public ThingOnNine(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
        setSilent(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1000)
                .add(Attributes.MOVEMENT_SPEED, 0)
                .add(Attributes.FOLLOW_RANGE, 128);
    }

    @Override
    public boolean canBeSeen() {
        return false;
    }

    @Override
    public void tick() {
        noPhysics = true;
        super.tick();
        if (level().isClientSide()) return;
        Player t = nearestTargetable(128);
        if (t == null) {
            if (tickCount > 1200) discard();
            return;
        }
        if (holding) return;

        Vec3 now = t.position();
        double moved = lastTargetPos == null ? 0 : Math.sqrt(Math.pow(now.x - lastTargetPos.x, 2) + Math.pow(now.z - lastTargetPos.z, 2));
        lastTargetPos = now;

        // Your footsteps. Again. Slightly late.
        if (moved > 0.02 && t.onGround()) {
            stride += moved;
            still = 0;
            distance = Math.min(10, distance + 0.02);
            if (stride > 1.8) {
                stride = 0;
                steps.add(tickCount + 6);
            }
        } else {
            still++;
        }
        while (!steps.isEmpty() && steps.peek() <= tickCount) {
            steps.poll();
            SoundType st = level().getBlockState(t.blockPosition().below()).getSoundType(level(), t.blockPosition().below(), t);
            level().playSound(null, getX(), getY(), getZ(), st.getStepSound(), SoundSource.HOSTILE, st.getVolume() * 0.7f, st.getPitch() * 0.92f);
        }

        if (still > 240) {
            distance -= 0.04;
            if (still % 60 == 0) {
                level().playSound(null, getX(), getY(), getZ(), ModSounds.THING_BREATH.get(), SoundSource.HOSTILE, 0.8f, 0.8f);
            }
        }

        Vec3 back = t.getLookAngle().multiply(1, 0, 1);
        if (back.lengthSqr() < 1e-4) back = new Vec3(0, 0, 1);
        Vec3 want = now.subtract(back.normalize().scale(distance));
        Vec3 to = want.subtract(position());
        setDeltaMovement(to.scale(0.2));
        getLookControl().setLookAt(t);

        if (distance < 1.6 && t instanceof ServerPlayer sp) {
            holding = GrabManager.start(sp, this, 0.03f, 140);
        }
    }

    @Override
    public void onGrabEscaped(ServerPlayer player) {
        holding = false;
        distance = 20;
        still = 0;
    }

    @Override
    public void onGrabTaken(ServerPlayer player) {
        holding = false;
        player.hurt(ModDamageTypes.source(level(), ModDamageTypes.FOUND, this), Float.MAX_VALUE);
        discard();
    }

    @Override
    public boolean isInvulnerableTo(net.minecraft.server.level.ServerLevel level, DamageSource source) {
        return untouchable(source);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }
}
