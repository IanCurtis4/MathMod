package com.mathmod.client;

import com.mathmod.registry.ModBlocks;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Formula;
import com.mathmod.drawing.FormulaEdits;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.drawing.Writing;
import com.mathmod.great.GreatFigures;
import com.mathmod.great.GreatProfile;
import com.mathmod.presentation.MathSemanticColors;
import com.mathmod.scene.Above;
import com.mathmod.scene.Gauge;
import com.mathmod.scene.RitualLink;
import com.mathmod.scene.RitualScene;
import java.util.HashMap;
import java.util.Map;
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
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import javax.annotation.Nullable;

/**
 * A scene as a small model in a screen: the blocks that stand around the drawing now, the chalk as far as it is written, and
 * what is missing as a ghost. A drawing that has no place of its own here lies on a plain floor.
 */
public final class SceneModel implements AutoCloseable {
    /** Ticks between two looks at the blocks. */
    private static final int LOOK_TICKS = 10;
    private static final long PULSE_MILLIS = 1_600L;
    /** Blocks from the pointer to the middle of a symbol. */
    private static final double SYMBOL = 0.8D;
    /** In pixels, for a corner of a figure that is seen from very far. */
    private static final double FAR_SYMBOL = 9.0D;
    /** Half the width of a line of such a figure, in pixels, and the most in blocks. */
    private static final float FAR_LINE = 0.8F;
    private static final float WIDEST_LINE = 0.4F;
    /** Blocks from a corner without a drawing to the frame around it. */
    private static final double FAR_FRAME = 1.5D;
    /** From the middle of a block to a little over its face. */
    private static final float FACE = 0.52F;
    /** More blocks than this go to the graphics card at once. */
    private static final int MANY = 2_000;

    /**
     * What the screen points at.
     *
     * @param reach the radius of the circle to light up, or 0
     */
    public record Lit(@Nullable Spot hovered, @Nullable Spot chosen, double reach) {
        public static final Lit NONE = new Lit(null, null, 0.0D);
    }

    /** What a lesson adds to a model that stands nowhere in the world. */
    interface Extra {
        /** Blocks that a block still has to fall, or not a number for one that is not there yet. */
        float lift(BlockPos pos);

        /** True while blocks are falling, so that none hides a side of another. */
        boolean builds();

        /** True to show the directions of the Anchor. */
        boolean guides();

        void floor(ChalkFloor floor);

        /** @param scale pixels for a block */
        void air(PoseStack pose, MultiBufferSource.BufferSource buffers, float yaw, float pitch, float scale, float partialTick);
    }

    private static final WorldMesh.Paint PLAIN = new WorldMesh.Paint(1.0F, 0.0F);

    private record Standing(BlockPos pos, BlockState state) {
    }

    private final ClientLevel level;
    private RitualScene scene;
    private ScenePlace place;
    @Nullable
    private final Extra extra;
    private List<DrawnPixels.Run> guides = List.of();
    private int age;
    private List<Standing> blocks = List.of();
    /** All of the blocks, when they are too many to draw one by one. */
    @Nullable
    private WorldMesh mesh;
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
    /** True when nothing of the drawing is still to be written. */
    private boolean whole;
    /** Where each node of the piece in the air has its threads to, counted from the corner of the Anchor. */
    private Map<BlockPos, List<Vector3f>> threads = Map.of();
    private Map<Above.Told, List<DrawnPixels.Run>> counts = Map.of();
    private List<DrawnPixels.Run> acts = List.of();
    /** The node that the screen points at. */
    @Nullable
    private BlockPos node;
    /** From blocks, counted from the corner of the Anchor, to the screen, as in the last frame. */
    private Matrix4f view = new Matrix4f();

    public SceneModel(ClientLevel level, RitualScene scene) {
        this.level = level;
        extra = null;
        show(scene);
    }

    SceneModel(ClientLevel level, RitualScene scene, ScenePlace place, Extra extra) {
        this.level = level;
        this.extra = extra;
        show(scene, place);
    }

    public void show(RitualScene next) {
        show(next, ScenePlace.of(level, next));
    }

    void show(RitualScene next, ScenePlace where) {
        scene = next;
        shown = null;
        circle = ChalkFloor.circle(next.plan());
        place = where;
        above();
        look();
    }

