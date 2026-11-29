package se.puggan.factory.blocks;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;
import se.puggan.factory.Factory;
import se.puggan.factory.container.FactoryEntity;

public class FactoryBlock extends BaseEntityBlock {
    public static final MapCodec<FactoryBlock> CODEC = simpleCodec(FactoryBlock::new);
    public static final Component menuTitle = Component.translatable("container.factory");
    public static final BooleanProperty loadedProperty = BooleanProperty.create("loaded");
    public static final BooleanProperty enabledProperty = BlockStateProperties.ENABLED;
    public static final BooleanProperty openProperty = BlockStateProperties.OPEN;

    public static Level lastWorld;
    public static BlockPos lastBlockPosition;

    /** Properties must have the block id set (BlockBehaviour.Properties.setId) */
    public FactoryBlock(BlockBehaviour.Properties properties) {
        super(properties);
        BlockState bs = defaultBlockState();
        bs = bs.setValue(loadedProperty, false);
        bs = bs.setValue(enabledProperty, false);
        bs = bs.setValue(openProperty, false);
        registerDefaultState(bs);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
        InteractionResult defaultType = super.useWithoutItem(state, world, pos, player, hit);

        if (defaultType != InteractionResult.PASS) {
            return defaultType;
        }

        if (world.isClientSide()) {
            lastWorld = world;
            lastBlockPosition = pos;
            return InteractionResult.SUCCESS;
        }

        lastWorld = world;
        lastBlockPosition = pos;
        BlockEntity blockEntity = world.getBlockEntity(pos);
        lastWorld = null;
        lastBlockPosition = null;

        if(!(blockEntity instanceof FactoryEntity)) {
            Factory.LOGGER.error("blockEntity at " + pos + " is not an FactoryEntity");
            return InteractionResult.FAIL;
        }

        FactoryEntity entity = (FactoryEntity) blockEntity;

        player.openMenu(entity);

        //NamedScreenHandlerFactory container = state.createScreenHandlerFactory(world, pos);
        //player.openHandledScreen(container);

        return InteractionResult.SUCCESS;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (state.getBlock() != newState.getBlock()) {
            if (level.getBlockEntity(pos) instanceof FactoryEntity entity) {
                // Don't drop the recipe result, it is only a preview
                entity.removeItemNoUpdate(FactoryEntity.resultSlotIndex);
                Containers.dropContents(level, pos, entity);
                level.updateNeighbourForOutputSignal(pos, this);
            }
            super.onRemove(state, level, pos, newState, isMoving);
        }
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(loadedProperty, enabledProperty, openProperty);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        FactoryEntity entity = new FactoryEntity(pos, state);
        if(lastBlockPosition != null) {
            entity.setLevel(lastWorld);
        }
        return entity;
    }

    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, Factory.blockEntityType, world.isClientSide() ? null : FactoryEntity::serverTick);
    }
}
