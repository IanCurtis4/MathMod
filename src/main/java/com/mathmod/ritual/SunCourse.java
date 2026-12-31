package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.acquisition.MathModServerConfig;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.great.Roll;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.CirclePrice;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramExecutor;
import com.mathmod.tables.Ranges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The sun on its way to an hour that somebody chose. The day only goes faster until then, and always forward. Plants, furnaces
 * and Gnomons follow another clock, so they win nothing. It is saved, or a world closed on the way would keep the fast day.
 */
@EventBusSubscriber(modid = MathMod.MOD_ID)
public final class SunCourse extends SavedData {
    private static final String KEY = Ritual.SUN.key();
    private static final String FILE = MathMod.MOD_ID + "_sun";
    private static final String FROM_TAG = "from";
    private static final String TO_TAG = "to";
    private static final String BEFORE_TAG = "before";
    private static final int DAY = 24000;
    private static final int EIGHTH = DAY / SunLine.TURN;

    /** The times of the day between which it runs, as the game counts them since the world began. Without a way both are the same. */
    private long from;
    private long to;
    /** How fast the day went before. Negative for the pace of the game itself. */
    private float before;

    static SunCourse of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(SunCourse::new, SunCourse::load), FILE);
    }

    public static boolean runs(MinecraftServer server) {
        return of(server).runs();
    }

    private boolean runs() {
        return to > from;
    }

    /** Those who live under a sun that moves. All of them share one, and the others would not see it. */
    static List<ServerPlayer> people(MinecraftServer server) {
        return server.getPlayerList().getPlayers().stream().filter(player -> !player.isSpectator() && EratosthenesGnomon.sunMoves(player.serverLevel())).toList();
    }

    /** How many agree, and how many have to. */
    private record Accord(int agree, int needed) {
        private boolean reached() {
            return agree >= needed;
        }
    }

    /** @param toucher agrees by touching the Anchor */
    private static Accord accord(ServerLevel level, BlockPos anchor, ServerPlayer toucher) {
        List<ServerPlayer> people = people(level.getServer());
        List<Roll> rolls = AutomaticMagic.rolls(level, anchor);
        int agree = (int) people.stream().filter(person -> person == toucher || rolls.stream().anyMatch(roll -> roll.has(person.getUUID()))).count();
        return new Accord(agree, MathModServerConfig.hourOfDayNeeds().needed(people.size(), level.getGameRules().getInt(GameRules.RULE_PLAYERS_SLEEPING_PERCENTAGE)));
    }

    /** Sends the sun on its way. A refusal costs nothing. */
    public static ProgramExecutionResult touch(ServerLevel level, BlockPos anchor, SunHour hour, RitualAltar altar, @Nullable ServerPlayer toucher) {
        if (!altar.complete()) {
            return failure("incomplete");
        }
        Optional<ProgramExecutionResult> refusal = ProgramExecutor.refusal(hour.reading(), level).or(() -> still(level, hour));
        if (refusal.isPresent()) {
            return refusal.get();
        }
        if (AutomaticMagic.is(toucher)) {
            return failure("in_person");
        }
        Accord accord = accord(level, anchor, toucher);
        if (!accord.reached()) {
            return failure("accord", accord.agree(), accord.needed());
        }
        ProgramExecutionResult result = toucher.getAbilities().instabuild ? ProgramExecutionResult.success(KEY + "leaves") : CirclePayment.dig(level, anchor, price(level, hour));
        if (result.success() && CirclePayment.draw(level, hour.reading()).isEmpty()) {
            return CirclePayment.missed(hour.reading(), result);
        }
        if (result.success()) {
            of(level.getServer()).start(level, hour);
            level.playSound(null, anchor, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.0F, 0.8F);
            Component news = Component.translatable(KEY + "news", toucher.getDisplayName(), name(hour));
            people(level.getServer()).forEach(person -> person.sendSystemMessage(news));
        }
        return result;
    }

    /** Why the sun would not go there now, whoever asks. */
    private static Optional<ProgramExecutionResult> still(ServerLevel level, SunHour hour) {
        return !EratosthenesGnomon.sunMoves(level) ? Optional.of(failure("no_sun"))
                : !level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT) ? Optional.of(failure("stopped"))
                : runs(level.getServer()) ? Optional.of(failure("runs"))
                : hour.here(turn(level, level.getDayTime())) ? Optional.of(failure("here", name(hour))) : Optional.empty();
    }

    /** One line for each eighth of a turn that it has to go from where it stands now. */
    public static CirclePrice price(ServerLevel level, SunHour hour) {
        return CirclePayment.price(hour.reading(), whole -> whole.times(EratosthenesGnomon.sunMoves(level) ? hour.eighths(turn(level, level.getDayTime())) : 1));
    }

    /** What a player reads who inspects the Anchor. */
    public static List<Component> describe(ServerPlayer player, RuneAnchorBlockEntity anchor, SunHour hour) {
        ServerLevel level = player.serverLevel();
        Optional<RitualAltar> standing = anchor.altar(level);
        if (standing.isEmpty()) {
            return List.of(Component.translatable(KEY + "needs_gnomon"));
        }
        List<Component> lines = new ArrayList<>();
        if (!standing.get().complete()) {
            lines.add(Component.translatable(KEY + "not_ready"));
        }
        Optional<ProgramExecutionResult> still = still(level, hour);
        if (still.isPresent()) {
            lines.add(Component.translatable(still.get().messageKey(), still.get().messageArguments().toArray()));
            return lines;
        }
        Accord accord = accord(level, anchor.getBlockPos(), player);
        lines.add(Component.translatable(KEY + (accord.reached() ? "agreed" : "accord"), accord.agree(), accord.needed()));
        return lines;
    }

    private void start(ServerLevel level, SunHour hour) {
        ServerLevel world = level.getServer().overworld();
        double now = turn(level, world.getDayTime());
        double way = hour.way(now);
        long day = world.getDayTime();
        // The sun of the game does not go evenly, so the hour is looked for.
        long goal = day + 1;
        while (goal < day + DAY && ahead(now, turn(level, goal)) < way) {
            goal++;
        }
        from = day;
        to = goal;
        before = world.getDayTimePerTick();
        world.setDayTimePerTick(pace());
        setDirty();
    }

    private static double ahead(double from, double to) {
        return to - from - Math.floor(to - from);
    }

    private static float pace() {
        return EIGHTH / (20.0F * Ranges.SUN_SECONDS.count());
    }

    private static double turn(ServerLevel level, long day) {
        return Sunlight.turn(level.dimensionType().timeOfDay(day));
    }

    @SubscribeEvent
    static void tick(ServerTickEvent.Post event) {
        of(event.getServer()).tick(event.getServer().overworld());
    }

    private void tick(ServerLevel world) {
        if (!runs()) {
            return;
        }
        long day = world.getDayTime();
        // Whoever slept, or set the time, has chosen another hour.
        boolean ours = day >= from && day < to && world.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT);
        if (ours && day + world.getDayTimePerTick() < to) {
            return;
        }
        if (ours) {
            world.setDayTime(to);
        }
        from = to;
        world.setDayTimePerTick(before);
        setDirty();
    }

    private static Component name(SunHour hour) {
        return Component.translatable("block.mathmod.rune_anchor.circle.hour." + hour.hour());
    }

    private static ProgramExecutionResult failure(String message, Object... arguments) {
        return new ProgramExecutionResult(false, KEY + message, List.of(arguments), Map.of(), Map.of());
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong(FROM_TAG, from);
        tag.putLong(TO_TAG, to);
        tag.putFloat(BEFORE_TAG, before);
        return tag;
    }

    static SunCourse load(CompoundTag tag, HolderLookup.Provider registries) {
        SunCourse course = new SunCourse();
        course.from = tag.getLong(FROM_TAG);
        course.to = tag.getLong(TO_TAG);
        course.before = tag.getFloat(BEFORE_TAG);
        return course;
    }
}
