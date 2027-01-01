package com.mathmod.client;

import com.mathmod.cipher.CipherLook;
import com.mathmod.cipher.CipherText;
import com.mathmod.cipher.Cipher;
import com.mathmod.MathMod;
import com.mathmod.cipher.CipherPixels;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkPlan;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.PlaceGlyph;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.great.GreatProfile;
import com.mathmod.presentation.MathSemanticColors;
import net.minecraft.util.FastColor;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.IntStream;

/** Draws the pixels of a drawing on the floor, each block in its own light. The middle of the pose is the middle of the Anchor. */
record ChalkFloor(PoseStack.Pose pose, VertexConsumer buffer, Light light) {
    static final ResourceLocation TEXTURE = MathMod.id("textures/block/chalk_stroke.png");
    /** Above chalk blocks, which are flat on the floor. */
    static final float HEIGHT = 0.6F / DrawnPixels.BLOCK;
    /** Chalk that turned to stone. */
    static final int ANCIENT = 0xE3C48C;
    /** What wax gives to the chalk under it. One waxed line closes the whole drawing, so all of it shows that. */
    static final int WAX = 0xFFB878;
    static final float SIGN_HEIGHT = 0.004F;
    private static final int AS_IT_IS = 0xFFFFFF;
    private static final int EMPTY_DOT = 0x55525A;
    /** Under the symbol in the middle, which would not be told from the face of the Anchor. */
    private static final int PLATE = 0x1C2028;
    private static final int PLATE_SIZE = 14;
    /** Clockwise from the top, on the rim of a block. */
    private static final int[][] FACE_DOTS = {{2, -8}, {6, -4}, {6, 2}, {2, 6}, {-4, 6}, {-8, 2}, {-8, -4}, {-4, -8}};
    /** The same for a node with nothing but dots, away from its frame. */
    private static final int[][] INNER_DOTS = {{1, -6}, {4, -3}, {4, 1}, {1, 4}, {-3, 4}, {-6, 1}, {-6, -3}, {-3, -6}};
    private static final int FRAME = 13;
    private static final long GUIDE_MILLIS = 900L;

    /**
     * How bright the floor is.
     *
     * @param middle on top of the Anchor
     */
    record Light(Function<DrawnPixels.Cell, Integer> cells, int middle) {
        static final Light FULL = new Light(cell -> LightTexture.FULL_BRIGHT, LightTexture.FULL_BRIGHT);

        /** The light of each block is found when it is first asked for. */
        static Light of(BlockAndTintGetter level, BlockPos anchor) {
            Map<DrawnPixels.Cell, Integer> found = new HashMap<>();
            return new Light(cell -> found.computeIfAbsent(cell, at -> LevelRenderer.getLightColor(level, anchor.offset(at.x(), 0, at.z()))),
                    LevelRenderer.getLightColor(level, anchor.above()));
        }

        int at(DrawnPixels.Cell cell) {
            return cells.apply(cell);
        }
    }

    /** A whole drawing. */
    static void draw(ChalkDrawing drawing, List<DrawnPixels.Run> chalk, PoseStack pose, MultiBufferSource buffers, Light light, ItemRenderer items, Level level) {
        draw(drawing, chalk, pose, buffers, light, items, level, ChalkColor.WHITE.rgb());
    }

    /** @param white what plain chalk is tinted with */
    static void draw(ChalkDrawing drawing, List<DrawnPixels.Run> chalk, PoseStack pose, MultiBufferSource buffers, Light light, ItemRenderer items, Level level, int white) {
        // Each symbol has a texture of its own, so they all go before the chalk.
        for (Mark mark : drawing.marks()) {
            if (!MatterIcons.has(mark) && mark.sign() != Sign.TOWARD && drawnCipher(mark).isEmpty()) {
                mark.sign().texture().ifPresent(texture -> new ChalkFloor(pose.last(),
                        buffers.getBuffer(RenderType.entityCutoutNoCull(MathMod.id(texture))), light).sign(mark));
            }
        }
        ChalkFloor floor = new ChalkFloor(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light);
        chalk.forEach(run -> {
            int color = run.color() == ChalkColor.WHITE ? white : run.color().rgb();
            floor.run(run, drawing.waxed() ? FastColor.ARGB32.average(color, WAX) : color);
        });
        drawing.marks().forEach(floor::dots);
        for (Mark mark : drawing.marks()) {
            if (mark.sign() == Sign.TOWARD) {
                floor.glyph(mark.matter(), DrawnPixels.center(mark.spot().x()), DrawnPixels.center(mark.spot().z()), 2, white, floor.light(mark), above(mark) + SIGN_HEIGHT);
            }
            drawnCipher(mark).ifPresent(pixels -> floor.pixels(pixels, DrawnPixels.center(mark.spot().x()), DrawnPixels.center(mark.spot().z()), white, floor.light(mark), above(mark) + SIGN_HEIGHT));
        }
        for (Mark mark : drawing.marks()) {
            if (MatterIcons.has(mark)) {
                // An item flat on the floor, with its top to the north.
                pose.pushPose();
                pose.translate(mark.spot().x(), above(mark) + SIGN_HEIGHT, mark.spot().z());
                pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
                MatterIcons.flat(items, mark, 0.75F, pose, buffers, level, floor.light(mark));
                pose.popPose();
            }
        }
    }

