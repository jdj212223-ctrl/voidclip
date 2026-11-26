package com.voidclip.registry;

import com.mojang.serialization.MapCodec;
import com.voidclip.VoidClip;
import com.voidclip.world.BackroomsBiomeSource;
import com.voidclip.world.BackroomsChunkGenerator;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModWorldgen {
    public static final DeferredRegister<MapCodec<? extends ChunkGenerator>> CHUNK_GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, VoidClip.MODID);
    public static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, VoidClip.MODID);

    static {
        CHUNK_GENERATORS.register("backrooms", () -> BackroomsChunkGenerator.CODEC);
        BIOME_SOURCES.register("backrooms", () -> BackroomsBiomeSource.CODEC);
    }

    private ModWorldgen() {}
}
