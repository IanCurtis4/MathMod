package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieces;
import com.mathmod.dimension.StretchedPlaces;
import com.mathmod.drawing.Sign;
import com.mathmod.errand.BlockWork;
import com.mathmod.pace.Paces;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.solid.Shoal;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import com.mathmod.tables.RitualSwitch;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;

/** A {@link Shoal} at work: whatever it takes along the fourth axis lives through fewer ticks. */
public final class SlowPlace {
    public static final String KEY = "ritual.mathmod.shoal.";
    /** Things that keep their own time everywhere. Nobody who plays is ever slowed, and nothing that carries them. */
    public static final TagKey<EntityType<?>> KEEPS = TagKey.create(Registries.ENTITY_TYPE, MathMod.id("keeps_its_time"));
    public static final TagKey<Block> BLOCKS_KEEP = TagKey.create(Registries.BLOCK, MathMod.id("keeps_its_time"));
    private static final int MINUTE = 1200;
    /** A price is for so many minutes. */
    private static final int PRICED_MINUTES = 20;
    private static final int LOOK_TICKS = 20;
    /** Of the fifty that a tick may take. A server that is this busy has no time to give or to take. */
    private static final double BUSY_NANOS = 45.0E6D;
    private static final String ON_TAG = "on";
    private static final String LEFT_TAG = "left";
    private static final String ENDS_TAG = "ends";

    private boolean on;
    /** A part of one Remainder that is paid already. */
    private double left;
    /** Ticks until it ends by itself, or 0 for never. */
    private int ends;

    // Not saved.
    private int dots = -1;
    /** Machines that could work, as it saw them last. */
    private List<BlockEntity> machines = List.of();
    /** From where it is told who is near enough to stay, or {@code null} when nobody knows that point. */
    @Nullable
    private BlockPos middle;
    /** Whose turn it is to get a tick. */
    private int next;
    private final Paces.Given given = new Paces.Given();
    private int taken;
    private int kept;
    private double hurry = 1.0D;
    private long poorUntil;
    private boolean poor;

    public boolean on() {
        return on;
    }

    public boolean shines() {
        return on && !poor && RitualSwitch.SHOAL.on();
    }

    private static ProgramExecutionResult no(String key, Object... arguments) {
        return ProgramExecutionResult.failure(KEY + key, arguments);
    }

    public static Component problem(Shoal.Problem problem) {
        return Component.translatable(KEY + "problem." + problem.name().toLowerCase(Locale.ROOT));
    }