    void run(DrawnPixels.Run run, int color) {
        float left = run.column() / (float) DrawnPixels.BLOCK;
        float top = run.row() / (float) DrawnPixels.BLOCK;
        quad(run.x(), run.z(), run.length(), 1, left, top, left + run.length() / (float) DrawnPixels.BLOCK,
                top + 1.0F / DrawnPixels.BLOCK, color, light.at(run.cell()), 0.0F);
    }

    /** The symbol of a value of the place. @param pixel how many pixels of the floor each of its own takes */
    void glyph(String name, int x, int z, int pixel, int color, int light, float above) {
        int half = PlaceGlyph.SIZE * pixel / 2;
        PlaceGlyph.rows(name).forEach(row -> quad(x - half + row.x() * pixel, z - half + row.y() * pixel, row.length() * pixel, pixel, 0.5F, 0.5F, 0.5F, 0.5F, color, light, above));
    }

    /** Dark, so that chalk on it is told from the face of the Anchor. */
    void plate(int light) {
        quad(-PLATE_SIZE / 2, -PLATE_SIZE / 2, PLATE_SIZE, PLATE_SIZE, 0.5F, 0.5F, 0.5F, 0.5F, PLATE, light, 0.0F);
    }

    /** The drawing of a Cipher in one block, two pixels of the floor for each of its own. The one that is the Anchor is golden. */
    void pixels(CipherPixels pixels, int light) {
        pixels(pixels, 0, 0, ChalkColor.WHITE.rgb(), light, SIGN_HEIGHT);
    }

    private void pixels(CipherPixels pixels, int x, int z, int color, int light, float above) {
        pixels.runs().forEach(row -> quad(x + row.x() * 2 - CipherPixels.SIZE, z + row.y() * 2 - CipherPixels.SIZE, row.length() * 2, 2, 0.5F, 0.5F, 0.5F, 0.5F, color, light, above));
        quad(x - 1, z - 1, 2, 2, 0.5F, 0.5F, 0.5F, 0.5F, MathSemanticColors.GOLD, light, above + SIGN_HEIGHT);
    }

    /** The answers of its gaps, each on a side of the Anchor, from the north on clockwise: eight dots for a number, and a line for a way. */
    void fills(List<Integer> fills, int light) {
        int half = DrawnPixels.BLOCK / 2;
        for (int side = 0; side < fills.size(); side++) {
            for (int i = 0; i < Mark.MOST_DOTS; i++) {
                int along = (side < 2 ? i : Mark.MOST_DOTS - 1 - i) * 2 - half;
                int color = fills.get(side) == CipherLook.WAY ? MathSemanticColors.GOLD : i < fills.get(side) ? MathSemanticColors.TEAL : EMPTY_DOT;
                int length = fills.get(side) == CipherLook.WAY ? 2 : 1;
                quad(side % 2 == 0 ? along : side == 1 ? half - 1 : -half, side % 2 == 1 ? along : side == 0 ? -half : half - 1,
                        side % 2 == 0 ? length : 1, side % 2 == 1 ? length : 1, 0.5F, 0.5F, 0.5F, 0.5F, color, light, 2.0F * SIGN_HEIGHT);
            }
        }
    }

    /** The pixels of a Cipher that stands in a drawing. One that looks like its circle has the common symbol. */
    static Optional<CipherPixels> drawnCipher(Mark mark) {
        return mark.sign() == Sign.CIPHER ? CipherText.any(mark.matter()).flatMap(Cipher::drawn) : Optional.empty();
    }

