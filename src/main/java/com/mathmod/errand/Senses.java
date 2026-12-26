package com.mathmod.errand;

import com.mathmod.drawing.Errand;
import com.mathmod.drawing.Errand.Answer;
import com.mathmod.drawing.Errand.Question;
import com.mathmod.drawing.Judgement;
import com.mathmod.drawing.Sign;
import com.mathmod.errand.ErrandReport.State;
import com.mathmod.registry.ModBlocks;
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
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What a network feels: who is there, the light of the sky, the night and the rain. All it ever tells is a number from 0 to 8.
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
        if (count.ofSky()) {
            return level.dimensionType().hasSkyLight() ? new ErrandReport(State.VALUE, Math.min(Judgement.YES, sky(level, count.what().sign(), pos) * times))
                    : ErrandReport.of(State.NO_SKY);
        }
        Sign who = count.what().sign();
        int there = count.place() == Sign.HERE ? living(level, who, pos.getCenter(), NEAR)
                : counted.computeIfAbsent(who, any -> living(level, who, area.center().getCenter(), area.reach()));
        return new ErrandReport(State.VALUE, Judgement.value((long) there * times, goal(count)));
    }

    /** Creatures are no players: those are only here by their own signature. */
    private int living(ServerLevel level, Sign who, Vec3 center, double reach) {
        if (who == Sign.ROLL) {
            return (int) level.players().stream().filter(player -> !player.isInvisible() && near(player, center, reach) && signed(level, player.getUUID())).count();
        }
        return level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, reach * 2.0D, reach * 2.0D, reach * 2.0D),
                creature -> near(creature, center, reach) && (who == Sign.FOES ? creature instanceof Monster : !(creature instanceof Player))).size();
    }

    private static boolean near(LivingEntity being, Vec3 center, double reach) {
        return being.isAlive() && !being.isSpectator() && being.position().distanceTo(center) <= reach;
    }

    private static int sky(ServerLevel level, Sign what, BlockPos pos) {
        // An Anchor is a whole block, and the light is over it.
        BlockPos open = level.getBlockState(pos).is(ModBlocks.RUNE_ANCHOR.get()) ? pos.above() : pos;
        return switch (what) {
            case LIGHT -> light(level.getBrightness(LightLayer.SKY, open) - level.getSkyDarken());
            case NIGHT -> night(level.getDayTime());
            default -> !rainsAt(level, pos) ? 0
                    : level.isThundering() ? Judgement.YES : RAIN;
        };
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
