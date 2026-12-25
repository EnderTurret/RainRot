package net.enderturret.rainrot.block;

import org.apache.commons.lang3.function.TriConsumer;
import org.apache.commons.lang3.mutable.MutableBoolean;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.enderturret.rainrot.block.entity.LanternMouseBlockEntity;

public class LanternMousePlushieBlock extends WaterloggableHorizontalDirectionalBlock implements EntityBlock {

	public static final EnumProperty<LanternMousePart> PART = EnumProperty.create("part", LanternMousePart.class);
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

	private static final VoxelShape[] SHAPES = {
			box(5, 0, 5, 11, 16, 11), // Hanging
			box(7, 0, 7, 9, 16, 9), // Tail
			box(5, 0, 5, 11, 11, 11) // Floor
	};

	public LanternMousePlushieBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(PART, LanternMousePart.FLOOR_MOUSE).setValue(POWERED, false));
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES[state.getValue(PART).ordinal()];
	}

	@Override
	protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
		return Shapes.empty();
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		BlockState base = super.getStateForPlacement(ctx).setValue(POWERED, false);

		switch (ctx.getClickedFace()) {
			case UP -> base = base.setValue(PART, LanternMousePart.FLOOR_MOUSE);
			case DOWN -> {
				// Double-check we don't need to become a tail before we place a hanging mouse.
				final BlockState downState = ctx.getLevel().getBlockState(ctx.getClickedPos().below());
				if (downState.getBlock() instanceof LanternMousePlushieBlock && downState.getValue(PART) != LanternMousePart.FLOOR_MOUSE)
					base = base.setValue(PART, LanternMousePart.TAIL);
				else
					base = base.setValue(PART, LanternMousePart.HANGING_MOUSE);
			}
			default -> {
				LanternMousePart part = LanternMousePart.FLOOR_MOUSE;
				boolean powered = false;

				final BlockState downState = ctx.getLevel().getBlockState(ctx.getClickedPos().below());
				final BlockState upState = ctx.getLevel().getBlockState(ctx.getClickedPos().above());

				// If there's a hanging mouse or tail below us, we need to be a tail.
				if (downState.getBlock() instanceof LanternMousePlushieBlock && downState.getValue(PART) != LanternMousePart.FLOOR_MOUSE)
					part = LanternMousePart.TAIL;

				// If there's a hanging mouse or tail above us, we need to be a hanging mouse.
				else if (upState.getBlock() instanceof LanternMousePlushieBlock && upState.getValue(PART) != LanternMousePart.FLOOR_MOUSE) {
					part = LanternMousePart.HANGING_MOUSE;
					powered |= upState.getValue(POWERED);
				}

				// If there's a solid block above us, we should be a hanging mouse.
				else if (upState.isFaceSturdy(ctx.getLevel(), ctx.getClickedPos().above(), Direction.DOWN, SupportType.CENTER))
					part = LanternMousePart.HANGING_MOUSE;

				base = base.setValue(PART, part).setValue(POWERED, powered);
			}
		}

		return base;
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		if (state.getValue(PART) == LanternMousePart.FLOOR_MOUSE) return;

		final BlockState upperState = level.getBlockState(pos.above());
		if (upperState.getBlock() instanceof LanternMousePlushieBlock && upperState.getValue(PART) == LanternMousePart.HANGING_MOUSE)
			level.setBlockAndUpdate(pos.above(), upperState.setValue(PART, LanternMousePart.TAIL));
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
		// Check if we're a tail and the part below is no longer a hanging mouse.
		if (state.getValue(PART) == LanternMousePart.TAIL) {
			final BlockState lowerState = level.getBlockState(pos.below());
			if (!(lowerState.getBlock() instanceof LanternMousePlushieBlock) || lowerState.getValue(PART) == LanternMousePart.FLOOR_MOUSE)
				level.setBlock(pos, state.setValue(PART, LanternMousePart.HANGING_MOUSE), UPDATE_CLIENTS);
		}

		// Check if we need to adjust the power status of any mice.
		final BlockPos topPos = findLanternMouseTop(state, level, pos);
		final MutableBoolean powered = new MutableBoolean(false);

		// Ideally we would exit early for powered mice, but it would increase the complexity of this method for likely little performance gain.
		forEachInChain(state, level, topPos, (_level, _pos, _state) -> powered.setValue(powered.booleanValue() || _level.hasNeighborSignal(_pos)));

		forEachInChain(state, level, topPos, (_level, _pos, _state) -> {
			if (powered.booleanValue() != _state.getValue(POWERED))
				_level.setBlock(_pos, _state.setValue(POWERED, powered.booleanValue()), UPDATE_CLIENTS);
		});
	}

	private static BlockPos findLanternMouseTop(BlockState state, Level level, BlockPos pos) {
		if (state.getValue(PART) == LanternMousePart.FLOOR_MOUSE) return pos;

		BlockPos current = pos.mutable().above();
		BlockState temp;
		for (; (temp = level.getBlockState(current)).getBlock() instanceof LanternMousePlushieBlock && temp.getValue(PART) != LanternMousePart.FLOOR_MOUSE; current = current.above());

		// The moment we break out of the loop is the moment that the block at `current` is not a lantern mouse part.
		return current.below();
	}

	private static void forEachInChain(BlockState state, Level level, BlockPos topPos, TriConsumer<Level, BlockPos, BlockState> function) {
		if (state.getValue(PART) == LanternMousePart.FLOOR_MOUSE) {
			function.accept(level, topPos, state);
			return;
		}

		BlockPos current = topPos.mutable();
		BlockState nextState;

		for (; (nextState = level.getBlockState(current)).getBlock() instanceof LanternMousePlushieBlock && nextState.getValue(PART) != LanternMousePart.FLOOR_MOUSE; current = current.below())
			function.accept(level, current, nextState);
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
		if (!(stack.getItem() instanceof DyeItem dye)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

		final BlockEntity blockEntity = level.getBlockEntity(pos);
		int color = blockEntity instanceof LanternMouseBlockEntity mouse ? mouse.getColor() : 0xFFFFFF;

		// Apply the color change to every mouse in the chain which has the same color as the one being dyed.
		// (This makes dying longer chains less tedious.)
		final BlockPos topPos = findLanternMouseTop(state, level, pos);
		forEachInChain(state, level, topPos, (_level, _pos, _state) -> {
			final BlockEntity _blockEntity = level.getBlockEntity(_pos);
			if (_blockEntity instanceof LanternMouseBlockEntity mouse && mouse.getColor() == color)
				mouse.mergeColor(dye);
		});

		return ItemInteractionResult.sidedSuccess(level.isClientSide());
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new LanternMouseBlockEntity(pos, state);
	}

	@Override
	protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(PART, POWERED);
	}
}