    /** The one in the middle is on top of the Anchor, on a dark plate. */
    void sign(Mark mark) {
        int width = mark.sign().width() * mark.sign().floorScale();
        int height = mark.sign().height() * mark.sign().floorScale();
        quad(DrawnPixels.center(mark.spot().x()) - width / 2, DrawnPixels.center(mark.spot().z()) - height / 2,
                width, height, 0.0F, 0.0F, 1.0F, 1.0F, AS_IT_IS, light(mark), above(mark) + SIGN_HEIGHT);
    }

    void dots(Mark mark) {
        if (mark.spot().same(Spot.CENTER)) {
            quad(-PLATE_SIZE / 2, -PLATE_SIZE / 2, PLATE_SIZE, PLATE_SIZE, 0.5F, 0.5F, 0.5F, 0.5F, PLATE, light(mark), above(mark));
        }
        // Those of the middle fall on the floor around the Anchor.
        DrawnPixels.dots(mark).forEach(dot -> quad(dot.x(), dot.z(), 2, 2, 0.5F, 0.5F, 0.5F, 0.5F,
                dot.filled() ? MathSemanticColors.TEAL : EMPTY_DOT, light(mark), SIGN_HEIGHT));
    }

    /** The symbol on one side of a node, on a dark plate. That side is on top. */
    void faceSign(Sign sign, int light) {
        quad(-sign.width() / 2, -sign.height() / 2, sign.width(), sign.height(), 0.0F, 0.0F, 1.0F, 1.0F, AS_IT_IS, light, 2.0F * SIGN_HEIGHT);
    }

    /** The symbol of a point of the place, where another symbol would be. */
    void faceGlyph(String name, int light) {
        glyph(name, 0, 0, 1, AS_IT_IS, light, 2.0F * SIGN_HEIGHT);
    }

    /** The plate, and the dots around the symbol. */
    void faceDots(Mark mark, int light) {
        quad(-PLATE_SIZE / 2, -PLATE_SIZE / 2, PLATE_SIZE, PLATE_SIZE, 0.5F, 0.5F, 0.5F, 0.5F, PLATE, light, SIGN_HEIGHT);
        int[][] places = mark.sign().texture().isPresent() ? FACE_DOTS : INNER_DOTS;
        for (int i = 0; mark.sign().measured() && i < Mark.MOST_DOTS; i++) {
            quad(places[i][0], places[i][1], 2, 2, 0.5F, 0.5F, 0.5F, 0.5F, i < mark.dots() ? MathSemanticColors.TEAL : EMPTY_DOT, light, 3.0F * SIGN_HEIGHT);
        }
    }

    static float above(Mark mark) {
        return mark.spot().same(Spot.CENTER) ? 1.0F : 0.0F;
    }

    int light(Mark mark) {
        return mark.spot().same(Spot.CENTER) ? light.middle()
                : light.at(new DrawnPixels.Cell((int) Math.round(mark.spot().x()), (int) Math.round(mark.spot().z())));
    }

    /** A full square of pixels around a spot. */
    void mark(Spot spot, int half, int color) {
        glow(pixel(spot.x()) - half, pixel(spot.z()) - half, half * 2, half * 2, color, 0.02F);
    }

    /** One pixel. */
    void dot(Spot spot, int color) {
        glow(pixel(spot.x()), pixel(spot.z()), 1, 1, color, 0.012F);
    }

    /** Around the middle it is as wide as the Anchor, which covers that spot. */
    void ring(Spot spot, int color) {
        int half = spot.same(Spot.CENTER) ? DrawnPixels.BLOCK / 2 + 2 : 3;
        int x = pixel(spot.x()) - half;
        int z = pixel(spot.z()) - half;
        glow(x, z, half * 2, 1, color, 0.02F);
        glow(x, z + half * 2 - 1, half * 2, 1, color, 0.02F);
        glow(x, z + 1, 1, half * 2 - 2, color, 0.02F);
        glow(x + half * 2 - 1, z + 1, 1, half * 2 - 2, color, 0.02F);
    }

    /** A frame as large as a symbol with its rings. Around the middle it is a little wider than the Anchor. */
    void frame(Spot spot, int color) {
        int half = spot.same(Spot.CENTER) ? DrawnPixels.BLOCK / 2 + 2 : FRAME;
        int x = pixel(spot.x()) - half;
        int z = pixel(spot.z()) - half;
        glow(x + 2, z, half * 2 - 4, 1, color, 0.02F);
        glow(x + 2, z + half * 2 - 1, half * 2 - 4, 1, color, 0.02F);
        glow(x, z + 2, 1, half * 2 - 4, color, 0.02F);
        glow(x + half * 2 - 1, z + 2, 1, half * 2 - 4, color, 0.02F);
    }

