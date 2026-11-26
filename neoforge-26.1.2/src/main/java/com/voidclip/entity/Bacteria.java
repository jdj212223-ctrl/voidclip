package com.voidclip.entity;

import com.voidclip.block.BacteriaGrowthBlock;
import com.voidclip.registry.ModBlocks;
import com.voidclip.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Level 0. Hunts by sound. Crouch and it loses you. Sprint and it doesn't.
 * Let it get close and it holds you. Struggle free and it stops. It just watches you go.
 */
public class Bacteria extends BackroomsMonster {
    private final Set<UUID> watching = new HashSet<>();
    private final Map<UUID, Vec3> lastSeenAt = new HashMap<>();
    private int grabCooldown;
    private boolean grabbing;

    public Bacteria(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 80)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.FOLLOW_RANGE, 64)
                .add(Attributes.ATTACK_DAMAGE, 2)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new HuntGoal());
        goalSelector.addGoal(5, new RandomStrollGoal(this, 0.6, 400)); // mostly, it stands in a doorway and listens
    }

    /** How far away this player can be heard right now. */
    private double hearing(Player p) {
        Vec3 last = lastSeenAt.put(p.getUUID(), p.position());
        boolean moving = last != null && last.distanceToSqr(p.position()) > 0.16;
        double r;
        if (p.isCrouching()) r = 3;
        else if (p.isSprinting()) r = 40;
        else if (moving) r = 18;
        else r = 0;
        return Math.max(r, NoiseTracker.recent(p.getUUID()));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) return;
        if (grabCooldown > 0) grabCooldown--;

        if (tickCount % 10 == 0 && !grabbing) {
            Player best = null;
            double bestD = Double.MAX_VALUE;
            for (Player p : level().players()) {
                if (!targetable(p) || watching.contains(p.getUUID())) continue;
                double d = p.distanceTo(this);
                if (d <= hearing(p) && d < bestD) {
                    best = p;
                    bestD = d;
                }
            }
            if (best != null) setTarget(best);
            else if (getTarget() instanceof Player t && (watching.contains(t.getUUID()) || !targetable(t))) setTarget(null);
        }

        if (getTarget() instanceof ServerPlayer target) {
            if (grabbing) {
                getNavigation().stop();
                getLookControl().setLookAt(target, 90, 90);
                if (!GrabManager.isGrabbedBy(target, this)) grabbing = false;
            } else if (grabCooldown == 0 && distanceToSqr(target) < 1.8 * 1.8) {
                grabbing = GrabManager.start(target, this, 0.075f, 100);
                if (grabbing) getNavigation().stop();
            }
        }

        // The ones that got away. It turns to watch them leave. It does not follow.
        for (Player p : level().players()) {
            if (watching.contains(p.getUUID()) && p.distanceToSqr(this) < 48 * 48) {
                getLookControl().setLookAt(p, 30, 30);
                break;
            }
        }

        if (tickCount % 60 == 0 && random.nextInt(3) == 0) spread();
    }

    private void spread() {
        BlockPos at = blockPosition().offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
        BlockState growth = ModBlocks.BACTERIA_GROWTH.get().defaultBlockState().setValue(BacteriaGrowthBlock.GENERATION, 0);
        if (level().getBlockState(at).isAir() && growth.canSurvive(level(), at)) level().setBlockAndUpdate(at, growth);
    }

    @Override
    public void onGrabEscaped(ServerPlayer player) {
        grabbing = false;
        // Sometimes it isn't done with you. It grabs straight back.
        if (isAlive() && random.nextFloat() < regrabChance) {
            if (wearsExoskeleton(player)) {
                snap(player);
                return;
            }
            grabbing = GrabManager.start(player, this, 0.075f, 100);
            if (grabbing) return;
        }
        grabCooldown = 200;
        watching.add(player.getUUID());
        setTarget(null);
        getNavigation().stop();
    }

    /** How often it grabs back after you escape. A field so the GameTests can pin it. */
    public static float regrabChance = 0.25f;
    /** Chromeflesh's exoskeleton, looked up by name: VoidClip doesn't depend on Chromeflesh. */
    private static final Identifier EXOSKELETON = Identifier.fromNamespaceAndPath("chromeflesh", "exoskeleton");

    private static boolean wearsExoskeleton(ServerPlayer player) {
        return BuiltInRegistries.ITEM.getKey(player.getItemBySlot(EquipmentSlot.CHEST).getItem()).equals(EXOSKELETON);
    }

    /** It tried again, on someone made of chrome. */
    private void snap(ServerPlayer player) {
        if (level() instanceof ServerLevel sl) {
            sl.playSound(null, getX(), getEyeY(), getZ(), SoundEvents.ITEM_BREAK, SoundSource.HOSTILE, 1.5f, 0.6f);
            sl.playSound(null, getX(), getEyeY(), getZ(), SoundEvents.BONE_BLOCK_BREAK, SoundSource.HOSTILE, 1.5f, 0.8f);
            sl.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 1.4, getZ(), 24, 0.4, 0.6, 0.4, 0.05);
            Component line = Component.literal("The Bacteria tried again. Its hands did not survive the exoskeleton.")
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
            for (ServerPlayer p : sl.players()) {
                if (p.distanceToSqr(this) < 32 * 32) p.sendSystemMessage(line);
            }
        }
        kill((net.minecraft.server.level.ServerLevel) level());
    }

    @Override
    public void onGrabTaken(ServerPlayer player) {
        grabbing = false;
        super.onGrabTaken(player);
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.BACTERIA_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    private class HuntGoal extends Goal {
        HuntGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null && !grabbing;
        }

        @Override
        public void tick() {
            if (getTarget() != null) {
                getNavigation().moveTo(getTarget(), 1.15);
                getLookControl().setLookAt(getTarget(), 30, 30);
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }
}
