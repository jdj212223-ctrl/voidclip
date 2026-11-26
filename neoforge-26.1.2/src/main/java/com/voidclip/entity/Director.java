package com.voidclip.entity;

import com.voidclip.VoidConfig;
import com.voidclip.level.BackroomsLevel;
import com.voidclip.registry.ModEntities;
import com.voidclip.world.LevelGenerators;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.LightLayer;

import javax.annotation.Nullable;
import java.util.function.Supplier;

/** Puts one level's inhabitant somewhere near you, a little out of sight. */
public final class Director {
    /** Nothing spawns near you for this long after you arrive somewhere. Let them stand up first. */
    private static final int GRACE_TICKS = 20 * 60;
    private static final java.util.Map<java.util.UUID, Long> ARRIVED = new java.util.concurrent.ConcurrentHashMap<>();

    private Director() {}

    public static void arrived(ServerPlayer player) {
        ARRIVED.put(player.getUUID(), player.level().getGameTime());
    }

    private record Rule(Supplier<? extends EntityType<?>> type, double chance, int cap, int min, int max, int group,
                        boolean water, boolean dark) {}

    @Nullable
    private static Rule rule(BackroomsLevel level) {
        return switch (level) {
            case LEVEL_0 -> new Rule(ModEntities.BACTERIA, 0.12, 1, 24, 44, 1, false, false);
            case LEVEL_1 -> new Rule(ModEntities.SMILER, 0.15, 3, 16, 36, 1, false, true);
            case LEVEL_2 -> new Rule(ModEntities.CRAWLER, 0.08, 1, 24, 40, 1, false, false);
            case LEVEL_3 -> new Rule(ModEntities.SKIN_STEALER, 0.06, 1, 20, 36, 1, false, false);
            case LEVEL_4 -> new Rule(ModEntities.DULLER, 0.08, 2, 24, 44, 1, false, false);
            case LEVEL_5 -> new Rule(ModEntities.HOUND, 0.08, 2, 24, 44, 1, false, false);
            case LEVEL_6 -> new Rule(ModEntities.DEATHMOTH, 0.12, 8, 14, 30, 4, false, false);
            case LEVEL_7 -> new Rule(ModEntities.VOID_PHANTOM, 0.05, 1, 30, 48, 1, false, false);
            case LEVEL_8 -> new Rule(ModEntities.FACELING, 0.2, 3, 12, 26, 1, false, false);
            case LEVEL_9 -> new Rule(ModEntities.THING_ON_NINE, 0.3, 1, 14, 20, 1, false, false);
            case LEVEL_37 -> new Rule(ModEntities.POOL_CREATURE, 0.12, 2, 8, 30, 1, true, false);
            case LEVEL_94 -> new Rule(ModEntities.CLOWN, 0.05, 1, 40, 60, 1, false, false);
            case LEVEL_188 -> new Rule(ModEntities.LIBRARIAN, 0.08, 2, 20, 40, 1, false, false);
            case LEVEL_3999 -> new Rule(ModEntities.REDACTED, 0.5, 1, 6, 10, 1, false, false);
            case LEVEL_0_2 -> new Rule(ModEntities.BACTERIA, 0.16, 1, 22, 40, 1, false, false);
            // Someone knocks. It sounds like them. It looks like them.
            case LEVEL_13 -> new Rule(ModEntities.SKIN_STEALER, 0.07, 1, 18, 34, 1, false, false);
            case LEVEL_14 -> new Rule(ModEntities.DULLER, 0.08, 2, 24, 44, 1, false, false);
            case LEVEL_18 -> new Rule(ModEntities.SMILER, 0.12, 2, 18, 36, 1, false, true);
            case LEVEL_19 -> new Rule(ModEntities.CRAWLER, 0.08, 1, 20, 36, 1, false, false);
            case LEVEL_20 -> new Rule(ModEntities.HOUND, 0.07, 2, 28, 48, 1, false, false);
            case LEVEL_52 -> new Rule(ModEntities.LIBRARIAN, 0.07, 1, 22, 40, 1, false, false);
            case LEVEL_64 -> new Rule(ModEntities.DEATHMOTH, 0.08, 6, 18, 34, 3, false, false);
            // One more person waiting. They don't look up.
            case LEVEL_283 -> new Rule(ModEntities.FACELING, 0.15, 2, 10, 24, 1, false, false);
            // They were waiting for you. =)
            case LEVEL_FUN -> new Rule(ModEntities.PARTYGOER, 0.2, 4, 14, 30, 1, false, false);
            // Placed around the map. Nobody placed them.
            case LEVEL_BRICK -> new Rule(ModEntities.NOOB, 0.45, 10, 14, 44, 1, false, false);
            // 2.4. Someone else doing their laundry. You know them.
            case LEVEL_15 -> new Rule(ModEntities.SKIN_STEALER, 0.07, 1, 18, 34, 1, false, false);
            // A friend's voice, a few flights up. It's coming down.
            case LEVEL_22 -> new Rule(ModEntities.SKIN_STEALER, 0.09, 1, 14, 28, 1, false, false);
            case LEVEL_26 -> new Rule(ModEntities.POOL_CREATURE, 0.1, 2, 10, 26, 1, true, false);
            case LEVEL_33 -> new Rule(ModEntities.FACELING, 0.12, 2, 14, 30, 1, false, false);
            // Every seat faces the screen. Some of the faces in them turn round.
            case LEVEL_40 -> new Rule(ModEntities.SMILER, 0.14, 3, 14, 34, 1, false, true);
            case LEVEL_55 -> new Rule(ModEntities.HOUND, 0.08, 2, 20, 40, 1, false, false);
            default -> null; // 324 has nothing. That's the point. 21 has the announcements.
        };
    }

