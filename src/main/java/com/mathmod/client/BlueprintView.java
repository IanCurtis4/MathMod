package com.mathmod.client;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.item.BarRow;
import com.mathmod.item.BlueprintGuide;
import com.mathmod.item.BlueprintPlace;
import com.mathmod.item.BlueprintSheets;
import com.mathmod.presentation.MathSemanticColors;
import com.mathmod.structure.Blueprint;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;

import java.util.stream.Stream;

/**
 * The form of a piece over the Anchor that a sheet shows it on: a small golden box for each bar that is missing, a large one in
 * ivory for each node, and a red one where something is in the way. What stands on the floor has the guide of its Anchor instead.
 */
@EventBusSubscriber(modid = MathMod.MOD_ID, value = Dist.CLIENT)
final class BlueprintView {
    private static final double INSET = 0.12D;
    /** Ticks between two looks at the world. */
    private static final int LOOK_TICKS = 5;
    @Nullable
    private static ItemStack read;
    @Nullable
    private static Blueprint form;
    @Nullable
    private static BlueprintPlace place;
    private static long looked;
    @Nullable
    private static Component told;

    private BlueprintView() {
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || minecraft.player == null || minecraft.level == null) {
            return;
        }
        ClientLevel level = minecraft.level;
        ItemStack sheet = sheet(minecraft.player);
        BlueprintGuide guide = BlueprintSheets.guide(sheet);
        GlobalPos at = guide.anchor().filter(pos -> pos.dimension().equals(level.dimension())).orElse(null);
        if (at == null || !(level.getBlockEntity(at.pos()) instanceof RuneAnchorBlockEntity anchor) || anchor.solid().isPresent()) {
            read = null;
            told = null;
            return;
        }
        long now = level.getGameTime();
        boolean other = read == null || !ItemStack.isSameItemSameComponents(read, sheet);
        if (other) {
            read = sheet.copy();
            form = BlueprintSheets.shown(sheet).filter(Blueprint::isPiece).orElse(null);
        }
        if (form == null) {
            return;
        }
        if (other || place == null || now - looked >= LOOK_TICKS || now < looked) {
            place = BlueprintPlace.of(level, at.pos(), form);
            looked = now;
            Component line = place.line();
            if (!line.equals(told)) {
                told = line;
                minecraft.player.displayClientMessage(line, true);
            }
        }
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        for (BlockPos bar : place.bars()) {
            RowView.box(pose, lines, bar, MathSemanticColors.GOLD, INSET);
        }
        for (BlockPos node : place.nodes()) {
            RowView.box(pose, lines, node, MathSemanticColors.IVORY, -0.02D);
        }
        for (BlockPos blocked : place.blocked()) {
            RowView.box(pose, lines, blocked, MathSemanticColors.CORAL, -0.01D);
        }
        pose.popPose();
        buffers.endBatch(RenderType.lines());
    }

    /** The one in a hand, or while a hand holds bars or nodes, the first one in the bag that shows something. */
    private static ItemStack sheet(LocalPlayer player) {
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        if (shows(main) || shows(off)) {
            return shows(main) ? main : off;
        }
        return !BarRow.builds(main) && !BarRow.builds(off) ? ItemStack.EMPTY
                : Stream.concat(Stream.of(off), player.getInventory().items.stream()).filter(BlueprintView::shows).findFirst().orElse(ItemStack.EMPTY);
    }

    private static boolean shows(ItemStack stack) {
        return BlueprintSheets.isOn(stack) && BlueprintSheets.guide(stack).anchor().isPresent();
    }
}
