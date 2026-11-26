package com.voidclip.entity;

import com.voidclip.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Level 188, 52. Too tall. Between the shelves. Never in the aisle you're looking down. Don't run. */
public class Librarian extends BackroomsMonster {
    private boolean frozen;

    public Librarian(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 60)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 9)
                .add(Attributes.FOLLOW_RANGE, 48)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, true));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    private int shushCooldown;

    @Override
    public void tick() {
        if (!level().isClientSide() && tickCount % 3 == 0) frozen = observed(48, 0.8);
        if (!level().isClientSide() && --shushCooldown <= 0) {
            // Running. In here.
            for (Player p : level().players()) {
                if (targetable(p) && p.isSprinting() && p.distanceToSqr(this) < 20 * 20) {
                    level().playSound(null, getX(), getEyeY(), getZ(), ModSounds.LIBRARIAN_SHUSH.get(), SoundSource.HOSTILE, 1.2f, 0.9f + random.nextFloat() * 0.1f);
                    setTarget(p);
                    shushCooldown = 200;
                    break;
                }
            }
            if (shushCooldown <= 0) shushCooldown = 10;
        }
        super.tick();
        if (level().isClientSide() || frozen || tickCount % 60 != 0) return;
        if (getTarget() instanceof Player t && distanceToSqr(t) > 7 * 7) {
            for (int i = 0; i < 12; i++) {
                double a = random.nextDouble() * Math.PI * 2;
                double d = 4 + random.nextDouble() * 5;
                Vec3 spot = t.position().add(Math.cos(a) * d, 0, Math.sin(a) * d);
                if (!unseen(spot)) continue;
                BlockPos bp = BlockPos.containing(spot);
                if (randomTeleport(bp.getX() + 0.5, bp.getY(), bp.getZ() + 0.5, false)) {
                    level().playSound(null, bp, SoundEvents.BOOK_PAGE_TURN, SoundSource.HOSTILE, 0.6f, 0.6f);
                    break;
                }
            }
        }
    }

    private boolean unseen(Vec3 spot) {
        for (Player p : level().players()) {
            Vec3 to = spot.subtract(p.getEyePosition()).normalize();
            if (p.getViewVector(1f).dot(to) > 0.2) return false;
        }
        return true;
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || frozen;
    }
}
