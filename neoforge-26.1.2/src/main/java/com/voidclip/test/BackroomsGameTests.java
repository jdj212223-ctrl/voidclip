package com.voidclip.test;

import com.voidclip.VoidClip;
import com.voidclip.level.BackroomsLevel;
import com.voidclip.world.BackroomsChunkGenerator;
import com.voidclip.world.LevelGenerators;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.Identifier;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.dimension.LevelStem;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.state.BlockState;
import com.voidclip.block.HubDoorBlock;

import com.voidclip.entity.Bacteria;
import com.voidclip.entity.CakeCurse;
import com.voidclip.entity.Dither;
import com.voidclip.entity.GrabManager;
import com.voidclip.entity.Hatch;
import com.voidclip.entity.Noob;
import com.voidclip.entity.SkinStealer;
import com.voidclip.registry.ModAttachments;
import com.voidclip.registry.ModBlocks;
import com.voidclip.registry.ModDamageTypes;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.phys.BlockHitResult;
import com.voidclip.registry.ModEntities;
import com.voidclip.voice.PhraseBuffer;
import com.voidclip.voice.SyntheticVoice;
import com.voidclip.voice.VoiceRender;
import com.voidclip.entity.Mimicry;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.Random;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Run with ./gradlew runGameTestServer. The GameTest server builds its own fixed set of dimensions,
 * so this checks the datapack dimension parsed, then drives the generator directly into proto-chunks.
 */
public class BackroomsGameTests {
    private static final LevelHeightAccessor HEIGHT = new LevelHeightAccessor() {
        @Override public int getHeight() { return 256; }
        @Override public int getMinY() { return 0; }
    };

