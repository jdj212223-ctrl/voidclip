package com.voidclip.registry;

import com.voidclip.VoidClip;
import com.voidclip.block.BacteriaGrowthBlock;
import com.voidclip.block.DecorDoorBlock;
import com.voidclip.block.DecorFacingBlock;
import com.voidclip.block.ExitDoorBlock;
import com.voidclip.block.FluorescentLightBlock;
import com.voidclip.block.HubDoorBlock;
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
        DeferredBlock<Block> b = BLOCKS.registerSimpleBlock(name, p);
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

    public static final DeferredBlock<RotatedPillarBlock> PIPE = withItem(BLOCKS.registerBlock("pipe", RotatedPillarBlock::new,
            props(MapColor.METAL, SoundType.COPPER)));

    public static final DeferredBlock<FluorescentLightBlock> FLUORESCENT_LIGHT = withItem(BLOCKS.registerBlock("fluorescent_light",
            FluorescentLightBlock::new, props(MapColor.SNOW, SoundType.GLASS)
                    .lightLevel(s -> s.getValue(FluorescentLightBlock.LIT) ? 14 : 0)));
    public static final DeferredBlock<FluorescentLightBlock> EMERGENCY_LIGHT = withItem(BLOCKS.registerBlock("emergency_light",
            FluorescentLightBlock::new, props(MapColor.COLOR_RED, SoundType.GLASS)
                    .lightLevel(s -> s.getValue(FluorescentLightBlock.LIT) ? 8 : 0)));

    public static final DeferredBlock<DecorFacingBlock> DEAD_COMPUTER = withItem(BLOCKS.registerBlock("dead_computer",
            DecorFacingBlock::new, props(MapColor.SAND, SoundType.STONE).noOcclusion()));
    public static final DeferredBlock<DecorFacingBlock> CONSOLE = withItem(BLOCKS.registerBlock("console",
            DecorFacingBlock::new, props(MapColor.COLOR_GREEN, SoundType.METAL).lightLevel(s -> 6)));

    private static BlockBehaviour.Properties doorProps(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(3f, 6f).sound(SoundType.WOOD)
                .pushReaction(PushReaction.BLOCK).noLootTable();
    }

    public static final DeferredBlock<DecorDoorBlock> HOTEL_DOOR = withItem(BLOCKS.registerBlock("hotel_door",
            DecorDoorBlock::new, doorProps(MapColor.WOOD)));
    public static final DeferredBlock<ExitDoorBlock> EXIT_DOOR = withItem(BLOCKS.registerBlock("exit_door",
            ExitDoorBlock::new, doorProps(MapColor.COLOR_GREEN)));
    public static final DeferredBlock<HubDoorBlock> HUB_DOOR = withItem(BLOCKS.registerBlock("hub_door",
            HubDoorBlock::new, doorProps(MapColor.COLOR_BLACK)));

    public static final DeferredBlock<BacteriaGrowthBlock> BACTERIA_GROWTH = withItem(BLOCKS.registerBlock("bacteria_growth",
            BacteriaGrowthBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(0.2f)
                    .sound(SoundType.SCULK_VEIN).noOcclusion().randomTicks().noLootTable()));

    private static <B extends Block> DeferredBlock<B> withItem(DeferredBlock<B> block) {
        WITH_ITEMS.add(block);
        return block;
    }

    private ModBlocks() {}
}
