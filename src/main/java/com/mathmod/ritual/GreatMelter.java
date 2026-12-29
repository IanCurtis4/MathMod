package com.mathmod.ritual;

import com.mathmod.alloy.AlloyContent;
import com.mathmod.alloy.AlloyWords;
import com.mathmod.alloy.Mixture;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Spot;
import com.mathmod.errand.Burner;
import com.mathmod.errand.Carrier;
import com.mathmod.errand.ErrandReport.Mood;
import com.mathmod.errand.ItemStock;
import com.mathmod.errand.ItemStore;
import com.mathmod.errand.NetworkWords;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatReading;
import com.mathmod.great.GreatVerb;
import com.mathmod.great.GreatWords;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.scene.Gauge;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import com.mathmod.tables.RitualSwitch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The crucible: a great hexagon that melts what a disc says into an alloy. It takes the materials of one filling, pays heat and
 * order for eight ingots after eight, and pours all of them at the end. When one of the two is missing for too long the filling
 * gets cold, and the materials go back. What it took is always either in it or in the store.
 */
public final class GreatMelter {
    private static final String KEY = MeltPlan.KEY;
    private static final int SIGNALS = 15;
    private static final String LIT_TAG = "lit";
    private static final String FILLING_TAG = "filling";
    private static final String ALLOY_TAG = "alloy";
    private static final String HELD_TAG = "held";
    private static final String EIGHTS_TAG = "eights";
    private static final String DONE_TAG = "done";
    private static final String SECONDS_TAG = "seconds";
    private static final String WAITED_TAG = "waited";

    /** Why nothing goes on. The names are in its texts. */
    enum State { MELTS, POURS, RESTS, ENOUGH, NO_MATERIAL, NO_HEAT, NO_ORDER, NO_ROOM, SLEEPS }

    private boolean lit;
    /** One ingot of what is in it, or empty. */
    private ItemStack alloy = ItemStack.EMPTY;
    /** The materials in it, or the ingots that found no room. */
    private List<ItemStack> held = new ArrayList<>();
    private int eights;
    private int done;
    private int seconds;
    private int waited;

    // Not saved, because it is found again.
    private State state = State.SLEEPS;
    @Nullable
    private Mark missing;
    private int told;

    public boolean lit() {
        return lit;
    }

    public boolean shines() {
        return lit && RitualSwitch.MELTING.on() && state == State.MELTS;
    }

    private boolean full() {
        return !alloy.isEmpty();
    }

    public ProgramExecutionResult touch(ServerLevel level, RuneAnchorBlockEntity middle) {
        BlockPos pos = middle.getBlockPos();
        if (lit) {
            boolean cold = full() && done < eights;
            stop(level, middle);
            return ProgramExecutionResult.success(KEY + (cold ? "stopped_cold" : "stopped"));
        }
        MeltPlan.Found found = MeltPlan.read(level, middle);
        if (found.plan() == null) {
            return found.refusal();
        }
        lit = true;
        waited = 0;
        state = State.SLEEPS;
        level.playSound(null, pos, SoundEvents.LAVA_AMBIENT, SoundSource.BLOCKS, 1.0F, 0.8F);
        return ProgramExecutionResult.success(KEY + "lit");
    }

    private void stop(ServerLevel level, RuneAnchorBlockEntity middle) {
        MeltPlan plan = middle.great().isEmpty() ? null : MeltPlan.read(level, middle).plan();
        empty(level, middle.getBlockPos(), plan == null ? ItemStore.EMPTY : plan.store());
        lit = false;
        state = State.SLEEPS;
        level.playSound(null, middle.getBlockPos(), SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.6F, 1.0F);
    }

    /** Gives back everything that is in it, to the store as far as it goes, and else to the floor. */
    private void empty(ServerLevel level, BlockPos pos, ItemStore store) {
        List<IItemHandler> inventories = store.open(level);
        for (ItemStack stack : held) {
            for (int left = stack.getCount(); left > 0; left -= stack.getMaxStackSize()) {
                drop(level, pos, Carrier.put(inventories, stack.copyWithCount(Math.min(left, stack.getMaxStackSize()))));
            }
        }
        held = new ArrayList<>();
        alloy = ItemStack.EMPTY;
        eights = 0;
        done = 0;
        seconds = 0;
        waited = 0;
    }

