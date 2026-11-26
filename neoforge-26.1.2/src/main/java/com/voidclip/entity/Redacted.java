package com.voidclip.entity;

import com.voidclip.network.BlackoutPayload;
import com.voidclip.network.Net;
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
import net.minecraft.world.phys.Vec3;

/** [REDACTED] */
public class Redacted extends BackroomsMonster {
    private int patience = 2400;
    private int endIn = -1;
    private boolean ready;

    public Redacted(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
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
        if (t == null) return;

        if (endIn > 0 && --endIn == 0 && t instanceof ServerPlayer sp) {
            sp.hurt(ModDamageTypes.source(level(), ModDamageTypes.REDACTED, this), Float.MAX_VALUE);
            discard();
            return;
        }
        if (endIn > 0) return;

        if (--patience <= 0) ready = true;
        Vec3 look = t.getLookAngle().multiply(1, 0, 1);
        if (look.lengthSqr() < 1e-4) look = new Vec3(0, 0, 1);
        look = look.normalize();
        boolean seen = isLookingAt(t, this, 0.55);
        if (!seen) {
            Vec3 behind = t.position().subtract(look.scale(ready ? 1.1 : 3.0));
            setPos(behind.x, t.getY(), behind.z);
            setYRot((float) Math.toDegrees(Math.atan2(look.x, -look.z)));
            yBodyRot = getYRot();
            yHeadRot = getYRot();
        } else if (ready && t instanceof ServerPlayer sp) {
            level().playSound(null, blockPosition(), ModSounds.REDACTED_STING.get(), SoundSource.HOSTILE, 2f, 1f);
            Net.send(sp, new BlackoutPayload(60));
            endIn = 40;
        }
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
