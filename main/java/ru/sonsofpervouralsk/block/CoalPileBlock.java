package ru.sonsofpervouralsk.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Куча горящих углей. Без коллизии - на неё можно "наступить".
 * Смерть через 3 секунды обрабатывает GameManager.tickCoal.
 */
public class CoalPileBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 6, 15);

    public CoalPileBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
