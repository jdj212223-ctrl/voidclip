package com.voidclip.entity;

import com.voidclip.registry.ModSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Level 3, Level 13. Looks exactly like someone you know, walks like them, holds what they're holding,
 * crouches at you the way they do. With voice chat it says something they said. Turn your back on it.
 */
public class SkinStealer extends BackroomsMonster {
    public static final EntityDataAccessor<Optional<UUID>> MIMIC = SynchedEntityData.defineId(SkinStealer.class, EntityDataSerializers.OPTIONAL_UUID);
    public static final EntityDataAccessor<Boolean> REVEALED = SynchedEntityData.defineId(SkinStealer.class, EntityDataSerializers.BOOLEAN);
    private static final EquipmentSlot[] WORN = {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD,
            EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private final Set<UUID> greeted = new HashSet<>();
    private int greet;
    private int speakIn = 300 + 20 * 20;
    private int closeTicks;

    public SkinStealer(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        for (EquipmentSlot slot : WORN) setDropChance(slot, 0f); // borrowed, never dropped
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 30)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 8)
                .add(Attributes.FOLLOW_RANGE, 40);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MIMIC, Optional.empty());
        builder.define(REVEALED, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.45, true) {
            @Override
            public boolean canUse() {
                return revealed() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return revealed() && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(2, new KeepCompanyGoal());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public Optional<UUID> mimic() {
        return entityData.get(MIMIC);
    }

    public boolean revealed() {
        return entityData.get(REVEALED);
    }

    @Override
    public void tick() {
        if (!level().isClientSide) serverTick();
        super.tick();
    }

    private void serverTick() {
        if (mimic().isEmpty()) chooseFace();
        ServerPlayer who = mimic().map(id -> level().getServer().getPlayerList().getPlayer(id)).orElse(null);
        if (who != null && tickCount % 40 == 0 && !revealed()) {
            // Whatever they're holding now, it's holding too.
            for (EquipmentSlot slot : WORN) setItemSlot(slot, who.getItemBySlot(slot).copy());
        }

        Player t = getTarget() instanceof Player p && targetable(p) ? p : null;
        if (!revealed() && t != null) {
            double d = distanceTo(t);
            closeTicks = d < 8 ? closeTicks + 1 : Math.max(0, closeTicks - 2);
            boolean backTurned = !isLookingAt(t, this, 0.4);
            if ((d < 2.6 && backTurned) || (closeTicks > 20 * 40 && random.nextInt(240) == 0)) reveal();
        }

        // A friend crouches at you when you look at them. So does this.
        if (!revealed() && greet == 0 && tickCount % 5 == 0) {
            for (Player p : level().players()) {
                if (p.distanceToSqr(this) < 16 * 16 && !greeted.contains(p.getUUID()) && isLookingAt(p, this, 0.97)) {
                    greeted.add(p.getUUID());
                    greet = 20;
                    break;
                }
            }
        }
        if (greet > 0) {
            greet--;
            setPose(greet > 0 && (greet / 4) % 2 == 1 ? Pose.CROUCHING : Pose.STANDING);
        }

        if (!revealed() && --speakIn <= 0) {
            Player near = nearestTargetable(24);
            boolean spoke = near != null && mimic().isPresent() && Mimicry.speak(this, mimic().get());
            speakIn = spoke ? 20 * (25 + random.nextInt(35)) : 20 * 10;
        }
    }

    /** Someone who's inside. Not whoever is closest, if there's a choice: it wants you to recognise someone else. */
    private void chooseFace() {
        List<ServerPlayer> here = new ArrayList<>();
        for (Player p : level().players()) if (p instanceof ServerPlayer sp && !sp.isSpectator()) here.add(sp);
        if (here.isEmpty()) {
            here.addAll(level().getServer().getPlayerList().getPlayers());
            if (here.isEmpty()) return;
        }
        Player nearest = nearestTargetable(128);
        if (here.size() > 1 && nearest != null) here.remove(nearest);
        ServerPlayer who = here.get(random.nextInt(here.size()));
        entityData.set(MIMIC, Optional.of(who.getUUID()));
        setCustomName(Component.literal(who.getGameProfile().getName()));
    }

    private void reveal() {
        if (revealed()) return;
        entityData.set(REVEALED, true);
        setPose(Pose.STANDING);
        greet = 0;
        setSprinting(true);
        level().playSound(null, getX(), getEyeY(), getZ(), ModSounds.SKIN_STEALER_REVEAL.get(), SoundSource.HOSTILE, 1.2f, 1f);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide) reveal();
        return hurt;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        mimic().ifPresent(u -> tag.putUUID("Mimic", u));
        tag.putBoolean("Revealed", revealed());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Mimic")) entityData.set(MIMIC, Optional.of(tag.getUUID("Mimic")));
        entityData.set(REVEALED, tag.getBoolean("Revealed"));
    }

    /** Walks over like anyone would, stops a polite distance away, and waits with you. */
    private class KeepCompanyGoal extends Goal {
        KeepCompanyGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !revealed() && getTarget() instanceof Player p && targetable(p) && distanceToSqr(p) < 32 * 32;
        }

        @Override
        public void tick() {
            if (!(getTarget() instanceof Player p)) return;
            double d = distanceTo(p);
            if (d > 4.5) getNavigation().moveTo(p, d > 12 ? 1.1 : 0.9);
            else getNavigation().stop();
            getLookControl().setLookAt(p, 20, 20);
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }
}
