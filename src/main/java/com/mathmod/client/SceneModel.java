package com.mathmod.client;

import com.mathmod.block.RitualSheetBlock;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkPlan;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.drawing.Writing;
import com.mathmod.presentation.MathSemanticColors;
import com.mathmod.registry.ModBlocks;
import com.mathmod.scene.Gauge;
import com.mathmod.scene.RitualScene;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;

/**
 * A scene as a small model in a screen: the blocks that stand around the drawing now, the chalk as far as it is written, and
 * what is missing as a ghost. A drawing that has no place of its own here lies on a plain floor.
 */
public final class SceneModel {
    /** Layers above the floor when no structure says how many matter. */
    private static final int PLAIN_HEIGHT = 1;
    /** Blocks between the outermost chalk and the edge of the floor. */
    private static final int MARGIN = 1;
    /** Ticks between two looks at the blocks. */
    private static final int LOOK_TICKS = 10;
    private static final long PULSE_MILLIS = 1_600L;
    /** Blocks from the pointer to the middle of a symbol. */
    private static final double SYMBOL = 0.8D;

    /**
     * What the screen points at.
     *
     * @param reach the radius of the circle to light up, or 0
     */
    public record Lit(@Nullable Spot hovered, @Nullable Spot chosen, double reach) {
        public static final Lit NONE = new Lit(null, null, 0.0D);
    }

    private record Standing(BlockPos pos, BlockState state) {
    }

    private final ClientLevel level;
    private RitualScene scene;
    private Place place;
    private int age;
    private List<Standing> blocks = List.of();
    /** Layers from the floor to the highest block. */
    private int top;
    private Writing.Moment shown;
    private List<DrawnPixels.Run> chalk = List.of();
    private List<DrawnPixels.Run> fresh = List.of();
    /** The drawing with the planned symbols, once it is all written. */
    @Nullable
    private ChalkDrawing marked;
    private List<DrawnPixels.Run> markedChalk = List.of();
    private List<DrawnPixels.Run> circle = List.of();
    private double litReach;
    private List<DrawnPixels.Run> litCircle = List.of();
    /** From blocks, counted from the corner of the Anchor, to the screen, as in the last frame. */
    /** True when nothing of the drawing is still to be written. */
    private boolean whole;
    private Matrix4f view = new Matrix4f();

    public SceneModel(ClientLevel level, RitualScene scene) {
        this.level = level;
        show(scene);
    }

    public void show(RitualScene next) {
        scene = next;
        shown = null;
        circle = ChalkFloor.circle(next.plan());
        place = new Place(level, next);
        look();
    }

    /** How the ritual goes now, in the same place. */
    public void show(List<Gauge> gauges) {
        scene = scene.with(gauges);
    }

    public void tick() {
        if (++age % LOOK_TICKS == 0) {
            look();
        }
    }

    private void look() {
        List<Standing> found = new ArrayList<>();
        int reach = place.reach;
        for (BlockPos pos : BlockPos.betweenClosed(scene.pos().offset(-reach, -1, -reach), scene.pos().offset(reach, place.height - 1, reach))) {
            BlockState state = place.getBlockState(pos);
            if (!state.isAir()) {
                found.add(new Standing(pos.immutable(), state));
            }
        }
        blocks = List.copyOf(found);
        top = blocks.stream().mapToInt(standing -> standing.pos().getY() - scene.pos().getY() + 1).max().orElse(1);
    }