    /** A part hangs on what it changes in the drawing, and a count on the Anchor that it reads. */
    private void above() {
        Above above = scene.above().orElse(null);
        threads = new HashMap<>();
        counts = new HashMap<>();
        acts = above == null || above.acts() == 0.0D ? List.of() : ChalkFloor.circle(above.acts());
        if (above == null) {
            return;
        }
        Formula formula = scene.speaks() && scene.great().isEmpty() ? Formula.of(scene.drawing()) : Formula.EMPTY;
        double reach = scene.great().isPresent() ? 0.0D : FormulaEdits.reach(scene.drawing()).orElse(0.0D);
        for (Above.Told told : above.nodes()) {
            Spot from = new Spot(told.at().getX() - scene.pos().getX(), told.at().getZ() - scene.pos().getZ());
            List<Vector3f> ends = new ArrayList<>();
            told.mark().filter(mark -> isPart(mark.sign())).ifPresent(mark -> {
                List<Spot> spots = mark.sign() == Sign.PART_REACH ? reach > 0.0D && Math.hypot(from.x(), from.z()) > 0.1D ? List.of(Spot.CENTER.toward(from, reach / Math.hypot(from.x(), from.z()))) : List.of()
                        : formula.clauses().stream().flatMap(clause -> clause.pieces().stream())
                                .filter(piece -> mark.sign() == Sign.PART_WAY ? piece.question().equals("where") : mark.sign() == Sign.PART_WHO ? piece.question().equals("who") : piece.question().equals("how_much") || piece.question().equals("level")).map(Formula.Piece::spot).toList();
                (spots.isEmpty() ? List.of(Spot.CENTER) : spots).forEach(spot -> ends.add(new Vector3f((float) spot.x() + 0.5F, spot.same(Spot.CENTER) ? 1.0F : ChalkFloor.HEIGHT, (float) spot.z() + 0.5F)));
            });
            told.reads().ifPresent(pos -> {
                if (!pos.equals(told.at())) {
                    ends.add(new Vector3f(pos.getX() - scene.pos().getX() + 0.5F, pos.getY() - scene.pos().getY() + 1.0F, pos.getZ() - scene.pos().getZ() + 0.5F));
                }
                if (told.reach() > 0.0D) {
                    counts.put(told, ChalkFloor.circle(told.reach()));
                }
            });
            threads.put(told.at(), ends);
        }
    }

    /** Lights up a node of the piece, or none. */
    public void point(@Nullable BlockPos at) {
        node = at;
    }

    /** How the ritual goes now, in the same place. */
    public void show(List<Gauge> gauges) {
        scene = scene.with(gauges);
    }

    public void tick() {
        if (extra == null && ++age % LOOK_TICKS == 0) {
            look();
        }
    }

    private void look() {
        List<Standing> found = new ArrayList<>();
        int reach = place.reach();
        for (BlockPos pos : BlockPos.betweenClosed(scene.pos().offset(-reach, -1, -reach), scene.pos().offset(reach, place.high() - 1, reach))) {
            BlockState state = place.getBlockState(pos);
            // The circle that a Cipher stands for is drawn here, and its pixels would hide it.
            if (!state.isAir() && (extra != null || !state.is(ModBlocks.CIPHER_PIXEL.get()))) {
                found.add(new Standing(pos.immutable(), state));
            }
        }
        if (!found.equals(blocks)) {
            blocks = List.copyOf(found);
            close();
        }
        if (mesh == null && extra == null && blocks.size() > MANY) {
            mesh = new WorldMesh(place, scene.pos(), blocks.stream().map(Standing::pos).toList(), pos -> PLAIN);
        }
        // A lesson keeps its size while it builds.
        top = extra != null ? place.high() : blocks.stream().mapToInt(standing -> standing.pos().getY() - scene.pos().getY() + 1).max().orElse(1);
    }

