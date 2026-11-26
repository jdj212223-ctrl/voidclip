package com.voidclip.registry;

import com.voidclip.VoidClip;
import com.voidclip.block.BacteriaGrowthBlock;
import com.voidclip.block.DecorDoorBlock;
import com.voidclip.block.DecorFacingBlock;
import com.voidclip.block.ExitDoorBlock;
import com.voidclip.block.FluorescentLightBlock;
import com.voidclip.block.HubDoorBlock;
import com.voidclip.block.PartyCakeBlock;
import com.voidclip.block.WallFixtureBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(VoidClip.MODID);
    /** Blocks that get a plain block item, in creative-tab order. */
    public static final List<DeferredBlock<? extends Block>> WITH_ITEMS = new ArrayList<>();

    private static BlockBehaviour.Properties props(MapColor color, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(1.8f, 6f).sound(sound);
    }

    private static DeferredBlock<Block> simple(String name, BlockBehaviour.Properties p) {
        DeferredBlock<Block> b = BLOCKS.registerSimpleBlock(name, () -> p);
        WITH_ITEMS.add(b);
        return b;
    }

    public static final DeferredBlock<Block> YELLOW_WALLPAPER = simple("yellow_wallpaper", props(MapColor.SAND, SoundType.WOOL));
    public static final DeferredBlock<Block> WET_CARPET = simple("wet_carpet", props(MapColor.COLOR_YELLOW, SoundType.MOSS_CARPET));
    public static final DeferredBlock<Block> CEILING_TILE = simple("ceiling_tile", props(MapColor.QUARTZ, SoundType.CALCITE));
    public static final DeferredBlock<Block> BACKROOMS_CONCRETE = simple("backrooms_concrete", props(MapColor.STONE, SoundType.STONE));
    public static final DeferredBlock<Block> DARK_CONCRETE = simple("dark_concrete", props(MapColor.COLOR_BLACK, SoundType.STONE));
    public static final DeferredBlock<Block> WAREHOUSE_FLOOR = simple("warehouse_floor", props(MapColor.STONE, SoundType.STONE));
    public static final DeferredBlock<Block> INDUSTRIAL_PANEL = simple("industrial_panel", props(MapColor.METAL, SoundType.METAL));
    public static final DeferredBlock<Block> CERAMIC_TILE = simple("ceramic_tile", props(MapColor.SNOW, SoundType.CALCITE));
    public static final DeferredBlock<Block> POOL_TILE = simple("pool_tile", props(MapColor.COLOR_LIGHT_BLUE, SoundType.CALCITE));
    public static final DeferredBlock<Block> HOTEL_CARPET = simple("hotel_carpet", props(MapColor.COLOR_RED, SoundType.WOOL));
    public static final DeferredBlock<Block> HOTEL_WALLPAPER = simple("hotel_wallpaper", props(MapColor.SAND, SoundType.WOOL));
    public static final DeferredBlock<Block> OFFICE_CARPET = simple("office_carpet", props(MapColor.COLOR_GRAY, SoundType.WOOL));
    public static final DeferredBlock<Block> OFFICE_WALL = simple("office_wall", props(MapColor.QUARTZ, SoundType.STONE));
    public static final DeferredBlock<Block> CARNIVAL_STRIPE = simple("carnival_stripe", props(MapColor.COLOR_RED, SoundType.WOOL));
    public static final DeferredBlock<Block> SUBSTRATE = simple("substrate", BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK).strength(-1f, 3600000f).noLootTable().isValidSpawn((s, l, p, e) -> false));

    // 2.0: surfaces for the new levels, and the stains on the old ones.
    public static final DeferredBlock<Block> STAINED_CEILING_TILE = simple("stained_ceiling_tile", props(MapColor.SAND, SoundType.CALCITE));
    public static final DeferredBlock<Block> CEILING_VENT = simple("ceiling_vent", props(MapColor.METAL, SoundType.METAL));
    public static final DeferredBlock<Block> STAINED_WALLPAPER = simple("stained_wallpaper", props(MapColor.SAND, SoundType.WOOL));
    public static final DeferredBlock<Block> ROTTEN_CARPET = simple("rotten_carpet", props(MapColor.COLOR_BROWN, SoundType.MOSS_CARPET));
    public static final DeferredBlock<Block> APARTMENT_WALLPAPER = simple("apartment_wallpaper", props(MapColor.COLOR_LIGHT_GREEN, SoundType.WOOL));
    public static final DeferredBlock<Block> APARTMENT_CARPET = simple("apartment_carpet", props(MapColor.COLOR_BROWN, SoundType.WOOL));
    public static final DeferredBlock<Block> LINOLEUM = simple("linoleum", props(MapColor.QUARTZ, SoundType.CALCITE));
    public static final DeferredBlock<Block> HOSPITAL_WALL = simple("hospital_wall", props(MapColor.COLOR_LIGHT_GREEN, SoundType.STONE));
    public static final DeferredBlock<Block> NURSERY_WALLPAPER = simple("nursery_wallpaper", props(MapColor.COLOR_LIGHT_BLUE, SoundType.WOOL));
    public static final DeferredBlock<Block> PLAYROOM_CARPET = simple("playroom_carpet", props(MapColor.COLOR_BLUE, SoundType.WOOL));
    public static final DeferredBlock<Block> CARDBOARD_BOX = simple("cardboard_box", props(MapColor.COLOR_BROWN, SoundType.SCAFFOLDING));
    public static final DeferredBlock<Block> PARKING_LINE = simple("parking_line", props(MapColor.STONE, SoundType.STONE));
    public static final DeferredBlock<Block> TERMINAL_CARPET = simple("terminal_carpet", props(MapColor.COLOR_BLUE, SoundType.WOOL));
    public static final DeferredBlock<Block> MALL_TILE = simple("mall_tile", props(MapColor.SAND, SoundType.CALCITE));
    public static final DeferredBlock<Block> WAITING_ROOM_WALL = simple("waiting_room_wall", props(MapColor.SAND, SoundType.STONE));

    // Level Fun
    public static final DeferredBlock<Block> PARTY_CARPET = simple("party_carpet", props(MapColor.COLOR_PURPLE, SoundType.WOOL));
    public static final DeferredBlock<Block> PARTY_WALLPAPER = simple("party_wallpaper", props(MapColor.COLOR_YELLOW, SoundType.WOOL));
    public static final DeferredBlock<PartyCakeBlock> PARTY_CAKE = withItem(BLOCKS.registerBlock("party_cake", PartyCakeBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(0.5f).sound(SoundType.WOOL).noLootTable()));
    public static final DeferredBlock<Block> BALLOON_RED = balloon("balloon_red", MapColor.COLOR_RED);
    public static final DeferredBlock<Block> BALLOON_YELLOW = balloon("balloon_yellow", MapColor.COLOR_YELLOW);
    public static final DeferredBlock<Block> BALLOON_BLUE = balloon("balloon_blue", MapColor.COLOR_BLUE);

    private static DeferredBlock<Block> balloon(String name, MapColor color) {
        return simple(name, BlockBehaviour.Properties.of().mapColor(color).instabreak().sound(SoundType.WOOL).noCollision().noOcclusion());
    }

    // Level Brick: plastic, studded, lit from everywhere at once.
    private static BlockBehaviour.Properties plastic(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(1.2f, 6f).sound(SoundType.BAMBOO_WOOD);
    }

    public static final DeferredBlock<Block> BASEPLATE = simple("baseplate", plastic(MapColor.COLOR_LIGHT_GRAY).lightLevel(s -> 15));
    public static final DeferredBlock<Block> SKY_PANEL = simple("sky_panel", plastic(MapColor.COLOR_LIGHT_BLUE).lightLevel(s -> 15));
    public static final DeferredBlock<Block> SPAWN_PAD = simple("spawn_pad", plastic(MapColor.COLOR_GRAY).lightLevel(s -> 6));
    public static final DeferredBlock<Block> PLASTIC_RED = simple("plastic_red", plastic(MapColor.COLOR_RED));
    public static final DeferredBlock<Block> PLASTIC_BLUE = simple("plastic_blue", plastic(MapColor.COLOR_BLUE));
    public static final DeferredBlock<Block> PLASTIC_YELLOW = simple("plastic_yellow", plastic(MapColor.COLOR_YELLOW));
    public static final DeferredBlock<Block> PLASTIC_GREEN = simple("plastic_green", plastic(MapColor.COLOR_GREEN));
    public static final DeferredBlock<Block> PLASTIC_GREY = simple("plastic_grey", plastic(MapColor.STONE));
    public static final DeferredBlock<Block> PLASTIC_WHITE = simple("plastic_white", plastic(MapColor.SNOW));

    // 2.4: Level 15, 22, 33, 40
    public static final DeferredBlock<Block> LAUNDROMAT_TILE = simple("laundromat_tile", props(MapColor.QUARTZ, SoundType.CALCITE));
    public static final DeferredBlock<Block> STAIRWELL_WALL = simple("stairwell_wall", props(MapColor.COLOR_LIGHT_GREEN, SoundType.STONE));
    public static final DeferredBlock<Block> RAISED_FLOOR = simple("raised_floor", props(MapColor.METAL, SoundType.METAL));
    public static final DeferredBlock<Block> THEATRE_CARPET = simple("theatre_carpet", props(MapColor.COLOR_RED, SoundType.WOOL));
    public static final DeferredBlock<Block> VELVET_CURTAIN = simple("velvet_curtain", props(MapColor.COLOR_RED, SoundType.WOOL));
    /** Lit by a projector with no film in it. */
    public static final DeferredBlock<Block> PROJECTOR_SCREEN = simple("projector_screen", props(MapColor.SNOW, SoundType.WOOL).lightLevel(s -> 12));
    public static final DeferredBlock<DecorFacingBlock> WASHING_MACHINE = withItem(BLOCKS.registerBlock("washing_machine",
            DecorFacingBlock::new, () -> props(MapColor.SNOW, SoundType.METAL)));
    public static final DeferredBlock<DecorFacingBlock> SERVER_RACK = withItem(BLOCKS.registerBlock("server_rack",
            DecorFacingBlock::new, () -> props(MapColor.COLOR_BLACK, SoundType.METAL).lightLevel(s -> 3)));

    public static final DeferredBlock<RotatedPillarBlock> PIPE = withItem(BLOCKS.registerBlock("pipe", RotatedPillarBlock::new, () -> props(MapColor.METAL, SoundType.COPPER)));

    public static final DeferredBlock<FluorescentLightBlock> FLUORESCENT_LIGHT = withItem(BLOCKS.registerBlock("fluorescent_light",
            FluorescentLightBlock::new, () -> props(MapColor.SNOW, SoundType.GLASS)
                    .lightLevel(s -> s.getValue(FluorescentLightBlock.LIT) ? 14 : 0)));
    public static final DeferredBlock<FluorescentLightBlock> EMERGENCY_LIGHT = withItem(BLOCKS.registerBlock("emergency_light",
            FluorescentLightBlock::new, () -> props(MapColor.COLOR_RED, SoundType.GLASS)
                    .lightLevel(s -> s.getValue(FluorescentLightBlock.LIT) ? 8 : 0)));

    public static final DeferredBlock<DecorFacingBlock> DEAD_COMPUTER = withItem(BLOCKS.registerBlock("dead_computer",
            DecorFacingBlock::new, () -> props(MapColor.SAND, SoundType.STONE).noOcclusion()));
    public static final DeferredBlock<DecorFacingBlock> CONSOLE = withItem(BLOCKS.registerBlock("console",
            DecorFacingBlock::new, () -> props(MapColor.COLOR_GREEN, SoundType.METAL).lightLevel(s -> 6)));

    public static final DeferredBlock<DecorFacingBlock> LOCKER = withItem(BLOCKS.registerBlock("locker",
            DecorFacingBlock::new, () -> props(MapColor.COLOR_GRAY, SoundType.METAL)));
    public static final DeferredBlock<DecorFacingBlock> CHALKBOARD = withItem(BLOCKS.registerBlock("chalkboard",
            DecorFacingBlock::new, () -> props(MapColor.COLOR_GREEN, SoundType.WOOD)));

    private static BlockBehaviour.Properties fixtureProps(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(1f, 6f).sound(SoundType.METAL).noOcclusion().noCollision();
    }

    public static final DeferredBlock<WallFixtureBlock> OUTLET = withItem(BLOCKS.registerBlock("outlet",
            WallFixtureBlock::new, () -> fixtureProps(MapColor.SAND)));
    public static final DeferredBlock<WallFixtureBlock> WALL_VENT = withItem(BLOCKS.registerBlock("wall_vent",
            WallFixtureBlock::new, () -> fixtureProps(MapColor.METAL)));
    public static final DeferredBlock<WallFixtureBlock> EXIT_SIGN = withItem(BLOCKS.registerBlock("exit_sign",
            WallFixtureBlock::new, () -> fixtureProps(MapColor.COLOR_GREEN).lightLevel(s -> 7)));

    public static final DeferredBlock<WallFixtureBlock> STREAMER = withItem(BLOCKS.registerBlock("streamer",
            WallFixtureBlock::new, () -> fixtureProps(MapColor.COLOR_PINK).sound(SoundType.WOOL)));
    public static final DeferredBlock<WallFixtureBlock> SMILEY_DECAL = withItem(BLOCKS.registerBlock("smiley_decal",
            WallFixtureBlock::new, () -> fixtureProps(MapColor.COLOR_YELLOW).sound(SoundType.WOOL)));

    private static BlockBehaviour.Properties doorProps(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(3f, 6f).sound(SoundType.WOOD)
                .pushReaction(PushReaction.BLOCK).noLootTable();
    }

    public static final DeferredBlock<DecorDoorBlock> HOTEL_DOOR = withItem(BLOCKS.registerBlock("hotel_door",
            DecorDoorBlock::new, () -> doorProps(MapColor.WOOD)));
    public static final DeferredBlock<ExitDoorBlock> EXIT_DOOR = withItem(BLOCKS.registerBlock("exit_door",
            ExitDoorBlock::new, () -> doorProps(MapColor.COLOR_GREEN)));
    /** Level Fun's way out. Papered over in the same wallpaper as everything else. */
    public static final DeferredBlock<ExitDoorBlock> PARTY_EXIT_DOOR = withItem(BLOCKS.registerBlock("party_exit_door",
            ExitDoorBlock::new, () -> doorProps(MapColor.COLOR_YELLOW)));
    public static final DeferredBlock<HubDoorBlock> HUB_DOOR = withItem(BLOCKS.registerBlock("hub_door",
            HubDoorBlock::new, () -> doorProps(MapColor.COLOR_BLACK)));

    public static final DeferredBlock<BacteriaGrowthBlock> BACTERIA_GROWTH = withItem(BLOCKS.registerBlock("bacteria_growth",
            BacteriaGrowthBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(0.2f)
                    .sound(SoundType.SCULK_VEIN).noOcclusion().randomTicks().noLootTable()));

    private static <B extends Block> DeferredBlock<B> withItem(DeferredBlock<B> block) {
        WITH_ITEMS.add(block);
        return block;
    }

    private ModBlocks() {}
}
