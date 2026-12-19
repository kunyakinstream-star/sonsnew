package ru.sonsofpervouralsk.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Настенный термометр. Показания (heat 0..4 и лампочка alert) выставляет GameManager:
 * он раз в секунду обновляет все термометры рядом с игроками. ПКМ по нему показывает точные цифры.
 */
public class ThermometerBlock extends Block {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** 0 - холодная печь ... 4 - раскалённая. */
    public static final IntegerProperty HEAT = IntegerProperty.create("heat", 0, 4);
    /** Красная лампочка: печь горит, но дрова на исходе. */
    public static final BooleanProperty ALERT = BooleanProperty.create("alert");

    // Термометр смотрит в сторону FACING, стена - с противоположной стороны.
    private static final VoxelShape NORTH = Block.box(5, 1, 14, 11, 15, 16);
    private static final VoxelShape SOUTH = Block.box(5, 1, 0, 11, 15, 2);
    private static final VoxelShape WEST = Block.box(14, 1, 5, 16, 15, 11);
    private static final VoxelShape EAST = Block.box(0, 1, 5, 2, 15, 11);

    public ThermometerBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(HEAT, 0)
                .setValue(ALERT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HEAT, ALERT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        if (!face.getAxis().isHorizontal()) return null; // только на стену
        BlockPos pos = context.getClickedPos();
        BlockPos wall = pos.relative(face.getOpposite());
        if (!context.getLevel().getBlockState(wall).isFaceSturdy(context.getLevel(), wall, face)) return null;
        return this.defaultBlockState().setValue(FACING, face);
    }

    /** Есть ли за термометром твёрдая стена. */
    public static boolean hasWall(net.minecraft.world.level.Level level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        BlockPos wall = pos.relative(facing.getOpposite());
        return level.getBlockState(wall).isFaceSturdy(level, wall, facing);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
            default -> NORTH;
        };
    }
}