    private static void drop(ServerLevel level, BlockPos pos, ItemStack stack) {
        if (!stack.isEmpty()) {
            Block.popResource(level, pos.above(), stack);
        }
    }

    /** The figure or the Anchor is gone. */
    public void forget(ServerLevel level, BlockPos pos) {
        empty(level, pos, ItemStore.EMPTY);
        lit = false;
        state = State.SLEEPS;
    }

    /** Once a second. @return true when something changed that has to be saved */
    public boolean beat(ServerLevel level, RuneAnchorBlockEntity middle) {
        boolean save = work(level, middle);
        int signal = signal();
        if (signal != told) {
            told = signal;
            level.updateNeighbourForOutputSignal(middle.getBlockPos(), middle.getBlockState().getBlock());
        }
        return save;
    }

    private boolean work(ServerLevel level, RuneAnchorBlockEntity middle) {
        GreatFigure figure = middle.great().orElse(null);
        BlockPos pos = middle.getBlockPos();
        if (!lit || !RitualSwitch.MELTING.on() || figure == null || !WardPlan.loaded(level, pos, figure)) {
            return false;
        }
        MeltPlan plan = MeltPlan.read(level, middle).plan();
        if (plan == null) {
            // Without the whole figure there is no crucible.
            stop(level, middle);
            return true;
        }
        if (!full()) {
            return fill(level, pos, plan);
        }
        if (done < eights) {
            return melt(level, pos, plan);
        }
        return pour(level, pos, plan);
    }

    private boolean fill(ServerLevel level, BlockPos pos, MeltPlan plan) {
        ItemStack one = ingot(plan.alloy());
        List<IItemHandler> store = plan.store().open(level);
        int fills = plan.fills();
        if (plan.ingots().isPresent()) {
            int lacks = plan.ingots().getAsInt() - Carrier.count(store, stack -> ItemStack.isSameItemSameComponents(stack, one));
            if (lacks <= 0) {
                state = State.ENOUGH;
                return false;
            }
            fills = Math.min(fills, Math.ceilDiv(lacks, Mixture.EIGHTHS));
        }
        if (fills < 1) {
            state = State.RESTS;
            return false;
        }
        ItemStock stock = ItemStock.of(store);
        for (MeltPlan.Need need : plan.needs()) {
            int has = (int) Math.min(Integer.MAX_VALUE, stock.count(need.what()) / need.eighths());
            if (has < 1) {
                missing = need.mark();
                state = State.NO_MATERIAL;
                return false;
            }
            fills = Math.min(fills, has);
        }
        // It would only get cold again.
        if (lacksHeat(level, pos, plan)) {
            state = State.NO_HEAT;
            return false;
        }
        if (plan.payer(level, pos, plan.alloy()).isEmpty()) {
            state = State.NO_ORDER;
            return false;
        }
        for (MeltPlan.Need need : plan.needs()) {
            int left = need.eighths() * fills;
            for (ItemStack kind : stock.kinds().keySet()) {
                if (left > 0 && need.what().test(kind)) {
                    ItemStack taken = Carrier.take(store, kind, left);
                    left -= taken.getCount();
                    if (!taken.isEmpty()) {
                        held.add(taken);
                    }
                }
            }
            if (left > 0) {
                // An inventory showed what it does not give.
                empty(level, pos, plan.store());
                missing = need.mark();
                state = State.NO_MATERIAL;
                return true;
            }
        }
        alloy = one;
        eights = fills;
        state = State.MELTS;
        return true;
    }

    private static boolean lacksHeat(ServerLevel level, BlockPos pos, MeltPlan plan) {
        return !Burner.burn(level, plan.heat(), Prices.MELT_FUEL.count(), Prices.MELT_ENERGY.count(), true, stack -> drop(level, pos, stack));
    }