    @Override
    public void close() {
        if (mesh != null) {
            mesh.close();
            mesh = null;
        }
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
            chalk = scene.great().isPresent() ? List.of() : DrawnPixels.chalk(moment.done());
            fresh = moment.fresh().isEmpty() || scene.great().isPresent() ? List.of() : DrawnPixels.chalk(moment.fresh());
            whole = moment.fresh().isEmpty() && moment.done().marks().size() == scene.drawing().marks().size();
            marked = whole && !scene.plan().isEmpty() ? scene.plan().marked(moment.done()) : null;
            guides = extra == null ? List.of() : DrawnPixels.guides(extra.guides()
                    ? Stream.concat(ChalkDrawing.DIRECTIONS.stream(), moment.done().strokes().stream()).toList() : moment.done().strokes());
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
        scene.great().ifPresent(great -> {
            sides(great, pose, buffers, moment, lit, Math.min(WIDEST_LINE, FAR_LINE / scale));
            great.profile().filter(profile -> !profile.stands()).ifPresent(profile -> upright(profile, pose, buffers, FAR_LINE * 0.7F / scale));
        });
        chalk(pose, buffers, moment, scene.great().isPresent() ? Lit.NONE : lit, yaw);
        blockEntities(pose, buffers, partialTick);
        buffers.endBatch();
        blocks(pose, buffers, true);
        gaps(pose, buffers);
        if (scene.great().isPresent()) {
            corners(pose, buffers, Billboard.of(yaw, pitch, scale));
        }
        buffers.endBatch();
        if (scene.above().isPresent()) {
            above(scene.above().get(), pose, buffers, Billboard.of(yaw, pitch, scale));
            buffers.endBatch();
        }
        if (extra != null) {
            extra.air(pose, buffers, yaw, pitch, scale, partialTick);
            buffers.endBatch();
        }
        pose.popPose();
        Lighting.setupFor3DItems();
        RenderSystem.clear(256, Minecraft.ON_OSX);
        graphics.disableScissor();
    }

    /** Pixels for a block, so that everything fits from every side, seen from above at a slant. */
    private float scale(int width, int height) {
        float across = place.across();
        return Math.min(width / across, height / (across * 0.8F + (top + 1) * 0.6F));
    }

