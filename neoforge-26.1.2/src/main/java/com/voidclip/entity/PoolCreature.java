package com.voidclip.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Level 37. Under the surface. You only ever see the ripples. The water is not deep enough for this. */
public class PoolCreature extends BackroomsMonster {
    private int dry;

    public PoolCreature(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.moveControl = new SmoothSwimmingMoveControl(this, 85, 10, 0.03f, 0.1f, true);
        this.lookControl = new SmoothSwimmingLookControl(this, 10);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 40)
                .add(Attributes.MOVEMENT_SPEED, 1.2)
                .add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WaterBoundPathNavigation(this, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(5, new RandomSwimmingGoal(this, 1.0, 20));
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean canBeSeen() {
        return false;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            if (random.nextInt(3) == 0) ripple();
            return;
        }
        dry = isInWater() ? 0 : dry + 1;
        if (dry > 100) {
            discard();
            return;
        }
        Player prey = null;
        for (Player p : level().players()) {
            if (targetable(p) && p.isInWater() && p.distanceToSqr(this) < 24 * 24) {
                prey = p;
                break;
            }
        }
        if (prey == null) return;
        getNavigation().moveTo(prey, 1.4);
        if (distanceToSqr(prey) < 2.6 * 2.6) {
            prey.setDeltaMovement(prey.getDeltaMovement().add(0, -0.18, 0));
            prey.hurtMarked = true;
            if (tickCount % 20 == 0) doHurtTarget((net.minecraft.server.level.ServerLevel) level(), prey);
        }
    }

    private void ripple() {
        BlockPos p = blockPosition();
        int up = 0;
        while (up < 4 && level().getFluidState(p.above()).is(FluidTags.WATER)) {
            p = p.above();
            up++;
        }
        double y = p.getY() + level().getFluidState(p).getHeight(level(), p) + 0.02;
        double x = getX() + (random.nextDouble() - 0.5) * 2.2;
        double z = getZ() + (random.nextDouble() - 0.5) * 2.2;
        level().addParticle(random.nextInt(4) == 0 ? ParticleTypes.SPLASH : ParticleTypes.FISHING, x, y, z, 0, 0, 0);
    }
}
