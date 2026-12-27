package com.mathmod.client.screen;

import com.mathmod.MathMod;
import com.mathmod.client.MatterIcons;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkPlan;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.item.ChalkScribe;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;

import java.util.ArrayList;
import java.util.List;

/** The floor around an Anchor from above, north at the top: chalk that is there, what is still a guide, and what is in the way. */
final class FunctionFloor {
    private static final ResourceLocation ANCHOR = MathMod.id("textures/block/rune_anchor_top.png");
    private static final int TILE_ONE = MathGuiTheme.SURFACE_RAISED;
    private static final int TILE_OTHER = MathGuiTheme.SURFACE;
    private static final int PLATE = MathGuiTheme.SURFACE_DISABLED;
    private static final int EMPTY_DOT = MathGuiTheme.ACCENT_DISABLED;
    /** Blocks from the Anchor to the edge, at least. */
    private static final int LEAST_BLOCKS = 4;
    /** Pixels of the floor around the middle of a symbol that lines leave free. */
    private static final int ROOM = 12;

    private record Dab(int x, int z, int length, int color) {
    }

    private final int size;
    private final int blocks;
    private final double scale;
    private final List<Dab> dabs = new ArrayList<>();
    private final List<Mark> marks = new ArrayList<>();

    /** @param size how wide it is on the screen */
    FunctionFloor(ChalkScribe.Work work, ChalkDrawing floor, int size) {
        this.size = size;
        double extent = Math.max(work.target().extent(), work.leftover().extent());
        blocks = Math.clamp((int) Math.ceil(extent + 1.0D), LEAST_BLOCKS, DrawnPixels.CELLS);
        scale = size / (double) ((2 * blocks + 1) * DrawnPixels.BLOCK);
        ChalkPlan plan = work.plan();
        // Blocks are no strokes, so the floor alone would show a figure drawn by hand without its lines.
        boolean byHand = work.obstacle().filter(ChalkScribe.Obstacle.BY_HAND::equals).isPresent();
        List<Stroke> kept = (byHand ? work.target() : floor).strokes().stream().filter(stroke -> !stroke.guide() && !work.leftover().strokes().contains(stroke)
                && plan.circle().filter(resize -> stroke instanceof Stroke.Circle circle && circle.center().same(Spot.CENTER) && Math.abs(circle.radius() - resize.from()) < Spot.SAME).isEmpty()).toList();
        List<Mark> there = work.target().marks().stream().filter(mark -> !plan.marks().contains(mark)).toList();
        List<Stroke> planned = new ArrayList<>(plan.strokes());
        plan.circle().ifPresent(resize -> planned.add(new Stroke.Circle(Spot.CENTER, resize.to(), false)));
        int[] pixels = new int[size * size];
        paint(pixels, DrawnPixels.chalk(new ChalkDrawing(work.leftover().strokes(), work.leftover().marks())), MathGuiTheme.CORAL);
        paint(pixels, DrawnPixels.dashed(planned), MathGuiTheme.GOLD);
        paint(pixels, DrawnPixels.chalk(kept), 0);
        for (Mark mark : work.target().marks()) {
            clear(pixels, mark.spot());
        }
        paint(pixels, DrawnPixels.chalk(new ChalkDrawing(List.of(), plan.marks())), MathGuiTheme.GOLD);
        paint(pixels, DrawnPixels.chalk(new ChalkDrawing(List.of(), there)), 0);
        gather(pixels);
        marks.addAll(work.target().marks());
        marks.addAll(work.leftover().marks());
    }

    /** @param color 0 for the colour of the chalk itself */
    private void paint(int[] pixels, List<DrawnPixels.Run> runs, int color) {
        for (DrawnPixels.Run run : runs) {
            int own = color != 0 ? color : run.color() == ChalkColor.WHITE ? MathGuiTheme.IVORY : FastColor.ARGB32.opaque(run.color().rgb());
            for (int i = 0; i < run.length(); i++) {
                int x = at(run.x() + i + 0.5D);
                int z = at(run.z() + 0.5D);
                if (x >= 0 && x < size && z >= 0 && z < size) {
                    pixels[z * size + x] = own;
                }
            }
        }
    }

