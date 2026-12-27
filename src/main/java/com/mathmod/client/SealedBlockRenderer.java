package com.mathmod.client;

import com.mathmod.MathMod;
import com.mathmod.presentation.MathSemanticColors;
import com.mathmod.seal.SealedBlockEntity;
import com.mathmod.seal.SealedContent;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

/** A sealed block looks like what it was, with two bands of chalk around it and a seal where they cross. */
final class SealedBlockRenderer implements BlockEntityRenderer<SealedBlockEntity> {
    private static final ResourceLocation STROKE = MathMod.id("textures/block/chalk_stroke.png");
    private static final ResourceLocation SEAL = MathMod.id("textures/block/chalk_seal.png");
    private static final float PIXEL = 1.0F / 16.0F;
    /** How far the bands are from the block, and the seal from the bands. */
    private static final double OVER = 0.006D;
    private static final double BAND = 1.5D * PIXEL;
    private static final double SEAL_SIZE = 3.5D * PIXEL;
    private static final int FULL = 0xF000F0;

    SealedBlockRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(SealedBlockEntity seal, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        block(seal.shown(), pose, buffers, light, overlay);
        bands(seal.shape().bounds(), pose, buffers, light);
    }

    /** The same in a hand, a slot or on the ground. */
    static final class Item extends BlockEntityWithoutLevelRenderer {
        Item() {
            super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        }

        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            BlockState shown = SealedContent.facing(SealedContent.of(stack).state(), Direction.NORTH);
            block(shown, pose, buffers, light, overlay);
            bands(SealedBlockEntity.shape(shown).bounds(), pose, buffers, light);
        }
    }

    private static void block(BlockState sealed, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (sealed.isAir()) {
            return;
        }
        // Nothing burns in there.
        BlockState shown = sealed.hasProperty(BlockStateProperties.LIT) ? sealed.setValue(BlockStateProperties.LIT, false) : sealed;
        pose.pushPose();
        if (shown.getRenderShape() != RenderShape.MODEL && shown.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            // These are drawn as their items, which look to the south.
            pose.translate(0.5F, 0.0F, 0.5F);
            pose.mulPose(Axis.YP.rotationDegrees(-shown.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot()));
            pose.translate(-0.5F, 0.0F, -0.5F);
        }
        if (shown.getRenderShape() == RenderShape.INVISIBLE) {
            // Only its block entity draws it, as with a decorated pot, and that is gone.
            pose.translate(0.5F, 0.5F, 0.5F);
            Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(shown.getBlock()), ItemDisplayContext.NONE, light, overlay, pose, buffers, null, 0);
        } else {
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(shown, pose, buffers, light, overlay);
        }
        pose.popPose();
    }

    /** Also for the model of a magic that has not sealed anything yet. */
    static void bands(AABB block, PoseStack pose, MultiBufferSource buffers, int light) {
        AABB box = block.inflate(OVER);
        double x = (box.minX + box.maxX) / 2.0D;
        double z = (box.minZ + box.maxZ) / 2.0D;
        VertexConsumer chalk = buffers.getBuffer(RenderType.entityCutoutNoCull(STROKE));
        AABB across = new AABB(box.minX, box.minY, z - BAND, box.maxX, box.maxY, z + BAND);
        AABB along = new AABB(x - BAND, box.minY, box.minZ, x + BAND, box.maxY, box.maxZ);
        for (Direction side : Direction.values()) {
            if (side.getAxis() != Direction.Axis.Z) {
                face(across, side, 0.0F, pose.last(), chalk, light);
            }
            if (side.getAxis() != Direction.Axis.X) {
                face(along, side, 0.0F, pose.last(), chalk, light);
            }
        }
        AABB seal = new AABB(x - SEAL_SIZE, box.minY, z - SEAL_SIZE, x + SEAL_SIZE, box.maxY + OVER, z + SEAL_SIZE);
        face(seal, Direction.UP, 1.0F, pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(SEAL)), light);
    }

    static void bands(AABB block, PoseStack pose, MultiBufferSource buffers) {
        bands(block, pose, buffers, FULL);
    }

    /** @param whole 1 for the whole texture, 0 for as much of it as the face is long and wide */
    private static void face(AABB box, Direction side, float whole, PoseStack.Pose pose, VertexConsumer buffer, int light) {
        double[][] corners = switch (side) {
            case UP -> new double[][]{{box.minX, box.maxY, box.minZ}, {box.minX, box.maxY, box.maxZ}, {box.maxX, box.maxY, box.maxZ}, {box.maxX, box.maxY, box.minZ}};
            case DOWN -> new double[][]{{box.minX, box.minY, box.maxZ}, {box.minX, box.minY, box.minZ}, {box.maxX, box.minY, box.minZ}, {box.maxX, box.minY, box.maxZ}};
            case NORTH -> new double[][]{{box.maxX, box.maxY, box.minZ}, {box.maxX, box.minY, box.minZ}, {box.minX, box.minY, box.minZ}, {box.minX, box.maxY, box.minZ}};
            case SOUTH -> new double[][]{{box.minX, box.maxY, box.maxZ}, {box.minX, box.minY, box.maxZ}, {box.maxX, box.minY, box.maxZ}, {box.maxX, box.maxY, box.maxZ}};
            case WEST -> new double[][]{{box.minX, box.maxY, box.minZ}, {box.minX, box.minY, box.minZ}, {box.minX, box.minY, box.maxZ}, {box.minX, box.maxY, box.maxZ}};
            case EAST -> new double[][]{{box.maxX, box.maxY, box.maxZ}, {box.maxX, box.minY, box.maxZ}, {box.maxX, box.minY, box.minZ}, {box.maxX, box.maxY, box.minZ}};
        };
        float wide = whole > 0.0F ? whole : (float) length(corners[0], corners[3]);
        float high = whole > 0.0F ? whole : (float) length(corners[0], corners[1]);
        float[][] uvs = {{0.0F, 0.0F}, {0.0F, high}, {wide, high}, {wide, 0.0F}};
        for (int i = 0; i < 4; i++) {
            buffer.addVertex(pose, (float) corners[i][0], (float) corners[i][1], (float) corners[i][2]).setColor(0xFF000000 | MathSemanticColors.IVORY)
                    .setUv(uvs[i][0], uvs[i][1]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                    .setNormal(pose, side.getStepX(), side.getStepY(), side.getStepZ());
        }
    }

    private static double length(double[] from, double[] to) {
        return Math.abs(from[0] - to[0]) + Math.abs(from[1] - to[1]) + Math.abs(from[2] - to[2]);
    }
}
