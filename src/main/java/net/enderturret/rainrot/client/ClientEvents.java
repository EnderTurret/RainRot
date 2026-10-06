package net.enderturret.rainrot.client;

import org.jetbrains.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.block.entity.BlockEntity;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

import net.enderturret.rainrot.RainRot;
import net.enderturret.rainrot.block.entity.LanternMouseBlockEntity;
import net.enderturret.rainrot.init.RBlocks;
import net.enderturret.rainrot.init.RDataComponents;
import net.enderturret.rainrot.init.RItems;

@EventBusSubscriber(modid = RainRot.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {

	@SubscribeEvent
	static void registerItemColors(RegisterColorHandlersEvent.Item e) {
		e.register((stack, index) -> 0xFF000000 | stack.getOrDefault(RDataComponents.COLOR, 0xFFFFFF), RItems.DATA_PEARL.value());
		e.register((stack, index) -> 0xFF000000 | DyedItemColor.getOrDefault(stack, 0xFFFFFF), RBlocks.LANTERN_MOUSE_PLUSH.value());
	}

	@SubscribeEvent
	static void registerBlockColors(RegisterColorHandlersEvent.Block e) {
		e.register((state, level, pos, index) -> {
			if (level != null && pos != null) {
				final BlockEntity blockEntity = level.getBlockEntity(pos);
				if (blockEntity instanceof LanternMouseBlockEntity mouse)
					return 0xFF000000 | mouse.getColor();
			}

			return 0xFFFFFFFF;
		}, RBlocks.LANTERN_MOUSE_PLUSH.value());
	}

	@SubscribeEvent
	static void registerExtensions(RegisterClientExtensionsEvent e) {
		e.registerItem(new IClientItemExtensions() {
			@Override
			public @Nullable ArmPose getArmPose(LivingEntity entityLiving, InteractionHand hand, ItemStack itemStack) {
				return ArmPose.EMPTY;
			}
		}, RItems.SOLUTION);
	}

	private static final ResourceLocation SOLUTION_ID = ResourceLocation.fromNamespaceAndPath(RainRot.MOD_ID, "solution");

	@SubscribeEvent
	static void renderSolutionFirstPerson(RegisterGuiLayersEvent e) {
		e.registerAboveAll(SOLUTION_ID, ClientEvents::renderSolutionFirstPerson);
	}

	@SubscribeEvent
	static void renderSolutionThirdPerson(RenderLivingEvent.Post<LivingEntity, EntityModel<LivingEntity>> e) {
		final LivingEntity entity = e.getEntity();
		ItemStack stack;
		if (!(stack = entity.getMainHandItem()).is(RItems.SOLUTION) && !(stack = entity.getOffhandItem()).is(RItems.SOLUTION)) return;

		final PoseStack pose = e.getPoseStack();
		pose.pushPose();

		pose.translate(0, entity.getBbHeight() * 1.5f, 0);
		pose.mulPose(Axis.YP.rotationDegrees(-Mth.lerp(e.getPartialTick(), entity.yHeadRotO, entity.yHeadRot)));
		//pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(e.getPartialTick(), entity.xRotO, entity.getXRot())));

		Minecraft.getInstance().getItemRenderer().renderStatic(
				entity, stack, ItemDisplayContext.GUI, false, pose, e.getMultiBufferSource(),
				entity.level(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);

		pose.popPose();
	}

	private static void renderSolutionFirstPerson(GuiGraphics gui, DeltaTracker partialTick) {
		if (Minecraft.getInstance().options.hideGui || !Minecraft.getInstance().options.getCameraType().isFirstPerson()) return;

		final Player player = Minecraft.getInstance().player;
		ItemStack stack;
		if (!(stack = player.getMainHandItem()).is(RItems.SOLUTION) && !(stack = player.getOffhandItem()).is(RItems.SOLUTION)) return;

		final int windowWidth = Minecraft.getInstance().getWindow().getGuiScaledWidth();
		final int windowHeight = Minecraft.getInstance().getWindow().getGuiScaledHeight();

		gui.pose().pushPose();
		gui.pose().translate(windowWidth / 2, windowHeight / 2, 0);
		gui.pose().scale(3, 3, 3);
		gui.pose().translate(-8.1f, -7.9f, 0);

		gui.renderItem(player, stack, 0, 0, 0);

		gui.pose().popPose();
	}
}