    private void blocks(PoseStack pose, MultiBufferSource buffers, boolean clear) {
        if (mesh != null) {
            mesh.draw(view, clear);
            return;
        }
        BlockRenderDispatcher renderer = Minecraft.getInstance().getBlockRenderer();
        RandomSource random = RandomSource.create();
        boolean hides = extra == null || !extra.builds();
        for (Standing standing : blocks) {
            float lift = extra == null ? 0.0F : extra.lift(standing.pos());
            if (standing.state().getRenderShape() != RenderShape.MODEL || Float.isNaN(lift)) {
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
                    pose.translate(0.0F, lift, 0.0F);
                    random.setSeed(seed);
                    renderer.renderBatched(standing.state(), standing.pos(), place, pose, buffers.getBuffer(seeThrough ? glass() : type), hides, random, data, type);
                    pose.popPose();
                }
            }
        }
    }

    /** The one for the world would draw into another target than the screen. */
    static RenderType glass() {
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
        guides.forEach(run -> floor.run(run, MathSemanticColors.BLUE));
        if (extra != null) {
            extra.floor(floor);
        }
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

    /** A figure between Anchors: its lines as wide as the eye needs, and what is still a guide in gold. */
    private void sides(RitualScene.Great great, PoseStack pose, MultiBufferSource buffers, Writing.Moment moment, Lit lit, float half) {
        pose.pushPose();
        pose.translate(0.5F, ChalkFloor.HEIGHT, 0.5F);
        ChalkFloor floor = new ChalkFloor(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(ChalkFloor.TEXTURE)), ChalkFloor.Light.FULL);
        great.figure().sides(false, great.rooms()).strokes().forEach(side -> ribbon(floor, side, half * 0.7F, MathSemanticColors.GOLD, 0.02F));
        moment.done().strokes().forEach(side -> ribbon(floor, side, half, side.color().rgb(), 0.03F));
        moment.fresh().forEach(side -> ribbon(floor, side, half, MathSemanticColors.GOLD, 0.04F));
        for (int i = 0; i < great.figure().corners(); i++) {
            Spot corner = great.figure().corner(i);
            boolean chosen = lit.chosen() != null && lit.chosen().same(corner);
            boolean hovered = lit.hovered() != null && lit.hovered().same(corner);
            BlockPos middle = GreatFigures.place(scene.pos(), great.figure(), i);
            Optional<RitualScene.Gap> gap = scene.gaps().stream().filter(one -> one.pos().equals(middle)).findFirst();
            if (hovered || chosen || gap.isPresent()) {
                square(floor, corner, Math.max(FAR_FRAME, great.rooms().get(i)), half,
                        hovered ? MathSemanticColors.BLUE : chosen ? MathSemanticColors.TEAL : gap.get().wrong() ? MathSemanticColors.CORAL : MathSemanticColors.GOLD);
            }
        }
        pose.popPose();
    }

    /** The golden guide of the circle over the middle, on both faces of its blocks. */
    private static void upright(GreatProfile profile, PoseStack pose, MultiBufferSource buffers, float half) {
        pose.pushPose();
        pose.translate(0.5D, profile.height() + 0.5D, 0.5D);
        if (!profile.alongX()) {
            pose.mulPose(Axis.YP.rotationDegrees(90.0F));
        }
        pose.mulPose(Axis.XP.rotationDegrees(90.0F));
        ChalkFloor floor = new ChalkFloor(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(ChalkFloor.TEXTURE)), ChalkFloor.Light.FULL);
        if (!profile.round() && profile.tall() < 0) {
            for (int i = 0; i < profile.cuts(); i++) {
                double[] from = profile.at(i, 0.0D);
                double[] to = profile.at(i + 1, 0.0D);
                floor.ribbon(new Spot(from[0], profile.height() - from[1]), new Spot(to[0], profile.height() - to[1]), half, MathSemanticColors.GOLD, FACE);
                floor.ribbon(new Spot(from[0], profile.height() - from[1]), new Spot(to[0], profile.height() - to[1]), half, MathSemanticColors.GOLD, -FACE);
            }
            pose.popPose();
            return;
        }
        int pieces = profile.cells().size();
        for (int i = 0; i < pieces; i++) {
            Spot from = Spot.CENTER.at(profile.radius(), Math.PI * 2.0D * i / pieces);
            Spot to = Spot.CENTER.at(profile.radius(), Math.PI * 2.0D * (i + 1) / pieces);
            floor.ribbon(from, to, half, MathSemanticColors.GOLD, FACE);
            floor.ribbon(from, to, half, MathSemanticColors.GOLD, -FACE);
        }
        pose.popPose();
    }

    private static void ribbon(ChalkFloor floor, Stroke stroke, float half, int color, float above) {
        if (stroke instanceof Stroke.Line line) {
            floor.ribbon(line.from(), line.to(), half, color, above);
        }
    }

    private static void square(ChalkFloor floor, Spot corner, double reach, float half, int color) {
        for (int i = 0; i < 4; i++) {
            double x = i % 2 == 0 ? reach : 0.0D;
            double z = reach - x;
            int way = i < 2 ? 1 : -1;
            floor.ribbon(new Spot(corner.x() + way * x - z - half * z / reach, corner.z() + way * z - x - half * x / reach),
                    new Spot(corner.x() + way * x + z + half * z / reach, corner.z() + way * z + x + half * x / reach), half, color, 0.05F);
        }
    }

    /** What stands on each corner, over it. */
    private void corners(PoseStack pose, MultiBufferSource buffers, Billboard signs) {
        for (RitualLink link : scene.links()) {
            link.corner().ifPresent(corner -> {
                pose.pushPose();
                pose.translate(corner.x() + 0.5D, 1.0D + 2.0D * signs.half(), corner.z() + 0.5D);
                signs.face(pose);
                signs.thing(pose, buffers, link.symbol(), level);
                pose.popPose();
            });
        }
    }

    /** Chests, pedestals with what they hold. The Anchor itself would draw all of its chalk at once, so it is left out. */
    private void blockEntities(PoseStack pose, MultiBufferSource buffers, float partialTick) {
        for (Standing standing : blocks) {
            BlockEntity entity = standing.pos().equals(scene.pos()) ? null : place.getBlockEntity(standing.pos());
            BlockEntityRenderer<BlockEntity> renderer = entity == null ? null : Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(entity);
            float lift = extra == null ? 0.0F : extra.lift(standing.pos());
            if (renderer != null && !Float.isNaN(lift)) {
                pose.pushPose();
                translate(pose, standing.pos());
                pose.translate(0.0F, lift, 0.0F);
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

    /** The symbols of the nodes with their values, the threads, and how far each count looks. */
    private void above(Above above, PoseStack pose, MultiBufferSource buffers, Billboard signs) {
        for (Above.Told told : above.nodes()) {
            pose.pushPose();
            translate(pose, told.at());
            pose.translate(0.5D, 1.2D + signs.half(), 0.5D);
            signs.face(pose);
            told.mark().ifPresent(mark -> signs.thing(pose, buffers, mark, level));
            String value = !told.now().isEmpty() ? told.now() : told.mark().map(Mark::dots).filter(dots -> dots > 0).map(dots -> Integer.toString(dots)).orElse("");
            if (!value.isEmpty()) {
                pose.translate(0.0F, signs.half() + 6.0F * signs.pixel(), 0.0F);
                signs.label(pose, buffers, value);
            }
            pose.popPose();
            List<DrawnPixels.Run> count = counts.getOrDefault(told, List.of());
            if (!count.isEmpty()) {
                pose.pushPose();
                translate(pose, told.reads().orElseThrow());
                pose.translate(0.5F, ChalkFloor.HEIGHT, 0.5F);
                ChalkFloor floor = new ChalkFloor(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(ChalkFloor.TEXTURE)), ChalkFloor.Light.FULL);
                count.forEach(run -> floor.glow(run.x(), run.z(), run.length(), 1, told.warns().isPresent() ? MathSemanticColors.CORAL : MathSemanticColors.TEAL, 0.014F));
                pose.popPose();
            }
        }
        if (!acts.isEmpty()) {
            pose.pushPose();
            pose.translate(0.5F, ChalkFloor.HEIGHT, 0.5F);
            ChalkFloor floor = new ChalkFloor(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(ChalkFloor.TEXTURE)), ChalkFloor.Light.FULL);
            acts.forEach(run -> floor.glow(run.x(), run.z(), run.length(), 1, MathSemanticColors.GOLD, 0.016F));
            pose.popPose();
        }
        pose.pushPose();
        // As for the frames of what is missing.
        pose.last().normal().set(pose.last().pose());
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        for (Above.Told told : above.nodes()) {
            Vector3f from = new Vector3f(told.at().getX() - scene.pos().getX() + 0.5F, told.at().getY() - scene.pos().getY(), told.at().getZ() - scene.pos().getZ() + 0.5F);
            boolean part = told.mark().filter(mark -> isPart(mark.sign())).isPresent();
            threads.getOrDefault(told.at(), List.of()).forEach(to -> thread(pose, lines, from, to, part ? MathSemanticColors.GOLD : told.warns().isPresent() ? MathSemanticColors.CORAL : MathSemanticColors.TEAL));
            if (told.at().equals(node)) {
                pose.pushPose();
                translate(pose, told.at());
                int color = MathSemanticColors.BLUE;
                LevelRenderer.renderLineBox(pose, lines, -0.05D, -0.05D, -0.05D, 1.05D, 1.05D, 1.05D, (color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, 1.0F);
                pose.popPose();
            }
        }
        pose.popPose();
    }

    private static boolean isPart(Sign sign) {
        return sign == Sign.PART_WAY || sign == Sign.PART_REACH || sign == Sign.PART_STRENGTH || sign == Sign.PART_WHO;
    }

    private static void thread(PoseStack pose, VertexConsumer lines, Vector3f from, Vector3f to, int color) {
        Vector3f way = to.sub(from, new Vector3f()).normalize();
        for (Vector3f end : List.of(from, to)) {
            lines.addVertex(pose.last(), end.x(), end.y(), end.z()).setColor(MathSemanticColors.opaque(color)).setNormal(pose.last(), way.x(), way.y(), way.z());
        }
    }

    /** The node of the piece in the air under a point of the screen, or its symbol. */
    public Optional<Above.Told> nodeAt(double mouseX, double mouseY) {
        double near = Math.max(SYMBOL * new Vector3f(view.m00(), view.m01(), view.m02()).length(), FAR_SYMBOL);
        Above.Told found = null;
        for (Above.Told told : scene.above().map(Above::nodes).orElse(List.of())) {
            for (float up : new float[]{0.5F, 1.5F}) {
                Vector3f at = view.transformPosition(new Vector3f(told.at().getX() - scene.pos().getX() + 0.5F, told.at().getY() - scene.pos().getY() + up, told.at().getZ() - scene.pos().getZ() + 0.5F));
                double distance = Math.hypot(at.x() - mouseX, at.y() - mouseY);
                if (distance < near) {
                    near = distance;
                    found = told;
                }
            }
        }
        return Optional.ofNullable(found);
    }

    /** The finished symbol under a point of the screen. */
    public Optional<Mark> markAt(double mouseX, double mouseY) {
        return shown == null ? Optional.empty() : spotAt(mouseX, mouseY, shown.done().marks().stream().map(Mark::spot).toList())
                .flatMap(spot -> shown.done().markAt(spot, Spot.SAME));
    }

    /** The one of some places that is under a point of the screen. */
    public Optional<Spot> spotAt(double mouseX, double mouseY, List<Spot> spots) {
        double near = Math.max(SYMBOL * new Vector3f(view.m00(), view.m01(), view.m02()).length(), scene.great().isPresent() ? FAR_SYMBOL : 0.0D);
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