    /**
     * Draws the model in the middle of a rectangle, and nothing outside of it.
     *
     * @param yaw   degrees. At 0 north is at the top
     * @param pitch degrees. At 90 the floor is seen from straight above
     */
    public void render(GuiGraphics graphics, int x, int y, int width, int height, float yaw, float pitch, float zoom, Writing.Moment moment, Lit lit, float partialTick) {
        if (!moment.equals(shown)) {
            shown = moment;
            chalk = DrawnPixels.chalk(moment.done());
            fresh = moment.fresh().isEmpty() ? List.of() : DrawnPixels.chalk(moment.fresh());
            whole = moment.fresh().isEmpty() && moment.done().marks().size() == scene.drawing().marks().size();
            marked = whole && !scene.plan().isEmpty() ? scene.plan().marked(moment.done()) : null;
            markedChalk = marked == null ? List.of() : DrawnPixels.chalk(marked);
        }
        graphics.flush();
        graphics.enableScissor(x, y, x + width, y + height);
        // The model is deeper than the layers of a screen, so it gets the whole depth for itself.
        RenderSystem.clear(256, Minecraft.ON_OSX);
        PoseStack pose = graphics.pose();
        pose.pushPose();
        float scale = scale(width, height) * zoom;
        pose.translate(x + width / 2.0F, y + height / 2.0F, 0.0F);
        pose.scale(scale, -scale, scale);
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.translate(-0.5F, -top / 2.0F, -0.5F);
        // Light falls as in the world, whichever way the model is turned.
        pose.last().normal().identity();
        view = new Matrix4f(pose.last().pose());
        Lighting.setupLevel();
        MultiBufferSource.BufferSource buffers = graphics.bufferSource();
        blocks(pose, buffers, false);
        buffers.endBatch();
        chalk(pose, buffers, moment, lit, yaw);
        blockEntities(pose, buffers, partialTick);
        buffers.endBatch();
        blocks(pose, buffers, true);
        gaps(pose, buffers);
        buffers.endBatch();
        pose.popPose();
        Lighting.setupFor3DItems();
        RenderSystem.clear(256, Minecraft.ON_OSX);
        graphics.disableScissor();
    }

    /** Pixels for a block, so that everything fits from every side, seen from above at a slant. */
    private float scale(int width, int height) {
        float across = (place.reach * 2 + 1) * Mth.SQRT_OF_TWO;
        return Math.min(width / across, height / (across * 0.8F + (top + 1) * 0.6F));
    }

    private void blocks(PoseStack pose, MultiBufferSource buffers, boolean clear) {
        BlockRenderDispatcher renderer = Minecraft.getInstance().getBlockRenderer();
        RandomSource random = RandomSource.create();
        for (Standing standing : blocks) {
            if (standing.state().getRenderShape() != RenderShape.MODEL) {
                continue;
            }
            BakedModel model = renderer.getBlockModel(standing.state());
            ModelData data = model.getModelData(place, standing.pos(), standing.state(), place.data(standing.pos()));
            long seed = standing.state().getSeed(standing.pos());
            random.setSeed(seed);
            for (RenderType type : model.getRenderTypes(standing.state(), random, data)) {
                boolean seeThrough = type == RenderType.translucent();
                if (seeThrough == clear) {
                    pose.pushPose();
                    translate(pose, standing.pos());
                    random.setSeed(seed);
                    renderer.renderBatched(standing.state(), standing.pos(), place, pose, buffers.getBuffer(seeThrough ? glass() : type), true, random, data, type);
                    pose.popPose();
                }
            }
        }
    }

    /** The one for the world would draw into another target than the screen. */
    private static RenderType glass() {
        return RenderType.entityTranslucentCull(InventoryMenu.BLOCK_ATLAS);
    }

    private void translate(PoseStack pose, BlockPos pos) {
        pose.translate(pos.getX() - scene.pos().getX(), pos.getY() - scene.pos().getY(), pos.getZ() - scene.pos().getZ());
    }

