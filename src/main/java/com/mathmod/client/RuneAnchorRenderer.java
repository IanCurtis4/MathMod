package com.mathmod.client;

import com.mathmod.MathMod;
import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.cipher.CipherLook;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkPlan;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Machine;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Rolling;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatProfile;
import com.mathmod.item.ChalkItem;
import com.mathmod.figure.Contour;
import com.mathmod.item.ContourWheels;
import com.mathmod.item.InstrumentItem;
import com.mathmod.item.LaidInstrument;
import com.mathmod.item.TracerItem;
import com.mathmod.presentation.MathSemanticColors;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.ritual.Tracer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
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
    /** Blocks that a toothed wheel rolls while its hole is chosen. */
    private static final double ROLLED_PER_TICK = 0.2D;
    /** Ticks for the whole way of the crank of a Tracer that somebody looks at. */
    private static final double CRANK_TICKS = 120.0D;

    private final Map<RuneAnchorBlockEntity, Baked> baked = new WeakHashMap<>();
    private final GreatFloor great = new GreatFloor();
    private Preview preview;
    /** The rim of a toothed wheel that rolls. */
    private Preview wheel;

    /**
     * @param base   the drawing with the symbols that are planned for empty places
     * @param marked the drawing with all the symbols that are only planned
     */
    private record Baked(ChalkDrawing drawing, ChalkPlan plan, ChalkDrawing base, ChalkDrawing marked, List<DrawnPixels.Run> chalk, List<DrawnPixels.Run> markedChalk, List<DrawnPixels.Run> circle, List<DrawnPixels.Run> guides, List<Spot> spots,
                         List<Spot> markSpots) {
        static Baked of(ChalkDrawing drawing, ChalkPlan plan) {
            List<Stroke> guides = new ArrayList<>(ChalkDrawing.DIRECTIONS);
            guides.addAll(drawing.strokes());
            ChalkDrawing marked = plan.marked(drawing);
            ChalkDrawing base = plan.base(drawing);
            List<DrawnPixels.Run> chalk = DrawnPixels.chalk(base);
            return new Baked(drawing, plan, base, marked, chalk, marked.equals(base) ? chalk : DrawnPixels.chalk(marked), ChalkFloor.circle(plan), DrawnPixels.guides(guides), drawing.spots(), drawing.markSpots());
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
        great.draw(anchor, level, player, instrument, pose, buffers, partialTick);
        boolean close = player.distanceToSqr(anchor.getBlockPos().getCenter()) < GUIDES_SEEN * GUIDES_SEEN;
        Machine machine = anchor.great().isEmpty() ? machine(anchor, level, player) : null;
        boolean guides = machine != null || close && anchor.great().isEmpty() && (!instrument.isEmpty() || !ChalkItem.held(player).isEmpty() && player.isSecondaryUseActive());
        anchor.cipherLook().filter(look -> !look.large()).ifPresent(look -> cipher(anchor, look, pose, buffers, level));
        if (anchor.drawing().isEmpty() && anchor.plan().isEmpty() && !guides) {
            baked.remove(anchor);
            return;
        }
        Baked shown = baked.get(anchor);
        if (shown == null || shown.drawing() != anchor.drawing() || shown.plan() != anchor.plan()) {
            shown = Baked.of(anchor.drawing(), anchor.plan());
            baked.put(anchor, shown);
        }
        pose.pushPose();
        pose.translate(0.5D, ChalkFloor.HEIGHT, 0.5D);
        ChalkFloor.Light light = ChalkFloor.Light.of(level, anchor.getBlockPos());
        boolean plans = ChalkFloor.plansShow();
        ChalkFloor.draw(plans ? shown.marked() : shown.base(), plans ? shown.markedChalk() : shown.chalk(), pose, buffers, light, items, level, anchor.isAncient() ? ChalkFloor.ANCIENT : ChalkColor.WHITE.rgb());
        // Asked for again, because the items may have ended the batch of the chalk.
        ChalkFloor floor = new ChalkFloor(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(ChalkFloor.TEXTURE)), light);
        ChalkGauges.rings(floor, anchor.gauges());
        floor.guide(shown.plan(), shown.circle());
        if (guides) {
            shown.guides().forEach(run -> floor.run(run, MathSemanticColors.BLUE));
        }
        if (machine != null) {
            machine(floor, machine, level.getGameTime() + partialTick);
        }
        LaidInstrument lies = instrument.get(ModDataComponents.LAID_INSTRUMENT.get());
        if (lies != null && lies.wheels() > 0 && lies.anchor().equals(anchor.getBlockPos())) {
            // Also while nothing is under the pointer: the whole line is seen best from farther away.
            contour(floor, lies);
        }
        if (close && anchor.great().isEmpty() && Minecraft.getInstance().hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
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
        if (close) {
            ChalkGauges.values(pose, buffers, Minecraft.getInstance().font, anchor.gauges(), 180.0F - player.getViewYRot(partialTick));
        }
        pose.popPose();
    }

    /** The symbol on top of the Anchor: its pixels, or the whole circle as small as the block. */
    private void cipher(RuneAnchorBlockEntity anchor, CipherLook look, PoseStack pose, MultiBufferSource buffers, Level level) {
        int light = LevelRenderer.getLightColor(level, anchor.getBlockPos().above());
        ChalkFloor.Light above = new ChalkFloor.Light(cell -> light, light);
        pose.pushPose();
        pose.translate(0.5D, 1.0D + ChalkFloor.HEIGHT, 0.5D);
        ChalkFloor floor = new ChalkFloor(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(ChalkFloor.TEXTURE)), above);
        floor.plate(light);
        floor.fills(look.fills(), light);
        if (look.pixels().isPresent()) {
            floor.pixels(look.pixels().get(), light);
        } else {
            float scale = (float) (0.42D / (look.circle().extent() + 0.5D));
            pose.translate(0.0D, ChalkFloor.SIGN_HEIGHT, 0.0D);
            // Flat, because the symbols in it lie a little over their lines.
            pose.scale(scale, 0.2F, scale);
            if (small == null || !small.drawing().equals(look.circle())) {
                small = new Small(look.circle(), DrawnPixels.chalk(look.circle()));
            }
            ChalkFloor.draw(small.drawing(), small.chalk(), pose, buffers, above, items, level);
        }
        pose.popPose();
    }

    private record Small(ChalkDrawing drawing, List<DrawnPixels.Run> chalk) {
    }

    private Small small;

    private void hints(ChalkFloor floor, BlockPos anchor, Baked shown, LocalPlayer player, ItemStack instrument, LaidInstrument laid, Spot pointer) {
        InstrumentItem item = (InstrumentItem) instrument.getItem();
        boolean waiting = laid != null && laid.anchor().equals(anchor);
        if (item.kind() == InstrumentItem.Kind.SET_SQUARE && !waiting) {
            shown.drawing().lineAt(pointer, AnchorDrawing.SNAP)
                    .ifPresent(line -> preview(floor, List.of(new Stroke.Line(line.from(), line.to(), true))));
            return;
        }
        if (waiting && item.kind() == InstrumentItem.Kind.SET_SQUARE && laid.first().same(laid.second())) {
            // It lies in the middle of a great figure, and looks at the air.
            return;
        }
        if (waiting && laid.wheels() > 0) {
            return;
        }
        Spot chosen = ChalkDrawing.nearest(shown.spots(), pointer, AnchorDrawing.SNAP).orElse(null);
        shown.spots().stream()
                .filter(spot -> spot.distanceTo(pointer) < SPOTS_SEEN)
                .forEach(spot -> floor.mark(spot, 1, MathSemanticColors.TEAL));
        boolean gear = waiting && item.kind() == InstrumentItem.Kind.GEAR;
        boolean half = waiting && (item.kind() == InstrumentItem.Kind.STRING || gear) && laid.isHalf();
        if (gear) {
            wheel(floor, shown.drawing(), laid, chosen);
        }
        if (half && !gear && chosen == null) {
            shown.drawing().lineAt(pointer, AnchorDrawing.SNAP).ifPresent(line -> preview(floor, List.of(new Stroke.Line(line.from(), line.to(), true))));
        }
        if (waiting && chosen != null && !half) {
            ChalkDrawing.Drawn drawn = item.draw(shown.drawing(), instrument, player, laid, chosen);
            if (drawn.problem() == null) {
                preview(floor, shown.drawing().added(drawn.drawing()));
            }
        }
        if (waiting && item.kind() != InstrumentItem.Kind.SET_SQUARE) {
            floor.mark(laid.first(), 2, MathSemanticColors.GOLD);
            floor.mark(laid.second(), 2, MathSemanticColors.GOLD);
            if (laid.first().same(Spot.CENTER)) {
                floor.ring(laid.first(), MathSemanticColors.GOLD);
            }
        }
        if (chosen != null) {
            floor.ring(chosen, MathSemanticColors.GOLD);
        }
    }

    /** The wheel that would lie there, and then the one that does, as it rolls with the chalk in the hole under the pointer. */
    private void wheel(ChalkFloor floor, ChalkDrawing drawing, LaidInstrument laid, Spot chosen) {
        Rolling rolling = laid.isHalf() ? chosen == null ? null : Rolling.lay(drawing, laid.first(), chosen).rolling() : InstrumentItem.wheel(drawing, laid).orElse(null);
        if (rolling == null) {
            return;
        }
        double way = Math.PI * 2.0D * rolling.ring().distanceTo(rolling.wheel()) * rolling.laps();
        double moment = laid.isHalf() ? 0.0D : Minecraft.getInstance().level.getGameTime() * ROLLED_PER_TICK / way % 1.0D;
        Spot middle = rolling.wheel(moment);
        Stroke.Circle rim = new Stroke.Circle(middle, rolling.radius(), true);
        if (wheel == null || !wheel.strokes().getFirst().equals(rim)) {
            wheel = new Preview(List.of(rim), DrawnPixels.guides(List.of(rim)));
        }
        wheel.runs().forEach(run -> floor.glow(run.x(), run.z(), run.length(), 1, MathSemanticColors.TEAL, 0.012F));
        floor.mark(middle, 1, MathSemanticColors.TEAL);
        if (!laid.isHalf() && chosen != null && rolling.holds(chosen)) {
            floor.ring(rolling.chalk(chosen, moment), MathSemanticColors.IVORY);
        }
    }

    /** The wheels on a line by hand, each on the rim of the one before it, what they draw, and where they miss the line most. */
    private void contour(ChalkFloor floor, LaidInstrument laid) {
        long time = Minecraft.getInstance().level.getGameTime();
        if (lying == null || !lying.laid().equals(laid) || time < lying.read() || time - lying.read() > LINE_READ_TICKS) {
            lying = new Lying(laid, time, ContourWheels.contour(Minecraft.getInstance().level, laid).orElse(null));
        }
        Contour contour = lying.contour();
        if (contour == null) {
            return;
        }
        Stroke stroke = contour.stroke(laid.wheels(), false, ChalkColor.WHITE, false);
        preview(floor, List.of(stroke));
        List<Spot> arms = contour.arms(laid.wheels(), (time + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false)) % LAP_TICKS / LAP_TICKS);
        for (int wheel = 0; wheel + 1 < arms.size(); wheel++) {
            double radius = arms.get(wheel).distanceTo(arms.get(wheel + 1));
            int dots = (int) Math.ceil(radius * RIM_DOTS);
            for (int dot = 0; dot < dots && dots > 3; dot++) {
                floor.dot(arms.get(wheel).at(radius, Math.PI * 2.0D * dot / dots), MathSemanticColors.TEAL);
            }
            floor.mark(arms.get(wheel), 1, MathSemanticColors.TEAL);
        }
        floor.ring(arms.getLast(), MathSemanticColors.IVORY);
        Spot worst = contour.worst(stroke);
        floor.mark(worst, 2, MathSemanticColors.CORAL);
        floor.ring(worst, MathSemanticColors.CORAL);
    }

    private static final int LINE_READ_TICKS = 10;
    private static final float LAP_TICKS = 160.0F;
    /** For each block of its radius. */
    private static final double RIM_DOTS = 12.0D;

    /** @param contour nothing when somebody broke the line */
    private record Lying(LaidInstrument laid, long read, Contour contour) {
    }

    private Lying lying;

    /** The machine that the player looks at, if it draws around this Anchor, or the one that is kept in the hand. */
    private static Machine machine(RuneAnchorBlockEntity anchor, Level level, LocalPlayer player) {
        if (!(Minecraft.getInstance().hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return null;
        }
        BlockPos crank = Tracer.crank(level, hit.getBlockPos()).orElse(null);
        if (crank != null) {
            return Tracer.anchor(level, crank).filter(near -> near == anchor).map(near -> Tracer.read(level, crank)).orElse(null);
        }
        return TracerItem.kept(player.getMainHandItem()).filter(kept -> TracerItem.aims(level, hit).filter(near -> near == anchor).isPresent()).orElse(null);
    }

    /** What it would draw, and the chalk on its way while the crank turns. */
    private void machine(ChalkFloor floor, Machine machine, float time) {
        if (traced == null || !traced.machine().equals(machine)) {
            traced = new Traced(machine, machine.stroke(false, ChalkColor.WHITE, false).orElse(null));
        }
        if (traced.stroke() == null) {
            return;
        }
        preview(floor, List.of(traced.stroke()));
        double part = time % CRANK_TICKS / CRANK_TICKS;
        machine.way().chalk(machine.both() ? 2.0D * part - 1.0D : part).ifPresent(chalk -> floor.ring(chalk, MathSemanticColors.IVORY));
    }

    private record Traced(Machine machine, Stroke stroke) {
    }

    private Traced traced;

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
        // A compass can open a figure from any Anchor, so the wide box can not wait for one.
        double reach = anchor.great().isPresent() || !anchor.drawing().hasChalk() ? GreatFigure.MAX_RADIUS + 2.0D : DrawnPixels.CELLS;
        double high = anchor.great().isPresent() || anchor.profile().isPresent() ? GreatProfile.MAX_RADIUS * 2.0D + 1.0D : 0.0D;
        // What moves goes on above its outline.
        high += anchor.profile().filter(profile -> profile.motion().moves()).map(profile -> profile.motion().turns() * (double) Math.max(0, profile.motion().up())).orElse(0.0D);
        return new AABB(anchor.getBlockPos()).inflate(reach, 1.0D, reach).expandTowards(0.0D, high, 0.0D);
    }
}