    /** The golden guide: a frame around each planned symbol, and the planned strokes. */
    void guide(ChalkPlan plan, List<DrawnPixels.Run> circle) {
        plan.marks().forEach(mark -> frame(mark.spot(), MathSemanticColors.GOLD));
        circle.forEach(run -> glow(run.x(), run.z(), run.length(), 1, MathSemanticColors.GOLD, 0.01F));
    }

    /** The strokes of a guide. */
    static List<DrawnPixels.Run> circle(ChalkPlan plan) {
        List<DrawnPixels.Run> runs = new ArrayList<>(DrawnPixels.dashed(plan.strokes()));
        plan.circle().ifPresent(resize -> runs.addAll(circle(resize.to())));
        return runs;
    }

    static List<DrawnPixels.Run> circle(double radius) {
        return DrawnPixels.chalk(List.of(new Stroke.Circle(Spot.CENTER, radius, false, ChalkColor.WHITE)));
    }

    /** What stands over an Anchor, around its own middle. */
    static List<DrawnPixels.Run> outline(GreatProfile profile) {
        return profile.round() ? circle(profile.radius()) : DrawnPixels.chalk(sides(profile));
    }

    static List<Stroke> sides(GreatProfile box) {
        double side = box.radius();
        if (box.drills()) {
            return List.of(new Stroke.Line(Spot.CENTER, new Spot(side - 1.0D, 0.0D), false), new Stroke.Circle(new Spot(side, 0.0D), 1.0D, false, ChalkColor.WHITE),
                    new Stroke.Line(Spot.CENTER, new Spot(1.0D - side, 0.0D), false), new Stroke.Circle(new Spot(-side, 0.0D), 1.0D, false, ChalkColor.WHITE));
        }
        if (box.dives()) {
            // Down is the way of growing z here, and the middle is the one of the small circle.
            return List.of(new Stroke.Line(new Spot(0.0D, 1.0D), new Spot(0.0D, box.height() - 0.5D), false), new Stroke.Circle(Spot.CENTER, 1.0D, false, ChalkColor.WHITE));
        }
        if (box.free() != null) {
            return IntStream.range(0, box.cuts()).filter(cut -> !box.gap(cut)).<Stroke>mapToObj(cut -> {
                double[] from = box.at(cut, 0.0D);
                double[] to = box.at(cut + 1, 0.0D);
                return new Stroke.Line(new Spot(from[0], box.height() - from[1]), new Spot(to[0], box.height() - to[1]), false);
            }).toList();
        }
        double half = box.tall() / 2.0D;
        List<Spot> edges = List.of(new Spot(-side, -half), new Spot(side, -half), new Spot(side, half), new Spot(-side, half));
        return IntStream.range(0, 4).<Stroke>mapToObj(edge -> new Stroke.Line(edges.get(edge), edges.get((edge + 1) % 4), false)).toList();
    }

    /** What is planned for a corner and what stands there show by turns. */
    static boolean plansShow() {
        return Util.getMillis() / GUIDE_MILLIS % 2L == 1L;
    }

    /** A line at any angle, for a figure so far away that its pixels would be lost. */
    void ribbon(Spot from, Spot to, float half, int color, float above) {
        double length = from.distanceTo(to);
        float x = (float) ((to.z() - from.z()) / length) * half;
        float z = (float) ((from.x() - to.x()) / length) * half;
        vertex((float) from.x() - x, above, (float) from.z() - z, 0.5F, 0.5F, color, LightTexture.FULL_BRIGHT);
        vertex((float) from.x() + x, above, (float) from.z() + z, 0.5F, 0.5F, color, LightTexture.FULL_BRIGHT);
        vertex((float) to.x() + x, above, (float) to.z() + z, 0.5F, 0.5F, color, LightTexture.FULL_BRIGHT);
        vertex((float) to.x() - x, above, (float) to.z() - z, 0.5F, 0.5F, color, LightTexture.FULL_BRIGHT);
    }

    /** Seen in the dark too. The middle of the texture has no gaps. */
    void glow(int x, int z, int width, int depth, int color, float above) {
        quad(x, z, width, depth, 0.5F, 0.5F, 0.5F, 0.5F, color, LightTexture.FULL_BRIGHT, above);
    }

    private static int pixel(double blocks) {
        return (int) Math.round(blocks * DrawnPixels.BLOCK);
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
