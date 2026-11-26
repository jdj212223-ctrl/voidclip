package com.voidclip.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/** Outlets, vents, exit signs. A plate on the wall behind it, facing out into the room. Nothing behind them. */
public class WallFixtureBlock extends DecorFacingBlock {
    public static final MapCodec<WallFixtureBlock> CODEC = simpleCodec(WallFixtureBlock::new);
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        // Facing north means the wall is to the south: the plate hugs z=16.
        SHAPES.put(Direction.NORTH, Block.box(2, 2, 15, 14, 14, 16));
        SHAPES.put(Direction.SOUTH, Block.box(2, 2, 0, 14, 14, 1));
        SHAPES.put(Direction.WEST, Block.box(15, 2, 2, 16, 14, 14));
        SHAPES.put(Direction.EAST, Block.box(0, 2, 2, 1, 14, 14));
    }

    public WallFixtureBlock(Properties props) {
        super(props);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES.getOrDefault(state.getValue(FACING), Shapes.block());
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction face = ctx.getClickedFace();
        return defaultBlockState().setValue(FACING, face.getAxis().isHorizontal() ? face : ctx.getHorizontalDirection().getOpposite());
    }
}
