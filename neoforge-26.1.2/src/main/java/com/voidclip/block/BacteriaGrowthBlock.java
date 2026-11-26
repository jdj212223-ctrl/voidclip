package com.voidclip.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Black, threadlike. It was not here a minute ago. It spreads a little further every time you look away. */
public class BacteriaGrowthBlock extends CarpetBlock {
    public static final MapCodec<BacteriaGrowthBlock> CODEC = simpleCodec(BacteriaGrowthBlock::new);
    public static final IntegerProperty GENERATION = IntegerProperty.create("generation", 0, 3);

    public BacteriaGrowthBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(GENERATION, 0));
    }

    @Override
    public MapCodec<? extends CarpetBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(GENERATION);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(GENERATION) < 3;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) != 0) return;
        BlockPos target = pos.relative(Direction.Plane.HORIZONTAL.getRandomDirection(random));
        BlockState next = state.setValue(GENERATION, state.getValue(GENERATION) + 1);
        if (level.getBlockState(target).isAir() && next.canSurvive(level, target)) {
            level.setBlockAndUpdate(target, next);
        }
    }
}
