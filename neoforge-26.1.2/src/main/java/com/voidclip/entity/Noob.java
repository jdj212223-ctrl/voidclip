package com.voidclip.entity;

import com.voidclip.registry.ModEntities;
import com.voidclip.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Level Brick. A blocky figure in the default colours, standing where it spawned. It never moves, it never did.
 * Near the end of a long visit their heads start to turn toward you. Then one of them cracks.
 */
public class Noob extends BackroomsMonster {
    public static final EntityDataAccessor<Boolean> UNEASY = SynchedEntityData.defineId(Noob.class, EntityDataSerializers.BOOLEAN);
    /** Ticks until it hatches; 0 when it isn't cracking. */
    public static final EntityDataAccessor<Integer> CRACK = SynchedEntityData.defineId(Noob.class, EntityDataSerializers.INT);

    private ServerPlayer hatchFor;

    public Noob(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.MOVEMENT_SPEED, 0)
                .add(Attributes.ATTACK_DAMAGE, 0)
                .add(Attributes.FOLLOW_RANGE, 64);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(UNEASY, false);
        builder.define(CRACK, 0);
    }

    @Override
    protected void registerGoals() {
    }

    public boolean uneasy() {
        return entityData.get(UNEASY);
    }

    public int crack() {
        return entityData.get(CRACK);
    }

    public boolean cracking() {
        return crack() > 0;
    }

    /** Start the countdown. It shakes, it splits, it opens. */
    public void startCracking(ServerPlayer target, int ticks) {
        hatchFor = target;
        entityData.set(CRACK, ticks);
        entityData.set(UNEASY, true);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) return;
        int c = crack();
        if (c > 0) {
            if (c % 20 == 0) level().playSound(null, getX(), getEyeY(), getZ(), ModSounds.NOOB_CRACK.get(), SoundSource.HOSTILE, 1.2f, 0.8f + random.nextFloat() * 0.4f);
            if (c == 1) hatch();
            else entityData.set(CRACK, c - 1);
        }
        if (tickCount % 5 != 0) return;
        Player p = nearestTargetable(64);
        boolean uneasy = c > 0 || (p instanceof ServerPlayer sp && Hatch.uneasy(sp));
        entityData.set(UNEASY, uneasy);
        if (uneasy && p != null) {
            // Only the head. The body stays facing wherever it was placed.
            yHeadRot = (float) Math.toDegrees(Math.atan2(-(p.getX() - getX()), p.getZ() - getZ()));
        }
    }

    private void hatch() {
        if (!(level() instanceof ServerLevel sl)) return;
        Dither d = ModEntities.DITHER.get().create(sl, net.minecraft.world.entity.EntitySpawnReason.EVENT);
        if (d != null) {
            d.snapTo(getX(), getY(), getZ(), yHeadRot, 0);
            if (hatchFor != null && hatchFor.isAlive() && hatchFor.level() == level()) d.setTarget(hatchFor);
            sl.addFreshEntity(d);
        }
        sl.playSound(null, getX(), getEyeY(), getZ(), ModSounds.DITHER_HATCH.get(), SoundSource.HOSTILE, 2f, 1f);
        sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 1, getZ(), 30, 0.3, 0.6, 0.3, 0.02);
        discard();
    }

    @Override
    protected boolean isImmobile() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isInvulnerableTo(net.minecraft.server.level.ServerLevel level, DamageSource source) {
        return untouchable(source);
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return !cracking() && super.removeWhenFarAway(distSqr);
    }
}