    private boolean melt(ServerLevel level, BlockPos pos, MeltPlan plan) {
        if (seconds == 0) {
            // The order is asked first, because a Cistern always gives what it has.
            AlloyContent content = alloy.get(ModDataComponents.ALLOY.get());
            Optional<RemainderCisternBlockEntity> payer = plan.payer(level, pos, content);
            boolean hot = payer.isPresent() && Burner.burn(level, plan.heat(), Prices.MELT_FUEL.count(), Prices.MELT_ENERGY.count(), false, stack -> drop(level, pos, stack));
            if (!hot) {
                state = payer.isEmpty() ? State.NO_ORDER : State.NO_HEAT;
                if (++waited >= Ranges.MELT_WAIT.count()) {
                    level.playSound(null, pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.6F, 1.0F);
                    empty(level, pos, plan.store());
                    lit = plan.goal().isPresent();
                }
                return true;
            }
            payer.get().take(MeltPlan.order(content));
            waited = 0;
        }
        state = State.MELTS;
        level.sendParticles(ParticleTypes.LAVA, pos.getX() + 0.5D, pos.getY() + 1.5D, pos.getZ() + 0.5D, 3, 0.4D, 0.4D, 0.4D, 0.0D);
        if (++seconds >= Ranges.MELT_SECONDS.count()) {
            seconds = 0;
            done++;
            if (done >= eights) {
                held = new ArrayList<>(List.of(alloy.copyWithCount(eights * Mixture.EIGHTHS)));
                return pour(level, pos, plan);
            }
        }
        return true;
    }

    private boolean pour(ServerLevel level, BlockPos pos, MeltPlan plan) {
        List<IItemHandler> store = plan.store().open(level);
        int left = held.stream().mapToInt(ItemStack::getCount).sum();
        while (left > 0) {
            int now = Math.min(left, alloy.getMaxStackSize());
            int rest = Carrier.put(store, alloy.copyWithCount(now)).getCount();
            left -= now - rest;
            if (rest > 0) {
                break;
            }
        }
        if (left > 0) {
            state = State.NO_ROOM;
            boolean changed = left != held.stream().mapToInt(ItemStack::getCount).sum();
            held = new ArrayList<>(List.of(alloy.copyWithCount(left)));
            return changed;
        }
        held = new ArrayList<>();
        empty(level, pos, plan.store());
        state = State.POURS;
        lit = plan.goal().isPresent();
        level.playSound(null, pos, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 1.0F, 1.0F);
        return true;
    }

    static ItemStack ingot(AlloyContent content) {
        ItemStack stack = new ItemStack(ModItems.ALLOY_INGOT.get());
        stack.set(ModDataComponents.ALLOY.get(), content);
        return stack;
    }

    // ---- what it shows

    /** From 1 to 15 while there is something in it, for a comparator. */
    public int signal() {
        return !lit || !full() ? 0 : 1 + (SIGNALS - 1) * done / Math.max(1, eights);
    }

    public List<Component> describe(ServerLevel level, RuneAnchorBlockEntity middle) {
        MeltPlan.Found found = MeltPlan.read(level, middle);
        List<Component> lines = new ArrayList<>();
        line().ifPresent(lines::add);
        if (found.plan() == null) {
            lines.add(ProgramMessageComponents.executionResult(found.refusal()));
            return lines;
        }
        MeltPlan plan = found.plan();
        lines.add(Component.translatable(KEY + "makes", AlloyWords.name(plan.alloy()), plan.fills() * Mixture.EIGHTHS));
        if (plan.cistern().isEmpty() && plan.couldBeCrystal()) {
            lines.add(Component.translatable(KEY + "no_cistern"));
        }
        lines.addAll(AlloyWords.sheet(plan.alloy().sheet()));
        lines.addAll(AlloyWords.tool(plan.alloy().sheet()));
        plan.ingots().ifPresent(goal -> lines.add(Component.translatable(KEY + "until", goal)));
        lines.add(Component.translatable(KEY + "price", Prices.MELT_FUEL.count(), Prices.MELT_ENERGY.count(), MeltPlan.order(plan.alloy()), Ranges.MELT_SECONDS.count()));
        lines.add(Component.translatable(KEY + "cools", Ranges.MELT_WAIT.count()));
        return lines;
    }

