package com.voidclip.block;

import com.mojang.serialization.MapCodec;
import com.voidclip.entity.CakeCurse;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Level Fun's cake. It looks like any other cake with a candle in it. Do not eat the cake. */
public class PartyCakeBlock extends CakeBlock {
    public static final MapCodec<CakeBlock> CODEC = simpleCodec(PartyCakeBlock::new);

    public PartyCakeBlock(Properties props) {
        super(props);
    }

    @Override
    public MapCodec<CakeBlock> codec() {
        return CODEC;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        int before = state.getValue(BITES);
        InteractionResult result = super.useWithoutItem(state, level, pos, player, hit);
        BlockState after = level.getBlockState(pos);
        boolean ate = !after.is(this) || after.getValue(BITES) != before;
        if (ate && !level.isClientSide() && player instanceof ServerPlayer sp) CakeCurse.start(sp);
        return result;
    }
}
