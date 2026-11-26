package com.voidclip.entity;

import com.voidclip.registry.ModDamageTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

public abstract class BackroomsMonster extends Monster {
    protected BackroomsMonster(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 0;
    }

    /** Whether looking at it counts as "seeing it". */
    public boolean canBeSeen() {
        return true;
    }

    public void onGrabEscaped(ServerPlayer player) {
    }

    public void onGrabTaken(ServerPlayer player) {
        player.hurt(ModDamageTypes.source(level(), ModDamageTypes.TAKEN, this), Float.MAX_VALUE);
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return distSqr > 96 * 96;
    }

    @Override
    public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
        return false;
    }

    protected boolean untouchable(DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    public static boolean targetable(Player p) {
        return p.isAlive() && !p.isSpectator() && !p.isCreative();
    }

    @Nullable
    protected Player nearestTargetable(double range) {
        Player best = null;
        double bestD = range * range;
        for (Player p : level().players()) {
            if (!targetable(p)) continue;
            double d = p.distanceToSqr(this);
            if (d < bestD) {
                bestD = d;
                best = p;
            }
        }
        return best;
    }

    public static boolean isLookingAt(LivingEntity viewer, Entity target, double threshold) {
        Vec3 view = viewer.getViewVector(1f).normalize();
        Vec3 to = target.getBoundingBox().getCenter().subtract(viewer.getEyePosition());
        double len = to.length();
        if (len < 1e-4) return true;
        return view.dot(to.scale(1 / len)) > threshold && viewer.hasLineOfSight(target);
    }

    /** Anyone at all is looking right at this. */
    protected boolean observed(double range, double threshold) {
        for (Player p : level().players()) {
            if (p.isSpectator() || p.distanceToSqr(this) > range * range) continue;
            if (isLookingAt(p, this, threshold)) return true;
        }
        return false;
    }

    public static boolean holdsLight(Player p) {
        return isLight(p.getMainHandItem()) || isLight(p.getOffhandItem());
    }

    public static boolean isLight(ItemStack stack) {
        return stack.getItem() instanceof BlockItem bi && bi.getBlock().defaultBlockState().getLightEmission() > 0;
    }
}
