package com.voidclip.level;

import com.voidclip.VoidClip;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Every level lives in its own 2^20-block band along the X axis of the single backrooms dimension
 * ({@link #band()}), so position alone tells you where you are.
 */
public enum BackroomsLevel {
    LEVEL_0("0", 5, 0xB8A659, 46f, 0.32f,
            EchoProfile.reverb(2.4f, 0.55f, 0.6f, 1.6f).shape(0.8f, 0.9f, 0.6f).delays(0.025f, 0.035f).muffle(0.82f)
                    .taps(new int[]{9}, new float[]{0.26f}).voice(0.35f, 0.35f).build()),
    LEVEL_1("1", 14, 0x4A4C4E, 40f, 0.26f,
            EchoProfile.reverb(7.5f, 0.95f, 0.9f, 2.4f).shape(0.35f, 0.55f, 1.4f).delays(0.05f, 0.08f).echo(0.25f, 0.4f)
                    .taps(new int[]{15, 31}, new float[]{0.3f, 0.15f}).voice(0.75f, 0.45f).build()),
    LEVEL_2("2", 4, 0x2E2A26, 26f, 0.22f,
            EchoProfile.reverb(1.1f, 0.9f, 2.4f, 1.0f).shape(1f, 0.4f, 1.2f).delays(0.006f, 0.012f).echo(0.09f, 0.7f)
                    .taps(new int[]{3, 5}, new float[]{0.35f, 0.2f}).voice(0.12f, 0.5f).build()),
    LEVEL_3("3", 5, 0x1F1F22, 22f, 0.36f,
            EchoProfile.reverb(3.5f, 0.85f, 1.1f, 1.8f).shape(0.5f, 0.6f, 1.1f).delays(0.03f, 0.05f)
                    .taps(new int[]{10}, new float[]{0.25f}).voice(0.45f, 0.4f).build()),
    LEVEL_4("4", 5, 0x8E8F86, 40f, 0.24f,
            EchoProfile.reverb(1.4f, 0.4f, 0.4f, 1.0f).shape(0.9f, 1f, 0.5f).muffle(0.75f)
                    .taps(new int[]{6}, new float[]{0.18f}).voice(0.3f, 0.3f).build()),
    LEVEL_5("5", 6, 0x5A3A30, 34f, 0.2f,
            EchoProfile.reverb(1.8f, 0.35f, 0.5f, 1.1f).shape(0.9f, 1f, 0.5f).muffle(0.7f)
                    .taps(new int[]{8, 17}, new float[]{0.2f, 0.08f}).voice(0.5f, 0.3f).build()),
    LEVEL_6("6", 4, 0x070707, 14f, 0.18f,
            EchoProfile.reverb(4.5f, 0.5f, 0.8f, 2f).delays(0.04f, 0.06f).mod(0.4f).muffle(0.6f).wrong(0.04f)
                    .taps(new int[]{12}, new float[]{0.3f}).voice(0.6f, 0.4f).build()),
    LEVEL_7("7", 4, 0x030303, 10f, 0.16f,
            EchoProfile.reverb(6f, 0.45f, 0.9f, 2.2f).delays(0.05f, 0.08f).mod(0.6f).muffle(0.55f).wrong(0.06f)
                    .taps(new int[]{14, 29}, new float[]{0.3f, 0.12f}).voice(0.7f, 0.45f).build()),
    LEVEL_8("8", 3, 0x0A0908, 12f, 0.12f,
            EchoProfile.reverb(3f, 0.6f, 1.5f, 1.5f).delays(0.01f, 0.03f).mod(0.5f).wrong(0.06f).mirror()
                    .taps(new int[]{7, 15}, new float[]{0.3f, 0.15f}).voice(0.4f, 0.5f).build()),
    LEVEL_9("9", 5, 0x000000, 7f, 0.1f,
            EchoProfile.reverb(8f, 0.3f, 1f, 2.6f).delays(0.06f, 0.1f).mod(0.8f).muffle(0.5f).wrong(0.08f).mirror()
                    .taps(new int[]{10, 22}, new float[]{0.35f, 0.15f}).voice(0.8f, 0.5f).build()),
    LEVEL_10("10", 28, 0x05060A, 48f, 0.08f,
            EchoProfile.reverb(3f, 0.6f, 0.3f, 1.2f).delays(0.08f, 0.1f).wrong(0.02f)
                    .taps(new int[]{20}, new float[]{0.2f}).voice(1.0f, 0.3f).build()),
    LEVEL_11("11", 40, 0x3B3D40, 56f, 0.2f,
            EchoProfile.reverb(9f, 0.8f, 0.6f, 2.4f).delays(0.1f, 0.1f).shape(0.6f, 0.8f, 1.2f)
                    .taps(new int[]{24, 48}, new float[]{0.25f, 0.12f}).voice(1.2f, 0.4f).build()),
    LEVEL_37("37", 7, 0xD8CE8E, 52f, 0.22f,
            EchoProfile.reverb(5f, 1f, 1.4f, 2.2f).shape(0.7f, 0.8f, 1.6f).delays(0.02f, 0.04f).echo(0.15f, 0.3f)
                    .taps(new int[]{12}, new float[]{0.3f}).voice(0.6f, 0.45f).build()),
    LEVEL_94("94", 36, 0x0E0807, 30f, 0.06f,
            EchoProfile.reverb(6f, 0.6f, 0.5f, 2f).delays(0.06f, 0.09f).mod(0.4f).wrong(0.03f)
                    .taps(new int[]{18}, new float[]{0.25f}).voice(0.9f, 0.4f).build()),
    LEVEL_188("188", 12, 0x2B2015, 36f, 0.14f,
            EchoProfile.reverb(2f, 0.3f, 0.3f, 1.2f).muffle(0.7f)
                    .taps(new int[]{14}, new float[]{0.15f}).voice(0.5f, 0.3f).build()),
    LEVEL_324("324", 64, 0xE6E2C6, 96f, 0.1f,
            EchoProfile.reverb(20f, 0.8f, 0.3f, 3f).shape(1f, 1f, 1.6f).delays(0.3f, 0.1f).gain(0.6f).mirror()
                    .taps(new int[]{64, 128}, new float[]{0.45f, 0.18f}).voice(3.0f, 0.3f).build()),
    LEVEL_999("999", 6, 0x020A04, 20f, 0.2f,
            EchoProfile.reverb(2.5f, 0.7f, 0.8f, 1.4f).wrong(0.05f)
                    .taps(new int[]{7}, new float[]{0.2f}).voice(0.4f, 0.4f).build()),
    LEVEL_3999("3999", 5, 0xB8A659, 46f, 0f, null),
    LEVEL_END("!", 5, 0x1A0000, 30f, 0.3f,
            EchoProfile.reverb(3f, 0.8f, 1f, 1.8f).wrong(0.1f).mirror()
                    .taps(new int[]{6, 12}, new float[]{0.3f, 0.2f}).voice(0.3f, 0.6f).build()),
    HUB("hub", 8, 0x6B6658, 48f, 0.24f,
            EchoProfile.reverb(3.2f, 0.7f, 0.7f, 1.6f)
                    .taps(new int[]{10}, new float[]{0.2f}).voice(0.5f, 0.35f).build()),

    // 2.0. Appended so the levels above keep their bands; these live on negative X, one band each.
    LEVEL_0_2("0.2", 4, 0x5E5228, 28f, 0.3f,
            EchoProfile.reverb(2.0f, 0.4f, 0.7f, 1.4f).shape(0.9f, 0.9f, 0.5f).delays(0.02f, 0.03f).muffle(0.7f).wrong(0.03f)
                    .taps(new int[]{8}, new float[]{0.24f}).voice(0.3f, 0.4f).build()),
    LEVEL_13("13", 5, 0x5C5440, 34f, 0.22f,
            EchoProfile.reverb(1.6f, 0.45f, 0.6f, 1.2f).shape(0.9f, 1f, 0.6f).delays(0.01f, 0.02f).muffle(0.78f)
                    .taps(new int[]{11, 23}, new float[]{0.2f, 0.08f}).voice(0.45f, 0.3f).build()),
    LEVEL_14("14", 5, 0x9AA89A, 38f, 0.3f,
            EchoProfile.reverb(3.4f, 0.9f, 1.2f, 1.7f).shape(0.6f, 0.7f, 1.2f).delays(0.02f, 0.04f)
                    .taps(new int[]{10}, new float[]{0.28f}).voice(0.5f, 0.4f).build()),
    LEVEL_18("18", 13, 0x2A2638, 30f, 0.1f,
            EchoProfile.reverb(2.6f, 0.5f, 0.6f, 1.4f).shape(0.8f, 0.9f, 0.7f).delays(0.03f, 0.05f).muffle(0.8f).wrong(0.04f)
                    .taps(new int[]{12}, new float[]{0.22f}).voice(0.6f, 0.4f).build()),
    LEVEL_19("19", 7, 0x231A12, 22f, 0.04f,
            EchoProfile.reverb(1.2f, 0.35f, 0.4f, 0.9f).shape(1f, 1f, 0.5f).delays(0.01f, 0.02f).muffle(0.7f)
                    .taps(new int[]{7}, new float[]{0.14f}).voice(0.25f, 0.25f).build()),
    LEVEL_20("20", 4, 0x2E2516, 40f, 0.16f,
            EchoProfile.reverb(4.8f, 0.6f, 1.3f, 2.0f).shape(0.5f, 0.5f, 1.0f).delays(0.03f, 0.06f).echo(0.2f, 0.3f)
                    .taps(new int[]{16, 33}, new float[]{0.3f, 0.12f}).voice(0.8f, 0.45f).build()),
    LEVEL_21("21", 10, 0x0C1018, 60f, 0.18f,
            EchoProfile.reverb(6.5f, 0.7f, 0.6f, 2.2f).shape(0.7f, 0.9f, 1.1f).delays(0.06f, 0.08f)
                    .taps(new int[]{22, 45}, new float[]{0.25f, 0.1f}).voice(1.1f, 0.4f).build()),
    LEVEL_52("52", 5, 0x8C8670, 44f, 0.26f,
            EchoProfile.reverb(2.8f, 0.85f, 1.3f, 1.5f).shape(0.6f, 0.6f, 1.2f).delays(0.015f, 0.03f).echo(0.12f, 0.35f)
                    .taps(new int[]{9, 19}, new float[]{0.3f, 0.12f}).voice(0.5f, 0.4f).build()),
    LEVEL_64("64", 12, 0x5E564A, 64f, 0.12f,
            EchoProfile.reverb(7.5f, 0.75f, 0.8f, 2.4f).shape(0.6f, 0.8f, 1.3f).delays(0.08f, 0.1f)
                    .taps(new int[]{26, 52}, new float[]{0.3f, 0.14f}).voice(1.4f, 0.45f).build()),
    LEVEL_283("283", 4, 0x77735F, 36f, 0.34f,
            EchoProfile.reverb(0.9f, 0.4f, 0.3f, 0.7f).shape(1f, 1f, 0.5f).muffle(0.85f)
                    .taps(new int[]{5}, new float[]{0.1f}).voice(0.15f, 0.2f).build()),
    // Not in the chain. You don't go down into it; it happens to you, from Level 0, or through one hub door.
    LEVEL_FUN("fun", 5, 0xF2D6E4, 44f, 0.3f,
            EchoProfile.reverb(1.8f, 0.7f, 0.9f, 1.3f).shape(0.8f, 0.8f, 0.9f).delays(0.015f, 0.025f).muffle(0.9f)
                    .taps(new int[]{8}, new float[]{0.22f}).voice(0.35f, 0.35f).build()),
    // 2.1. Off the chain too. A brick game nobody has joined in years: sunny, flat, plastic, deserted.
    LEVEL_BRICK("brick", 48, 0x9CC8EE, 140f, 0.06f,
            EchoProfile.reverb(0.9f, 0.9f, 0.2f, 0.5f).shape(0.3f, 0.4f, 1.2f).delays(0.12f, 0.1f).gain(0.3f)
                    .taps(new int[]{30}, new float[]{0.12f}).voice(1.5f, 0.2f).build()),

    // 2.4. Appended again: bands -13 to -18.
    // A laundromat that goes on for miles. Every machine is running. None of them has anything in it.
    LEVEL_15("15", 5, 0x8A8C84, 40f, 0.3f,
            EchoProfile.reverb(2.2f, 0.8f, 1.0f, 1.4f).shape(0.7f, 0.7f, 1.1f).delays(0.02f, 0.03f)
                    .taps(new int[]{9}, new float[]{0.25f}).voice(0.4f, 0.4f).build()),
    // Stairwells. Up is the only way, and up has no top.
    LEVEL_22("22", 40, 0x3A3E36, 30f, 0.12f,
            EchoProfile.reverb(5.5f, 0.9f, 1.2f, 2.2f).shape(0.4f, 0.5f, 1.4f).delays(0.04f, 0.07f).echo(0.2f, 0.45f)
                    .taps(new int[]{14, 29}, new float[]{0.35f, 0.15f}).voice(0.9f, 0.5f).build()),
    // The offices again, under a hand of water. The ceiling has been dripping for years.
    LEVEL_26("26", 5, 0x2A3438, 24f, 0.2f,
            EchoProfile.reverb(2.4f, 0.6f, 0.8f, 1.5f).delays(0.02f, 0.03f).muffle(0.7f).wrong(0.02f)
                    .taps(new int[]{8}, new float[]{0.2f}).voice(0.4f, 0.35f).build()),
    // A server farm, all fans and green lights, serving nobody.
    LEVEL_33("33", 6, 0x0A1420, 28f, 0.1f,
            EchoProfile.reverb(1.4f, 0.5f, 0.5f, 1.0f).shape(0.9f, 1f, 0.6f).muffle(0.8f)
                    .taps(new int[]{7}, new float[]{0.15f}).voice(0.3f, 0.3f).build()),
    // A cinema between showings. The screen is lit. Nothing is on it. Every seat is facing it.
    LEVEL_40("40", 18, 0x120406, 34f, 0.04f,
            EchoProfile.reverb(3.8f, 0.5f, 0.4f, 1.8f).shape(0.8f, 0.9f, 0.8f).delays(0.05f, 0.07f)
                    .taps(new int[]{20}, new float[]{0.22f}).voice(0.8f, 0.35f).build()),
    // Service tunnels, barely tall enough. Your own footsteps come back to you from both ends.
    LEVEL_55("55", 3, 0x16140F, 18f, 0.08f,
            EchoProfile.reverb(3.0f, 0.9f, 1.6f, 1.6f).shape(1f, 0.4f, 1.3f).delays(0.008f, 0.015f).echo(0.12f, 0.6f)
                    .taps(new int[]{4, 9}, new float[]{0.35f, 0.2f}).voice(0.25f, 0.55f).build());

    public static final int BAND = 1 << 20;
    public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, VoidClip.id("the_backrooms"));
    public static final ResourceKey<DimensionType> DIMENSION_TYPE = ResourceKey.create(Registries.DIMENSION_TYPE, VoidClip.id("the_backrooms"));

    /** The order noclipping takes you. Never back up. Level ! is always last. */
    public static final List<BackroomsLevel> CHAIN = List.of(
            LEVEL_0, LEVEL_0_2, LEVEL_1, LEVEL_2, LEVEL_3, LEVEL_4, LEVEL_5, LEVEL_6, LEVEL_7, LEVEL_8, LEVEL_9, LEVEL_10,
            LEVEL_11, LEVEL_13, LEVEL_14, LEVEL_15, LEVEL_18, LEVEL_19, LEVEL_20, LEVEL_21, LEVEL_22, LEVEL_26, LEVEL_33,
            LEVEL_37, LEVEL_40, LEVEL_52, LEVEL_55, LEVEL_64, LEVEL_94, LEVEL_188, LEVEL_283, LEVEL_324, LEVEL_999,
            LEVEL_3999, LEVEL_END);
    /** What the hub's doors open onto, in wall order: the chain, then the party. */
    public static final List<BackroomsLevel> HUB_DOORS = java.util.stream.Stream.concat(CHAIN.stream(),
            java.util.stream.Stream.of(LEVEL_FUN, LEVEL_BRICK)).toList();
    /** Ordinals up to and including HUB own bands 0..HUB; anything later owns bands -1, -2, ... */
    private static final BackroomsLevel[] VALUES = values();

    private final String id;
    private final int height;
    private final int fogColor;
    private final float fogFar;
    private final float humVolume;
    @Nullable
    private final EchoProfile echo;

    BackroomsLevel(String id, int height, int fogColor, float fogFar, float humVolume, @Nullable EchoProfile echo) {
        this.id = id;
        this.height = height;
        this.fogColor = fogColor;
        this.fogFar = fogFar;
        this.humVolume = humVolume;
        this.echo = echo;
    }

    public String id() { return id; }
    /** Interior height between floor and ceiling. Always slightly too much. */
    public int height() { return height; }
    public int fogColor() { return fogColor; }
    public float fogFar() { return fogFar; }
    public float humVolume() { return humVolume; }
    /** Null means dry. Only one level is dry. */
    @Nullable public EchoProfile echo() { return echo; }
    public String biomeName() { return this == LEVEL_END ? "level_end" : this == HUB ? "hub" : "level_" + id.replace('.', '_'); }
    public String displayName() { return this == HUB ? "The Hub" : this == LEVEL_FUN ? "Level Fun =)"
            : this == LEVEL_BRICK ? "Level Brick" : "Level " + id; }

    /** Which 2^20-wide stripe of X this level owns. The first twenty kept their 0.1 positions. */
    public int band() { return ordinal() <= HUB.ordinal() ? ordinal() : HUB.ordinal() - ordinal(); }
    public int bandStart() { return band() * BAND; }
    public int bandCenter() { return bandStart() + BAND / 2; }

    public int chainIndex() { return CHAIN.indexOf(this); }


    public BackroomsLevel next() {
        if (this == LEVEL_FUN) return LEVEL_0_2; // the party lets you go eventually. Further down.
        if (this == LEVEL_BRICK) return LEVEL_1; // the server shuts down around you
        int i = chainIndex();
        if (i < 0) return LEVEL_0;
        return CHAIN.get(Math.min(i + 1, CHAIN.size() - 1));
    }

    public static BackroomsLevel at(double x) {
        long band = Math.floorDiv((long) Math.floor(x), (long) BAND);
        int hub = HUB.ordinal();
        if (band >= 0) return VALUES[(int) Math.min(band, hub)];
        return VALUES[(int) Math.min(hub - band, VALUES.length - 1)];
    }

    @Nullable
    public static BackroomsLevel byId(String id) {
        if (id.equalsIgnoreCase("end")) return LEVEL_END;
        for (BackroomsLevel l : values()) if (l.id.equalsIgnoreCase(id) || l.name().equalsIgnoreCase(id)) return l;
        return null;
    }

    public static boolean isBackrooms(@Nullable Level level) {
        return level != null && level.dimension() == DIMENSION;
    }
}
