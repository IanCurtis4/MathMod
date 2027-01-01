package com.mathmod.client;

import com.mathmod.MathMod;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkPlan;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Outline;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.presentation.MathSemanticColors;
import com.mathmod.scene.Effect;
import com.mathmod.scene.Effect.Act;
import com.mathmod.scene.Effect.Body;
import com.mathmod.scene.Effect.Site;
import com.mathmod.scene.Effect.Trip;
import com.mathmod.scene.Flight;
import com.mathmod.scene.RitualScene;
import com.mathmod.seal.SealedBlockEntity;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.DoubleBinaryOperator;
import java.util.stream.Collectors;
import java.util.stream.DoubleStream;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import javax.annotation.Nullable;

/**
 * The world around a drawing as a darkened model, with what its magic would do: the area, who and what it reaches, and where
 * each one goes. What happens comes from {@link Effect}, and this only shows it.
 */
public final class EffectModel implements AutoCloseable {
    /** The most blocks from the middle to the edge. A wider area goes on past the edge. */
    public static final int MOST_REACH = 32;
    private static final int LEAST_REACH = 5;
    private static final int MARGIN = 2;
    /** Layers under and over the floor that always show, and the most of them when something is farther up or down. */
    private static final int LOW = -3;
    private static final int HIGH = 5;
    private static final int LOWEST = -8;
    private static final int HIGHEST = 12;
    /** Ticks between two looks at the blocks, for a small model and for a large one. */
    private static final int LOOK_TICKS = 10;
    private static final int LONG_LOOK_TICKS = 40;
    private static final int LARGE = 18;
    private static final int PATH_TICKS = 5;
    private static final WorldMesh.Paint OUTSIDE = new WorldMesh.Paint(0.4F, 0.0F);
    /** What is around a caster when no area has to stand out. */
    private static final WorldMesh.Paint AROUND = new WorldMesh.Paint(0.75F, 0.0F);
    private static final WorldMesh.Paint INSIDE = new WorldMesh.Paint(0.8F, 0.15F);
    private static final WorldMesh.Paint EDGE = new WorldMesh.Paint(1.0F, 0.8F);
    private static final double EDGE_WIDTH = 0.6D;
    private static final int WALL_POINTS = 72;
    private static final int BOX_POINTS = 4;
    private static final float WALL_HEIGHT = 2.0F;
    private static final int ARC_POINTS = 24;
    private static final WorldMesh.Paint USED = new WorldMesh.Paint(1.0F, 0.0F);
    /** Pixels from the pointer to the middle of what it points at. */
    private static final double NEAR = 14.0D;
    private static final int DIM = LightTexture.pack(7, 7);

    private final ClientLevel level;
    /** Who casts it, or {@code null} for an Anchor or a sheet. A talisman searches a box around its caster, and no circle. */
    @Nullable
    private final Entity caster;
    private RitualScene scene;
    private Effect effect;
    private ScenePlace place;
    @Nullable
    private WorldMesh mesh;
    /** The same place once the blocks are gone, or {@code null} for a magic that takes none. */
    @Nullable
    private WorldMesh after;
    private List<BlockPos> blocks = List.of();
    private List<BlockState> states = List.of();
    private List<DrawnPixels.Run> chalk;
    private final Map<Integer, List<Vec3>> paths = new HashMap<>();
    private int age;
    private Matrix4f view = new Matrix4f();
    private Billboard signs = Billboard.of(0.0F, 0.0F, 1.0F);

    public EffectModel(ClientLevel level, RitualScene scene) {
        this.level = level;
        caster = null;
        show(scene);
    }

    /** What a talisman would do in this hand. */
    public EffectModel(ClientLevel level, Entity caster, Effect effect) {
        this.level = level;
        this.caster = caster;
        show(effect);
    }

