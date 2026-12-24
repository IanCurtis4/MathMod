package com.mathmod.client;

import com.mathmod.drawing.Mark;
import com.mathmod.item.Matters;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.Util;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

/** Shows what a symbol of matter names. A group shows its items by turns. */
public final class MatterIcons {
    private static final long TURN_MILLIS = 1_000L;
    /** Thin, but not so thin that its faces fight for the same place. */
    private static final float DEPTH = 0.01F;

    private MatterIcons() {
    }

    public static ItemStack now(List<Item> items) {
        return new ItemStack(items.get((int) (Util.getMillis() / TURN_MILLIS % items.size())));
    }

    /** Pressed flat, facing the south of the pose. */
    static void flat(ItemRenderer renderer, Mark mark, float size, PoseStack pose, MultiBufferSource buffers, Level level, int light) {
        List<Item> items = Matters.shown(mark);
        if (items.isEmpty()) {
            return;
        }
        pose.pushPose();
        pose.scale(size, size, DEPTH);
        renderer.renderStatic(now(items), ItemDisplayContext.GUI, light, OverlayTexture.NO_OVERLAY, pose, buffers, level, 0);
        pose.popPose();
    }
}
