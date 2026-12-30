package com.mathmod.errand;

import com.mathmod.drawing.Errand;
import com.mathmod.drawing.Errand.Answer;
import com.mathmod.drawing.Errand.Question;
import com.mathmod.drawing.Judgement;
import com.mathmod.drawing.PlaceRead;
import com.mathmod.drawing.Sign;
import com.mathmod.errand.ErrandReport.State;
import com.mathmod.registry.ModBlocks;
import com.mathmod.ritual.PathBook;
import com.mathmod.ritual.PathRun;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * What a network feels: who is there, and what the place is like. All it ever tells is a number from 0 to 8.
 * A person is only felt with their name on a Roll of the area, and not while they are invisible.
 */
public final class Senses {
    /** How far "here" goes for living things, in blocks. */
    public static final double NEAR = 4.0D;
    /** What rain and snow are worth. A storm is worth all of it. */
    static final int RAIN = 4;
    /** The brightness of the sky at midnight and at noon, of 15. */
    private static final int DARKEST = 4;
    private static final int BRIGHTEST = 15;
    /** The hours of a day in ticks. The night goes from sunset to sunrise. */
    private static final int DAY = 24_000;
    private static final int SUNSET = 12_000;
    /** For a center that has not looked around yet. */
    static final Senses NOWHERE = new Senses(new Beads.Area(BlockPos.ZERO, 0.0D, List.of()));

    private final Beads.Area area;
    /** How many of each are in the whole area. It is counted once a beat, however many drawings ask. */
    private final Map<Sign, Integer> counted = new EnumMap<>(Sign.class);

    Senses(Beads.Area area) {
        this.area = area;
    }

    void refresh() {
        counted.clear();
    }

    /** True for somebody whose name is on a Roll in the area. */
    boolean signed(ServerLevel level, UUID person) {
        return Beads.signed(level, person, area);
    }

    /** How many make a full yes. Without dots, one. */
    static int goal(Errand count) {
        return count.answer(Question.UNTIL) instanceof Answer.Symbol symbol ? Math.max(1, symbol.mark().dots()) : 1;
    }

    /** @param pos the drawing that asks */
    ErrandReport feel(ServerLevel level, Errand count, BlockPos pos, int times) {
        if (count.readsPlace()) {
            return dark(level, count.what().sign()) ? ErrandReport.of(State.NO_SKY)
                    : new ErrandReport(State.VALUE, Math.min(Judgement.YES, read(level, count.what().sign(), pos) * times));
        }
        Sign who = count.what().sign();
        // With a line out of its circle all of that line is here.
        PathRun line = count.place() == Sign.HERE ? PathBook.here(level, pos).orElse(null) : null;
        int there = line != null ? along(level, who, line) : count.place() == Sign.HERE ? living(level, who, pos.getCenter(), NEAR)
                : counted.computeIfAbsent(who, any -> living(level, who, area.center().getCenter(), area.reach()));
        return new ErrandReport(State.VALUE, Judgement.value((long) there * times, goal(count)));
    }

    private int along(ServerLevel level, Sign who, PathRun line) {
        return who == Sign.ROLL ? (int) level.players().stream().filter(player -> !player.isInvisible() && player.isAlive() && !player.isSpectator() && line.holds(level, player) && signed(level, player.getUUID())).count()
                : line.beside(level, LivingEntity.class, creature -> creature.isAlive() && is(who, creature)).size();
    }

    private static boolean is(Sign who, LivingEntity creature) {
        return who == Sign.FOES ? creature instanceof Monster : !(creature instanceof Player);
    }