    public static void tick(ServerPlayer player) {
        if (player.tickCount % 80 != 0 || player.isSpectator() || player.isCreative()) return;
        if (!(player.level() instanceof ServerLevel level) || !BackroomsLevel.isBackrooms(level)) return;
        Long arrivedAt = ARRIVED.get(player.getUUID());
        if (arrivedAt != null && level.getGameTime() - arrivedAt < GRACE_TICKS) return;
        Rule rule = rule(BackroomsLevel.at(player.getX()));
        RandomSource r = player.getRandom();
        if (rule == null || r.nextDouble() > rule.chance * VoidConfig.COMMON.entitySpawnMultiplier.get()) return;
        EntityType<?> type = rule.type.get();
        int count = level.getEntities(type, player.getBoundingBox().inflate(96), e -> true).size();
        if (count >= rule.cap) return;

        BlockPos spot = findSpot(level, player, rule, r);
        if (spot == null) return;
        int n = Math.min(rule.group, rule.cap - count);
        for (int i = 0; i < n; i++) {
            Entity e = type.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
            if (e == null) return;
            e.snapTo(spot.getX() + 0.5 + (i == 0 ? 0 : r.nextDouble() - 0.5), spot.getY() + (rule.water ? 0.1 : 0),
                    spot.getZ() + 0.5 + (i == 0 ? 0 : r.nextDouble() - 0.5), r.nextFloat() * 360f, 0f);
            level.addFreshEntity(e);
        }
    }

    @Nullable
    private static BlockPos findSpot(ServerLevel level, ServerPlayer player, Rule rule, RandomSource r) {
        for (int attempt = 0; attempt < 16; attempt++) {
            double a = r.nextDouble() * Math.PI * 2;
            double d = rule.min + r.nextDouble() * (rule.max - rule.min);
            int x = (int) Math.floor(player.getX() + Math.cos(a) * d);
            int z = (int) Math.floor(player.getZ() + Math.sin(a) * d);
            if (!level.hasChunk(x >> 4, z >> 4)) continue;
            if (rule.water) {
                BlockPos p = new BlockPos(x, LevelGenerators.FLOOR, z);
                if (level.getFluidState(p).is(FluidTags.WATER)) return p;
                continue;
            }
            for (int dy = 1; dy <= 2; dy++) {
                BlockPos p = new BlockPos(x, LevelGenerators.FLOOR + dy, z);
                if (!level.getBlockState(p.below()).isSolid()) continue;
                if (!level.getBlockState(p).isAir() || !level.getBlockState(p.above()).isAir()) continue;
                if (rule.dark && level.getBrightness(LightLayer.BLOCK, p) > 5) continue;
                return p;
            }
        }
        return null;
    }
}