    public static void everyLevelGenerates(GameTestHelper helper) {
        var access = helper.getLevel().getServer().registryAccess();
        Identifier file = VoidClip.id("dimension/the_backrooms.json");
        LevelStem stem;
        try (var reader = helper.getLevel().getServer().getResourceManager().getResourceOrThrow(file).openAsReader()) {
            JsonElement json = JsonParser.parseReader(reader);
            stem = LevelStem.CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, access), json).getOrThrow();
        } catch (Exception e) {
            throw new IllegalStateException("the_backrooms dimension json does not decode: " + e.getMessage(), e);
        }
        if (!stem.type().is(BackroomsLevel.DIMENSION_TYPE)) throw fail("wrong dimension type");
        if (!(stem.generator() instanceof BackroomsChunkGenerator)) throw fail("wrong generator: " + stem.generator());
        Registry<Biome> biomes = access.lookupOrThrow(Registries.BIOME);

        // The biome list is positional: it has to follow the enum exactly, or levels get each other's fog.
        BiomeSource source = stem.generator().getBiomeSource();
        List<String> listed = source.possibleBiomes().stream().map(h -> h.unwrapKey().orElseThrow().identifier().getPath()).toList();
        List<String> wanted = Arrays.stream(BackroomsLevel.values()).map(BackroomsLevel::biomeName).toList();
        if (!listed.equals(wanted)) throw fail("biome order " + listed + " != level order " + wanted);

        for (BackroomsLevel level : BackroomsLevel.values()) {
            int open = 0, columns = 0;
            int cx0 = level.bandCenter() >> 4;
            Map<Long, ProtoChunk> chunks = new HashMap<>();
            for (int cx = cx0 - 2; cx <= cx0 + 2; cx++) {
                for (int cz = 60; cz <= 64; cz++) {
                    ProtoChunk chunk = new ProtoChunk(new ChunkPos(cx, cz), UpgradeData.EMPTY, HEIGHT, net.minecraft.world.level.chunk.PalettedContainerFactory.create(helper.getLevel().getServer().registryAccess()), null);
                    LevelGenerators.generate(chunk, 1234567L);
                    chunks.put(ChunkPos.pack(cx, cz), chunk);
                    for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                        int wx = (cx << 4) + x, wz = (cz << 4) + z;
                        columns++;
                        if (chunk.getBlockState(new BlockPos(wx, 0, wz)).isAir()) {
                            throw fail(level.displayName() + ": no substrate at " + wx + "," + wz);
                        }
                        if (standable(chunk, wx, wz)) open++;
                    }
                }
            }
            double frac = open / (double) columns;
            VoidClip.LOGGER.info("[gametest] {}: {}% of floor walkable", level.displayName(), Math.round(frac * 100));
            if (frac < 0.05) throw fail(level.displayName() + ": only " + open + "/" + columns + " walkable columns");

            // Always somewhere to stand: wherever you land, within the teleporter's search radius.
            int bx = cx0 << 4, bz = 62 << 4;
            for (int i = 0; i < 16; i++) {
                int px = bx + (i * 7) % 16, pz = LevelGenerators.landingZ(level, bz + (i * 11) % 16);
                if (!somewhereToStand(chunks, px, pz, 24)) {
                    throw fail(level.displayName() + ": nowhere to stand within 24 of " + px + "," + pz);
                }
            }
        }
        helper.succeed();
    }

    public static void bandsFitAndChainIsWhole(GameTestHelper helper) {
        Set<Integer> bands = new HashSet<>();
        for (BackroomsLevel level : BackroomsLevel.values()) {
            if (!bands.add(level.band())) throw fail(level.displayName() + " shares band " + level.band());
            if (BackroomsLevel.at(level.bandCenter()) != level || BackroomsLevel.at(level.bandStart() + 2) != level
                    || BackroomsLevel.at(level.bandStart() + BackroomsLevel.BAND - 3) != level) {
                throw fail(level.displayName() + " is not where its band says");
            }
            long far = Math.max(Math.abs((long) level.bandStart()), Math.abs((long) level.bandStart() + BackroomsLevel.BAND));
            if (far > WORLD_BORDER) throw fail(level.displayName() + " is outside the world border");
        }
        // 0.1 worlds: the original twenty never move.
        for (int i = 0; i <= BackroomsLevel.HUB.ordinal(); i++) {
            if (BackroomsLevel.values()[i].band() != i) throw fail(BackroomsLevel.values()[i].displayName() + " moved");
        }
        List<BackroomsLevel> chain = BackroomsLevel.CHAIN;
        if (chain.get(chain.size() - 1) != BackroomsLevel.LEVEL_END) throw fail("Level ! must be last");
        Set<BackroomsLevel> offChain = Set.of(BackroomsLevel.HUB, BackroomsLevel.LEVEL_FUN, BackroomsLevel.LEVEL_BRICK);
        if (chain.stream().anyMatch(offChain::contains) || new HashSet<>(chain).size() != chain.size()
                || chain.size() != BackroomsLevel.values().length - offChain.size()) {
            throw fail("chain must hold every level but the hub, Fun and Brick, once: " + chain);
        }
        if (BackroomsLevel.HUB_DOORS.size() > 38) throw fail("the hub only has 38 door slots");
        // Level Fun is off to the side: you fall into it, and out of it further down.
        if (!chain.contains(BackroomsLevel.LEVEL_FUN.next())) throw fail("Level Fun leads nowhere");
        if (BackroomsLevel.byId("fun") != BackroomsLevel.LEVEL_FUN) throw fail("Level Fun can't be named");
        if (!chain.contains(BackroomsLevel.LEVEL_BRICK.next())) throw fail("Level Brick leads nowhere");
        if (BackroomsLevel.byId("brick") != BackroomsLevel.LEVEL_BRICK) throw fail("Level Brick can't be named");
        for (BackroomsLevel l : chain) {
            if (l != BackroomsLevel.LEVEL_END && l.next() == l) throw fail(l.displayName() + " leads nowhere");
            if (BackroomsLevel.byId(l.id()) != l) throw fail(l.displayName() + " can't be named");
        }
        helper.succeed();
    }

    public static void hubHasADoorToEveryLevel(GameTestHelper helper) {
        Registry<Biome> biomes = helper.getLevel().getServer().registryAccess().lookupOrThrow(Registries.BIOME);
        int x0 = Math.floorDiv(BackroomsLevel.HUB.bandCenter(), 40) * 40;
        Set<Integer> found = new HashSet<>();
        for (int cx = x0 >> 4; cx <= (x0 + 40) >> 4; cx++) {
            for (int cz = 0; cz <= 2; cz++) {
                ProtoChunk chunk = new ProtoChunk(new ChunkPos(cx, cz), UpgradeData.EMPTY, HEIGHT, net.minecraft.world.level.chunk.PalettedContainerFactory.create(helper.getLevel().getServer().registryAccess()), null);
                LevelGenerators.generate(chunk, 1234567L);
                for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                    BlockState s = chunk.getBlockState(new BlockPos((cx << 4) + x, LevelGenerators.FLOOR + 1, (cz << 4) + z));
                    if (s.getBlock() instanceof HubDoorBlock) found.add(s.getValue(HubDoorBlock.LEVEL));
                }
            }
        }
        for (BackroomsLevel l : BackroomsLevel.HUB_DOORS) {
            if (!found.contains(l.ordinal())) throw fail("no hub door to " + l.displayName());
        }
        helper.succeed();
    }

    /** Getting out of Level Fun is hard, not impossible: the papered-over door exists, and nothing else does. */
    public static void levelFunHasOnlyAHiddenWayOut(GameTestHelper helper) {
        Registry<Biome> biomes = helper.getLevel().getServer().registryAccess().lookupOrThrow(Registries.BIOME);
        int cx0 = BackroomsLevel.LEVEL_FUN.bandCenter() >> 4;
        int hidden = 0;
        for (int cx = cx0; cx < cx0 + 16; cx++) {
            for (int cz = 0; cz < 16; cz++) {
                ProtoChunk chunk = new ProtoChunk(new ChunkPos(cx, cz), UpgradeData.EMPTY, HEIGHT, net.minecraft.world.level.chunk.PalettedContainerFactory.create(helper.getLevel().getServer().registryAccess()), null);
                LevelGenerators.generate(chunk, 1234567L);
                for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                    BlockState st = chunk.getBlockState(new BlockPos((cx << 4) + x, LevelGenerators.FLOOR + 1, (cz << 4) + z));
                    if (st.is(ModBlocks.PARTY_EXIT_DOOR.get())) hidden++;
                    if (st.is(ModBlocks.EXIT_DOOR.get()) || st.is(ModBlocks.HUB_DOOR.get())) {
                        throw fail("Level Fun has an ordinary door at " + ((cx << 4) + x) + "," + ((cz << 4) + z));
                    }
                }
            }
        }
        if (hidden == 0) throw fail("no hidden exit in 256x256 blocks of Level Fun");
        VoidClip.LOGGER.info("[gametest] Level Fun: {} hidden exits in 256x256", hidden);
        helper.succeed();
    }

    /** Level Brick: the clock runs out, a Noob nearby cracks for five seconds, and the Dither comes out after you. */
    public static void aNoobHatches(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setInvulnerable(true); // it will catch a mock player that can't run; the test is about the hatch
        player.snapTo(helper.absoluteVec(new Vec3(0.5, 2, 0.5)));
        ChunkPos centre = ChunkPos.containing(player.blockPosition());
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) helper.getLevel().setChunkForced(centre.x() + dx, centre.z() + dz, true);
        // Neighbouring tests have Noobs too; this test needs the hatch to pick its own.
        helper.getLevel().getEntitiesOfClass(Noob.class, player.getBoundingBox().inflate(64)).forEach(Noob::discard);
        Noob noob = helper.spawn(ModEntities.NOOB.get(), new Vec3(4.5, 2, 0.5));
        Hatch.set(player, Hatch.limit(player) - Hatch.CRACK - 2);
        if (!Hatch.uneasy(player)) throw fail("a minute before, they should be looking");
        helper.onEachTick(() -> Hatch.step(player));
        helper.runAfterDelay(20, () -> {
            if (!noob.isAlive() || !noob.cracking()) throw fail("the Noob should be cracking");
        });
        helper.succeedWhen(() -> {
            if (noob.isAlive()) throw fail("the Noob should have hatched (crack=" + noob.crack() + ")");
            // Other tests run close by and have Dithers of their own; this one's is the one after this player.
            List<Dither> all = helper.getLevel().getEntitiesOfClass(Dither.class, player.getBoundingBox().inflate(64));
            // (26.1's mock player reports creative, so the Dither may not keep it as a target: count the one that hatched here.)
            List<Dither> out = all.stream().filter(d -> d.getTarget() == player || d.distanceToSqr(noob.position()) < 8 * 8).toList();
            if (out.size() != 1) {
                throw fail("expected one Dither after the player, got " + out.size() + " of " + all.size()
                        + " " + all.stream().map(d -> String.valueOf(d.getTarget())).toList());
            }
            out.get(0).discard();
            Hatch.clear(player.getUUID());
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) helper.getLevel().setChunkForced(centre.x() + dx, centre.z() + dz, false);
        });
    }

    /** Do not eat the cake: one bite of Level Fun's cake starts the minute-long countdown. */
    public static void eatingThePartyCakeStartsTheCountdown(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.getFoodData().setFoodLevel(6);
        BlockPos cakePos = helper.absolutePos(new BlockPos(1, 2, 1));
        helper.getLevel().setBlockAndUpdate(cakePos.below(), Blocks.STONE.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(cakePos, ModBlocks.PARTY_CAKE.get().defaultBlockState());
        BlockState cake = helper.getLevel().getBlockState(cakePos);
        cake.useWithoutItem(helper.getLevel(), player, new BlockHitResult(Vec3.atCenterOf(cakePos), Direction.UP, cakePos, false));
        if (CakeCurse.remaining(player) != CakeCurse.TICKS) throw fail("eating the cake should start the countdown");
        if (helper.getLevel().getBlockState(cakePos).getValue(CakeBlock.BITES) != 1) throw fail("no bite was taken");
        player.setData(ModAttachments.CAKE_CURSE, 0);
        helper.succeed();
    }

    /** When it runs out you die of it, and where you stood there's a cake. */
    public static void theCountdownEndsInCake(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        BlockPos at = helper.absolutePos(new BlockPos(2, 2, 2));
        helper.getLevel().setBlockAndUpdate(at.below(), Blocks.STONE.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
        player.snapTo(Vec3.atBottomCenterOf(at));
        // The player only ticks (and so only loses its spawn protection) in a ticking chunk.
        ChunkPos chunk = ChunkPos.containing(at);
        helper.getLevel().setChunkForced(chunk.x(), chunk.z(), true);
        // A freshly spawned player is invulnerable for three seconds; nobody eats a cake and dies that fast in play.
        helper.runAfterDelay(80, () -> {
            player.setData(ModAttachments.CAKE_CURSE, 2);
            CakeCurse.step(player);
            CakeCurse.step(player);
            if (player.isAlive()) throw fail("the countdown ran out and they're still alive");
            if (player.getLastDamageSource() == null || !player.getLastDamageSource().is(ModDamageTypes.CAKED)) {
                throw fail("they should have died of cake, not " + player.getLastDamageSource());
            }
            if (!helper.getLevel().getBlockState(at).is(ModBlocks.PARTY_CAKE.get())) throw fail("no cake where they stood");
            helper.getLevel().setChunkForced(chunk.x(), chunk.z(), false);
            helper.succeed();
        });
    }

    /** Struggling works: mash jump (struggle) at Bacteria's grip strength and you get out long before you're taken. */
    public static void aFullStruggleBarEscapes(GameTestHelper helper) {
        // The GameTest mock player always reports creative, and nothing grabs creative players. A FakePlayer is a
        // real survival ServerPlayer, but nothing ticks it, so the test advances its clock and the grab itself.
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "struggler"));
        player.snapTo(helper.absoluteVec(new Vec3(0.5, 2, 0.5)));
        Bacteria bacteria = helper.spawn(ModEntities.BACTERIA.get(), new Vec3(1.5, 2, 0.5));
        Bacteria.regrabChance = 0; // this test is about the escape; the grab-back has its own
        // Long enough that being taken can't end the test first: the only way this grab ends in time is escape.
        if (!GrabManager.start(player, bacteria, 0.075f, 1000)) throw fail("couldn't start the grab");
        helper.onEachTick(() -> {
            if (!GrabManager.isGrabbed(player)) return;
            player.tickCount++;
            GrabManager.struggle(player);
            GrabManager.tick(player);
        });
        helper.succeedWhen(() -> {
            if (GrabManager.isGrabbed(player)) throw fail("still held");
            if (!player.isAlive()) throw fail("taken instead of escaping");
            bacteria.discard();
            Bacteria.regrabChance = 0.25f;
        });
    }

    /** The easter egg: escape, and sometimes it grabs straight back (without an exoskeleton, it holds). */
    public static void itSometimesGrabsBack(GameTestHelper helper) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "regrabbed"));
        player.snapTo(helper.absoluteVec(new Vec3(0.5, 2, 0.5)));
        Bacteria bacteria = helper.spawn(ModEntities.BACTERIA.get(), new Vec3(1.5, 2, 0.5));
        Bacteria.regrabChance = 1;
        if (!GrabManager.start(player, bacteria, 0.5f, 1000)) throw fail("couldn't start the grab");
        int[] presses = {0};
        helper.onEachTick(() -> {
            player.tickCount++;
            if (presses[0] < 2) {
                presses[0]++;
                GrabManager.struggle(player);
                player.tickCount += 2;
                GrabManager.struggle(player);
            }
            GrabManager.tick(player);
        });
        helper.succeedWhen(() -> {
            if (presses[0] < 2) throw fail("still struggling");
            if (!GrabManager.isGrabbedBy(player, bacteria)) throw fail("it should have grabbed straight back");
            if (!bacteria.isAlive()) throw fail("no exoskeleton: its hands should be fine");
            GrabManager.clear(player);
            bacteria.discard();
            Bacteria.regrabChance = 0.25f;
        });
    }

    /** Every inhabitant, ticked for ten seconds next to a player. Anything that throws fails the run. (The mock player
     *  reports creative, so the hunters ignore it; this is a smoke test of their ticking, not their hunting.) */
    public static void everyEntityTicks(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.snapTo(helper.absoluteVec(new Vec3(0.5, 2, 0.5)));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SHOVEL));
        List<EntityType<?>> types = List.of(ModEntities.BACTERIA.get(), ModEntities.SMILER.get(), ModEntities.CRAWLER.get(),
                ModEntities.SKIN_STEALER.get(), ModEntities.DULLER.get(), ModEntities.HOUND.get(), ModEntities.DEATHMOTH.get(),
                ModEntities.VOID_PHANTOM.get(), ModEntities.FACELING.get(), ModEntities.THING_ON_NINE.get(),
                ModEntities.POOL_CREATURE.get(), ModEntities.CLOWN.get(), ModEntities.LIBRARIAN.get(), ModEntities.REDACTED.get(),
                ModEntities.PARTYGOER.get(), ModEntities.NOOB.get(), ModEntities.DITHER.get());
        // Test positions are arbitrary; make sure everything spawned here actually ticks.
        ChunkPos centre = ChunkPos.containing(player.blockPosition());
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) helper.getLevel().setChunkForced(centre.x() + dx, centre.z() + dz, true);
        int i = 0;
        for (EntityType<?> type : types) {
            double a = i++ * Math.PI * 2 / types.size();
            var e = helper.spawn(type, new Vec3(0.5 + Math.cos(a) * 10, 2, 0.5 + Math.sin(a) * 10));
            // Tests share the level on 26.1; make sure it's wearing this test's player, not a neighbour's.
            if (e instanceof SkinStealer st) st.wear(player);
        }
        helper.runAfterDelay(200, () -> {
            for (SkinStealer s : helper.getLevel().getEntitiesOfClass(SkinStealer.class, player.getBoundingBox().inflate(64))) {
                if (!s.mimic().equals(java.util.Optional.of(player.getUUID()))) throw fail("Skin-Stealer chose " + s.mimic() + ", not " + player.getUUID() + "; players here: " + helper.getLevel().players().size() + ", alive=" + player.isAlive());
                if (!s.getMainHandItem().is(Items.IRON_SHOVEL)) throw fail("Skin-Stealer isn't holding what you hold");
            }
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) helper.getLevel().setChunkForced(centre.x() + dx, centre.z() + dz, false);
            helper.succeed();
        });
    }

    /** Speech is kept as whole phrases: split at the pauses between them, trailing quiet trimmed, capped at ten seconds. */
    public static void phrasesAreWholeAndCapped(GameTestHelper helper) {
        PhraseBuffer b = new PhraseBuffer();
        long t = 1_000_000;
        t = feed(b, SyntheticVoice.phrase(1.5, 1), t);
        t += 500; // they stop talking: voice chat stops sending
        t = feed(b, SyntheticVoice.phrase(1.0, 2), t);
        b.poll(t + 1000);
        if (b.count() != 2) throw fail("expected two phrases, got " + b.count());
        if (b.heldSeconds() < 1.6 || b.heldSeconds() > 2.6) throw fail("held " + b.heldSeconds() + "s of 2.5s said");
        if (b.lastEnded() < t - 100) throw fail("didn't notice the last phrase ending");
        PhraseBuffer.Phrase answer = b.pick(Mimicry.Moment.ANSWER, new Random(3));
        if (answer == null || answer.seconds() < 1.2) throw fail("an answer must not be the thing just said");
        for (int i = 0; i < 12; i++) {
            t = feed(b, SyntheticVoice.phrase(2.0, 10 + i), t + 600);
        }
        b.poll(t + 1000);
        if (b.heldSeconds() > PhraseBuffer.CAP_SECONDS) throw fail("holding " + b.heldSeconds() + "s, over the cap");
        b.clear();
        if (b.count() != 0 || b.pick(Mimicry.Moment.NEAR, new Random()) != null) throw fail("clear kept something");
        helper.succeed();
    }

    private static long feed(PhraseBuffer b, short[] pcm, long t) {
        for (int i = 0; i + 960 <= pcm.length; i += 960) {
            short[] f = new short[960];
            System.arraycopy(pcm, i, f, 0, 960);
            b.add(f, false, t);
            t += 20;
        }
        return t;
    }

    /** The voice as heard from over there: whole frames, not silent, never clipped to death; walls darken it, distance adds room. */
    public static void voiceRenderIsSane(GameTestHelper helper) {
        short[] in = SyntheticVoice.phrase(2.0, 7);
        for (BackroomsLevel level : List.of(BackroomsLevel.LEVEL_0, BackroomsLevel.LEVEL_22, BackroomsLevel.LEVEL_55, BackroomsLevel.LEVEL_3999)) {
            VoiceRender.Params near = new VoiceRender.Params();
            near.room = level.echo();
            near.distance = 4;
            VoiceRender.Params far = new VoiceRender.Params();
            far.room = level.echo();
            far.distance = 30;
            far.occluded = true;
            short[] a = VoiceRender.render(in, near, new Random(1));
            short[] b = VoiceRender.render(in, far, new Random(1));
            for (short[] out : List.of(a, b)) {
                if (out.length % 960 != 0) throw fail("not whole 20 ms frames: " + out.length);
                if (out.length < in.length * 0.9) throw fail(level.displayName() + ": cut short, " + out.length);
                int peak = 0;
                for (short v : out) peak = Math.max(peak, Math.abs(v));
                if (peak < 2000) throw fail(level.displayName() + ": nearly silent, peak " + peak);
            }
            if (brightness(b) >= brightness(a)) throw fail(level.displayName() + ": through a wall should sound duller");
        }
        // Close up it's very nearly the person: same length, same loudness.
        VoiceRender.Params plain = new VoiceRender.Params();
        plain.distance = 3;
        short[] c = VoiceRender.render(in, plain, new Random(2));
        if (Math.abs(c.length - in.length) > 1920) throw fail("close-up voice changed length: " + c.length + " vs " + in.length);
        helper.succeed();
    }

    /** Energy in the sample-to-sample differences over the total: more treble, higher. */
    private static double brightness(short[] x) {
        double d = 0, e = 1e-9;
        for (int i = 1; i < x.length; i++) {
            double dv = x[i] - x[i - 1];
            d += dv * dv;
            e += (double) x[i] * x[i];
        }
        return d / e;
    }

    /** Hit it and it stays in character: it flinches, backs away from you, and does not attack. */
    public static void theSkinStealerDoesNotHitBack(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        floor(helper, 12);
        player.snapTo(helper.absoluteVec(new Vec3(0.5, 2, 0.5)));
        SkinStealer s = helper.spawn(ModEntities.SKIN_STEALER.get(), new Vec3(0.5, 2, 3.5));
        s.wear(player);
        double before = s.distanceTo(player);
        helper.runAfterDelay(20, () -> {
            s.hurt(helper.getLevel().damageSources().playerAttack(player), 2f);
            helper.runAfterDelay(25, () -> {
                if (s.revealed()) throw fail("being hit made it reveal itself");
                if (!s.person().modeName().equals("BACK_OFF") && !s.person().modeName().equals("HESITATE"))
                    throw fail("after a hit it's doing " + s.person().modeName());
                if (player.getHealth() < player.getMaxHealth()) throw fail("it hit back");
                if (s.distanceTo(player) <= before) throw fail("it didn't back away: " + s.distanceTo(player) + " <= " + before);
                VoidClip.LOGGER.info("[gametest] Skin-Stealer was hit: backed off from {} to {} blocks, still pretending ({})",
                        String.format("%.1f", before), String.format("%.1f", s.distanceTo(player)), s.person().modeName());
                s.discard();
                helper.succeed();
            });
        });
    }

    /** It walks and sprints at exactly a player's speed, because it uses a player's keys and a player's physics. */
    public static void theSkinStealerWalksLikeAPlayer(GameTestHelper helper) {
        floor(helper, 30);
        SkinStealer s = helper.spawn(ModEntities.SKIN_STEALER.get(), new Vec3(0.5, 2, 0.5));
        s.setYRot(0);
        s.setYHeadRot(0);
        helper.runAfterDelay(5, () -> {
            s.person().puppet((byte) 1, (byte) 0, false, 60);
            Vec3 start = s.position();
            helper.runAfterDelay(15, () -> {
                Vec3 a = s.position();
                helper.runAfterDelay(20, () -> {
                    Vec3 b = s.position();
                    double perTick = Math.sqrt(Math.pow(b.x - a.x, 2) + Math.pow(b.z - a.z, 2)) / 20;
                    VoidClip.LOGGER.info("[gametest] Skin-Stealer walking: {} blocks/s (a player walks 4.32)", String.format("%.2f", perTick * 20));
                    if (perTick < 0.19 || perTick > 0.24) throw fail("walks at " + perTick * 20 + " blocks/s, not a player's 4.3");
                    if (start.distanceTo(b) < 3) throw fail("didn't go anywhere");
                    s.discard();
                    helper.succeed();
                });
            });
        });
    }

    private static void floor(GameTestHelper helper, int len) {
        // Test positions are arbitrary: keep the chunks around here loaded and ticking, or nothing in them moves.
        ChunkPos c = ChunkPos.containing(helper.absolutePos(BlockPos.ZERO));
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 3; dz++) helper.getLevel().setChunkForced(c.x() + dx, c.z() + dz, true);
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= len; z++) {
            helper.setBlock(new BlockPos(x, 1, z), net.minecraft.world.level.block.Blocks.STONE);
            for (int y = 2; y <= 4; y++) helper.setBlock(new BlockPos(x, y, z), net.minecraft.world.level.block.Blocks.AIR);
        }
    }

    /** 26.1 only catches its own assertion type inside delayed steps; anything else takes the test server down. */
    private static net.minecraft.gametest.framework.GameTestAssertException fail(String message) {
        return new net.minecraft.gametest.framework.GameTestAssertException(net.minecraft.network.chat.Component.literal(message), 0);
    }

    private static final long WORLD_BORDER = 29_999_984L;

    private static boolean standable(ProtoChunk chunk, int wx, int wz) {
        BlockState floor = chunk.getBlockState(new BlockPos(wx, LevelGenerators.FLOOR, wz));
        return !floor.isAir()
                && clear(chunk.getBlockState(new BlockPos(wx, LevelGenerators.FLOOR + 1, wz)))
                && clear(chunk.getBlockState(new BlockPos(wx, LevelGenerators.FLOOR + 2, wz)));
    }

    private static boolean clear(BlockState s) {
        return s.isAir() || (!s.blocksMotion() && s.getFluidState().isEmpty());
    }

    private static boolean somewhereToStand(Map<Long, ProtoChunk> chunks, int x, int z, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                ProtoChunk c = chunks.get(ChunkPos.pack((x + dx) >> 4, (z + dz) >> 4));
                if (c != null && standable(c, x + dx, z + dz)) return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- 26.1 registration

    public static final net.neoforged.neoforge.registries.DeferredRegister<java.util.function.Consumer<GameTestHelper>> FUNCTIONS =
            net.neoforged.neoforge.registries.DeferredRegister.create(Registries.TEST_FUNCTION, VoidClip.MODID);

    private record Spec(String name, int ticks, String batch) {}

    private static final List<Spec> SPECS = List.of(
            new Spec("every_level_generates", 2400, "default"),
            new Spec("bands_fit_and_chain_is_whole", 100, "default"),
            new Spec("hub_has_a_door_to_every_level", 400, "default"),
            new Spec("level_fun_has_only_a_hidden_way_out", 600, "default"),
            new Spec("a_noob_hatches", 400, "hatch"),
            new Spec("eating_the_party_cake_starts_the_countdown", 100, "cake"),
            new Spec("the_countdown_ends_in_cake", 200, "cake"),
            new Spec("a_full_struggle_bar_escapes", 300, "grab"),
            new Spec("it_sometimes_grabs_back", 300, "regrab"),
            new Spec("every_entity_ticks", 400, "entities"),
            new Spec("phrases_are_whole_and_capped", 100, "default"),
            new Spec("voice_render_is_sane", 100, "default"),
            new Spec("the_skin_stealer_does_not_hit_back", 300, "mimic_hit"),
            new Spec("the_skin_stealer_walks_like_a_player", 300, "mimic_walk"));

    static {
        FUNCTIONS.register("every_level_generates", () -> BackroomsGameTests::everyLevelGenerates);
        FUNCTIONS.register("bands_fit_and_chain_is_whole", () -> BackroomsGameTests::bandsFitAndChainIsWhole);
        FUNCTIONS.register("hub_has_a_door_to_every_level", () -> BackroomsGameTests::hubHasADoorToEveryLevel);
        FUNCTIONS.register("level_fun_has_only_a_hidden_way_out", () -> BackroomsGameTests::levelFunHasOnlyAHiddenWayOut);
        FUNCTIONS.register("a_noob_hatches", () -> BackroomsGameTests::aNoobHatches);
        FUNCTIONS.register("eating_the_party_cake_starts_the_countdown", () -> BackroomsGameTests::eatingThePartyCakeStartsTheCountdown);
        FUNCTIONS.register("the_countdown_ends_in_cake", () -> BackroomsGameTests::theCountdownEndsInCake);
        FUNCTIONS.register("a_full_struggle_bar_escapes", () -> BackroomsGameTests::aFullStruggleBarEscapes);
        FUNCTIONS.register("it_sometimes_grabs_back", () -> BackroomsGameTests::itSometimesGrabsBack);
        FUNCTIONS.register("every_entity_ticks", () -> BackroomsGameTests::everyEntityTicks);
        FUNCTIONS.register("phrases_are_whole_and_capped", () -> BackroomsGameTests::phrasesAreWholeAndCapped);
        FUNCTIONS.register("voice_render_is_sane", () -> BackroomsGameTests::voiceRenderIsSane);
        FUNCTIONS.register("the_skin_stealer_does_not_hit_back", () -> BackroomsGameTests::theSkinStealerDoesNotHitBack);
        FUNCTIONS.register("the_skin_stealer_walks_like_a_player", () -> BackroomsGameTests::theSkinStealerWalksLikeAPlayer);
    }

    /** Each old batch gets its own (empty) environment, so the tests that needed to run apart still do. */
    public static void register(net.neoforged.neoforge.event.RegisterGameTestsEvent e) {
        Map<String, net.minecraft.core.Holder<net.minecraft.gametest.framework.TestEnvironmentDefinition<?>>> envs = new HashMap<>();
        for (Spec spec : SPECS) {
            var env = envs.computeIfAbsent(spec.batch(), b -> e.registerEnvironment(VoidClip.id("batch_" + b),
                    new net.minecraft.gametest.framework.TestEnvironmentDefinition.AllOf(List.of())));
            // 26.1 runs tests side by side, each walled in: keep them well apart so the walkers don't hit a neighbour.
            var data = new net.minecraft.gametest.framework.TestData<>(env, VoidClip.id("empty"), spec.ticks(), 0, true,
                    net.minecraft.world.level.block.Rotation.NONE, false, 1, 1, true, 48);
            e.registerTest(VoidClip.id(spec.name()), new net.minecraft.gametest.framework.FunctionGameTestInstance(
                    net.minecraft.resources.ResourceKey.create(Registries.TEST_FUNCTION, VoidClip.id(spec.name())), data));
        }
    }
}
