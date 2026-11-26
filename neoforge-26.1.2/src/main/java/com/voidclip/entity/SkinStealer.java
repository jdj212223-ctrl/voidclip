package com.voidclip.entity;

import com.voidclip.entity.mimic.MovementHabits;
import com.voidclip.entity.mimic.PlayerMotor;
import com.voidclip.entity.mimic.PlayerlikeGoal;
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
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.util.Mth;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Level 3, Level 13, Level 15, Level 22. Looks exactly like someone you know, walks like them, holds what they're
 * holding, crouches at you the way they do. It moves like a person, not a mob: a keyboard and a mouse
 * ({@link PlayerMotor}) driven by someone's own habits ({@link MovementHabits}), sometimes replaying the way they
 * actually moved. With voice chat it says things they said, when they'd say them. Hit it and it acts hurt, backs off,
 * and keeps pretending. Turn your back on it.
 */
public class SkinStealer extends BackroomsMonster {
    /** The UUID of whoever it is wearing, as a string ("" for nobody): 26.1 has no optional-UUID serializer. */
    public static final EntityDataAccessor<String> MIMIC = SynchedEntityData.defineId(SkinStealer.class, EntityDataSerializers.STRING);
    public static final EntityDataAccessor<Boolean> REVEALED = SynchedEntityData.defineId(SkinStealer.class, EntityDataSerializers.BOOLEAN);
    private static final EquipmentSlot[] WORN = {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD,
            EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    // Built in registerGoals, which the Mob constructor calls before our field initialisers run: no initialisers here.
    private PlayerMotor motor;
    private PlayerlikeGoal person;
    private int closeTicks;
    /** After it's been hit it stays in character for a good while: no reveal that could look like hitting back. */
    private int calmUntil;
    // the voice
    private int speechCooldown = 20 * 15;
    @Nullable private Mimicry.Moment queued;
    private int queuedIn;
    private long answered;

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
        builder.define(MIMIC, "");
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
        PlayerMotor.Drive drive = new PlayerMotor.Drive(this);
        moveControl = drive;
        lookControl = new PlayerMotor.Look(this, () -> !revealed());
        motor = new PlayerMotor(this, drive);
        person = new PlayerlikeGoal(this, motor);
        goalSelector.addGoal(2, person);
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public PlayerlikeGoal person() {
        return person;
    }

    /** What a player's body does with its legs and the air: a little more push mid-air when sprinting. */
    @Override
    protected float getFlyingSpeed() {
        return revealed() ? super.getFlyingSpeed() : isSprinting() ? 0.026f : 0.02f;
    }

    /** A player's body follows their legs, and twists back toward where they look. A mob's doesn't. */
    @Override
    protected void tickHeadTurn(float yBodyRotT) {
        if (revealed()) {
            super.tickHeadTurn(yBodyRotT);
            return;
        }
        float f = Mth.wrapDegrees(yBodyRotT - yBodyRot);
        yBodyRot += f * 0.3f;
        float f1 = Mth.wrapDegrees(getYRot() - yBodyRot);
        if (Math.abs(f1) > 50f) yBodyRot += f1 - Math.signum(f1) * 50f;
    }

    public Optional<UUID> mimic() {
        String s = entityData.get(MIMIC);
        if (s.isEmpty()) return Optional.empty();
        try {
            return Optional.of(UUID.fromString(s));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public boolean revealed() {
        return entityData.get(REVEALED);
    }

    @Override
    public void tick() {
        if (!level().isClientSide()) serverTick();
        super.tick();
    }

    private void serverTick() {
        if (mimic().isEmpty()) chooseFace();
        ServerPlayer who = mimic().map(id -> level().getServer().getPlayerList().getPlayer(id)).orElse(null);
        if (who != null && tickCount % 40 == 0 && !revealed()) {
            // Whatever they're holding now, it's holding too.
            for (EquipmentSlot slot : WORN) setItemSlot(slot, who.getItemBySlot(slot).copy());
        }
        if (!revealed() && !isCustomNameVisible() && hasCustomName()) setCustomNameVisible(true);

        Player t = getTarget() instanceof Player p && targetable(p) ? p : null;
        if (!revealed() && t != null && tickCount > calmUntil) {
            double d = distanceTo(t);
            closeTicks = d < 8 ? closeTicks + 1 : Math.max(0, closeTicks - 2);
            boolean backTurned = !isLookingAt(t, this, 0.4);
            if ((d < 2.6 && backTurned) || (closeTicks > 20 * 40 && random.nextInt(240) == 0)) reveal();
        }
        voiceTick();
    }

    /** When to talk. Not on a timer: when a person would. */
    private void voiceTick() {
        if (revealed() || mimic().isEmpty() || !Mimicry.available()) return;
        UUID victim = mimic().get();
        if (queued != null && --queuedIn <= 0) {
            Mimicry.Moment m = queued;
            queued = null;
            say(victim, m);
            return;
        }
        if (speechCooldown > 0) {
            speechCooldown--;
            return;
        }
        Player listener = nearestTargetable(40);
        if (listener == null) return;
        double d = distanceTo(listener);
        long ended = Mimicry.lastPhraseEnded(victim);
        long now = System.currentTimeMillis();
        if (ended > answered && now - ended < 1500) {
            answered = ended;
            // You said something. Half a breath later, from over there, you say something back.
            if (d > 5 && random.nextFloat() < 0.45f) {
                queued = Mimicry.Moment.ANSWER;
                queuedIn = 12 + random.nextInt(30);
            }
            return;
        }
        boolean sees = hasLineOfSight(listener);
        if (!sees && d > 9 && d < 36 && random.nextInt(160) == 0) {
            say(victim, Mimicry.Moment.CALL); // around the corner: come here
        } else if (sees && d > 3 && d < 14 && isLookingAt(listener, this, 0.9) && random.nextInt(260) == 0) {
            say(victim, Mimicry.Moment.NEAR);
        }
    }

    private void say(UUID victim, Mimicry.Moment m) {
        boolean spoke = Mimicry.speak(this, victim, m);
        speechCooldown = spoke ? 20 * (12 + random.nextInt(22)) : 20 * 4;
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
        entityData.set(MIMIC, (who.getUUID()).toString());
        setCustomName(Component.literal(who.getGameProfile().name()));
    }

    private void reveal() {
        if (revealed()) return;
        mimic().ifPresent(v -> Mimicry.speak(this, v, Mimicry.Moment.REVEAL));
        entityData.set(REVEALED, true);
        setPose(Pose.STANDING);
        setShiftKeyDown(false);
        setCustomNameVisible(false);
        setSprinting(true);
        level().playSound(null, getX(), getEyeY(), getZ(), ModSounds.SKIN_STEALER_REVEAL.get(), SoundSource.HOSTILE, 1.2f, 1f);
    }

    /** Pressed into a wall by its own crouch-and-stand, or a jump under a low ceiling: not worth dying of. */
    private static boolean wall(DamageSource source) {
        return source.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL);
    }

    /** It acts hit, because a person would. It does not hit back. */
    @Override
    public boolean hurtServer(net.minecraft.server.level.ServerLevel level, DamageSource source, float amount) {
        if (!revealed() && wall(source)) return false;
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && !revealed() && isAlive() && source.getEntity() instanceof net.minecraft.world.entity.LivingEntity) {
            calmUntil = tickCount + 20 * 30;
            closeTicks = 0;
            Player by = source.getEntity() instanceof Player p ? p : null;
            if (person != null) person.struck(by);
            if (mimic().isPresent() && random.nextFloat() < 0.4f && speechCooldown < 20 * 8) {
                queued = Mimicry.Moment.HURT;
                queuedIn = 4 + random.nextInt(6);
            }
        }
        return hurt;
    }

    /** Debug and tests: wear this player, say something now. */
    public void wear(ServerPlayer who) {
        entityData.set(MIMIC, (who.getUUID()).toString());
        setCustomName(Component.literal(who.getGameProfile().name()));
    }

    public boolean sayNow(Mimicry.Moment m) {
        return mimic().map(v -> Mimicry.speak(this, v, m)).orElse(false);
    }

    /** Gone when nobody's looking, the way it came. */
    public void vanish() {
        discard();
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
    public void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putString("Mimic", entityData.get(MIMIC));
        out.putBoolean("Revealed", revealed());
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) {
        super.readAdditionalSaveData(in);
        entityData.set(MIMIC, in.getStringOr("Mimic", ""));
        entityData.set(REVEALED, in.getBooleanOr("Revealed", false));
    }
}