    /** For a talisman. The caster may have moved. */
    public void show(Effect next) {
        show(new RitualScene(caster.blockPosition(), true, Component.empty(), List.of(), ChalkDrawing.EMPTY, ChalkPlan.NONE, false, 0, 0, List.of(), List.of(), next, List.of()));
    }

    public void show(RitualScene next) {
        boolean painted = effect == null || !scene.pos().equals(next.pos()) || effect.until() != next.effect().until() || effect.from() != next.effect().from() || !effect.sites().equals(next.effect().sites()) || !effect.outline().equals(next.effect().outline());
        scene = next;
        effect = next.effect();
        chalk = DrawnPixels.chalk(next.drawing());
        ScenePlace wanted = place();
        if (place == null || painted || wanted.reach() != place.reach() || wanted.low() != place.low() || wanted.high() != place.high()) {
            place = wanted;
            states = List.of();
        }
        look();
        paths();
    }

    /** As much of the world as the effect needs. */
    private ScenePlace place() {
        List<Vec3> ends = Stream.concat(effect.sites().stream().map(site -> Vec3.atCenterOf(site.pos())),
                effect.bodies().stream().map(body -> level.getEntity(body.entity())).filter(java.util.Objects::nonNull).map(Entity::position))
                .map(end -> end.subtract(Vec3.atBottomCenterOf(scene.pos()))).toList();
        double far = DoubleStream.concat(DoubleStream.of(effect.until(), scene.sheet() ? 0.0D : ScenePlace.reach(scene)),
                ends.stream().mapToDouble(Vec3::horizontalDistance)).max().orElse(0.0D);
        int low = (int) Math.floor(ends.stream().mapToDouble(Vec3::y).min().orElse(0.0D)) - 1;
        int high = (int) Math.ceil(ends.stream().mapToDouble(Vec3::y).max().orElse(0.0D)) + 2;
        if (effect.act() == Act.UNDO && !effect.sites().isEmpty()) {
            // Cut open at the highest block that goes, so that one sees into the hole.
            high = effect.sites().stream().mapToInt(site -> site.pos().getY()).max().orElseThrow() - scene.pos().getY() + 1;
            return ScenePlace.of(level, scene.pos(), Mth.clamp((int) Math.ceil(far) + MARGIN, LEAST_REACH, MOST_REACH),
                    Mth.clamp(low, LOWEST, LOW), Mth.clamp(high, 2, HIGHEST));
        }
        return ScenePlace.of(level, scene.pos(), Mth.clamp((int) Math.ceil(far) + MARGIN, LEAST_REACH, MOST_REACH),
                Mth.clamp(low, LOWEST, LOW), Mth.clamp(Math.max(high, scene.height()), roof(), HIGHEST));
    }

    /** The layers that always show, without the roof over the middle, which would hide everything. */
    private int roof() {
        for (int y = 2; y < HIGH; y++) {
            if (level.getBlockState(scene.pos().above(y)).canOcclude()) {
                return y;
            }
        }
        return HIGH;
    }

    /** From the corner of the middle block to the middle of the area. */
    private Vec3 middle() {
        return caster == null ? new Vec3(0.5D, 0.5D, 0.5D) : caster.position().subtract(Vec3.atLowerCornerOf(scene.pos()));
    }

    /** From the middle of the area, measured as the magic measures it. */
    private double away(Vec3 place) {
        Vec3 away = place.subtract(Vec3.atLowerCornerOf(scene.pos())).subtract(middle());
        return caster == null ? away.length() : Math.max(Math.abs(away.x), Math.max(Math.abs(away.y), Math.abs(away.z)));
    }

    /** True when the area goes on past the edge of the model. */
    public boolean cut() {
        return effect.until() > MOST_REACH;
    }

    public void tick() {
        if (++age % (place.reach() > LARGE ? LONG_LOOK_TICKS : LOOK_TICKS) == 0) {
            look();
        }
        if (age % PATH_TICKS == 0) {
            paths();
        }
    }

