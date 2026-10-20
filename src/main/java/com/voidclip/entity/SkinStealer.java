package com.voidclip.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Level 3. Looks exactly like someone you know. Moves like it's never had a body before. */
public class SkinStealer extends BackroomsMonster {
    public static final EntityDataAccessor<Optional<UUID>> MIMIC = SynchedEntityData.defineId(SkinStealer.class, EntityDataSerializers.OPTIONAL_UUID);
    private boolean frozen;

    public SkinStealer(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 30)
                .add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.ATTACK_DAMAGE, 8)
                .add(Attributes.FOLLOW_RANGE, 40);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MIMIC, Optional.empty());
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, true));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public Optional<UUID> mimic() {
        return entityData.get(MIMIC);
    }

    @Override
    public void tick() {
        if (!level().isClientSide) {
            if (mimic().isEmpty()) {
                List<ServerPlayer> players = level().getServer().getPlayerList().getPlayers();
                if (!players.isEmpty()) {
                    ServerPlayer who = players.get(random.nextInt(players.size()));
                    entityData.set(MIMIC, Optional.of(who.getUUID()));
                    setCustomName(Component.literal(who.getGameProfile().getName()));
                }
            }
            // Stands perfectly still while watched, then lurches when you blink.
            if (tickCount % 4 == 0) frozen = observed(32, 0.95) && random.nextInt(6) != 0;
        }
        super.tick();
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || frozen;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        mimic().ifPresent(u -> tag.putUUID("Mimic", u));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Mimic")) entityData.set(MIMIC, Optional.of(tag.getUUID("Mimic")));
    }
}