    private void clear(int[] pixels, Spot spot) {
        double reach = ROOM * scale;
        double middleX = place(spot.x());
        double middleZ = place(spot.z());
        for (int z = (int) (middleZ - reach); z <= middleZ + reach; z++) {
            for (int x = (int) (middleX - reach); x <= middleX + reach; x++) {
                if (x >= 0 && x < size && z >= 0 && z < size && Math.hypot(x + 0.5D - middleX, z + 0.5D - middleZ) <= reach) {
                    pixels[z * size + x] = 0;
                }
            }
        }
    }

    private void gather(int[] pixels) {
        for (int z = 0; z < size; z++) {
            for (int x = 0; x < size; ) {
                int color = pixels[z * size + x];
                int length = 1;
                while (x + length < size && pixels[z * size + x + length] == color) {
                    length++;
                }
                if (color != 0) {
                    dabs.add(new Dab(x, z, length, color));
                }
                x += length;
            }
        }
    }

    private int at(double pixel) {
        return (int) Math.floor(size / 2.0D + pixel * scale);
    }

    private double place(double blocks) {
        return size / 2.0D + blocks * DrawnPixels.BLOCK * scale;
    }

    void draw(GuiGraphics graphics, int left, int top) {
        graphics.drawManaged(() -> {
            for (int z = -blocks; z <= blocks; z++) {
                for (int x = -blocks; x <= blocks; x++) {
                    graphics.fill(left + (int) Math.round(place(x - 0.5D)), top + (int) Math.round(place(z - 0.5D)), left + (int) Math.round(place(x + 0.5D)), top + (int) Math.round(place(z + 0.5D)),
                            Math.floorMod(x + z, 2) == 0 ? TILE_ONE : TILE_OTHER);
                }
            }
        });
        int block = (int) Math.round(place(0.5D)) - (int) Math.round(place(-0.5D));
        graphics.blit(ANCHOR, left + (int) Math.round(place(-0.5D)), top + (int) Math.round(place(-0.5D)), block, block, 0.0F, 0.0F, 16, 16, 16, 16);
        graphics.drawManaged(() -> dabs.forEach(dab -> graphics.fill(left + dab.x(), top + dab.z(), left + dab.x() + dab.length(), top + dab.z() + 1, dab.color())));
        for (Mark mark : marks) {
            symbol(graphics, mark, left, top);
        }
    }

    private void symbol(GuiGraphics graphics, Mark mark, int left, int top) {
        float zoom = (float) scale;
        graphics.pose().pushPose();
        graphics.pose().translate(left + place(mark.spot().x()), top + place(mark.spot().z()), 0.0D);
        graphics.pose().scale(zoom, zoom, 1.0F);
        if (mark.spot().same(Spot.CENTER)) {
            graphics.fill(-8, -8, 8, 8, PLATE);
        }
        if (mark.sign() == Sign.TOWARD) {
            PlaceGlyphs.draw(graphics, mark.matter(), 0, 0, 2, MathGuiTheme.IVORY);
        } else if (mark.sign() == Sign.CIPHER) {
            CipherIcons.copy(graphics, mark.matter(), 0, 0);
        } else if (!MatterIcons.draw(graphics, mark, -8, -8)) {
            mark.sign().texture().ifPresent(texture -> {
                int width = mark.sign().width() * mark.sign().floorScale();
                int height = mark.sign().height() * mark.sign().floorScale();
                graphics.blit(MathMod.id(texture), -width / 2, -height / 2, width, height, 0.0F, 0.0F, mark.sign().width(), mark.sign().height(), mark.sign().width(), mark.sign().height());
            });
        }
        DrawnPixels.dots(new Mark(Spot.CENTER, mark.sign(), mark.dots())).forEach(dot -> graphics.fill(dot.x(), dot.z(), dot.x() + 2, dot.z() + 2, dot.filled() ? MathGuiTheme.TEAL : EMPTY_DOT));
        graphics.pose().popPose();
    }
}