    /** Starts it, or ends it. */
    public ProgramExecutionResult touch(ServerLevel level, RuneAnchorBlockEntity anchor) {
        BlockPos pos = anchor.getBlockPos();
        if (on) {
            on = false;
            StretchedPlaces.forget(level, pos);
            level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.8F, 0.7F);
            return ProgramExecutionResult.success(KEY + "ended");
        }
        Shoal said = anchor.shoal().orElse(null);
        if (said == null) {
            return no("problem." + anchor.shoalProblem().orElse(Shoal.Problem.NO_WAY).name().toLowerCase(Locale.ROOT));
        }
        if (!Carriage.precious(level, anchor)) {
            return no("precious");
        }
        if (left <= 0.0D && !pay(level, pos)) {
            return no("cistern_empty");
        }
        on = true;
        poor = false;
        ends = said.time() * MINUTE;
        dots = speed(level, pos, said);
        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8F, 0.6F);
        return ProgramExecutionResult.success(KEY + "began");
    }

    private boolean pay(ServerLevel level, BlockPos pos) {
        if (!Passage.pay(level, pos, 1)) {
            return false;
        }
        left += 1.0D;
        return true;
    }

    /** As it is written, or as its node counts. */
    private static int speed(ServerLevel level, BlockPos pos, Shoal said) {
        if (said.heard() == null) {
            return said.dots();
        }
        OptionalInt count = NodeSense.count(level, pos, SolidPieces.place(pos, said.heard()), said.said());
        return Math.clamp(count.orElse(0), 0, Shoal.FASTEST);
    }

    /** After everything in the world had its tick, so it is about the next one. @return true when something has to be saved */
    public boolean tick(ServerLevel level, RuneAnchorBlockEntity anchor) {
        if (!on) {
            return false;
        }
        Shoal said = anchor.shoal().orElse(null);
        if (said == null) {
            on = false;
            return true;
        }
        long now = level.getGameTime();
        BlockPos pos = anchor.getBlockPos();
        if (dots < 0 || Math.floorMod(now + pos.hashCode(), (long) LOOK_TICKS) == 0) {
            dots = speed(level, pos, said);
            machines = said.who() == Sign.WORKING ? machines(level, pos) : List.of();
            middle = said.stays() == null || said.stays().point().isEmpty() ? pos : Carriage.point(level, pos, said.stays().point()).orElse(null);
        }
        taken = 0;
        kept = 0;
        hurry = 1.0D;
        if (!RitualSwitch.SHOAL.on() || level.getServer().getAverageTickTimeNanos() > BUSY_NANOS || now < poorUntil) {
            return false;
        }
        if (ends > 0 && --ends == 0) {
            on = false;
            level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.8F, 0.7F);
            return true;
        }
        boolean place = said.who() == Sign.PLACE;
        List<?> stay = place || dots == 0 || said.stays() == null || middle == null ? List.of() : stay(level, pos, said.stays(), said.who());
        int most = (said.who() == Sign.WORKING ? Ranges.SHOAL_MACHINES : Ranges.SHOAL_THINGS).count();
        // A place is one thing, whoever is in it.
        List<?> inside = dots == 0 ? List.of() : place ? List.of(pos) : all(level, pos, said.who()).stream().filter(thing -> !stay.contains(thing)).limit(most).toList();
        double speed = said.speed(dots);
        double price = inside.size() * Shoal.energy(speed) * Prices.SHOAL_THING.now() / (PRICED_MINUTES * MINUTE);
        boolean paid = false;
        if (price > left) {
            paid = pay(level, pos);
            poor = !paid;
            if (poor) {
                poorUntil = now + LOOK_TICKS;
                return false;
            }
        }
        poor = false;
        left -= price;
        taken = inside.size();
        if (place) {
            if (taken > 0) {
                StretchedPlaces.tell(level, pos, Ranges.SHOAL_REACH.now(), stretch(said, dots));
            }
            return paid;
        }
        inside.forEach(thing -> Paces.push(level, thing, speed, said.stays() == null ? null : given));
        kept = stay.size();
        hand(level, stay, taken * (1.0D - Shoal.pace(speed)));
        return paid;
    }

    /** Who stays is the nearest to the middle. One that another shoal takes along travels, whatever this one says. */
    private List<?> stay(ServerLevel level, BlockPos pos, Shoal.Stays stays, Sign travel) {
        Vec3 from = middle.getCenter();
        return all(level, pos, stays.who()).stream().filter(thing -> Paces.of(level, thing) >= 1.0D || taken(thing))
                .filter(thing -> stays.who() == travel || !(thing instanceof Entity entity) || goes(entity, Sign.FOES) == (stays.who() == Sign.FOES))
                .sorted(Comparator.comparingDouble(thing -> at(thing).distanceToSqr(from))).limit(stays.many()).toList();
    }

    /** True for one that this shoal took along itself, which can stay as soon as it is the nearest. */
    private boolean taken(Object thing) {
        return Paces.gives(thing, given);
    }

    private static Vec3 at(Object thing) {
        return thing instanceof Entity entity ? entity.position() : ((BlockEntity) thing).getBlockPos().getCenter();
    }

    /** Hands on the ticks that the travellers lost, one after the other. */
    private void hand(ServerLevel level, List<?> stay, double rate) {
        if (stay.isEmpty()) {
            given.keep(0);
            return;
        }
        hurry = Math.min(Ranges.SHOAL_FASTEST.now(), 1.0D + rate / stay.size());
        stay.forEach(thing -> Paces.keep(level, thing, hurry));
        int refused = 0;
        while (given.ticks() > 0 && refused < stay.size()) {
            Object thing = stay.get(Math.floorMod(next++, stay.size()));
            boolean there = thing instanceof Entity entity ? !entity.isRemoved() : works(level, (BlockEntity) thing);
            if (there && Paces.hurry(level, thing)) {
                given.take();
                refused = 0;
            } else {
                refused++;
            }
        }
        // What nobody can take now waits for a moment, and the rest is lost.
        given.keep(Ranges.SHOAL_EXTRA.count());
    }

    /** All that it could take along or keep, the nearest ones first. */
    private List<?> all(ServerLevel level, BlockPos pos, Sign who) {
        return who == Sign.WORKING ? machines.stream().filter(block -> works(level, block)).toList() : inside(level, pos, who);
    }

    /** The nearest ones first. */
    private static List<Entity> inside(ServerLevel level, BlockPos pos, Sign who) {
        Vec3 middle = pos.getCenter();
        double reach = Ranges.SHOAL_REACH.now();
        List<Entity> found = new ArrayList<>(level.getEntities((Entity) null, new AABB(pos).inflate(reach),
                entity -> goes(entity, who) && entity.position().distanceToSqr(middle) <= reach * reach));
        found.sort(Comparator.comparingDouble(entity -> entity.position().distanceToSqr(middle)));
        return found;
    }

    /** The nearest ones first. Only those that show that they work go along: the others have no time to lose, and pay nothing. */
    private static List<BlockEntity> machines(ServerLevel level, BlockPos pos) {
        double reach = Ranges.SHOAL_REACH.now();
        int far = (int) Math.ceil(reach);
        List<BlockEntity> found = new ArrayList<>();
        ChunkPos.rangeClosed(new ChunkPos(pos.offset(-far, 0, -far)), new ChunkPos(pos.offset(far, 0, far))).forEach(at -> {
            LevelChunk chunk = level.getChunkSource().getChunkNow(at.x, at.z);
            if (chunk != null) {
                chunk.getBlockEntities().values().stream().filter(block -> block.getBlockPos().distSqr(pos) <= reach * reach && ticks(level, block)).forEach(found::add);
            }
        });
        found.sort(Comparator.comparingDouble(block -> block.getBlockPos().distSqr(pos)));
        return found;
    }

    private static boolean works(ServerLevel level, BlockEntity block) {
        return !block.isRemoved() && BlockWork.works(level, block.getBlockPos()).orElse(0) > 0;
    }

    /** Blocks of this mod keep their time. Otherwise a Gnomon could pay for the shoal that hurries it. */
    private static boolean ticks(ServerLevel level, BlockEntity block) {
        BlockState state = block.getBlockState();
        return !block.isRemoved() && !state.is(BLOCKS_KEEP) && !BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals(MathMod.MOD_ID)
                && state.getTicker(level, block.getType()) != null;
    }

    private static boolean goes(Entity entity, Sign who) {
        if (entity instanceof Player || entity.isPassenger() || entity.hasPassenger(rider -> rider instanceof Player) || entity.getType().is(KEEPS)) {
            return false;
        }
        if (who == Sign.FOES) {
            return entity instanceof Monster || entity instanceof Projectile shot && shot.getOwner() instanceof Monster;
        }
        return entity instanceof LivingEntity || entity instanceof Projectile || entity instanceof ItemEntity;
    }

    /** What it does, how it is and what it costs, for a player who inspects it. */
    public List<Component> describe(RuneAnchorBlockEntity anchor) {
        Shoal said = anchor.shoal().orElse(null);
        if (said == null) {
            return anchor.shoalProblem().map(problem -> List.of(problem(problem))).orElse(List.of());
        }
        List<Component> lines = new ArrayList<>();
        lines.add(line(said));
        if (said.stays() != null && said.who() != Sign.PLACE) {
            Component who = who(said.stays().who());
            lines.add(said.stays().point().isEmpty() ? Component.translatable(KEY + "stays", said.stays().many(), who) : Component.translatable(KEY + "stays_at", said.stays().many(), who, said.stays().point()));
            if (on && middle == null) {
                lines.add(Component.translatable(KEY + "no_point", said.stays().point()));
            }
        }
        int now = said.heard() == null ? said.dots() : Math.max(0, dots);
        if (said.heard() != null && on) {
            lines.add(said.who() == Sign.PLACE ? line(said, now) : Component.translatable(KEY + "counts", now, percent(said.speed(now))));
        }
        lines.add(Component.translatable(KEY + "price", number(Shoal.energy(said.speed(said.heard() == null ? now : Shoal.FASTEST)) * Prices.SHOAL_THING.now()), PRICED_MINUTES));
        if (on) {
            lines.add(poor ? Component.translatable(KEY + "poor") : said.who() == Sign.PLACE ? Component.translatable(KEY + "place_on", Math.round(Ranges.SHOAL_REACH.now())) : Component.translatable(KEY + "takes", taken, (said.who() == Sign.WORKING ? Ranges.SHOAL_MACHINES : Ranges.SHOAL_THINGS).count()));
            if (said.stays() != null && !poor && said.who() != Sign.PLACE) {
                lines.add(Component.translatable(KEY + "stays_now", kept, number(hurry)));
            }
            if (ends > 0) {
                lines.add(Component.translatable(KEY + "ends", Math.ceilDiv(ends, MINUTE)));
            }
        }
        return lines;
    }

    /** Never more than what a whole dimension could say. */
    private static double stretch(Shoal said, int dots) {
        return Math.clamp(said.stretch(said.speed(dots)), Ranges.SHOAL_SLOWEST.now(), 1.0D / Ranges.SHOAL_SLOWEST.now());
    }

    private static Component line(Shoal said, int dots) {
        double times = stretch(said, dots);
        return Component.translatable(KEY + "place", hundredths(1.0D / times), hundredths(times));
    }

    private static Component hundredths(double value) {
        return com.mathmod.program.ProgramMessageComponents.number(Math.round(value * 100.0D) / 100.0D);
    }

    public static Component line(Shoal said) {
        if (said.who() == Sign.PLACE) {
            return said.heard() != null ? Component.translatable(KEY + "place_counts") : line(said, said.dots());
        }
        Component who = who(said.who());
        return said.heard() != null ? Component.translatable(KEY + "line_counts", who) : Component.translatable(KEY + "line", who, com.mathmod.program.ProgramMessageComponents.number(said.speed(said.dots()) * Shoal.LIGHT), percent(said.speed(said.dots())));
    }

    private static Component who(Sign who) {
        return Component.translatable(who == Sign.WORKING ? KEY + "machines" : who.translationKey());
    }

    private static long percent(double speed) {
        return Math.round(100.0D * Math.max(Ranges.SHOAL_SLOWEST.now(), Shoal.pace(speed)));
    }

    private static Component number(double value) {
        return com.mathmod.program.ProgramMessageComponents.number(Math.round(value * 10.0D) / 10.0D);
    }

    public Optional<CompoundTag> save() {
        if (!on && left <= 0.0D) {
            return Optional.empty();
        }
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(ON_TAG, on);
        tag.putDouble(LEFT_TAG, left);
        tag.putInt(ENDS_TAG, ends);
        return Optional.of(tag);
    }

    public void load(CompoundTag tag) {
        on = tag.getBoolean(ON_TAG);
        left = Math.clamp(tag.getDouble(LEFT_TAG), 0.0D, 2.0D);
        ends = Math.max(0, tag.getInt(ENDS_TAG));
    }
}
