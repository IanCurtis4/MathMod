package com.mathmod.client;

import com.mathmod.drawing.Mark;
import com.mathmod.item.Matters;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.FastColor;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;

import java.util.List;

/** Shows what a symbol of matter names. A group shows its items by turns, and a liquid is a square of itself, unlike its bucket. */
public final class MatterIcons {
    private static final long TURN_MILLIS = 1_000L;
    /** Thin, but not so thin that its faces fight for the same place. */
    private static final float DEPTH = 0.01F;
    /** Pixels around a liquid, in a place of 16. */
    private static final int LIQUID_EDGE = 2;

    private MatterIcons() {
    }

    /** True when a symbol shows what it names instead of itself. */
    public static boolean has(Mark mark) {
        return !Matters.shown(mark).isEmpty() || Matters.fluid(mark).isPresent();
    }

    /** Draws it in a place of 16 pixels, or nothing when there is nothing to show. @return whether it did */
    public static boolean draw(GuiGraphics graphics, Mark mark, int x, int y) {
        List<Item> items = Matters.shown(mark);
        if (!items.isEmpty()) {
            graphics.renderItem(now(items), x, y);
        }
        Matters.fluid(mark).ifPresent(fluid -> {
            int tint = IClientFluidTypeExtensions.of(fluid).getTintColor();
            graphics.blit(x + LIQUID_EDGE, y + LIQUID_EDGE, 0, 16 - 2 * LIQUID_EDGE, 16 - 2 * LIQUID_EDGE, sprite(fluid),
                    FastColor.ARGB32.red(tint) / 255.0F, FastColor.ARGB32.green(tint) / 255.0F, FastColor.ARGB32.blue(tint) / 255.0F, 1.0F);
        });
        return has(mark);
    }

    private static TextureAtlasSprite sprite(Fluid fluid) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(IClientFluidTypeExtensions.of(fluid).getStillTexture());
    }

    private static ItemStack now(List<Item> items) {
        return new ItemStack(items.get((int) (Util.getMillis() / TURN_MILLIS % items.size())));
    }

    /** Pressed flat, facing the south of the pose. */
    static void flat(ItemRenderer renderer, Mark mark, float size, PoseStack pose, MultiBufferSource buffers, Level level, int light) {
        Matters.fluid(mark).ifPresent(fluid -> liquid(fluid, size * (16 - 2 * LIQUID_EDGE) / 32.0F, pose.last(), buffers, light));
        List<Item> items = Matters.shown(mark);
        if (items.isEmpty()) {
            return;
        }
        pose.pushPose();
        pose.scale(size, size, DEPTH);
        renderer.renderStatic(now(items), ItemDisplayContext.GUI, light, OverlayTexture.NO_OVERLAY, pose, buffers, level, 0);
        pose.popPose();
    }

    private static void liquid(Fluid fluid, float half, PoseStack.Pose pose, MultiBufferSource buffers, int light) {
        TextureAtlasSprite sprite = sprite(fluid);
        int color = FastColor.ARGB32.opaque(IClientFluidTypeExtensions.of(fluid).getTintColor());
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
        for (int corner = 0; corner < 4; corner++) {
            boolean right = corner == 2 || corner == 3;
            boolean low = corner == 1 || corner == 2;
            buffer.addVertex(pose, right ? half : -half, low ? -half : half, 0.0F).setColor(color)
                    .setUv(right ? sprite.getU1() : sprite.getU0(), low ? sprite.getV1() : sprite.getV0())
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0.0F, 0.0F, 1.0F);
        }
    }
}
