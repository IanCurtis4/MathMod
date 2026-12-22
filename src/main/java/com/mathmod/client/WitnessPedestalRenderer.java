package com.mathmod.client;

import com.mathmod.block.WitnessPedestalBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;

/** The catalyst, turning slowly above the pedestal. */
final class WitnessPedestalRenderer implements BlockEntityRenderer<WitnessPedestalBlockEntity> {
    private final ItemRenderer items;

    WitnessPedestalRenderer(BlockEntityRendererProvider.Context context) {
        items = context.getItemRenderer();
    }

    @Override
    public void render(WitnessPedestalBlockEntity pedestal, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        if (pedestal.item().isEmpty() || pedestal.getLevel() == null) {
            return;
        }
        float time = Math.floorMod(pedestal.getLevel().getGameTime(), 360L) + partialTick;
        pose.pushPose();
        pose.translate(0.5D, 1.0D, 0.5D);
        pose.mulPose(Axis.YP.rotationDegrees(time));
        items.renderStatic(pedestal.item(), ItemDisplayContext.GROUND, light, overlay, pose, buffers, pedestal.getLevel(), 0);
        pose.popPose();
    }
}
