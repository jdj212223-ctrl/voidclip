package com.voidclip.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** Persistent per-player state. Saved to player NBT; copied across death. */
public class TraumaData {
    public static final int MAX_STACKS = 8;

    public static final Codec<TraumaData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.optionalFieldOf("stacks", 0).forGetter(d -> d.stacks),
            Codec.BOOL.optionalFieldOf("bled", false).forGetter(d -> d.bled),
            Codec.INT.optionalFieldOf("depth", -1).forGetter(d -> d.depth),
            Codec.LONG.optionalFieldOf("backrooms_ticks", 0L).forGetter(d -> d.backroomsTicks),
            Codec.LONG.optionalFieldOf("stay_stacked_at", 0L).forGetter(d -> d.stayStackedAt),
            Codec.BOOL.optionalFieldOf("died_inside", false).forGetter(d -> d.diedInside),
            Codec.LONG.optionalFieldOf("witness_cooldown", 0L).forGetter(d -> d.witnessCooldownUntil)
    ).apply(i, TraumaData::new));

    public int stacks;
    /** Has been inside. The overworld knows. */
    public boolean bled;
    /** Deepest chain index reached. */
    public int depth;
    public long backroomsTicks;
    public long stayStackedAt;
    public boolean diedInside;
    public long witnessCooldownUntil;

    public TraumaData() {
        this(0, false, -1, 0L, 0L, false, 0L);
    }

    public TraumaData(int stacks, boolean bled, int depth, long backroomsTicks, long stayStackedAt, boolean diedInside, long witnessCooldownUntil) {
        this.stacks = stacks;
        this.bled = bled;
        this.depth = depth;
        this.backroomsTicks = backroomsTicks;
        this.stayStackedAt = stayStackedAt;
        this.diedInside = diedInside;
        this.witnessCooldownUntil = witnessCooldownUntil;
    }
}
