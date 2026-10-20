package com.voidclip.test;

import com.voidclip.VoidClip;
import com.voidclip.level.BackroomsLevel;
import com.voidclip.world.BackroomsChunkGenerator;
import com.voidclip.world.LevelGenerators;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.dimension.LevelStem;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Run with ./gradlew runGameTestServer. The GameTest server builds its own fixed set of dimensions,
 * so this checks the datapack dimension parsed, then drives the generator directly into proto-chunks.
 */
@GameTestHolder(VoidClip.MODID)
@PrefixGameTestTemplate(false)
public class BackroomsGameTests {
    private static final LevelHeightAccessor HEIGHT = new LevelHeightAccessor() {
        @Override public int getHeight() { return 256; }
        @Override public int getMinBuildHeight() { return 0; }
    };

    @GameTest(template = "empty", timeoutTicks = 2400)
    public static void everyLevelGenerates(GameTestHelper helper) {
        var access = helper.getLevel().getServer().registryAccess();
        ResourceLocation file = VoidClip.id("dimension/the_backrooms.json");
        LevelStem stem;
        try (var reader = helper.getLevel().getServer().getResourceManager().getResourceOrThrow(file).openAsReader()) {
            JsonElement json = JsonParser.parseReader(reader);
            stem = LevelStem.CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, access), json).getOrThrow();
        } catch (Exception e) {
            throw new IllegalStateException("the_backrooms dimension json does not decode: " + e.getMessage(), e);
        }
        if (!stem.type().is(BackroomsLevel.DIMENSION_TYPE)) throw new IllegalStateException("wrong dimension type");
        if (!(stem.generator() instanceof BackroomsChunkGenerator)) throw new IllegalStateException("wrong generator: " + stem.generator());
        Registry<Biome> biomes = access.registryOrThrow(Registries.BIOME);

        for (BackroomsLevel level : BackroomsLevel.values()) {
            int open = 0, columns = 0;
            int cx0 = level.bandCenter() >> 4;
            for (int cx = cx0 - 2; cx <= cx0 + 2; cx++) {
                for (int cz = 60; cz <= 64; cz++) {
                    ProtoChunk chunk = new ProtoChunk(new ChunkPos(cx, cz), UpgradeData.EMPTY, HEIGHT, biomes, null);
                    LevelGenerators.generate(chunk, 1234567L);
                    for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                        int wx = (cx << 4) + x, wz = (cz << 4) + z;
                        columns++;
                        if (chunk.getBlockState(new BlockPos(wx, 0, wz)).isAir()) {
                            throw new IllegalStateException(level.displayName() + ": no substrate at " + wx + "," + wz);
                        }
                        boolean floor = !chunk.getBlockState(new BlockPos(wx, LevelGenerators.FLOOR, wz)).isAir();
                        boolean air1 = chunk.getBlockState(new BlockPos(wx, LevelGenerators.FLOOR + 1, wz)).isAir();
                        boolean air2 = chunk.getBlockState(new BlockPos(wx, LevelGenerators.FLOOR + 2, wz)).isAir();
                        if (floor && air1 && air2) open++;
                    }
                }
            }
            double frac = open / (double) columns;
            VoidClip.LOGGER.info("[gametest] {}: {}% of floor walkable", level.displayName(), Math.round(frac * 100));
            if (frac < 0.05) throw new IllegalStateException(level.displayName() + ": only " + open + "/" + columns + " walkable columns");
        }
        helper.succeed();
    }
}
