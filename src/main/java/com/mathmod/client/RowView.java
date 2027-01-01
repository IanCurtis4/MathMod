package com.mathmod.client;

import com.mathmod.MathMod;
import com.mathmod.item.BarRow;
import com.mathmod.item.RowGuide;
import com.mathmod.presentation.MathSemanticColors;
import com.mathmod.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;

import java.util.stream.Stream;

/**
 * The row of bars that a ruler shows between two nodes: a golden box for each bar that is missing, a red one where something is in
 * the way. It stays while its owner holds the ruler, or what the row is made of.
 */
@EventBusSubscriber(modid = MathMod.MOD_ID, value = Dist.CLIENT)
final class RowView {
    private static final double INSET = 0.06D;
    @Nullable
    private static Component told;

    private RowView() {
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || minecraft.player == null || minecraft.level == null) {
            return;
        }
        LocalPlayer player = minecraft.player;
        ClientLevel level = minecraft.level;
        ItemStack ruler = ruler(player);
        RowGuide guide = BarRow.guide(ruler).orElse(null);
        if (guide == null || !BarRow.isEnd(level, guide.from())) {
            told = null;
            return;
        }
        BlockPos to = guide.to().orElseGet(() -> aimed(minecraft, guide.from()));
        if (to == null || !guide.waits() && !BarRow.isEnd(level, to)) {
            to = null;
            told = null;
        }
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        box(pose, lines, guide.from(), MathSemanticColors.IVORY, -0.02D);
        if (to != null) {
            BarRow row = BarRow.between(level, guide.from(), to);
            box(pose, lines, to, MathSemanticColors.IVORY, -0.02D);
            row.missing().forEach(pos -> box(pose, lines, pos, MathSemanticColors.GOLD, INSET));
            row.blocked().forEach(pos -> box(pose, lines, pos, MathSemanticColors.CORAL, -0.01D));
            Component line = guide.waits() ? row.aim() : row.line();
            if (!line.equals(told)) {
                told = line;
                player.displayClientMessage(line, true);
            }
        }
        pose.popPose();
        buffers.endBatch(RenderType.lines());
    }

    /** The one in a hand, or while a hand holds bars or nodes, the first one in the bag that shows a row. */
    private static ItemStack ruler(LocalPlayer player) {
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        if (shows(main) || shows(off)) {
            return shows(main) ? main : off;
        }
        return main.is(ModItems.RULER.get()) || !BarRow.builds(main) && !BarRow.builds(off) ? ItemStack.EMPTY
                : Stream.concat(Stream.of(off), player.getInventory().items.stream()).filter(stack -> BarRow.guide(stack).filter(guide -> !guide.waits()).isPresent()).findFirst().orElse(ItemStack.EMPTY);
    }

    private static boolean shows(ItemStack stack) {
        return BarRow.guide(stack).isPresent();
    }

    /** The node under the pointer, or the free place at the face that it is on, where somebody would put one. */
    @Nullable
    private static BlockPos aimed(Minecraft minecraft, BlockPos from) {
        if (!(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) {
            return null;
        }
        BlockPos node = BarRow.node(minecraft.level, hit.getBlockPos());
        BlockPos to = node != null ? node : hit.getBlockPos().relative(hit.getDirection());
        return to.equals(from) || !BarRow.reaches(from, to) ? null : to;
    }

    private static void box(PoseStack pose, VertexConsumer lines, BlockPos at, int color, double inset) {
        LevelRenderer.renderLineBox(pose, lines, at.getX() + inset, at.getY() + inset, at.getZ() + inset, at.getX() + 1.0D - inset, at.getY() + 1.0D - inset, at.getZ() + 1.0D - inset,
                (color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, 1.0F);
    }
}
