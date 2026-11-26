package com.voidclip.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.voidclip.level.BackroomsLevel;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

import java.util.List;
import java.util.stream.Stream;

/** Biome per level band, listed in {@link BackroomsLevel} order. */
public class BackroomsBiomeSource extends BiomeSource {
    public static final MapCodec<BackroomsBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Biome.CODEC.listOf().fieldOf("biomes").forGetter(s -> s.biomes)
    ).apply(i, i.stable(BackroomsBiomeSource::new)));

    private final List<Holder<Biome>> biomes;

    public BackroomsBiomeSource(List<Holder<Biome>> biomes) {
        this.biomes = biomes;
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return biomes.stream();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int qx, int qy, int qz, Climate.Sampler sampler) {
        int idx = BackroomsLevel.at(qx << 2).ordinal();
        return biomes.get(Math.min(idx, biomes.size() - 1));
    }
}
