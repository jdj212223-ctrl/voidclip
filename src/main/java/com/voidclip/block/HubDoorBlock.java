package com.voidclip.block;

import com.mojang.serialization.MapCodec;
import com.voidclip.level.BackroomsLevel;
import com.voidclip.noclip.BackroomsTeleporter;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Every door in the hub opens onto a level. The level is written nowhere. */
public class HubDoorBlock extends DecorDoorBlock {
    public static final MapCodec<HubDoorBlock> CODEC = simpleCodec(HubDoorBlock::new);
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, BackroomsLevel.values().length - 1);

    public HubDoorBlock(Properties props) {
        super(props);
        registerDefaultState(defaultBlockState().setValue(LEVEL, BackroomsLevel.HUB.ordinal()));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LEVEL);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            BackroomsLevel target = BackroomsLevel.values()[state.getValue(LEVEL)];
            BackroomsTeleporter.useHubDoor(sp, target);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
