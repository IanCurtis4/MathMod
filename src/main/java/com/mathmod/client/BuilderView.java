package com.mathmod.client;

import com.mathmod.MathMod;
import com.mathmod.item.BuilderAim;
import com.mathmod.item.BuilderAim.Place;
import com.mathmod.item.BuilderAim.There;
import com.mathmod.item.BuilderHandItem;
import com.mathmod.presentation.MathSemanticColors;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.List;

/** The stretch that a use of the Builder's hand would fill now, in another colour than the rest of the guide. */
@EventBusSubscriber(modid = MathMod.MOD_ID, value = Dist.CLIENT)
final class BuilderView {
    private static List<BlockPos> lacks = List.of();
    private static long looked;

    private BuilderView() {
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || player == null || minecraft.level == null) {
            return;
        }
        if (!(player.getMainHandItem().getItem() instanceof BuilderHandItem) && !(player.getOffhandItem().getItem() instanceof BuilderHandItem)) {
            lacks = List.of();
            return;
        }
        if (looked != minecraft.level.getGameTime()) {
            looked = minecraft.level.getGameTime();
            boolean floor = minecraft.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK && BuilderHandItem.isFloor(minecraft.level, hit);
            lacks = floor ? List.of() : BuilderAim.of(player).map(stretch -> stretch.places().stream().filter(place -> BuilderAim.there(minecraft.level, place) == There.EMPTY).map(Place::pos).toList()).orElse(List.of());
        }
        if (lacks.isEmpty()) {
            return;
        }
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        lacks.forEach(pos -> RowView.box(pose, lines, pos, MathSemanticColors.TEAL, 0.02D));
        pose.popPose();
        buffers.endBatch(RenderType.lines());
    }
}
