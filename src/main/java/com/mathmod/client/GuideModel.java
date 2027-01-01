package com.mathmod.client;

import com.mathmod.block.RitualSheetBlockEntity;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.WitnessPedestalBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Outline;
import com.mathmod.drawing.ChalkPlan;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Rolling;
import com.mathmod.drawing.Curve;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.errand.ErrandReport.Mood;
import com.mathmod.guide.Lesson;
import com.mathmod.guide.LessonBlocks;
import com.mathmod.guide.Playback;
import com.mathmod.guide.Show;
import com.mathmod.guide.Step;
import com.mathmod.presentation.MathSemanticColors;
import com.mathmod.registry.ModBlocks;
import com.mathmod.scene.Effect;
import com.mathmod.scene.Gauge;
import com.mathmod.scene.RitualScene;
import com.mathmod.seal.SealedBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** A lesson as a model: the tool that draws, the blocks that fall into their place, and at the end what the drawing does. */
public final class GuideModel implements SceneModel.Extra {
    private static final BlockPos MIDDLE = BlockPos.ZERO;
    /** From where a block falls, and for how long. */
    private static final float FALL = 2.5F;
    private static final double FALL_TICKS = 8.0D;
    /** More spots than this are only small dots. */
    private static final int FEW = 5;
    /** The shares of its time at which something starts and ends to happen. */
    private static final double ACT_START = 0.2D;
    private static final double ACT_END = 0.8D;
    private static final double TRIP = 0.35D;
    private static final double TRIP_AFTER = 0.06D;
    private static final double TRIP_BACK = 0.6D;
    /** Far enough from the player for its name not to show. */
    private static final double AWAY = 1_000.0D;
    /** Blocks from the floor to the tool, to one over a head, and to one over the Anchor. */
    private static final double TOOL_HEIGHT = 1.0D;
    private static final double OVER_A_HEAD = 2.8D;
    private static final double OVER_ANCHOR = 2.0D;
    /** The pale square under an item on the floor, in pixels. */
    private static final int PLATE = 14;

    private record Standing(Show.Actor actor, LivingEntity body) {
    }

    private final ClientLevel level;
    private final Lesson lesson;
    private final SceneModel model;
    private int index = -1;
    private Step step;
    private double worked;
    private Step.Moment moment;
    private final Map<BlockPos, Integer> falling = new HashMap<>();
    private final List<Standing> bodies = new ArrayList<>();
    private List<DrawnPixels.Run> beams = List.of();
    private double beamed;

    public GuideModel(ClientLevel level, Lesson lesson) {
        this.level = level;
        this.lesson = lesson;
        turnTo(0);
        model = new SceneModel(level, scene(), place(), this);
    }

    private void turnTo(int next) {
        index = next;
        step = lesson.steps().get(next);
        worked = 0.0D;
        moment = step.at(0.0D);
        falling.clear();
        step.puts().stream().filter(Step.Put::falls).forEach(put -> falling.put(at(put), falling.size()));
        bodies.clear();
        step.show().actors().forEach(actor -> bodies.add(new Standing(actor, body(actor))));
        beamed = -1.0D;
    }

    private static BlockPos at(Step.Put put) {
        return MIDDLE.offset(put.cell().x(), put.cell().y(), put.cell().z());
    }

    /** The numbers of the rings are too small on a model, so it says them in the air. */
    private RitualScene scene() {
        List<Gauge> gauges = step.show().dials().stream().map(dial -> new Gauge(dial.spot(), Mood.WORKS, Gauge.Kind.STATE, dial.part(), "")).toList();
        return new RitualScene(MIDDLE, false, Component.empty(), List.of(), step.after(), ChalkPlan.NONE, false, 0, 0, List.of(), gauges, Effect.NONE, List.of());
    }

