package com.mathmod.client;

import com.mathmod.MathMod;
import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.item.ChalkItem;
import com.mathmod.item.InstrumentItem;
import com.mathmod.item.LaidInstrument;
import com.mathmod.presentation.MathSemanticColors;
import com.mathmod.registry.ModDataComponents;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** The drawing on the floor around an Anchor and, for a player with an instrument, the spots it can be laid on. */
final class RuneAnchorRenderer implements BlockEntityRenderer<RuneAnchorBlockEntity> {
    /** Blocks from the Anchor at which a player with an instrument sees the guides. */
    private static final double GUIDES_SEEN = 16.0D;
    /** Blocks from the pointer at which the spots are shown. */
    private static final double SPOTS_SEEN = 3.0D;

    private final Map<RuneAnchorBlockEntity, Baked> baked = new WeakHashMap<>();
    private Preview preview;

    private record Baked(ChalkDrawing drawing, List<DrawnPixels.Run> chalk, List<DrawnPixels.Run> guides, List<Spot> spots,
                         List<Spot> markSpots) {
        static Baked of(ChalkDrawing drawing) {
            List<Stroke> guides = new ArrayList<>(ChalkDrawing.DIRECTIONS);
            guides.addAll(drawing.strokes());
            return new Baked(drawing, DrawnPixels.chalk(drawing), DrawnPixels.guides(guides), drawing.spots(), drawing.markSpots());
        }
    }

    /** The strokes that the next use would draw. */
    private record Preview(List<Stroke> strokes, List<DrawnPixels.Run> runs) {
    }

    private final ItemRenderer items;

    RuneAnchorRenderer(BlockEntityRendererProvider.Context context) {
        items = context.getItemRenderer();
    }

    @Override
    public void render(RuneAnchorBlockEntity anchor, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int overlay) {
        Level level = anchor.getLevel();
        LocalPlayer player = Minecraft.getInstance().player;
        if (level == null || player == null) {
            return;
        }
        ItemStack instrument = held(player);
        boolean close = player.distanceToSqr(anchor.getBlockPos().getCenter()) < GUIDES_SEEN * GUIDES_SEEN;
        boolean guides = close && (!instrument.isEmpty() || !ChalkItem.held(player).isEmpty() && player.isSecondaryUseActive());
        if (anchor.drawing().isEmpty() && !guides) {
            baked.remove(anchor);
            return;
        }
        Baked shown = baked.get(anchor);
        if (shown == null || shown.drawing() != anchor.drawing()) {
            shown = Baked.of(anchor.drawing());
            baked.put(anchor, shown);
        }
        pose.pushPose();
        pose.translate(0.5D, ChalkFloor.HEIGHT, 0.5D);
        ChalkFloor.Light light = ChalkFloor.Light.of(level, anchor.getBlockPos());
        ChalkFloor.draw(shown.drawing(), shown.chalk(), pose, buffers, light, items, level);
        // Asked for again, because the items may have ended the batch of the chalk.
        ChalkFloor floor = new ChalkFloor(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(ChalkFloor.TEXTURE)), light);
        if (guides) {
            shown.guides().forEach(run -> floor.run(run, MathSemanticColors.BLUE));
        }
        if (close && Minecraft.getInstance().hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            Baked now = shown;
            if (instrument.getItem() instanceof InstrumentItem) {
                LaidInstrument laid = instrument.get(ModDataComponents.LAID_INSTRUMENT.get());
                AnchorDrawing.click(level, hit, laid == null ? null : laid.anchor())
                        .filter(click -> click.anchor() == anchor)
                        .ifPresent(click -> hints(floor, anchor.getBlockPos(), now, player, instrument, laid, click.pointer()));
            } else if (!ChalkItem.held(player).isEmpty() && !player.isSecondaryUseActive()) {
                AnchorDrawing.click(level, hit, null)
                        .filter(click -> click.anchor() == anchor)
                        .flatMap(click -> ChalkDrawing.nearest(now.markSpots(), click.pointer(), AnchorDrawing.SNAP))
                        .ifPresent(spot -> floor.ring(spot, MathSemanticColors.GOLD));
            }
        }
        pose.popPose();
    }

    private void hints(ChalkFloor floor, BlockPos anchor, Baked shown, LocalPlayer player, ItemStack instrument, LaidInstrument laid, Spot pointer) {
        InstrumentItem item = (InstrumentItem) instrument.getItem();
        boolean waiting = laid != null && laid.anchor().equals(anchor);
        if (item.kind() == InstrumentItem.Kind.SET_SQUARE && !waiting) {
            shown.drawing().lineAt(pointer, AnchorDrawing.SNAP)
                    .ifPresent(line -> preview(floor, List.of(new Stroke.Line(line.from(), line.to(), true))));
            return;
        }
        Spot chosen = ChalkDrawing.nearest(shown.spots(), pointer, AnchorDrawing.SNAP).orElse(null);
        shown.spots().stream()
                .filter(spot -> spot.distanceTo(pointer) < SPOTS_SEEN)
                .forEach(spot -> floor.mark(spot, 1, MathSemanticColors.TEAL));
        if (waiting && chosen != null) {
            ChalkDrawing.Drawn drawn = item.draw(shown.drawing(), instrument, player, laid, chosen);
            if (drawn.problem() == null) {
                preview(floor, shown.drawing().added(drawn.drawing()));
            }
        }
        if (waiting && item.kind() != InstrumentItem.Kind.SET_SQUARE) {
            floor.mark(laid.first(), 2, MathSemanticColors.GOLD);
            if (laid.first().same(Spot.CENTER)) {
                floor.ring(laid.first(), MathSemanticColors.GOLD);
            }
        }
        if (chosen != null) {
            floor.ring(chosen, MathSemanticColors.GOLD);
        }
    }

    private void preview(ChalkFloor floor, List<Stroke> strokes) {
        if (preview == null || !preview.strokes().equals(strokes)) {
            preview = new Preview(List.copyOf(strokes), strokes.getFirst().guide() ? DrawnPixels.guides(strokes) : DrawnPixels.chalk(strokes));
        }
        preview.runs().forEach(run -> floor.glow(run.x(), run.z(), run.length(), 1,
                run.color() == ChalkColor.WHITE ? MathSemanticColors.GOLD : run.color().rgb(), 0.01F));
    }

    private static ItemStack held(LocalPlayer player) {
        return player.getMainHandItem().getItem() instanceof InstrumentItem ? player.getMainHandItem()
                : player.getOffhandItem().getItem() instanceof InstrumentItem ? player.getOffhandItem() : ItemStack.EMPTY;
    }

    /** The drawing is wider than its block, so it is also shown when the Anchor is out of view. */
    @Override
    public boolean shouldRenderOffScreen(RuneAnchorBlockEntity anchor) {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(RuneAnchorBlockEntity anchor) {
        return new AABB(anchor.getBlockPos()).inflate(DrawnPixels.CELLS, 0.0D, DrawnPixels.CELLS);
    }
}
