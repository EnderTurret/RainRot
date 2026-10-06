package net.enderturret.rainrot.block.entity;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentMap.Builder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import net.enderturret.rainrot.init.RBlockEntities;
import net.enderturret.rainrot.init.RBlocks;

public final class LanternMouseBlockEntity extends BlockEntity {

	private int color = 0xFFFFFF;

	public LanternMouseBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
		super(type, pos, blockState);
	}

	public LanternMouseBlockEntity(BlockPos pos, BlockState blockState) {
		this(RBlockEntities.LANTERN_MOUSE.value(), pos, blockState);
	}

	public int getColor() {
		return color;
	}

	public void setColor(int value) {
		color = value & 0xFFFFFF;
		setChanged();
		level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
	}

	public void mergeColor(DyeItem other) {
		ItemStack stack = new ItemStack(RBlocks.LANTERN_MOUSE_PLUSH.value());
		stack.set(DataComponents.DYED_COLOR, new DyedItemColor(color, false));
		stack = DyedItemColor.applyDyes(stack, List.of(other));
		setColor(stack.get(DataComponents.DYED_COLOR).rgb());
	}

	@Override
	protected void applyImplicitComponents(DataComponentInput componentInput) {
		color = 0xFFFFFF & componentInput.getOrDefault(DataComponents.DYED_COLOR, new DyedItemColor(0xFFFFFF, true)).rgb();
	}

	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder components) {
		if (color != 0xFFFFFF)
			components.set(DataComponents.DYED_COLOR, new DyedItemColor(color, true));
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(Provider registries) {
		return saveWithoutMetadata(registries);
	}

	@Override
	protected void saveAdditional(CompoundTag tag, Provider registries) {
		super.saveAdditional(tag, registries);
		if (color != 0xFFFFFF) tag.putInt("color", color);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, Provider registries) {
		super.loadAdditional(tag, registries);
		color = tag.contains("color") ? tag.getInt("color") : 0xFFFFFF;
	}
}