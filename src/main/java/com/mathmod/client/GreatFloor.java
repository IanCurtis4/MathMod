package com.mathmod.client;

import com.mathmod.MathMod;
import com.mathmod.block.GreatArcs;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.DrawnPixels.Cell;
import com.mathmod.drawing.Spot;
import com.mathmod.great.ChamberWords;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatFigures;
import com.mathmod.great.GreatProfile;
import com.mathmod.great.GreatShell;
import com.mathmod.great.OutlineWords;
import com.mathmod.great.Swept;
import com.mathmod.item.ChalkItem;
import com.mathmod.item.GreatAim;
import com.mathmod.item.InstrumentItem;
import com.mathmod.item.LaidInstrument;
import com.mathmod.presentation.MathSemanticColors;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModDataComponents;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.WeakHashMap;
import javax.annotation.Nullable;

/**
 * The sides of the figures between Anchors, the places of the Anchors that they still lack, and the circle that is to stand over
 * the middle. For a player with a compass, also the figure or the circle that it would draw.
 */
final class GreatFloor {
    /** From the middle of a block to a little over its face. */
    private static final float FACE = 0.51F;
    private static final ResourceLocation STRIDE = MathMod.id("textures/gui/formula/stride.png");
    private static final float STRIDE_HALF = 0.5F;

    private final Map<RuneAnchorBlockEntity, Baked> baked = new WeakHashMap<>();
    @Nullable
    private Baked preview;
    /** Pieces of the way of an outline for one turn. */
    private static final int WAY_LOOKS = 32;
    /** The circle that was last told to a player who aims. */
    @Nullable
    private GreatProfile told;
    private final Map<GreatProfile, List<DrawnPixels.Run>> outlines = new HashMap<>();

    private record Baked(GreatFigure figure, List<Double> rooms, List<DrawnPixels.Run> chalk, List<DrawnPixels.Run> guide) {
        static Baked of(GreatFigure figure, List<Double> rooms) {
            return new Baked(figure, rooms, DrawnPixels.chalk(figure.sides(true, rooms)), DrawnPixels.chalk(figure.sides(false, rooms)));
        }

        boolean holds(GreatFigure now, List<Double> free) {
            return figure.equals(now) && rooms.equals(free);
        }
    }

