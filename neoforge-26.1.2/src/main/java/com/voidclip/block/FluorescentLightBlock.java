package com.voidclip.block;

import com.mojang.serialization.MapCodec;
import com.voidclip.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** A ceiling panel. Hums. Some of them have stopped trusting the current. */
public class FluorescentLightBlock extends Block {
    public static final MapCodec<FluorescentLightBlock> CODEC = simpleCodec(FluorescentLightBlock::new);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final BooleanProperty FLICKER = BooleanProperty.create("flicker");

    public FluorescentLightBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(LIT, true).setValue(FLICKER, false));
    }

    @Override
    protected MapCodec<? extends FluorescentLightBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT, FLICKER);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(FLICKER);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT)) {
            level.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_CLIENTS);
            level.playSound(null, pos, ModSounds.LIGHT_BUZZ.get(), SoundSource.BLOCKS, 0.5f, 0.9f + random.nextFloat() * 0.2f);
            level.scheduleTick(pos, this, 2 + random.nextInt(random.nextInt(6) == 0 ? 80 : 12));
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) {
            level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_CLIENTS);
            // stutter back on, sometimes twice
            if (random.nextInt(3) == 0) {
                level.scheduleTick(pos, this, 1);
                level.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_CLIENTS);
            }
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT) && random.nextInt(160) == 0) {
            level.playLocalSound(pos, ModSounds.LIGHT_BUZZ.get(), SoundSource.BLOCKS, 0.12f, 0.8f + random.nextFloat() * 0.3f, false);
        }
    }
}
