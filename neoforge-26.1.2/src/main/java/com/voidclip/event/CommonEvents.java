package com.voidclip.event;

import com.voidclip.VoidClip;
import com.voidclip.VoidConfig;
import com.voidclip.advancement.VoidTrigger;
import com.voidclip.command.VoidClipCommand;
import com.voidclip.data.TraumaData;
import com.voidclip.data.TraumaManager;
import com.voidclip.entity.BackroomsMonster;
import com.voidclip.entity.CakeCurse;
import com.voidclip.entity.Director;
import com.voidclip.entity.GrabManager;
import com.voidclip.entity.Hatch;
import com.voidclip.entity.Mimicry;
import com.voidclip.entity.mimic.MovementHabits;
import com.voidclip.level.BackroomsLevel;
import com.voidclip.noclip.NoclipManager;
import com.voidclip.noclip.NoclipTracker;
import com.voidclip.registry.ModDamageTypes;
import com.voidclip.registry.ModSounds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = VoidClip.MODID)
public final class CommonEvents {
    private CommonEvents() {}

    @SubscribeEvent
    public static void playerTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        NoclipManager.tick(p);
        GrabManager.tick(p);
        NoclipTracker.tick(p);
        Hatch.tick(p);
        CakeCurse.tick(p);
        // How you walk, how you look around. Memory only; a Skin-Stealer wearing you will walk the same way.
        MovementHabits.observe(p);
        if (!BackroomsLevel.isBackrooms(p.level())) return;

        TraumaData d = TraumaManager.get(p);
        d.backroomsTicks++;
        int per = VoidConfig.COMMON.stayTraumaTicks.get();
        if (d.backroomsTicks - d.stayStackedAt >= per) {
            d.stayStackedAt = d.backroomsTicks;
            TraumaManager.add(p, 1);
        }
        if (p.tickCount % 10 == 0) lookForThem(p);
        Director.tick(p);
    }

    private static void lookForThem(ServerPlayer p) {
        for (BackroomsMonster m : p.level().getEntitiesOfClass(BackroomsMonster.class, p.getBoundingBox().inflate(32))) {
            if (m.canBeSeen() && BackroomsMonster.isLookingAt(p, m, 0.93)) {
                VoidTrigger.fire(p, VoidTrigger.YOU_SAW_IT);
                return;
            }
        }
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            TraumaManager.sync(p);
            Mimicry.loaded(p);
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        NoclipManager.clear(e.getEntity());
        GrabManager.clear(e.getEntity());
        NoclipTracker.clear(e.getEntity());
        Mimicry.loggedOut(e.getEntity().getUUID());
        MovementHabits.forget(e.getEntity().getUUID());
        Hatch.clear(e.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void changedDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        if (e.getTo() == BackroomsLevel.DIMENSION) {
            TraumaManager.get(p).bled = true;
            VoidTrigger.fire(p, VoidTrigger.ENTERED);
        } else if (e.getFrom() == BackroomsLevel.DIMENSION && e.getTo() == Level.OVERWORLD) {
            VoidTrigger.fire(p, VoidTrigger.HUM_FOLLOWS);
        }
        // Whatever was holding on to your voice in there lets go of it when you leave.
        if (e.getFrom() == BackroomsLevel.DIMENSION) Mimicry.forget(p.getUUID());
        TraumaManager.sync(p);
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        TraumaData d = TraumaManager.get(p);
        if (d.diedInside) {
            d.diedInside = false;
            TraumaManager.atLeast(p, 5);
            VoidTrigger.fire(p, VoidTrigger.HUM_FOLLOWS);
        }
        TraumaManager.sync(p);
    }

    @SubscribeEvent
    public static void death(LivingDeathEvent e) {
        LivingEntity dead = e.getEntity();
        if (!(dead.level() instanceof ServerLevel level)) return;
        // Killed at the party, by the party: you're the cake now.
        if (dead instanceof ServerPlayer p && (e.getSource().is(ModDamageTypes.PARTY) || e.getSource().is(ModDamageTypes.CAKED))) {
            CakeCurse.leaveCake(p);
        }
        if (dead instanceof ServerPlayer p && BackroomsLevel.isBackrooms(level)) {
            TraumaManager.get(p).diedInside = true;
            NoclipManager.clear(p);
            GrabManager.clear(p);
        }
        // Witnessing a death. Players, and the villagers who looked like people.
        if (!(dead instanceof Player) && !(dead instanceof Villager)) return;
        for (ServerPlayer w : level.players()) {
            if (w == dead || w.distanceToSqr(dead) > 32 * 32 || !w.hasLineOfSight(dead)) continue;
            TraumaData d = TraumaManager.get(w);
            if (level.getGameTime() < d.witnessCooldownUntil) continue;
            d.witnessCooldownUntil = level.getGameTime() + 6000;
            TraumaManager.add(w, 1);
        }
    }

    @SubscribeEvent
    public static void incomingDamage(LivingIncomingDamageEvent e) {
        if (e.getEntity() instanceof Player p && NoclipManager.active(p)) e.setCanceled(true);
    }

    /** Wherever they've been, nothing grows back around them. */
    @SubscribeEvent
    public static void spawnCheck(MobSpawnEvent.PositionCheck e) {
        if (!VoidConfig.COMMON.overworldBleed.get()) return;
        EntitySpawnReason type = e.getSpawnType();
        if (type != EntitySpawnReason.NATURAL && type != EntitySpawnReason.CHUNK_GENERATION && type != EntitySpawnReason.PATROL) return;
        ServerLevel level = e.getLevel().getLevel();
        if (level.dimension() != Level.OVERWORLD) return;
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(e.getX(), e.getY(), e.getZ()) < 128 * 128 && TraumaManager.get(p).bled) {
                e.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
                return;
            }
        }
    }

    @SubscribeEvent
    public static void place(BlockEvent.EntityPlaceEvent e) {
        if (!VoidConfig.COMMON.suppressLightSources.get()) return;
        if (!(e.getLevel() instanceof Level level) || !BackroomsLevel.isBackrooms(level)) return;
        BlockState s = e.getPlacedBlock();
        if (s.getLightEmission() > 0 && !BuiltInRegistries.BLOCK.getKey(s.getBlock()).getNamespace().equals(VoidClip.MODID)) {
            e.setCanceled(true);
            level.playSound(null, e.getPos(), ModSounds.FIZZLE.get(), SoundSource.BLOCKS, 0.8f, 1f);
        }
    }

    @SubscribeEvent
    public static void breakSpeed(PlayerEvent.BreakSpeed e) {
        if (!VoidConfig.COMMON.unbreakableWalls.get() || e.getEntity().isCreative()) return;
        if (!BackroomsLevel.isBackrooms(e.getEntity().level())) return;
        if (BuiltInRegistries.BLOCK.getKey(e.getState().getBlock()).getNamespace().equals(VoidClip.MODID)) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent e) {
        VoidClipCommand.register(e.getDispatcher());
    }
}