    /** One line about how it goes, or nothing while it is out. */
    public Optional<Component> line() {
        if (!lit || !RitualSwitch.MELTING.on()) {
            return Optional.empty();
        }
        String key = KEY + "state." + GreatWords.id(state);
        return Optional.of(switch (state) {
            case MELTS -> Component.translatable(key, done * Mixture.EIGHTHS, eights * Mixture.EIGHTHS);
            case NO_MATERIAL -> Component.translatable(key, missing == null ? "" : NetworkWords.matter(missing));
            case NO_HEAT, NO_ORDER -> full() ? Component.translatable(key + ".cools", Math.max(0, Ranges.MELT_WAIT.count() - waited)) : Component.translatable(key);
            default -> Component.translatable(key);
        });
    }

    public Mood mood() {
        return !lit ? Mood.WAITS : switch (state) {
            case MELTS, POURS -> Mood.WORKS;
            case RESTS, ENOUGH, SLEEPS -> Mood.WAITS;
            default -> Mood.STOPPED;
        };
    }

    List<Gauge> gauges(GreatFigure figure, GreatReading reading) {
        if (!lit) {
            return List.of();
        }
        List<Gauge> gauges = new ArrayList<>();
        gauges.add(full() ? Gauge.of(Spot.CENTER, mood(), Gauge.Kind.BUILT, done, eights, done * Mixture.EIGHTHS + "/" + eights * Mixture.EIGHTHS) : Gauge.state(Spot.CENTER, mood()));
        for (GreatReading.Corner corner : reading.corners()) {
            if (corner.question() != null && corner.given().isPresent()) {
                boolean stops = state == State.NO_MATERIAL && corner.question() == GreatVerb.Question.OF_WHAT || state == State.NO_ROOM && corner.question() == GreatVerb.Question.MELTS_INTO
                        || state == State.NO_HEAT && corner.question() == GreatVerb.Question.HEAT || state == State.NO_ORDER && corner.question() == GreatVerb.Question.ORDER;
                gauges.add(Gauge.state(figure.corner(corner.index()), stops ? Mood.STOPPED : mood() == Mood.STOPPED ? Mood.WAITS : mood()));
            }
        }
        return gauges;
    }

    // ---- saving

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(LIT_TAG, lit);
        if (full()) {
            CompoundTag filling = new CompoundTag();
            filling.put(ALLOY_TAG, alloy.save(registries));
            ListTag stacks = new ListTag();
            // A stack on disk holds no more than 99.
            for (ItemStack stack : held) {
                for (int left = stack.getCount(); left > 0; left -= stack.getMaxStackSize()) {
                    stacks.add(stack.copyWithCount(Math.min(left, stack.getMaxStackSize())).save(registries));
                }
            }
            filling.put(HELD_TAG, stacks);
            filling.putInt(EIGHTS_TAG, eights);
            filling.putInt(DONE_TAG, done);
            filling.putInt(SECONDS_TAG, seconds);
            filling.putInt(WAITED_TAG, waited);
            tag.put(FILLING_TAG, filling);
        }
        return tag;
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        lit = tag.getBoolean(LIT_TAG);
        CompoundTag filling = tag.getCompound(FILLING_TAG);
        alloy = ItemStack.parseOptional(registries, filling.getCompound(ALLOY_TAG));
        held = new ArrayList<>();
        filling.getList(HELD_TAG, Tag.TAG_COMPOUND).forEach(stack -> held.add(ItemStack.parseOptional(registries, (CompoundTag) stack)));
        eights = filling.getInt(EIGHTS_TAG);
        done = filling.getInt(DONE_TAG);
        seconds = filling.getInt(SECONDS_TAG);
        waited = filling.getInt(WAITED_TAG);
    }
}
