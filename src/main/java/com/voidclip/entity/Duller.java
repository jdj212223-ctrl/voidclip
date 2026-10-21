package com.voidclip.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.EnumSet;

/** Level 4, Level 14. Slow. Always slow. It noticed you an hour ago. It is still coming. Until then, it faces the wall. */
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
        goalSelector.addGoal(5, new FaceTheWallGoal());
        goalSelector.addGoal(6, new RandomStrollGoal(this, 0.6, 600));
    }

    /** With nobody to follow, it finds the nearest wall and stands with its face almost touching it. For hours. */
    private class FaceTheWallGoal extends Goal {
        private Direction wall;
        private int stand;

        FaceTheWallGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (getTarget() != null || random.nextInt(40) != 0) return false;
            BlockPos at = blockPosition();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (level().getBlockState(at.relative(d)).isSolidRender(level(), at.relative(d))) {
                    wall = d;
                    return true;
                }
            }
            return false;
        }

        @Override
        public void start() {
            stand = 600 + random.nextInt(1800);
            getNavigation().stop();
        }

        @Override
        public boolean canContinueToUse() {
            return getTarget() == null && stand > 0;
        }

        @Override
        public void tick() {
            stand--;
            float yaw = wall.toYRot();
            setYRot(yaw);
            yBodyRot = yaw;
            yHeadRot = yaw;
            setXRot(10);
        }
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