    /** Creatures are no players: those are only here by their own signature. */
    private int living(ServerLevel level, Sign who, Vec3 center, double reach) {
        if (who == Sign.ROLL) {
            return (int) level.players().stream().filter(player -> !player.isInvisible() && near(player, center, reach) && signed(level, player.getUUID())).count();
        }
        return level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, reach * 2.0D, reach * 2.0D, reach * 2.0D),
                creature -> near(creature, center, reach) && is(who, creature)).size();
    }

    private static boolean near(LivingEntity being, Vec3 center, double reach) {
        return being.isAlive() && !being.isSpectator() && being.position().distanceTo(center) <= reach;
    }

    /** True for a reading of the sky where there is none. */
    private static boolean dark(ServerLevel level, Sign what) {
        return (what == Sign.LIGHT || what == Sign.NIGHT || what == Sign.RAIN) && !level.dimensionType().hasSkyLight();
    }

    /** What a place is like, from 0 to 8. A sky that is not there is 0. @param what a {@linkplain Sign#ofPlace() reading} */
    public static int read(ServerLevel level, Sign what, BlockPos pos) {
        if (dark(level, what)) {
            return 0;
        }
        if (what == Sign.HEAT) {
            return Warmth.at(level, pos).dots();
        }
        if (what == Sign.ORDER) {
            return Orders.at(level, pos).degree();
        }
        // An Anchor is a whole block, and the light is over it.
        BlockPos open = level.getBlockState(pos).is(ModBlocks.RUNE_ANCHOR.get()) ? pos.above() : pos;
        return switch (what) {
            case LIGHT -> light(level.getBrightness(LightLayer.SKY, open) - level.getSkyDarken());
            case NIGHT -> night(level.getDayTime());
            default -> !rainsAt(level, pos) ? 0
                    : level.isThundering() ? Judgement.YES : RAIN;
        };
    }

    /** The same for one place, or for a whole line around an Anchor. A sum that never settles is 0. */
    public static int read(ServerLevel level, PlaceRead read, BlockPos anchor) {
        return !read.sums() ? read(level, read.what(), anchor) : sum(level, read, anchor).map(PlaceRead::dots).orElse(0);
    }

    /** What a line adds up to. Each block is read once, however thin the slices are, and one that is not loaded adds nothing. */
    public static Optional<Double> sum(ServerLevel level, PlaceRead read, BlockPos anchor) {
        Map<BlockPos, Integer> blocks = new HashMap<>();
        return read.sum(spot -> blocks.computeIfAbsent(BlockPos.containing(anchor.getX() + 0.5D + spot.x(), anchor.getY(), anchor.getZ() + 0.5D + spot.z()),
                pos -> !level.isLoaded(pos) ? 0 : read.what() == Sign.HEAT ? Warmth.on(level, pos).dots() : read.what() == Sign.ORDER ? Orders.on(level, pos).degree() : read(level, read.what(), pos)));
    }

    /** The way in which order grows from the start of a line, as an angle clockwise from north. Only the field of the world has one: what is built starts at once. */
    public static Optional<Double> climb(ServerLevel level, PlaceRead read, BlockPos anchor) {
        return read.climb(spot -> {
            double x = anchor.getX() + 0.5D + spot.x();
            double z = anchor.getZ() + 0.5D + spot.z();
            // A look that is too wide for what is loaded says nothing, and half of it is next.
            return level.isLoaded(BlockPos.containing(x, anchor.getY(), z)) ? Orders.natural(level, x, anchor.getY() + 0.5D, z) : Double.NaN;
        });
    }

    /** True while rain or snow falls on this place. It never does in a desert, whatever the weather of the world is. */
    public static boolean rainsAt(ServerLevel level, BlockPos pos) {
        return level.isRaining() && level.getBiome(pos).value().getPrecipitationAt(pos) != Biome.Precipitation.NONE;
    }

    /** From the darkest open sky to the brightest. Torches are no part of it, so a lamp never puts itself out. */
    static int light(int brightness) {
        return Math.clamp(Math.round((float) (brightness - DARKEST) * Judgement.YES / (BRIGHTEST - DARKEST)), 0, Judgement.YES);
    }

    /** 0 by day, more and more from sunset to midnight, and back to 0 at sunrise. */
    static int night(long time) {
        int hour = (int) Math.floorMod(time, (long) DAY);
        int half = (DAY - SUNSET) / 2;
        int fromEdge = hour < SUNSET ? 0 : Math.min(hour - SUNSET, DAY - hour);
        return Math.min(Judgement.YES, Math.ceilDiv(fromEdge * Judgement.YES, half));
    }
}
