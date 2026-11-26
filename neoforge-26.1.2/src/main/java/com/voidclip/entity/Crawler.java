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
import net.minecraft.world.phys.Vec3;

/** Level 2. In the pipes. In the walls. You hear it the whole way. You see it at the end. */
public class Crawler extends BackroomsMonster {
    public Crawler(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 24)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 7)
                .add(Attributes.FOLLOW_RANGE, 48);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.3, true));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    public void tick() {
        if (!level().isClientSide()) {
            Player t = getTarget() instanceof Player p ? p : null;
            boolean phase = t != null && distanceToSqr(t) > 6 * 6;
            boolean stuck = !level().noCollision(this);
            noPhysics = phase || stuck;
            setNoGravity(noPhysics);
            if (noPhysics && t != null) {
                getNavigation().stop();
                Vec3 to = new Vec3(t.getX() - getX(), (t.getY() - getY()) * 0.2, t.getZ() - getZ());
                setDeltaMovement(to.normalize().scale(0.24));
                getLookControl().setLookAt(t);
            }
            if (tickCount % (40 + random.nextInt(40)) == 0) {
                level().playSound(null, blockPosition(), ModSounds.CRAWLER_SCRAPE.get(), SoundSource.HOSTILE, 1.2f, 0.8f + random.nextFloat() * 0.4f);
            }
        }
        super.tick();
    }
}