    private void chalk(PoseStack pose, MultiBufferSource buffers, Writing.Moment moment, Lit lit, float yaw) {
        pose.pushPose();
        pose.translate(0.5F, ChalkFloor.HEIGHT, 0.5F);
        boolean plans = marked != null && ChalkFloor.plansShow();
        ChalkFloor.draw(plans ? marked : moment.done(), plans ? markedChalk : chalk, pose, buffers, ChalkFloor.Light.FULL, Minecraft.getInstance().getItemRenderer(), level);
        ChalkFloor floor = new ChalkFloor(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(ChalkFloor.TEXTURE)), ChalkFloor.Light.FULL);
        fresh.forEach(run -> floor.glow(run.x(), run.z(), run.length(), 1, MathSemanticColors.GOLD, 0.01F));
        List<Gauge> gauges = whole ? scene.gauges() : List.of();
        ChalkGauges.rings(floor, gauges);
        if (marked != null) {
            floor.guide(scene.plan(), circle);
        }
        if (lit.reach() != litReach) {
            litReach = lit.reach();
            litCircle = litReach == 0.0D ? List.of() : ChalkFloor.circle(litReach);
        }
        litCircle.forEach(run -> floor.glow(run.x(), run.z(), run.length(), 1, MathSemanticColors.TEAL, 0.012F));
        if (lit.chosen() != null) {
            floor.frame(lit.chosen(), MathSemanticColors.TEAL);
        }
        if (lit.hovered() != null) {
            floor.frame(lit.hovered(), MathSemanticColors.BLUE);
        }
        ChalkGauges.values(pose, buffers, Minecraft.getInstance().font, gauges, -yaw);
        pose.popPose();
    }

    /** Chests, pedestals with what they hold. The Anchor itself would draw all of its chalk at once, so it is left out. */
    private void blockEntities(PoseStack pose, MultiBufferSource buffers, float partialTick) {
        for (Standing standing : blocks) {
            BlockEntity entity = standing.pos().equals(scene.pos()) ? null : place.getBlockEntity(standing.pos());
            BlockEntityRenderer<BlockEntity> renderer = entity == null ? null : Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(entity);
            if (renderer != null) {
                pose.pushPose();
                translate(pose, standing.pos());
                renderer.render(entity, partialTick, pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
        }
    }

    /** What is missing fades in and out in its place, and what is wrong stands in a red frame. */
    private void gaps(PoseStack pose, MultiBufferSource buffers) {
        BlockRenderDispatcher renderer = Minecraft.getInstance().getBlockRenderer();
        float pulse = 0.45F + 0.2F * Mth.sin(Util.getMillis() % PULSE_MILLIS * Mth.TWO_PI / PULSE_MILLIS);
        for (RitualScene.Gap gap : scene.gaps()) {
            BlockState expected = gap.expected().defaultBlockState();
            if (!gap.wrong() && expected.getRenderShape() == RenderShape.MODEL) {
                pose.pushPose();
                translate(pose, gap.pos());
                renderer.renderBatched(expected, gap.pos(), place, pose, new Faint(buffers.getBuffer(glass()), pulse), false, RandomSource.create(42L));
                pose.popPose();
            }
        }
        pose.pushPose();
        // A line gets its width across its own direction, so that has to turn with the model.
        pose.last().normal().set(pose.last().pose());
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        for (RitualScene.Gap gap : scene.gaps()) {
            int color = gap.wrong() ? MathSemanticColors.CORAL : MathSemanticColors.GOLD;
            pose.pushPose();
            translate(pose, gap.pos());
            LevelRenderer.renderLineBox(pose, lines, -0.01D, -0.01D, -0.01D, 1.01D, 1.01D, 1.01D,
                    (color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, 1.0F);
            pose.popPose();
        }
        pose.popPose();
    }

    /** The finished symbol under a point of the screen. */
    public Optional<Mark> markAt(double mouseX, double mouseY) {
        return shown == null ? Optional.empty() : spotAt(mouseX, mouseY, shown.done().marks().stream().map(Mark::spot).toList())
                .flatMap(spot -> shown.done().markAt(spot, Spot.SAME));
    }

    /** The one of some places that is under a point of the screen. */
    public Optional<Spot> spotAt(double mouseX, double mouseY, List<Spot> spots) {
        double near = SYMBOL * new Vector3f(view.m00(), view.m01(), view.m02()).length();
        Spot found = null;
        for (Spot spot : spots) {
            Vector3f at = view.transformPosition(new Vector3f((float) spot.x() + 0.5F, spot.same(Spot.CENTER) ? 1.0F : 0.0F, (float) spot.z() + 0.5F));
            double distance = Math.hypot(at.x() - mouseX, at.y() - mouseY);
            if (distance < near) {
                near = distance;
                found = spot;
            }
        }
        return Optional.ofNullable(found);
    }

    /** The blocks of a scene and nothing around them, in full light. */
    private static final class Place implements BlockAndTintGetter {
        private final ClientLevel level;
        private final BlockPos middle;
        private final BlockState carrier;
        private final int reach;
        private final int height;

        private Place(ClientLevel level, RitualScene scene) {
            this.level = level;
            middle = scene.pos();
            boolean here = !scene.sheet() && level.isLoaded(middle) && level.getBlockState(middle).is(ModBlocks.RUNE_ANCHOR.get());
            carrier = here ? null : scene.sheet() ? carrier(level, middle) : ModBlocks.RUNE_ANCHOR.get().defaultBlockState();
            double drawn = Math.max(extent(scene.drawing()), scene.plan().circle().map(ChalkPlan.Resize::to).orElse(0.0D));
            reach = Math.max(scene.radius(), (int) Math.ceil(drawn)) + MARGIN;
            height = scene.radius() == 0 ? PLAIN_HEIGHT : scene.height();
        }

        /** What a sheet hangs on stands in the middle of its drawing, as an Anchor would. */
        private static BlockState carrier(ClientLevel level, BlockPos sheet) {
            BlockState state = level.getBlockState(sheet);
            return state.getBlock() instanceof RitualSheetBlock
                    ? level.getBlockState(sheet.relative(state.getValue(RitualSheetBlock.FACING).getOpposite())) : Blocks.AIR.defaultBlockState();
        }

        private static double extent(ChalkDrawing drawing) {
            double extent = 1.0D;
            for (Stroke stroke : drawing.strokes()) {
                extent = stroke.guide() ? extent : switch (stroke) {
                    case Stroke.Line line -> Math.max(extent, Math.max(extent(line.from()), extent(line.to())));
                    case Stroke.Circle circle -> Math.max(extent, extent(circle.center()) + circle.radius());
                };
            }
            for (Mark mark : drawing.marks()) {
                extent = Math.max(extent, extent(mark.spot()));
            }
            return extent;
        }

        private static double extent(Spot spot) {
            return Math.max(Math.abs(spot.x()), Math.abs(spot.z()));
        }

        private boolean holds(BlockPos pos) {
            int y = pos.getY() - middle.getY();
            return y >= -1 && y < height && Math.abs(pos.getX() - middle.getX()) <= reach && Math.abs(pos.getZ() - middle.getZ()) <= reach;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            if (!holds(pos)) {
                return Blocks.AIR.defaultBlockState();
            }
            return carrier == null ? level.getBlockState(pos)
                    : pos.getY() < middle.getY() ? Blocks.DEEPSLATE_TILES.defaultBlockState()
                    : pos.equals(middle) ? carrier : Blocks.AIR.defaultBlockState();
        }

        private ModelData data(BlockPos pos) {
            return carrier == null ? level.getModelData(pos) : ModelData.EMPTY;
        }

        @Nullable
        @Override
        public BlockEntity getBlockEntity(BlockPos pos) {
            return carrier == null && holds(pos) ? level.getBlockEntity(pos) : null;
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return getBlockState(pos).getFluidState();
        }

        @Override
        public float getShade(Direction direction, boolean shade) {
            return level.getShade(direction, shade);
        }

        @Override
        public LevelLightEngine getLightEngine() {
            return level.getLightEngine();
        }

        @Override
        public int getBrightness(LightLayer layer, BlockPos pos) {
            return level.getMaxLightLevel();
        }

        @Override
        public int getRawBrightness(BlockPos pos, int darkening) {
            return level.getMaxLightLevel();
        }

        @Override
        public int getBlockTint(BlockPos pos, ColorResolver resolver) {
            return level.getBlockTint(pos, resolver);
        }

        @Override
        public int getHeight() {
            return level.getHeight();
        }

        @Override
        public int getMinBuildHeight() {
            return level.getMinBuildHeight();
        }
    }

    /** Passes everything on with less of its colour. */
    private record Faint(VertexConsumer to, float share) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            to.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            to.setColor(red, green, blue, (int) (alpha * share));
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            to.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            to.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            to.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            to.setNormal(x, y, z);
            return this;
        }
    }
}
