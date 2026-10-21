package com.voidclip.noclip;

import com.voidclip.VoidClip;
import com.voidclip.advancement.VoidTrigger;
import com.voidclip.data.TraumaData;
import com.voidclip.data.TraumaManager;
import com.voidclip.entity.Director;
import com.voidclip.level.BackroomsLevel;
import com.voidclip.registry.ModSounds;
import com.voidclip.world.LevelGenerators;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

public final class BackroomsTeleporter {
    private BackroomsTeleporter() {}

    public static void sendTo(ServerPlayer player, BackroomsLevel level) {
        ServerLevel backrooms = player.server.getLevel(BackroomsLevel.DIMENSION);
        if (backrooms == null) {
            VoidClip.LOGGER.error("The backrooms dimension is missing; is the datapack intact?");
            return;
        }
        RandomSource r = player.getRandom();
        int x = level.bandCenter() + r.nextInt(BackroomsLevel.BAND / 2) - BackroomsLevel.BAND / 4;
        int z = r.nextInt(400_000) - 200_000;
        if (level == BackroomsLevel.LEVEL_END) {
            // One 5-wide corridor every 64 blocks of solid concrete: land in it, not in the wall.
            z = Math.floorDiv(z, 64) * 64 + 3;
        }
        BlockPos spot = findSpot(backrooms, x, z);
        player.teleportTo(backrooms, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, r.nextFloat() * 360f, 0f);
        arrived(player, level);
    }

    public static void arrived(ServerPlayer player, BackroomsLevel level) {
        Director.arrived(player);
        TraumaData d = TraumaManager.get(player);
        d.bled = true;
        d.depth = Math.max(d.depth, level.chainIndex());
        TraumaManager.sync(player);
        VoidTrigger.fire(player, VoidTrigger.ENTERED);
        if (level == BackroomsLevel.LEVEL_324) VoidTrigger.fire(player, VoidTrigger.NOTHING);
    }

    public static BlockPos findSpot(ServerLevel level, int x, int z) {
        for (int radius = 0; radius <= 24; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    for (int dy = 1; dy <= 3; dy++) {
                        BlockPos p = new BlockPos(x + dx, LevelGenerators.FLOOR + dy, z + dz);
                        if (standable(level, p)) return p;
                    }
                }
            }
        }
        BlockPos p = new BlockPos(x, LevelGenerators.FLOOR + 1, z);
        level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(p.above(), Blocks.AIR.defaultBlockState());
        return p;
    }

    public static boolean standable(ServerLevel level, BlockPos p) {
        BlockState below = level.getBlockState(p.below());
        return below.isFaceSturdy(level, p.below(), Direction.UP)
                && clear(level, p) && clear(level, p.above());
    }

    private static boolean clear(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return s.getCollisionShape(level, p).isEmpty() && s.getFluidState().isEmpty();
    }

    /** The door with the sign. */
    public static void useExit(ServerPlayer player) {
        if (!BackroomsLevel.isBackrooms(player.level())) return;
        player.level().playSound(null, player.blockPosition(), ModSounds.EXIT_DOOR.get(), SoundSource.BLOCKS, 1f, 1f);
        BackroomsLevel here = BackroomsLevel.at(player.getX());
        if (here == BackroomsLevel.LEVEL_3999 && player.getRandom().nextInt(5) != 0) {
            sendTo(player, BackroomsLevel.LEVEL_3999);
            return;
        }
        ServerLevel overworld = player.server.overworld();
        BlockPos spawn = overworld.getSharedSpawnPos();
        int y = overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn.getX(), spawn.getZ());
        player.teleportTo(overworld, spawn.getX() + 0.5, y, spawn.getZ() + 0.5, player.getYRot(), 0f);
        // No clean escape. There is always a cost.
        player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200, 0, false, false));
        TraumaManager.add(player, 1);
    }

    public static void useHubDoor(ServerPlayer player, BackroomsLevel target) {
        player.level().playSound(null, player.blockPosition(), ModSounds.EXIT_DOOR.get(), SoundSource.BLOCKS, 0.8f, 0.7f);
        sendTo(player, target);
    }
}