    /** Builds the mesh again when a block changed. */
    private void look() {
        int reach = place.reach();
        List<BlockPos> found = new ArrayList<>();
        List<BlockState> seen = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(scene.pos().offset(-reach, place.low(), -reach), scene.pos().offset(reach, place.high() - 1, reach))) {
            BlockState state = place.getBlockState(pos);
            if (!state.isAir()) {
                found.add(pos.immutable());
                seen.add(state);
            }
        }
        if (mesh != null && seen.equals(states) && found.equals(blocks)) {
            return;
        }
        blocks = found;
        states = seen;
        close();
        mesh = new WorldMesh(place, scene.pos(), blocks, this::paint);
        if (effect.act() == Act.UNDO && !effect.sites().isEmpty()) {
            Set<BlockPos> gone = effect.sites().stream().map(Site::pos).collect(Collectors.toSet());
            after = new WorldMesh(place.without(gone), scene.pos(), blocks.stream().filter(pos -> !gone.contains(pos)).toList(), pos -> AROUND);
        }
    }

    private WorldMesh.Paint paint(BlockPos pos) {
        if (effect.sites().stream().anyMatch(site -> site.pos().equals(pos))) {
            return USED;
        }
        if (effect.until() <= 0.0D) {
            return caster == null ? OUTSIDE : AROUND;
        }
        double away = away(Vec3.atCenterOf(pos));
        double until = effect.outline().until(pos.getX() - scene.pos().getX(), pos.getZ() - scene.pos().getZ(), effect.until());
        double from = effect.outline().from(pos.getX() - scene.pos().getX(), pos.getZ() - scene.pos().getZ(), effect.from());
        return Math.abs(away - until) < EDGE_WIDTH || from > 0.0D && Math.abs(away - from) < EDGE_WIDTH ? EDGE
                : away < until && away >= from ? INSIDE : OUTSIDE;
    }

    private void paths() {
        paths.clear();
        for (Body body : effect.bodies()) {
            Entity entity = level.getEntity(body.entity());
            if (entity != null && !body.push().equals(Vec3.ZERO)) {
                paths.put(body.entity(), Flight.path(level, entity, body.push()));
            }
        }
    }

    /** How far a creature goes and how high, both in blocks. */
    public Optional<double[]> flight(Body body) {
        return Optional.ofNullable(paths.get(body.entity())).map(path -> new double[]{
                path.getLast().subtract(path.getFirst()).horizontalDistance(),
                path.stream().mapToDouble(Vec3::y).max().orElseThrow() - path.getFirst().y});
    }

    @Override
    public void close() {
        if (mesh != null) {
            mesh.close();
            mesh = null;
        }
        if (after != null) {
            after.close();
            after = null;
        }
    }

    // ---- drawing

    /**
     * @param share how much of the time of the effect is over
     * @param lit   the body or the site under the pointer
     */
    public void render(GuiGraphics graphics, int x, int y, int width, int height, float yaw, float pitch, float zoom, double share, @Nullable Object lit, float partialTick) {
        graphics.flush();
        graphics.enableScissor(x, y, x + width, y + height);
        // The model is deeper than the layers of a screen, so it gets the whole depth for itself.
        RenderSystem.clear(256, Minecraft.ON_OSX);
        PoseStack pose = graphics.pose();
        pose.pushPose();
        float across = place.reach() * 2 + 1;
        float scale = Math.min(width / across, height / (across * 0.8F + 2.0F)) * zoom;
        signs = Billboard.of(yaw, pitch, scale);
        pose.translate(x + width / 2.0F, y + height / 2.0F, 0.0F);
        pose.scale(scale, -scale, scale);
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.translate(-0.5F, -0.5F, -0.5F);
        // Light falls as in the world, whichever way the model is turned.
        pose.last().normal().identity();
        view = new Matrix4f(pose.last().pose());
        Lighting.setupLevel();
        MultiBufferSource.BufferSource buffers = graphics.bufferSource();
        WorldMesh shown = gone(share) ? after : mesh;
        shown.draw(view, false);
        chalk(pose, buffers);
        blockEntities(pose, buffers, share, partialTick);
        seals(pose, buffers, share);
        bodies(pose, buffers, share, partialTick);
        trips(pose, buffers, share);
        mark(pose, buffers, share);
        buffers.endBatch();
        shown.draw(view, true);
        walls(pose, buffers, share);
        buffers.endBatch();
        lines(pose, buffers, share, lit, partialTick);
        buffers.endBatch();
        pose.popPose();
        Lighting.setupFor3DItems();
        RenderSystem.clear(256, Minecraft.ON_OSX);
        graphics.disableScissor();
    }

    private void chalk(PoseStack pose, MultiBufferSource buffers) {
        if (scene.sheet()) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5F, ChalkFloor.HEIGHT, 0.5F);
        ChalkFloor.draw(scene.drawing(), chalk, pose, buffers, new ChalkFloor.Light(cell -> DIM, DIM), Minecraft.getInstance().getItemRenderer(), level);
        pose.popPose();
    }

    /** Chests and what else is no plain block. The Anchor would draw its chalk once more. */
    private void blockEntities(PoseStack pose, MultiBufferSource buffers, double share, float partialTick) {
        for (BlockPos pos : blocks) {
            BlockEntity entity = pos.equals(scene.pos()) && !scene.sheet() ? null : level.getBlockEntity(pos);
            BlockEntityRenderer<BlockEntity> renderer = entity == null ? null : Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(entity);
            if (renderer != null) {
                boolean used = effect.sites().stream().anyMatch(site -> site.pos().equals(pos));
                if (used && effect.act() == Act.SEND && effect.note().isEmpty() && share >= effect.act().phases().get(1)) {
                    continue;
                }
                pose.pushPose();
                translate(pose, Vec3.atLowerCornerOf(pos));
                renderer.render(entity, partialTick, pose, buffers, used ? LightTexture.FULL_BRIGHT : DIM, OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
        }
    }

    /** The chalk that closes around a block. */
    private void seals(PoseStack pose, MultiBufferSource buffers, double share) {
        if (effect.act() != Act.SEAL || effect.note().isPresent() || share < effect.act().phases().get(1)) {
            return;
        }
        for (Site site : effect.sites()) {
            pose.pushPose();
            translate(pose, Vec3.atLowerCornerOf(site.pos()));
            SealedBlockRenderer.bands(SealedBlockEntity.shape(level.getBlockState(site.pos())).bounds(), pose, buffers);
            pose.popPose();
        }
    }

    private void translate(PoseStack pose, Vec3 at) {
        pose.translate(at.x - scene.pos().getX(), at.y - scene.pos().getY(), at.z - scene.pos().getZ());
    }

    /** True once the blocks that the magic takes are gone. */
    private boolean gone(double share) {
        return after != null && share >= effect.act().phases().get(1);
    }

    /** True once the magic came to a creature. */
    private boolean touched(Body body, Entity entity, double share) {
        return body.counts() && effect.note().isEmpty()
                && (share >= effect.act().phases().get(1) || effect.until() > 0.0D && away(entity.position()) <= outline(entity) * wave(share) / effect.until());
    }

    /** How far it goes at most on the way to a creature. */
    private double outline(Entity entity) {
        return effect.outline().until(entity.getX() - scene.pos().getX() - 0.5D, entity.getZ() - scene.pos().getZ() - 0.5D, effect.until());
    }

    /** How far the magic came, from the Anchor on. */
    private double wave(double share) {
        return effect.until() * Math.min(1.0D, share / effect.act().phases().get(1));
    }

    private Vec3 at(Body body, Entity entity, double share, float partialTick) {
        List<Vec3> path = paths.get(body.entity());
        double start = effect.act().phases().get(1);
        if (effect.act() == Act.BLINK && share >= start && !effect.sites().isEmpty()) {
            return Vec3.atBottomCenterOf(effect.sites().getFirst().pos());
        }
        if (path == null || share <= start || effect.act() != Act.PUSH) {
            return entity.getPosition(partialTick);
        }
        double step = Math.min(1.0D, (share - start) / (effect.act().phases().get(2) - start)) * (path.size() - 1);
        int before = (int) step;
        return before + 1 >= path.size() ? path.getLast() : path.get(before).lerp(path.get(before + 1), step - before);
    }

    private void bodies(PoseStack pose, MultiBufferSource.BufferSource buffers, double share, float partialTick) {
        EntityRenderDispatcher renderer = Minecraft.getInstance().getEntityRenderDispatcher();
        Quaternionf before = renderer.cameraOrientation();
        renderer.setRenderShadow(false);
        renderer.overrideCameraOrientation(signs.camera());
        for (Body body : effect.bodies()) {
            Entity entity = level.getEntity(body.entity());
            if (entity == null) {
                continue;
            }
            Vec3 at = at(body, entity, share, partialTick);
            pose.pushPose();
            translate(pose, at);
            renderer.render(entity, 0.0D, 0.0D, 0.0D, entity.getViewYRot(partialTick), partialTick, pose, buffers, body.counts() ? LightTexture.FULL_BRIGHT : DIM);
            if (touched(body, entity, share)) {
                pose.translate(0.0F, entity.getBbHeight(), 0.0F);
                signs.face(pose);
                signs.row(pose, buffers, body.states(), entity.getBbWidth(), level);
            }
            pose.popPose();
        }
        buffers.endBatch();
        renderer.overrideCameraOrientation(before);
        renderer.setRenderShadow(true);
    }

    /** What goes flies in an arc, one thing after another. */
    private void trips(PoseStack pose, MultiBufferSource buffers, double share) {
        if (effect.note().isPresent()) {
            return;
        }
        boolean makes = effect.act() == Act.MAKE;
        List<Double> phases = effect.act().phases();
        int[] order = new int[2];
        for (Trip trip : effect.trips()) {
            double start = (trip.back() ? phases.get(2) : makes ? 0.0D : phases.get(1)) + 0.03D * order[trip.back() ? 1 : 0]++;
            double way = (share - start) / 0.25D;
            if (way < 0.0D || way > 1.0D) {
                continue;
            }
            pose.pushPose();
            translate(pose, arc(trip, way));
            signs.face(pose);
            signs.thing(pose, buffers, trip.what(), level);
            pose.popPose();
        }
    }

    private Vec3 arc(Trip trip, double way) {
        Vec3 from = Vec3.atCenterOf(trip.from());
        Vec3 to = Vec3.atCenterOf(trip.to());
        if (effect.act() == Act.THROW) {
            return from.lerp(to, way);
        }
        double height = 1.0D + from.distanceTo(to) * 0.15D;
        return from.lerp(to, way).add(0.0D, 4.0D * height * way * (1.0D - way) + 0.5D, 0.0D);
    }

    /** The light of a mark, once it is there. */
    private void mark(PoseStack pose, MultiBufferSource buffers, double share) {
        if (effect.act() != Act.MARK || share < effect.act().phases().get(1) || effect.note().isPresent()) {
            return;
        }
        for (Site site : effect.sites()) {
            pose.pushPose();
            translate(pose, Vec3.atCenterOf(site.pos()));
            signs.face(pose);
            signs.row(pose, buffers, List.of(new Mark(Spot.CENTER, Sign.FLAG, 0)), 0.5F, level);
            pose.popPose();
        }
    }

    /** The edge of the area as low walls of light, and the magic on its way there. */
    private void walls(PoseStack pose, MultiBufferSource buffers, double share) {
        if (effect.until() <= 0.0D) {
            return;
        }
        VertexConsumer buffer = buffers.getBuffer(RenderType.debugQuads());
        Vec3 middle = middle();
        pose.pushPose();
        pose.translate(middle.x, caster == null ? 0.0D : middle.y, middle.z);
        int points = caster == null ? WALL_POINTS : BOX_POINTS;
        Outline outline = effect.outline();
        wall(pose, buffer, effect.until(), 110, points, (x, z) -> outline.until(x, z, effect.until()));
        wall(pose, buffer, effect.from(), 60, points, (x, z) -> outline.from(x, z, effect.from()));
        if (effect.note().isEmpty() && effect.act().phases().size() > 2 && wave(share) < effect.until()) {
            double part = wave(share) / effect.until();
            wall(pose, buffer, wave(share), 160, points, (x, z) -> outline.until(x, z, effect.until()) * part);
        }
        pose.popPose();
    }

    /** A round wall around the middle of a block. */
    static void wall(PoseStack pose, VertexConsumer buffer, double radius, int alpha) {
        wall(pose, buffer, radius, alpha, (x, z) -> radius);
    }

    /** @param most the farthest that it goes */
    static void wall(PoseStack pose, VertexConsumer buffer, double most, int alpha, DoubleBinaryOperator edge) {
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        wall(pose, buffer, most, alpha, WALL_POINTS, edge);
        pose.popPose();
    }

    /**
     * @param points where the wall turns. With four of them each side is the radius away
     * @param edge   how far it is in a direction, to the east and to the south
     */
    private static void wall(PoseStack pose, VertexConsumer buffer, double radius, int alpha, int points, DoubleBinaryOperator edge) {
        if (radius <= 0.0D || radius > MOST_REACH) {
            return;
        }
        int strong = alpha << 24 | MathSemanticColors.TEAL;
        int none = MathSemanticColors.TEAL;
        for (int point = 0; point < points; point++) {
            float[] ends = new float[4];
            for (int end = 0; end < 2; end++) {
                float turn = Mth.TWO_PI * (point + end + 0.5F) / points;
                float far = (float) (points == BOX_POINTS ? radius * Mth.SQRT_OF_TWO : edge.applyAsDouble(Mth.sin(turn), Mth.cos(turn)));
                ends[end * 2] = far * Mth.sin(turn);
                ends[end * 2 + 1] = far * Mth.cos(turn);
            }
            buffer.addVertex(pose.last(), ends[0], 0.02F, ends[1]).setColor(strong);
            buffer.addVertex(pose.last(), ends[2], 0.02F, ends[3]).setColor(strong);
            buffer.addVertex(pose.last(), ends[2], WALL_HEIGHT, ends[3]).setColor(none);
            buffer.addVertex(pose.last(), ends[0], WALL_HEIGHT, ends[1]).setColor(none);
        }
    }

    // ---- outlines and ways

    private void lines(PoseStack pose, MultiBufferSource buffers, double share, @Nullable Object lit, float partialTick) {
        pose.pushPose();
        // A line gets its width across its own direction, so that has to turn with the model.
        pose.last().normal().set(pose.last().pose());
        VertexConsumer buffer = buffers.getBuffer(RenderType.lines());
        for (Body body : effect.bodies()) {
            Entity entity = level.getEntity(body.entity());
            if (entity == null) {
                continue;
            }
            int color = body.equals(lit) ? MathSemanticColors.IVORY : touched(body, entity, share) || body.counts() ? MathSemanticColors.TEAL : MathSemanticColors.MUTED;
            Vec3 at = at(body, entity, share, partialTick);
            double half = entity.getBbWidth() / 2.0D + 0.05D;
            box(pose, buffer, at.add(-half, 0.0D, -half), at.add(half, entity.getBbHeight() + 0.05D, half), color, body.counts() ? 1.0F : 0.5F);
            List<Vec3> path = paths.get(body.entity());
            if (path != null) {
                dashes(pose, buffer, path.stream().map(step -> step.add(0.0D, entity.getBbHeight() / 2.0D, 0.0D)).toList(), MathSemanticColors.GOLD);
                Vec3 end = path.getLast();
                box(pose, buffer, end.add(-half, 0.0D, -half), end.add(half, 0.05D, half), MathSemanticColors.GOLD, 1.0F);
            }
        }
        if (effect.act() == Act.BLINK && caster != null) {
            for (Site site : effect.sites()) {
                Vec3 from = caster.getEyePosition();
                Vec3 to = Vec3.atCenterOf(site.pos());
                dashes(pose, buffer, IntStream.rangeClosed(0, ARC_POINTS).mapToObj(point -> from.lerp(to, point / (double) ARC_POINTS)).toList(), MathSemanticColors.GOLD);
            }
        }
        for (Site site : effect.sites()) {
            if (gone(share) && !site.equals(lit)) {
                // So many outlines would hide the hole.
                continue;
            }
            int color = site.equals(lit) ? MathSemanticColors.IVORY : site.store() ? MathSemanticColors.BLUE : MathSemanticColors.TEAL;
            Vec3 corner = Vec3.atLowerCornerOf(site.pos());
            box(pose, buffer, corner.add(-0.03D, -0.03D, -0.03D), corner.add(1.03D, 1.03D, 1.03D), color, 1.0F);
        }
        for (Trip trip : effect.trips()) {
            List<Vec3> way = new ArrayList<>();
            for (int point = 0; point <= ARC_POINTS; point++) {
                way.add(arc(trip, point / (double) ARC_POINTS));
            }
            dashes(pose, buffer, way, effect.note().isPresent() ? MathSemanticColors.MUTED : MathSemanticColors.GOLD);
        }
        pose.popPose();
    }

    private void box(PoseStack pose, VertexConsumer buffer, Vec3 from, Vec3 to, int color, float alpha) {
        BlockPos zero = scene.pos();
        LevelRenderer.renderLineBox(pose, buffer, from.x - zero.getX(), from.y - zero.getY(), from.z - zero.getZ(), to.x - zero.getX(), to.y - zero.getY(), to.z - zero.getZ(),
                (color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, alpha);
    }

    private void dashes(PoseStack pose, VertexConsumer buffer, List<Vec3> way, int color) {
        for (int i = 0; i + 1 < way.size(); i += 2) {
            Vec3 along = way.get(i + 1).subtract(way.get(i)).normalize();
            for (Vec3 end : List.of(way.get(i), way.get(i + 1))) {
                buffer.addVertex(pose.last(), (float) (end.x - scene.pos().getX()), (float) (end.y - scene.pos().getY()), (float) (end.z - scene.pos().getZ()))
                        .setColor(MathSemanticColors.opaque(color)).setNormal(pose.last(), (float) along.x, (float) along.y, (float) along.z);
            }
        }
    }

    // ---- the pointer

    /** The {@link Body} or the {@link Site} under a point of the screen. */
    public Optional<Object> at(double mouseX, double mouseY, double share) {
        Map<Object, Vec3> places = new HashMap<>();
        effect.sites().forEach(site -> places.put(site, Vec3.atCenterOf(site.pos())));
        for (Body body : effect.bodies()) {
            Entity entity = level.getEntity(body.entity());
            if (entity != null) {
                places.put(body, at(body, entity, share, 1.0F).add(0.0D, entity.getBbHeight() / 2.0D, 0.0D));
            }
        }
        return places.entrySet().stream().map(entry -> Map.entry(entry.getKey(), away(entry.getValue(), mouseX, mouseY)))
                .filter(entry -> entry.getValue() < NEAR).min(Comparator.comparingDouble(Map.Entry::getValue)).map(Map.Entry::getKey);
    }

    private double away(Vec3 at, double mouseX, double mouseY) {
        Vector3f shown = view.transformPosition(at.subtract(Vec3.atLowerCornerOf(scene.pos())).toVector3f());
        return Math.hypot(shown.x() - mouseX, shown.y() - mouseY);
    }

    @Nullable
    public Entity entity(Body body) {
        return level.getEntity(body.entity());
    }
}
