package com.mathmod.client;

import com.mathmod.MathMod;
import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.item.ChalkItem;
import com.mathmod.item.InstrumentItem;
import com.mathmod.item.LaidInstrument;
import com.mathmod.presentation.MathSemanticColors;
import com.mathmod.registry.ModDataComponents;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** The drawing on the floor around an Anchor and, for a player with an instrument, the spots it can be laid on. */
final class RuneAnchorRenderer implements BlockEntityRenderer<RuneAnchorBlockEntity> {
    private static final ResourceLocation TEXTURE = MathMod.id("textures/block/chalk_stroke.png");
    /** Above chalk blocks, which are flat on the floor. */
    private static final float HEIGHT = 0.6F / DrawnPixels.BLOCK;
    /** Above the chalk around it, and above the Anchor. */
    private static final float SIGN_HEIGHT = 0.004F;
    private static final int AS_IT_IS = 0xFFFFFF;
    private static final int EMPTY_DOT = 0x55525A;
    /** Under the symbol in the middle, which would not be told from the face of the Anchor. */
    private static final int PLATE = 0x1C2028;
    private static final int PLATE_SIZE = 14;
    /** Blocks from the Anchor at which a player with an instrument sees the guides. */
    private static final double GUIDES_SEEN = 16.0D;
    /** Blocks from the pointer at which the spots are shown. */
    private static final double SPOTS_SEEN = 3.0D;
    private static final int CELLS = DrawnPixels.CELLS * 2 + 1;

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
        pose.translate(0.5D, HEIGHT, 0.5D);
        int[] light = new int[CELLS * CELLS];
        Arrays.fill(light, -1);
        // Each symbol has a texture of its own, so they all go before the chalk.
        for (Mark mark : shown.drawing().marks()) {
            if (MatterIcons.has(mark)) {
                continue;
            }
            mark.sign().texture().ifPresent(texture -> new Floor(level, anchor.getBlockPos(), pose.last(),
                    buffers.getBuffer(RenderType.entityCutoutNoCull(MathMod.id(texture))), light).sign(mark));
        }
        Floor floor = new Floor(level, anchor.getBlockPos(), pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light);
        shown.chalk().forEach(run -> floor.run(run, run.color().rgb()));
        shown.drawing().marks().forEach(floor::dots);
        for (Mark mark : shown.drawing().marks()) {
            if (MatterIcons.has(mark)) {
                // An item flat on the floor, with its top to the north.
                pose.pushPose();
                pose.translate(mark.spot().x(), Floor.above(mark) + SIGN_HEIGHT, mark.spot().z());
                pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
                MatterIcons.flat(items, mark, 0.75F, pose, buffers, level, floor.light(mark));
                pose.popPose();
            }
        }
        if (guides) {
            shown.guides().forEach(run -> floor.run(run, MathSemanticColors.BLUE));
        }
        if (close && Minecraft.getInstance().hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            Baked now = shown;
            if (instrument.getItem() instanceof InstrumentItem) {
                LaidInstrument laid = instrument.get(ModDataComponents.LAID_INSTRUMENT.get());
                AnchorDrawing.click(level, hit, laid == null ? null : laid.anchor())
                        .filter(click -> click.anchor() == anchor)
                        .ifPresent(click -> hints(floor, now, player, instrument, laid, click.pointer()));
            } else if (!ChalkItem.held(player).isEmpty() && !player.isSecondaryUseActive()) {
                AnchorDrawing.click(level, hit, null)
                        .filter(click -> click.anchor() == anchor)
                        .flatMap(click -> ChalkDrawing.nearest(now.markSpots(), click.pointer(), AnchorDrawing.SNAP))
                        .ifPresent(spot -> floor.ring(spot, MathSemanticColors.GOLD));
            }
        }
        pose.popPose();
    }

    private void hints(Floor floor, Baked shown, LocalPlayer player, ItemStack instrument, LaidInstrument laid, Spot pointer) {
        InstrumentItem item = (InstrumentItem) instrument.getItem();
        boolean waiting = laid != null && laid.anchor().equals(floor.anchor);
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

    private void preview(Floor floor, List<Stroke> strokes) {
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

    /**
     * Draws pixels on the floor, each block in its own light.
     *
     * @param light the light of each block, found when it is first asked for. Below zero until then
     */
    private record Floor(Level level, BlockPos anchor, PoseStack.Pose pose, VertexConsumer buffer, int[] light) {
        private void run(DrawnPixels.Run run, int color) {
            float left = run.column() / (float) DrawnPixels.BLOCK;
            float top = run.row() / (float) DrawnPixels.BLOCK;
            quad(run.x(), run.z(), run.length(), 1, left, top, left + run.length() / (float) DrawnPixels.BLOCK,
                    top + 1.0F / DrawnPixels.BLOCK, color, light(run.cell()), 0.0F);
        }

        /** The one in the middle is on top of the Anchor, on a dark plate. */
        private void sign(Mark mark) {
            int width = mark.sign().width() * mark.sign().floorScale();
            int height = mark.sign().height() * mark.sign().floorScale();
            quad(DrawnPixels.center(mark.spot().x()) - width / 2, DrawnPixels.center(mark.spot().z()) - height / 2,
                    width, height, 0.0F, 0.0F, 1.0F, 1.0F, AS_IT_IS, light(mark), above(mark) + SIGN_HEIGHT);
        }

        private void dots(Mark mark) {
            if (mark.spot().same(Spot.CENTER)) {
                quad(-PLATE_SIZE / 2, -PLATE_SIZE / 2, PLATE_SIZE, PLATE_SIZE, 0.5F, 0.5F, 0.5F, 0.5F, PLATE, light(mark), above(mark));
            }
            // Those of the middle fall on the floor around the Anchor.
            DrawnPixels.dots(mark).forEach(dot -> quad(dot.x(), dot.z(), 2, 2, 0.5F, 0.5F, 0.5F, 0.5F,
                    dot.filled() ? MathSemanticColors.TEAL : EMPTY_DOT, light(mark), SIGN_HEIGHT));
        }

        private static float above(Mark mark) {
            return mark.spot().same(Spot.CENTER) ? 1.0F : 0.0F;
        }

        private int light(Mark mark) {
            return mark.spot().same(Spot.CENTER) ? LevelRenderer.getLightColor(level, anchor.above())
                    : light(new DrawnPixels.Cell((int) Math.round(mark.spot().x()), (int) Math.round(mark.spot().z())));
        }

        /** A full square of pixels around a spot. */
        private void mark(Spot spot, int half, int color) {
            glow(pixel(spot.x()) - half, pixel(spot.z()) - half, half * 2, half * 2, color, 0.02F);
        }

        /** Around the middle it is as wide as the Anchor, which covers that spot. */
        private void ring(Spot spot, int color) {
            int half = spot.same(Spot.CENTER) ? DrawnPixels.BLOCK / 2 + 2 : 3;
            int x = pixel(spot.x()) - half;
            int z = pixel(spot.z()) - half;
            glow(x, z, half * 2, 1, color, 0.02F);
            glow(x, z + half * 2 - 1, half * 2, 1, color, 0.02F);
            glow(x, z + 1, 1, half * 2 - 2, color, 0.02F);
            glow(x + half * 2 - 1, z + 1, 1, half * 2 - 2, color, 0.02F);
        }

        /** Seen in the dark too. The middle of the texture has no gaps. */
        private void glow(int x, int z, int width, int depth, int color, float above) {
            quad(x, z, width, depth, 0.5F, 0.5F, 0.5F, 0.5F, color, LightTexture.FULL_BRIGHT, above);
        }

        private static int pixel(double blocks) {
            return (int) Math.round(blocks * DrawnPixels.BLOCK);
        }

        private int light(DrawnPixels.Cell cell) {
            int index = (cell.z() + CELLS / 2) * CELLS + cell.x() + CELLS / 2;
            if (light[index] < 0) {
                light[index] = LevelRenderer.getLightColor(level, anchor.offset(cell.x(), 0, cell.z()));
            }
            return light[index];
        }

        private void quad(int x, int z, int width, int depth, float u0, float v0, float u1, float v1, int color, int light, float above) {
            float left = x / (float) DrawnPixels.BLOCK;
            float top = z / (float) DrawnPixels.BLOCK;
            float right = (x + width) / (float) DrawnPixels.BLOCK;
            float bottom = (z + depth) / (float) DrawnPixels.BLOCK;
            vertex(left, above, top, u0, v0, color, light);
            vertex(left, above, bottom, u0, v1, color, light);
            vertex(right, above, bottom, u1, v1, color, light);
            vertex(right, above, top, u1, v0, color, light);
        }

        private void vertex(float x, float y, float z, float u, float v, int color, int light) {
            buffer.addVertex(pose, x, y, z).setColor(0xFF000000 | color).setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0.0F, 1.0F, 0.0F);
        }
    }
}
