package com.voidclip.block;

import com.mojang.serialization.MapCodec;
import com.voidclip.noclip.BackroomsTeleporter;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The rare one. The door with the sign. It goes out. Probably. */
public class ExitDoorBlock extends DecorDoorBlock {
    public static final MapCodec<ExitDoorBlock> CODEC = simpleCodec(ExitDoorBlock::new);

    public ExitDoorBlock(Properties props) {
        super(props);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            BackroomsTeleporter.useExit(sp);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