    /** @param instrument what the player holds, or nothing */
    void draw(RuneAnchorBlockEntity anchor, Level level, Player player, ItemStack instrument, PoseStack pose, MultiBufferSource buffers, float partialTick) {
        BlockPos middle = anchor.getBlockPos();
        LaidInstrument laid = instrument.isEmpty() ? null : instrument.get(ModDataComponents.LAID_INSTRUMENT.get());
        boolean waits = laid != null && laid.anchor().equals(middle);
        boolean free = !anchor.drawing().hasChalk() && anchor.great().filter(figure -> !figure.traced().isEmpty()).isEmpty();
        Optional<GreatProfile> aimed = waits && laid.first().same(Spot.CENTER) && (moves(instrument) || anchor.profile().filter(GreatProfile::stands).isEmpty())
                ? GreatAim.at(anchor, instrument, player.getEyePosition(partialTick), player.getViewVector(partialTick), player.isSecondaryUseActive()) : Optional.empty();
        Optional<GreatFigure> opened = waits && free && aimed.isEmpty() ? opened(level, player, instrument, laid) : Optional.empty();
        GreatFigure figure = opened.or(anchor::great).orElse(null);
        if (figure == null) {
            baked.remove(anchor);
            if (anchor.isChamber()) {
                aimed.or(anchor::profile).filter(profile -> !profile.stands()).ifPresent(profile -> upright(level, middle, profile, pose, buffers));
                tell(player, waits, aimed.orElse(null), level, middle, null);
            }
            return;
        }
        List<Double> rooms = GreatFigures.rooms(level, middle, figure);
        Baked shown = opened.isPresent() ? preview : baked.get(anchor);
        if (shown == null || !shown.holds(figure, rooms)) {
            shown = Baked.of(figure, rooms);
            if (opened.isPresent()) {
                preview = shown;
            } else {
                baked.put(anchor, shown);
            }
        }
        pose.pushPose();
        pose.translate(0.5D, ChalkFloor.HEIGHT, 0.5D);
        ChalkFloor floor = new ChalkFloor(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(ChalkFloor.TEXTURE)), ChalkFloor.Light.of(level, middle));
        shown.chalk().forEach(run -> floor.run(run, run.color().rgb()));
        shown.guide().forEach(run -> floor.glow(run.x(), run.z(), run.length(), 1, MathSemanticColors.GOLD, 0.01F));
        if (waits && !laid.first().same(Spot.CENTER)) {
            floor.ring(laid.first(), MathSemanticColors.GOLD);
        }
        pose.popPose();
        aimed.or(anchor::profile).filter(profile -> !profile.stands()).ifPresent(profile -> upright(level, middle, profile, pose, buffers));
        aimed.or(anchor::profile).filter(profile -> profile.drills() || profile.dives()).ifPresent(profile -> stride(profile, pose, buffers));
        aimed.or(anchor::profile).filter(profile -> !instrument.isEmpty() || !profile.stands()).ifPresent(profile -> way(profile, pose, buffers));
        tell(player, waits, aimed.orElse(null), level, middle, figure);
        if (figure.closed() && instrument.isEmpty() && ChalkItem.held(player).isEmpty()) {
            // The corners that are still empty may stay so.
            return;
        }
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        for (int i = 0; i < figure.corners(); i++) {
            BlockState stands = level.getBlockState(GreatFigures.place(middle, figure, i));
            if (!stands.is(ModBlocks.RUNE_ANCHOR.get()) && !stands.is(ModBlocks.REMAINDER_CISTERN.get())) {
                box(pose, lines, GreatFigures.place(middle, figure, i).subtract(middle));
            }
        }
    }

    private static boolean moves(ItemStack instrument) {
        return instrument.getItem() instanceof InstrumentItem item && item.kind() == InstrumentItem.Kind.SET_SQUARE;
    }

    /** Where an outline goes, in the size of the drawing: the outline after each turn, and the way of its middle between them. */
    private static void way(GreatProfile profile, PoseStack pose, MultiBufferSource buffers) {
        Swept swept = profile.swept().orElse(null);
        if (swept == null) {
            return;
        }
        GreatShell shell = GreatShell.solid(profile);
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        pose.pushPose();
        pose.translate(0.5D, 0.5D, 0.5D);
        int color = profile.passes() ? MathSemanticColors.GOLD : MathSemanticColors.CORAL;
        for (double start : shell.starts()) {
            for (int turn = 1; turn <= profile.motion().turns(); turn++) {
                for (int cut = 0; cut < swept.outline().pieces(); cut++) {
                    ShellDrawing.line(pose, lines, at(swept, swept.outline().at(cut, 0.0D), start, turn), at(swept, swept.outline().at(cut + 1, 0.0D), start, turn), color, 0xC0);
                }
            }
            double[] middle = swept.farthest();
            for (int look = 0; look < profile.motion().turns() * WAY_LOOKS; look++) {
                ShellDrawing.line(pose, lines, at(swept, middle, start, (double) look / WAY_LOOKS), at(swept, middle, start, (look + 1.0D) / WAY_LOOKS), color, 0xFF);
            }
        }
        pose.popPose();
    }

    private static Vec3 at(Swept swept, double[] place, double start, double turned) {
        double[] moved = swept.moved(place, turned);
        double around = start + Mth.TWO_PI * turned;
        return new Vec3(Math.cos(around) * moved[0], moved[1], Math.sin(around) * moved[0]);
    }

    private static void box(PoseStack pose, VertexConsumer lines, BlockPos place) {
        LevelRenderer.renderLineBox(pose, lines, place.getX(), place.getY(), place.getZ(), place.getX() + 1.0D, place.getY() + 1.0D, place.getZ() + 1.0D,
                (MathSemanticColors.GOLD >> 16 & 0xFF) / 255.0F, (MathSemanticColors.GOLD >> 8 & 0xFF) / 255.0F, (MathSemanticColors.GOLD & 0xFF) / 255.0F, 1.0F);
    }

    /** The guide of a circle that stands, on both faces of its blocks, and a box for each block that it still lacks. */
    private void upright(Level level, BlockPos middle, GreatProfile profile, PoseStack pose, MultiBufferSource buffers) {
        List<DrawnPixels.Run> runs = outlines.computeIfAbsent(new GreatProfile(true, profile.radius(), profile.tall(), GreatProfile.Drawn.NOTHING, profile.free()), ChalkFloor::outline);
        pose.pushPose();
        pose.translate(0.5D, profile.height() + 0.5D, 0.5D);
        if (!profile.alongX()) {
            pose.mulPose(Axis.YP.rotationDegrees(90.0F));
        }
        pose.mulPose(Axis.XP.rotationDegrees(90.0F));
        ChalkFloor floor = new ChalkFloor(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(ChalkFloor.TEXTURE)), ChalkFloor.Light.FULL);
        for (float face = -FACE; face <= FACE; face += 2.0F * FACE) {
            for (DrawnPixels.Run run : runs) {
                floor.glow(run.x(), run.z(), run.length(), 1, MathSemanticColors.GOLD, face);
            }
        }
        pose.popPose();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        profile.missing(GreatArcs.standing(level, middle, profile)).forEach(cell -> box(pose, lines, GreatArcs.place(BlockPos.ZERO, profile, cell)));
    }

    /** The symbol of the Step over the arm of a tip, or over a pole. Its place says which way the drill goes in a turn. Seen from both sides. */
    private static void stride(GreatProfile profile, PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(STRIDE));
        double middle = (profile.radius() - 1.0D) / 2.0D;
        for (int side = -1; side <= 1; side += 2) {
            if (profile.dives() && side > 0 || !profile.dives() && profile.drawn() == (side < 0 ? GreatProfile.Drawn.SECOND : GreatProfile.Drawn.FIRST)) {
                continue;
            }
            pose.pushPose();
            pose.translate(0.5D, profile.height() + (profile.dives() ? 2.4D : 1.6D), 0.5D);
            if (!profile.alongX()) {
                pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
            }
            pose.translate(profile.dives() ? 0.0D : side * middle, 0.0D, 0.0D);
            for (int[] corner : new int[][]{{-1, -1}, {1, -1}, {1, 1}, {-1, 1}}) {
                buffer.addVertex(pose.last(), corner[0] * STRIDE_HALF, corner[1] * STRIDE_HALF, 0.0F).setColor(0xFFFFFFFF).setUv((1 + corner[0]) / 2.0F, (1 - corner[1]) / 2.0F)
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0.0F, 1.0F, 0.0F);
            }
            pose.popPose();
        }
    }

    /** How far the shell of the circle under the pointer would go. Said again only for another circle. */
    private void tell(Player player, boolean waits, @Nullable GreatProfile aimed, Level level, BlockPos middle, @Nullable GreatFigure figure) {
        boolean cipher = level.getBlockEntity(middle) instanceof RuneAnchorBlockEntity anchor && anchor.isSpread();
        boolean moving = moves(player.getMainHandItem()) || moves(player.getOffhandItem());
        if (waits && !Objects.equals(told, aimed)) {
            told = aimed;
            if (aimed != null) {
                int missing = aimed.missing(GreatArcs.standing(level, middle, aimed)).size();
                player.displayClientMessage(figure != null && moving ? OutlineWords.motion("motion.aim", aimed, figure, cipher) : figure == null ? ChamberWords.size("aim", aimed, missing)
                        : aimed.outline().isPresent() ? OutlineWords.shell("aim", aimed, figure, missing, cipher)
                        : aimed.dives() ? Component.translatable("item.mathmod.instrument.great_pole_aim", Math.round(aimed.reach(figure)), missing)
                        : Component.translatable("item.mathmod.instrument." + (aimed.drills() ? "great_tip_aim" : "great_aim"), aimed.radius(), Math.round(aimed.reach(figure)), missing), true);
            }
        }
    }

    /** The figure from here to the Anchor under the pointer of a player with a compass. */
    private static Optional<GreatFigure> opened(Level level, Player player, ItemStack instrument, LaidInstrument laid) {
        if (!(instrument.getItem() instanceof InstrumentItem item) || item.kind() != InstrumentItem.Kind.COMPASS || !laid.first().same(Spot.CENTER)
                || !(Minecraft.getInstance().hitResult instanceof BlockHitResult hit) || hit.getBlockPos().getY() != laid.anchor().getY()
                || !level.getBlockState(hit.getBlockPos()).is(ModBlocks.RUNE_ANCHOR.get())) {
            return Optional.empty();
        }
        Cell corner = new Cell(hit.getBlockPos().getX() - laid.anchor().getX(), hit.getBlockPos().getZ() - laid.anchor().getZ());
        return GreatFigure.drawable(corner) ? InstrumentItem.shape(instrument, player).map(shape -> new GreatFigure(shape, corner)) : Optional.empty();
    }
}
