package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Sign;
import com.mathmod.path.PathKind;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramExecutor;
import com.mathmod.tables.Prices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The paths of one dimension. They are kept beside the world and not in their Anchors, so that a far stretch works for whoever
 * walks there while its Anchor is not loaded. Nothing is loaded for them.
 */
@EventBusSubscriber(modid = MathMod.MOD_ID)
public final class PathBook extends SavedData {
    private static final String DATA_ID = "mathmod_paths";
    private static final String PATHS_TAG = "paths";
    static final String KEY = "path.mathmod.";
    private static final Factory<PathBook> FACTORY = new Factory<>(PathBook::new, PathBook::load);

    private final Map<BlockPos, PathRun> runs = new HashMap<>();

    private PathBook() {
    }

    public static PathBook of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, DATA_ID);
    }

    Optional<PathRun> run(BlockPos anchor) {
        return Optional.ofNullable(runs.get(anchor));
    }

    java.util.Collection<PathRun> runs() {
        return runs.values();
    }

    /** True while something goes along a line from here, or could. */
    public boolean has(BlockPos anchor) {
        return runs.containsKey(anchor);
    }

    /** A path that a touch lit. That of an altar burns with it, and is no light of its own. */
    public boolean lit(BlockPos anchor) {
        return run(anchor).filter(run -> run.kind() == PathKind.PUSH && run.lit()).isPresent();
    }

    public boolean shines(BlockPos anchor) {
        return run(anchor).filter(run -> run.kind() == PathKind.PUSH && run.shines()).isPresent();
    }

    /** The line that a network or a count calls <em>here</em>, for the drawing around this Anchor. */
    public static Optional<PathRun> here(ServerLevel level, BlockPos anchor) {
        Optional<PathRun> found = of(level).run(anchor).filter(run -> run.kind() == PathKind.PLACE);
        found.ifPresent(run -> run.look(level));
        return found;
    }

    /** True for a circle that counts creatures, or how fast they are. Where they are in the mean is one place, and not a line. */
    public static boolean counts(CircleReading circle) {
        return circle.found() && circle.from() == 0.0D && !circle.phrases().isEmpty() && circle.phrases().stream().allMatch(phrase -> phrase.kind() == Phrase.Kind.MEASURE && phrase.becomes() != Sign.FLAG
                && (phrase.who() == Sign.CREATURES || phrase.who() == Sign.FOES) && (phrase.measure() == Sign.COUNT || phrase.measure() == Sign.SPEED));
    }

    /** The line along which the circle of this Anchor counts, as it is drawn at this moment. */
    public static Optional<PathRun> counted(ServerLevel level, @Nullable BlockPos anchor) {
        if (anchor == null || !(level.getBlockEntity(anchor) instanceof RuneAnchorBlockEntity here) || !counts(here.circle()) || here.pathKind(level).filter(PathKind.PLACE::equals).isEmpty()) {
            return Optional.empty();
        }
        of(level).follow(level, here);
        return here(level, anchor);
    }

    /** Keeps what the Anchor says now. @return true when the path here went out by that */
    public boolean follow(ServerLevel level, RuneAnchorBlockEntity anchor) {
        BlockPos pos = anchor.getBlockPos();
        PathRun run = runs.get(pos);
        if (run == null) {
            if (anchor.pathKind(level).isEmpty()) {
                return false;
            }
            run = new PathRun(pos);
            runs.put(run.anchor(), run);
        }
        if (anchor.pathKind(level).isEmpty()) {
            return forget(level, pos);
        }
        if (run.follow(level, anchor)) {
            setDirty();
        }
        return false;
    }

    /** @return true when it was lit */
    public boolean forget(ServerLevel level, BlockPos anchor) {
        PathRun run = runs.remove(anchor);
        if (run == null) {
            return false;
        }
        setDirty();
        if (run.lit() && run.kind() == PathKind.PUSH) {
            level.playSound(null, anchor, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.7F, 1.4F);
        }
        return run.lit();
    }

    /** Starts it or puts it out. A refusal costs nothing, and what is paid stays. */
    public ProgramExecutionResult touch(ServerLevel level, RuneAnchorBlockEntity anchor, @Nullable ServerPlayer toucher) {
        BlockPos pos = anchor.getBlockPos();
        follow(level, anchor);
        PathRun run = runs.get(pos);
        if (run.lit()) {
            run.putOut();
            setDirty();
            level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.7F, 1.4F);
            return ProgramExecutionResult.success(KEY + "put_out");
        }
        Optional<ProgramExecutionResult> refusal = ProgramExecutor.refusal(anchor.now(level).orElseThrow(), level);
        if (refusal.isPresent()) {
            return refusal.get();
        }
        run.find(level);
        PathRun.Stretch first = run.root().orElseThrow();
        if (first.line() == null || first.line().steps().size() < 2) {
            return ProgramExecutionResult.failure(KEY + "too_weak");
        }
        Optional<BlockPos> fork = run.fork();
        if (fork.isPresent()) {
            return ProgramExecutionResult.failure(KEY + "fork", PathWords.place(fork.get()));
        }
        boolean creative = toucher != null && toucher.getAbilities().instabuild;
        if (!creative && first.paid() <= 0.0D) {
            ProgramExecutionResult payment = CirclePayment.light(level, pos, run.price(first));
            if (!payment.success()) {
                return payment;
            }
            run.pay(Prices.MOVED_SECONDS.count());
        }
        run.light(creative);
        setDirty();
        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.7F, 1.4F);
        return new ProgramExecutionResult(true, KEY + "lit", List.of(run.stretches().size(), Prices.MOVED_SECONDS.count()), Map.of(), Map.of());
    }

    /** Some chalk, or what a node is made of, was put or taken away here. */
    public static void changed(ServerLevel level, BlockPos pos) {
        PathBook book = of(level);
        book.runs.values().forEach(run -> run.changed(pos));
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            PathBook book = of(level);
            long time = level.getGameTime();
            boolean saves = false;
            for (PathRun run : List.copyOf(book.runs.values())) {
                saves |= run.tick(level, time);
            }
            if (saves) {
                book.setDirty();
            }
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        runs.values().stream().filter(run -> run.signs() != null && run.kind() != PathKind.PLACE).forEach(run -> list.add(run.save()));
        tag.put(PATHS_TAG, list);
        return tag;
    }

    private static PathBook load(CompoundTag tag, HolderLookup.Provider registries) {
        PathBook book = new PathBook();
        for (Tag any : tag.getList(PATHS_TAG, Tag.TAG_COMPOUND)) {
            PathRun run = PathRun.load((CompoundTag) any);
            if (run != null) {
                book.runs.put(run.anchor(), run);
            }
        }
        return book;
    }
}