    /** All that was placed until now. */
    private ScenePlace place() {
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        Map<BlockPos, BlockEntity> entities = new HashMap<>();
        blocks.put(MIDDLE, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        for (Step past : lesson.steps().subList(0, index + 1)) {
            for (Step.Put put : past.puts()) {
                BlockPos pos = at(put);
                BlockState state = LessonBlocks.state(put);
                blocks.put(pos, state);
                BlockEntity entity = state.getBlock() instanceof EntityBlock holder && !pos.equals(MIDDLE) ? holder.newBlockEntity(pos, state) : null;
                if (entity == null) {
                    entities.remove(pos);
                    continue;
                }
                entity.setLevel(level);
                if (entity instanceof WitnessPedestalBlockEntity pedestal) {
                    pedestal.setItem(LessonBlocks.item(put));
                } else if (entity instanceof RitualSheetBlockEntity sheet && put.sheet() != null) {
                    sheet.copy(put.sheet());
                } else if (entity instanceof SealedBlockEntity seal) {
                    seal.show(LessonBlocks.sealed(put));
                } else if (entity instanceof RuneAnchorBlockEntity anchor && put.sheet() != null) {
                    anchor.setDrawing(put.sheet());
                }
                entities.put(pos, entity);
            }
        }
        return ScenePlace.of(level, MIDDLE, new ScenePlace.Stage(Map.copyOf(blocks), Map.copyOf(entities)), lesson.reach(), lesson.height());
    }

    private LivingEntity body(Show.Actor actor) {
        Minecraft minecraft = Minecraft.getInstance();
        LivingEntity body = switch (actor.body()) {
            case PIG -> EntityType.PIG.create(level);
            case ZOMBIE -> EntityType.ZOMBIE.create(level);
            case PLAYER -> new RemotePlayer(level, minecraft.player.getGameProfile());
        };
        if (body instanceof RemotePlayer player) {
            // The parts of the skin that the player chose to show.
            Optional.ofNullable(minecraft.player.getEntityData().getNonDefaultValues()).ifPresent(player.getEntityData()::assignValues);
            player.setShiftKeyDown(false);
            player.setPose(Pose.STANDING);
        }
        body.setPos(minecraft.player.position().add(0.0D, AWAY, 0.0D));
        double x = actor.to().x() - actor.from().x();
        double z = actor.to().z() - actor.from().z();
        float turn = x == 0.0D && z == 0.0D ? 0.0F : (float) Math.toDegrees(Math.atan2(-x, z));
        body.setYRot(turn);
        body.yRotO = turn;
        body.yBodyRot = turn;
        body.yBodyRotO = turn;
        body.yHeadRot = turn;
        body.yHeadRotO = turn;
        return body;
    }

    private ChalkDrawing reached;
    private Outline edge = Outline.NONE;

    public void render(GuiGraphics graphics, int x, int y, int width, int height, float yaw, float pitch, float zoom, Playback.Moment now, float partialTick) {
        if (now.step() != index) {
            turnTo(now.step());
            model.show(scene(), place());
        }
        worked = now.worked();
        moment = step.at(worked);
        model.render(graphics, x, y, width, height, yaw, pitch, zoom, moment.writing(), SceneModel.Lit.NONE, partialTick);
    }

    /** The finished symbol under a point of the screen. */
    public Optional<Mark> markAt(double x, double y) {
        return model.markAt(x, y);
    }

    private double share() {
        return step.ticks() == 0.0D ? 1.0D : worked / step.ticks();
    }

    // ---- what it adds to the model

    @Override
    public float lift(BlockPos pos) {
        Integer order = falling.get(pos);
        if (order == null || !builds()) {
            return 0.0F;
        }
        double start = (step.ticks() - FALL_TICKS) * order / falling.size();
        double left = 1.0D - (worked - start) / FALL_TICKS;
        return left > 1.0D ? Float.NaN : left <= 0.0D ? 0.0F : (float) (left * left * FALL);
    }

    @Override
    public boolean builds() {
        return !falling.isEmpty() && worked < step.ticks();
    }

    @Override
    public boolean guides() {
        return step.tool() == Step.Tool.RULER || step.tool() == Step.Tool.COMPASS || step.tool() == Step.Tool.SET_SQUARE || step.tool() == Step.Tool.STRING || step.tool() == Step.Tool.GEAR;
    }

    @Override
    public void floor(ChalkFloor floor) {
        // Coal would not be seen on the dark floor.
        moment.writing().done().marks().stream().filter(MatterIcons::has).filter(mark -> !mark.spot().same(Spot.CENTER)).forEach(mark -> floor.glow(
                DrawnPixels.center(mark.spot().x()) - PLATE / 2, DrawnPixels.center(mark.spot().z()) - PLATE / 2, PLATE, PLATE, MathSemanticColors.IVORY, 0.001F));
        moment.clicks().forEach(spot -> floor.ring(spot, MathSemanticColors.GOLD));
        wheel(floor);
        for (Spot spot : step.points()) {
            if (step.points().size() > FEW) {
                floor.mark(spot, 2, MathSemanticColors.TEAL);
            } else {
                floor.ring(spot, MathSemanticColors.TEAL);
            }
        }
        if (step.show().beams().isEmpty()) {
            return;
        }
        double reached = Math.min(1.0D, share() / ACT_START);
        if (reached != beamed) {
            beamed = reached;
            beams = reached <= 0.0D ? List.of() : DrawnPixels.chalk(new ChalkDrawing(step.show().beams().stream()
                    .<Stroke>map(spot -> new Stroke.Line(Spot.CENTER, Spot.CENTER.toward(spot, reached), false)).toList(), List.of()));
        }
        beams.forEach(run -> floor.glow(run.x(), run.z(), run.length(), 1, MathSemanticColors.TEAL, 0.012F));
    }

    /** The toothed wheel, where the chalk is in its hole by now. */
    private void wheel(ChalkFloor floor) {
        if (step.tool() != Step.Tool.GEAR || moment.clicks().size() != 3 || moment.tip().isEmpty()) {
            return;
        }
        Step.Act act = step.acts().get(moment.writing().piece());
        Rolling rolling = Rolling.lay(step.before(), act.clicks().get(0), act.clicks().get(1)).rolling();
        if (rolling != null && act.piece().strokes().getFirst() instanceof Stroke.Bend bend && bend.curve() instanceof Curve.Wheels wheels) {
            double length = 0.0D;
            for (Stroke part : moment.writing().fresh()) {
                length += part.length();
            }
            Spot middle = rolling.wheel(wheels.trace().moment(length / wheels.trace().length()));
            DrawnPixels.guides(List.of(new Stroke.Circle(middle, rolling.radius(), true))).forEach(run -> floor.glow(run.x(), run.z(), run.length(), 1, MathSemanticColors.TEAL, 0.012F));
            floor.mark(middle, 1, MathSemanticColors.TEAL);
        }
    }

    @Override
    public void air(PoseStack pose, MultiBufferSource.BufferSource buffers, float yaw, float pitch, float scale, float partialTick) {
        Billboard signs = Billboard.of(yaw, pitch, scale);
        bodies(pose, buffers, signs, partialTick);
        trips(pose, buffers, signs);
        for (Show.Label label : step.show().labels()) {
            pose.pushPose();
            pose.translate(label.place().x() + 0.5D, label.place().y(), label.place().z() + 0.5D);
            signs.face(pose);
            signs.label(pose, buffers, label.text());
            pose.popPose();
        }
        for (Show.Held held : step.show().held()) {
            pose.pushPose();
            pose.translate(held.place().x() + 0.5D, held.place().y(), held.place().z() + 0.5D);
            signs.face(pose);
            signs.thing(pose, buffers, held.mark(), level);
            pose.popPose();
        }
        if (step.show().until() > 0.0D) {
            // The edge is the one that its drawing says.
            if (!step.after().equals(reached)) {
                reached = step.after();
                edge = CircleReading.of(reached).outline();
            }
            EffectModel.wall(pose, buffers.getBuffer(RenderType.debugQuads()), step.show().until(), 110, (x, z) -> edge.until(x, z, step.show().until()));
        }
        buffers.endBatch();
        tool().ifPresent(item -> moment.tip().or(() -> step.acts().isEmpty() && step.puts().isEmpty() && step.tool() == Step.Tool.SHEET
                ? Optional.of(step.points().isEmpty() ? Spot.CENTER : step.points().getFirst()) : Optional.empty()).ifPresent(tip -> {
                    pose.pushPose();
                    pose.translate(tip.x() + 0.5D, tip.same(Spot.CENTER) ? OVER_ANCHOR : step.tool() == Step.Tool.SHEET ? OVER_A_HEAD : TOOL_HEIGHT, tip.z() + 0.5D);
                    signs.face(pose);
                    signs.thing(pose, buffers, named(item), level);
                    pose.popPose();
                }));
    }

    private Optional<String> tool() {
        return switch (step.tool()) {
            case RULER -> Optional.of("mathmod:ruler");
            case COMPASS -> Optional.of("mathmod:drawing_compass");
            case SET_SQUARE -> Optional.of("mathmod:set_square");
            case STRING -> Optional.of("mathmod:marking_string");
            case GEAR -> Optional.of("mathmod:toothed_wheel");
            case CHALK -> Optional.of("mathmod:chalk");
            case SHEET -> Optional.of("mathmod:ritual_sheet");
            case BUILDER -> Optional.of("mathmod:builders_hand");
            case HAND, BLOCKS -> Optional.empty();
        };
    }

    private static Mark named(String item) {
        return new Mark(Spot.CENTER, Sign.MATTER, 0, item);
    }

    private void bodies(PoseStack pose, MultiBufferSource.BufferSource buffers, Billboard signs, float partialTick) {
        EntityRenderDispatcher renderer = Minecraft.getInstance().getEntityRenderDispatcher();
        Quaternionf before = renderer.cameraOrientation();
        renderer.setRenderShadow(false);
        renderer.overrideCameraOrientation(signs.camera());
        double way = Mth.clamp((share() - ACT_START) / (ACT_END - ACT_START), 0.0D, 1.0D);
        for (Standing standing : bodies) {
            Show.Actor actor = standing.actor();
            Spot at = actor.from().toward(actor.to(), actor.jumps() ? Math.round(way) : way);
            pose.pushPose();
            pose.translate(at.x() + 0.5D, 4.0D * actor.rise() * way * (1.0D - way), at.z() + 0.5D);
            renderer.render(standing.body(), 0.0D, 0.0D, 0.0D, standing.body().getYRot(), partialTick, pose, buffers, LightTexture.FULL_BRIGHT);
            if (way > 0.0D && !actor.gets().isEmpty()) {
                pose.translate(0.0F, standing.body().getBbHeight(), 0.0F);
                signs.face(pose);
                signs.row(pose, buffers, actor.gets(), standing.body().getBbWidth(), standing.body().level());
            }
            pose.popPose();
        }
        buffers.endBatch();
        renderer.overrideCameraOrientation(before);
        renderer.setRenderShadow(true);
    }

    private void trips(PoseStack pose, MultiBufferSource buffers, Billboard signs) {
        int[] order = new int[2];
        for (Show.Trip trip : step.show().trips()) {
            double way = (share() - (trip.back() ? TRIP_BACK : 0.0D) - TRIP_AFTER * order[trip.back() ? 1 : 0]++) / TRIP;
            if (way < 0.0D || way > 1.0D) {
                continue;
            }
            Vec3 from = new Vec3(trip.from().x(), trip.from().y(), trip.from().z());
            Vec3 to = new Vec3(trip.to().x(), trip.to().y(), trip.to().z());
            Vec3 at = from.lerp(to, way);
            pose.pushPose();
            pose.translate(at.x + 0.5D, at.y + 0.5D + 6.0D * way * (1.0D - way), at.z + 0.5D);
            signs.face(pose);
            signs.thing(pose, buffers, named(trip.item()), level);
            pose.popPose();
        }
    }
}
