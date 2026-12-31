package com.mathmod.ritual;

import java.util.SplittableRandom;
import com.mathmod.drawing.Luck;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RemainderSettings;
import com.mathmod.block.RitualSheetBlockEntity;
import com.mathmod.block.RuneAnchorBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.WitnessPressBlock;
import com.mathmod.dimension.DimensionConstantsServices;
import com.mathmod.drawing.ChamberDrawing;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.NetworkReading;
import com.mathmod.drawing.Spot;
import com.mathmod.errand.Beads;
import com.mathmod.errand.BlockPlaces;
import com.mathmod.errand.BlockWork;
import com.mathmod.errand.ErrandPost;
import com.mathmod.errand.ErrandReport;
import com.mathmod.errand.ErrandReport.Mood;
import com.mathmod.errand.ErrandReport.State;
import com.mathmod.errand.HeightEngine;
import com.mathmod.errand.ItemPlace;
import com.mathmod.errand.ItemStore;
import com.mathmod.errand.LogicPost;
import com.mathmod.errand.MatterEngine;
import com.mathmod.errand.NetworkValues;
import com.mathmod.errand.NetworkWords;
import com.mathmod.errand.PostId;
import com.mathmod.errand.Purse;
import com.mathmod.errand.RedstoneSpeaker;
import com.mathmod.great.GreatShell;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatReading;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.ritual.Survey.Corner;
import com.mathmod.scene.Gauge;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import com.mathmod.tables.RitualSwitch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * What an Anchor remembers about the network that it is the center of. The altar is one of Correspondence, and its square
 * says "anything, network". While it is lit, every drawing and every sheet about matter in its area does its errand once
 * a beat, and pays with Remainder for what it carries.
 */
public final class NetworkCenter {
    /** Ticks between two beats. The errands are spread over them. */
    public static final int BEAT = CorrespondenceRitual.BEAT;
    /** Beats between two looks at the altar and at what stands in the area. */
    private static final int LOOK_BEATS = 5;
    /** The most that players can ask of one errand. */
    public static final int MOST_ORDERED = 999;
    private static final Errand.Result SIGNAL = new Errand.Result.Signal();
    private static final Errand.Result NOTE = new Errand.Result.Note();
    private static final Errand.Result CALL = new Errand.Result.Call();
    private static final String KEY = Ritual.NETWORK.key();
    private static final String LIT_TAG = "lit";
    private static final String FREE_TAG = "free";
    private static final String CREDIT_TAG = "credit";
    private static final String BROKEN_TAG = "broken";
    private static final String OFF_TAG = "off";
    private static final String VALUES_TAG = "values";
    private static final String ORDERS_TAG = "orders";
    private static final String EMBERS_TAG = "embers";
    private static final String MORE_TAG = "more";
    private static final String POS_TAG = "pos";
    private static final String INDEX_TAG = "index";

    private boolean lit;
    /** Lit by a player in creative mode, who never pays. */
    private boolean free;
    /** Items that are paid for and not carried yet. They stay when the center goes out. */
    private int credit;
    /** True when it went out by itself, because something of the altar was taken. */
    private boolean broken;
    /** Errands that a player turned off at a board. */
    private final Set<PostId> off = new HashSet<>();

    /** How many more a player asked an errand to make, even when the network has enough. */
    private final Map<PostId, Integer> orders = new HashMap<>();
    /** What engines burnt and have not given yet. */
    private final Map<PostId, Integer> embers = new HashMap<>();

    // Not saved.
    /** What the corners say when a great figure makes this center, or {@code null} for an altar. */
    @Nullable
    private NexusPlan nexus;
    /** True when a player changed something that has to be saved. */
    private boolean changed;
    private boolean look = true;
    private long beats;
    /** What its own area gives to the store. */
    private ItemStore own = ItemStore.EMPTY;
    /** The areas that {@link #store} was put together from. */
    private List<ItemStore> parts = List.of();
    private ItemStore store = ItemStore.EMPTY;
    /** The other centers of the network, the nearest first. */
    private List<NetworkCenters.Member> others = List.of();
    /** The catalyst of the altar, or {@code null} before the first look. */
    @Nullable
    private String witness;
    /** All that were found, the nearest first. Those after the first {@link Ranges#ERRANDS} do nothing. */
    private List<ErrandPost> posts = List.of();
    /** Open Chambers in its area, also those past the first {@link Ranges#CHAMBERS}. */
    private int open;
    /** What its counts and judgements say. They are saved, because some of them remember. */
    private final NetworkValues values = new NetworkValues();
    /** Where the lists of this network look for living things. {@code null} before the first look around. */
    private Beads.Area lists;
    private final Map<PostId, ErrandReport> reports = new HashMap<>();

    public boolean lit() {
        return lit;
    }

    /** False while it is out, and while the server has turned off what lit it. Its network sleeps then. */
    public boolean works() {
        return lit && (nexus != null ? RitualSwitch.NEXUS : RitualSwitch.NETWORK).on();
    }

    public boolean free() {
        return free;
    }

    /** Items that are paid for and not carried yet. */
    public int credit() {
        return credit;
    }

    /** One that is lit from the start. The light costs nothing. */
    public static CompoundTag burning() {
        CompoundTag tag = new NetworkCenter().save();
        tag.putBoolean(LIT_TAG, true);
        return tag;
    }

    /** True for a drawing that makes its Anchor the center of a network. */
    public static boolean says(NetworkReading reading) {
        return reading.errands().stream().anyMatch(Errand::stores);
    }

    /** Blocks from the center to the end of its area. */
    public static double reach(ServerLevel level, NetworkReading reading) {
        return KeptCircle.reach(reading.until(), DimensionConstantsServices.forLevel(level).rangeScale());
    }

    /** Lights the center, or puts it out. A refusal costs nothing, and neither does the light. */
    public ProgramExecutionResult touch(ServerLevel level, BlockPos anchor, NetworkReading reading, @Nullable RitualAltar altar, @Nullable ServerPlayer toucher) {
        if (lit) {
            goOut(level, anchor, false);
            return ProgramExecutionResult.success(KEY + "put_out");
        }
        if (altar == null) {
            return ProgramExecutionResult.failure(KEY + "no_altar");
        }
        if (!altar.complete()) {
            return ProgramExecutionResult.failure(KEY + "incomplete");
        }
        lit = true;
        free = toucher != null && toucher.getAbilities().instabuild;
        broken = false;
        look = true;
        witness = TriangulationCorner.witness(altar);
        level.playSound(null, anchor, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.0F);
        NetworkCenters.keep(level, anchor, this, reach(level, reading), corner(level, anchor, reading));
        NetworkCenters.lookAgain(level);
        if (toucher != null) {
            CorrespondenceRitual.ring(toucher, anchor, reach(level, reading));
        }
        return ProgramExecutionResult.success(KEY + "lit");
    }

    /** The same for a Nexus, which has a great figure in place of an altar. */
    public ProgramExecutionResult touchNexus(ServerLevel level, RuneAnchorBlockEntity middle, @Nullable ServerPlayer toucher) {
        BlockPos anchor = middle.getBlockPos();
        if (lit) {
            goOut(level, anchor, false);
            return ProgramExecutionResult.success(NexusPlan.KEY + "put_out");
        }
        NexusPlan.Found found = NexusPlan.read(level, middle);
        if (found.refusal() != null) {
            return found.refusal();
        }
        nexus = found.plan();
        lit = true;
        free = toucher != null && toucher.getAbilities().instabuild;
        broken = false;
        look = true;
        level.playSound(null, anchor, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.0F);
        NetworkCenters.keep(level, anchor, this, nexus.reach(), null);
        NetworkCenters.lookAgain(level);
        if (toucher != null) {
            CorrespondenceRitual.ring(toucher, anchor, nexus.reach());
        }
        return new ProgramExecutionResult(true, NexusPlan.KEY + "lit", List.of(Math.round(nexus.reach())), Map.of(), Map.of());
    }

    /** False for what the sieve of a Nexus keeps out of its Chambers. */
    boolean takes(ItemStack stack) {
        return nexus == null || nexus.takes(stack);
    }

    /** The Cistern on the corner of a Nexus, which also pays for its Chambers. */
    Optional<RemainderCisternBlockEntity> payer(ServerLevel level) {
        return Optional.ofNullable(nexus).flatMap(plan -> plan.payer(level));
    }

    private double area(ServerLevel level, NetworkReading reading) {
        return nexus != null ? nexus.reach() : reach(level, reading);
    }

    private void goOut(ServerLevel level, BlockPos anchor, boolean byItself) {
        lit = false;
        free = false;
        broken = byItself;
        own = ItemStore.EMPTY;
        store = ItemStore.EMPTY;
        parts = List.of();
        others = List.of();
        posts = List.of();
        values.forget();
        reports.clear();
        NetworkCenters.drop(level, anchor);
        NetworkCenters.lookAgain(level);
        level.playSound(null, anchor, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    /** The Anchor says something else now. */
    public void forget(ServerLevel level, BlockPos anchor) {
        if (lit) {
            goOut(level, anchor, true);
        }
    }

    /** Something in the area changed, so the next beat looks at all of it. */
    void lookAgain() {
        look = true;
    }

    /** A whole beat at once. */
    public boolean beat(ServerLevel level, BlockPos anchor, NetworkReading reading) {
        boolean changed = false;
        for (int tick = 0; tick < BEAT && lit; tick++) {
            changed |= tick(level, anchor, reading, tick);
        }
        return changed;
    }

    /**
     * One tick of a beat, which does its share of the errands.
     *
     * @param tick from 0 to the last one of a beat
     * @return true when something changed that has to be saved
     */
    public boolean tick(ServerLevel level, BlockPos anchor, NetworkReading reading, int tick) {
        if (!works()) {
            return false;
        }
        if (tick == 0) {
            beats++;
            boolean looks = look || beats % LOOK_BEATS == 0;
            look = false;
            if (looks && !stands(level, anchor)) {
                goOut(level, anchor, true);
                return true;
            }
            // Other witnesses may have moved it to another network, and another arc has another area.
            NetworkCenters.keep(level, anchor, this, area(level, reading), corner(level, anchor, reading));
            if (looks) {
                survey(level, anchor, area(level, reading));
            }
            join(level, anchor, corner(level, anchor, reading));
        }
        if (tick == 0 && RitualAltar.loaded(level, anchor)) {
            think(level);
        }
        int before = credit;
        for (int i = tick; i < Math.min(posts.size(), Ranges.ERRANDS.count()); i += BEAT) {
            ErrandPost post = posts.get(i);
            if (beats % post.period() == 0) {
                run(level, anchor, post);
            }
        }
        boolean save = changed || credit != before;
        changed = false;
        return save;
    }

    /** What the line beside its square says, or {@code null} without one. */
    @Nullable
    Corner corner(ServerLevel level, BlockPos anchor, NetworkReading reading) {
        return reading.sight() == 0 || witness == null ? null : new Corner(anchor.getX(), anchor.getY(), anchor.getZ(),
                SightLine.reach(reading.sight(), DimensionConstantsServices.forLevel(level).rangeScale()), witness);
    }

    /** Centers in triangles have one store and one set of names. Each one still does the errands of its own area. */
    private void join(ServerLevel level, BlockPos anchor, @Nullable Corner corner) {
        others = corner == null ? List.of() : NetworkCenters.joined(level, corner);
        values.join(others.stream().map(other -> other.center().values).toList());
        List<ItemStore> areas = new ArrayList<>(List.of(own));
        others.forEach(other -> areas.add(other.center().own));
        if (!areas.equals(parts)) {
            parts = List.copyOf(areas);
            store = others.isEmpty() ? own
                    : ItemStore.of(level, areas.stream().flatMap(area -> area.places().stream()).filter(place -> level.isLoaded(place.pos())).limit(Ranges.SHARED.count()).toList());
        }
        if (!others.isEmpty()) {
            TriangulationCorner.point(level, anchor, NetworkCenters.neighbors(level, corner));
        }
    }

    /** All the centers of the network, this one first. */
    public List<NetworkCenter> members() {
        List<NetworkCenter> members = new ArrayList<>(List.of(this));
        others.forEach(other -> members.add(other.center()));
        return members;
    }

    /** All counts and judgements of a beat go before its errands, which obey them. */
    private void think(ServerLevel level) {
        Set<PostId> silent = new HashSet<>();
        for (LogicPost post : values.posts()) {
            // What was not known before is no news, or every call would ring when the Center is lit.
            if (post.results().contains(CALL) && values.thought(post.id()) != null && values.thought(post.id()).results().getOrDefault(CALL, 0) == 0) {
                silent.add(post.id());
            }
        }
        changed |= values.beat(level, store, off::contains);
        for (LogicPost post : values.posts()) {
            LogicPost.Thought thought = values.thought(post.id());
            if (!level.isLoaded(post.pos())) {
                continue;
            }
            if (thought != null) {
                reports.put(post.id(), thought.report());
            }
            if (post.results().contains(SIGNAL) && level.getBlockEntity(post.pos()) instanceof RedstoneSpeaker says) {
                says.speak(level, BlockWork.power(values.at(post.pos(), SIGNAL)), ErrandPost.SIGNAL_TICKS);
            }
            if (silent.contains(post.id()) && thought != null && thought.results().getOrDefault(CALL, 0) > 0) {
                NetworkCalls.ring(level, post, lists);
            }
            if (post.sheet() && thought != null && thought.report().state() == State.VALUE && post.results().contains(NOTE)) {
                NetworkWords.write(level, post, store, thought.report().number());
            }
        }
    }

    /** False when lots leave it out of this beat. All errands of one drawing share what comes out, so that it can choose between them. */
    private boolean drawn(ServerLevel level, ErrandPost post) {
        Luck luck = level.getBlockEntity(post.pos()) instanceof RuneAnchorBlockEntity anchor ? anchor.network().luck()
                : level.getBlockEntity(post.pos()) instanceof RitualSheetBlockEntity sheet ? sheet.luck() : Luck.NONE;
        return luck.sure() || luck.drawn(post.index() + 1, new SplittableRandom(level.getSeed() ^ post.pos().asLong() * 31L ^ beats * 0x9E3779B97F4A7C15L).nextDouble()).has(post.index());
    }

    private void run(ServerLevel level, BlockPos anchor, ErrandPost post) {
        if (!level.isLoaded(post.pos()) || !RitualAltar.loaded(level, anchor)) {
            return;
        }
        if (off(post.pos(), post.index())) {
            return;
        }
        if (!drawn(level, post)) {
            reports.put(post.id(), ErrandReport.of(State.NOT_NOW));
            return;
        }
        Purse purse = new Purse() {
            @Override
            public int afford(int items) {
                return NetworkCenter.this.afford(level, anchor, items, post.price());
            }

            @Override
            public void spend(int items) {
                credit = free ? credit : Math.max(0, credit - items * post.price());
            }

            @Override
            public boolean covers(int remainder) {
                return free || cistern(level, anchor, remainder).isPresent();
            }

            @Override
            public void pay(int remainder) {
                if (!free) {
                    burn(remainder);
                }
            }

            @Override
            public boolean burn(int remainder) {
                return cistern(level, anchor, remainder).filter(cistern -> cistern.take(remainder)).isPresent();
            }

            @Override
            public int embers() {
                return embers.getOrDefault(post.id(), 0);
            }

            @Override
            public void embers(int left) {
                if (left > 0) {
                    embers.put(post.id(), left);
                } else {
                    embers.remove(post.id());
                }
                changed = true;
            }
        };
        ErrandReport report = post.run(level, store, values, ordered(post.pos(), post.index()), purse, stack -> Block.popResource(level, post.pos(), stack));
        if (report.state() == State.MADE && orders.containsKey(post.id())) {
            order(post.pos(), post.index(), -report.number());
        }
        reports.put(post.id(), report);
        if (report.state() == State.POWERED && post.errand().drops() && !MatterEngine.holds(level, post.pos())) {
            HeightEngine.show(level, post.pos(), post.errand());
        } else if (report.state() == State.POWERED) {
            level.sendParticles(ParticleTypes.FLAME, post.pos().getX() + 0.5D, post.pos().getY() + 1.05D, post.pos().getZ() + 0.5D, 4, 0.2D, 0.02D, 0.2D, 0.01D);
            if (level.random.nextInt(3) == 0) {
                level.playSound(null, post.pos(), SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.6F, 0.8F);
            }
        }
        if (report.state() == State.CARRIED || report.state() == State.MADE || report.state() == State.PARTED || report.state() == State.POWERED || report.state() == State.HEATING) {
            level.sendParticles(ParticleTypes.ENCHANT, post.pos().getX() + 0.5D, post.pos().getY() + 0.7D, post.pos().getZ() + 0.5D,
                    3, 0.2D, 0.2D, 0.2D, 0.0D);
        } else if (report.state() == State.UNPAID || report.state() == State.NO_ORDER) {
            level.sendParticles(ParticleTypes.SMOKE, anchor.getX() + 0.5D, anchor.getY() + 1.05D, anchor.getZ() + 0.5D,
                    2, 0.15D, 0.02D, 0.15D, 0.0D);
        }
    }

    /** How many of so many items can be carried now. Buys more when the credit is too small, one Remainder at a time. */
    private int afford(ServerLevel level, BlockPos anchor, int items, int weight) {
        if (free) {
            return items;
        }
        while (credit < items * weight) {
            Optional<RemainderCisternBlockEntity> cistern = cistern(level, anchor, 1);
            if (cistern.isEmpty() || !cistern.get().take(1)) {
                break;
            }
            credit += RemainderSettings.current().itemsPerUnit();
        }
        return Math.min(items, credit / weight);
    }

    /** One with so much: that on its corner first, then the nearest one, and then those of the other centers. */
    private Optional<RemainderCisternBlockEntity> cistern(ServerLevel level, BlockPos anchor, int least) {
        return payer(level).filter(cistern -> cistern.amount() >= least).or(() -> Stream.concat(Stream.of(anchor), others.stream().map(NetworkCenters.Member::anchor).filter(other -> RitualAltar.loaded(level, other)))
                .flatMap(from -> RemainderCisternBlockEntity.nearest(level, from, null, near -> near.amount() >= least).stream()).findFirst());
    }

    private boolean stands(ServerLevel level, BlockPos anchor) {
        if (level.getBlockEntity(anchor) instanceof RuneAnchorBlockEntity middle && middle.great().isPresent()) {
            if (nexus == null || WardPlan.loaded(level, anchor, middle.great().get())) {
                nexus = NexusPlan.read(level, middle).plan();
            }
            return nexus != null;
        }
        nexus = null;
        if (!RitualAltar.loaded(level, anchor)) {
            return true;
        }
        Optional<RitualAltar> altar = RitualAltar.network(level, anchor).filter(RitualAltar::complete);
        altar.ifPresent(standing -> witness = TriangulationCorner.witness(standing));
        return altar.isPresent();
    }

    /** Finds the store and the errands of the area, in loaded chunks only. */
    private void survey(ServerLevel level, BlockPos anchor, double reach) {
        // What stands beside the center by chance is no store: a Press would use up what comes in.
        List<ItemPlace> places = new ArrayList<>(ItemPlace.around(anchor).stream().filter(place -> !level.isLoaded(place.pos())
                || !(level.getBlockState(place.pos()).getBlock() instanceof WitnessPressBlock) && !(level.getBlockState(place.pos()).getBlock() instanceof RuneAnchorBlock)).toList());
        List<ErrandPost> found = new ArrayList<>();
        List<LogicPost> logic = new ArrayList<>();
        List<RuneAnchorBlockEntity> chambers = new ArrayList<>();
        // The lists share it, and it is filled while they are found.
        List<BlockPos> rolls = new ArrayList<>();
        Beads.Area area = new Beads.Area(anchor, reach, rolls);
        values.feelIn(area);
        lists = area;
        int blocks = Mth.ceil(reach);
        for (int x = SectionPos.blockToSectionCoord(anchor.getX() - blocks); x <= SectionPos.blockToSectionCoord(anchor.getX() + blocks); x++) {
            for (int z = SectionPos.blockToSectionCoord(anchor.getZ() - blocks); z <= SectionPos.blockToSectionCoord(anchor.getZ() + blocks); z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity entity : chunk.getBlockEntities().values()) {
                    BlockPos pos = entity.getBlockPos();
                    if (pos.equals(anchor) || NetworkCenters.of(level, pos).filter(center -> center == this).isEmpty()) {
                        continue;
                    }
                    if (entity instanceof RitualSheetBlockEntity sheet && sheet.errand().isPresent()) {
                        if (sheet.errand().get().stores()) {
                            places.add(sheet.place());
                        } else if (sheet.errand().get().kind() == Errand.Kind.COUNT) {
                            logic.add(LogicPost.of(new PostId(pos, 0), sheet.errand().get(), sheet.places(), true));
                        } else {
                            found.add(new ErrandPost(pos, 0, sheet.errand().get(), sheet.places(), true));
                        }
                    } else if (entity instanceof RuneAnchorBlockEntity other && !other.hasProgram() && !other.isGroundWork() && !says(other.network())) {
                        List<Errand> errands = other.network().errands();
                        for (int i = 0; i < errands.size(); i++) {
                            List<ItemPlace> here = BlockPlaces.of(level, pos, errands.get(i), ItemPlace.around(pos), other.network().until());
                            if (errands.get(i).kind() == Errand.Kind.COUNT) {
                                logic.add(LogicPost.of(new PostId(pos, i), errands.get(i), here, false));
                            } else {
                                found.add(new ErrandPost(pos, i, errands.get(i), here, false));
                            }
                        }
                        other.network().judgement().ifPresent(judgement ->
                                logic.add(LogicPost.of(new PostId(pos, 0), judgement, ItemPlace.around(pos))));
                        other.network().list().ifPresent(list -> logic.add(LogicPost.of(new PostId(pos, 0), list, area)));
                        if (other.isRoll()) {
                            rolls.add(pos);
                        }
                        if (other.isChamber() && other.chamber().open(level, other)) {
                            chambers.add(other);
                        }
                    }
                }
            }
        }
        // The same ones stay in a network that is too large, whatever order the chunks have.
        found.sort(Comparator.comparing((ErrandPost post) -> nexus == null || !nexus.goals().equals(Optional.of(post.pos()))).thenComparingDouble((ErrandPost post) -> post.pos().distSqr(anchor)).thenComparing(ErrandPost::pos).thenComparingInt(ErrandPost::index));
        places.sort(Comparator.comparingDouble((ItemPlace place) -> place.pos().distSqr(anchor)).thenComparing(ItemPlace::pos));
        // The one on the corner is always among them, and what comes in goes to them before it goes to a chest.
        chambers.sort(Comparator.comparing((RuneAnchorBlockEntity chamber) -> nexus == null || !nexus.chamber().equals(chamber.getBlockPos()))
                .thenComparingDouble(chamber -> chamber.getBlockPos().distSqr(anchor)).thenComparing(RuneAnchorBlockEntity::getBlockPos));
        places.addAll(0, chambers.stream().limit(Ranges.CHAMBERS.count())
                .sorted(Comparator.comparingInt((RuneAnchorBlockEntity chamber) -> -ChamberDrawing.preference(chamber.drawing()))).map(chamber -> new ItemPlace(chamber.getBlockPos(), Direction.UP)).toList());
        open = chambers.size();
        own = ItemStore.of(level, places.stream()
                .filter(place -> level.isLoaded(place.pos()) && place.holds(level)).limit(Ranges.PLACES.count()).toList());
        posts = List.copyOf(found);
        logic.sort(Comparator.comparingDouble((LogicPost post) -> post.pos().distSqr(anchor)).thenComparing(LogicPost::pos).thenComparingInt(post -> post.id().index()));
        values.look(level, logic.stream().limit(Ranges.LOGIC.count()).toList());
        Set<PostId> here = new HashSet<>();
        found.forEach(post -> here.add(post.id()));
        logic.forEach(post -> here.add(post.id()));
        reports.keySet().removeIf(said -> !here.contains(said));
        // What is gone does not have to be remembered, but what is only far away does.
        off.removeIf(said -> level.isLoaded(said.pos()) && !here.contains(said));
        orders.keySet().removeIf(said -> level.isLoaded(said.pos()) && !here.contains(said));
        embers.keySet().removeIf(said -> level.isLoaded(said.pos()) && !here.contains(said));
        found.stream().skip(Ranges.ERRANDS.count()).forEach(post -> reports.put(post.id(), ErrandReport.of(State.CROWDED)));
        logic.stream().skip(Ranges.LOGIC.count()).forEach(post -> reports.put(post.id(), ErrandReport.of(State.CROWDED)));
    }

    public ItemStore store() {
        return store;
    }

    /** The errands in its area, the nearest first. */
    public List<ErrandPost> posts() {
        return posts;
    }

    /** Its counts and judgements, and what they say. */
    public NetworkValues values() {
        return values;
    }

    public boolean off(BlockPos pos, int index) {
        return off.contains(new PostId(pos, index));
    }

    /** Turns an errand of this network off, or on again. */
    public void turn(BlockPos pos, int index) {
        PostId said = new PostId(pos, index);
        if ((posts.stream().anyMatch(post -> post.id().equals(said)) || values.posts().stream().anyMatch(post -> post.id().equals(said))) && !off.remove(said)) {
            off.add(said);
        }
        reports.remove(said);
        changed = true;
    }

    /** How many are still to come of what a player asked for. */
    public int ordered(BlockPos pos, int index) {
        return orders.getOrDefault(new PostId(pos, index), 0);
    }

    /** Asks an errand to make more, or fewer with a negative number. */
    public void order(BlockPos pos, int index, int more) {
        PostId said = new PostId(pos, index);
        if (posts.stream().anyMatch(post -> post.id().equals(said) && post.errand().kind() == Errand.Kind.MAKE && !post.errand().burns() && !post.errand().condenses())) {
            int left = Mth.clamp(ordered(pos, index) + more, 0, MOST_ORDERED);
            if (left == 0) {
                orders.remove(said);
            } else {
                orders.put(said, left);
            }
            changed = true;
        }
    }

    public ErrandReport report(BlockPos pos, int index) {
        if (!works()) {
            return ErrandReport.of(State.ASLEEP);
        }
        return off(pos, index) ? ErrandReport.of(State.OFF) : reports.getOrDefault(new PostId(pos, index), ErrandReport.of(State.WAITS));
    }

    public Optional<Beads.Area> lists() {
        return Optional.ofNullable(lists);
    }

    /** What the center is doing, for a player who inspects it. */
    public List<Component> describe(ServerPlayer player, BlockPos anchor, NetworkReading reading, Optional<RitualAltar> altar) {
        List<Component> lines = new ArrayList<>();
        long reach = Math.round(reach(player.serverLevel(), reading));
        if (lit) {
            CorrespondenceRitual.ring(player, anchor, reach);
            lines.add(Component.translatable(KEY + "burns", reach));
            lines.add(holds());
            Corner here = corner(player.serverLevel(), anchor, reading);
            if (here != null) {
                lines.add(union(player, here));
            }
            lines.add(free ? Component.translatable(KEY + "free")
                    : creditLine());
            return lines;
        }
        if (broken) {
            lines.add(Component.translatable(KEY + "broken"));
        }
        if (altar.filter(RitualAltar::complete).isPresent()) {
            CorrespondenceRitual.ring(player, anchor, reach);
            lines.add(Component.translatable(KEY + "ready", reach));
        } else {
            lines.add(Component.translatable(KEY + (altar.isPresent() ? "not_ready" : "no_altar")));
        }
        return lines;
    }

    /** What a Nexus is doing, or what it lacks. */
    public List<Component> describeNexus(ServerPlayer player, RuneAnchorBlockEntity middle) {
        List<Component> lines = new ArrayList<>();
        if (!lit) {
            NexusPlan.Found found = NexusPlan.read(player.serverLevel(), middle);
            if (broken) {
                lines.add(Component.translatable(NexusPlan.KEY + "broken"));
            }
            lines.add(found.refusal() != null ? ProgramMessageComponents.executionResult(found.refusal())
                    : Component.translatable(NexusPlan.KEY + "ready", Math.round(found.plan().reach())));
            return lines;
        }
        double reach = nexus == null ? middle.profile().map(profile -> GreatShell.of(profile, middle.great().orElseThrow()).widest()).orElse(0.0D) : nexus.reach();
        CorrespondenceRitual.ring(player, middle.getBlockPos(), reach);
        lines.add(Component.translatable(NexusPlan.KEY + "burns", Math.round(reach)));
        lines.add(Component.translatable(NexusPlan.KEY + (open > Ranges.CHAMBERS.count() ? "chambers_crowded" : "chambers"), Math.min(open, Ranges.CHAMBERS.count()), Ranges.CHAMBERS.count()));
        lines.add(holds());
        lines.add(free ? Component.translatable(KEY + "free")
                : creditLine());
        return lines;
    }

    /** What is in the network, and how much of it fits. */
    private Component holds() {
        return Component.translatable(KEY + "holds", store.places().size(), (others.isEmpty() ? Ranges.PLACES : Ranges.SHARED).count(),
                Math.min(posts.size(), Ranges.ERRANDS.count()), Ranges.ERRANDS.count(), values.posts().size(), Ranges.LOGIC.count());
    }

    private Component creditLine() {
        int items = RemainderSettings.current().itemsPerUnit();
        return Component.translatable(KEY + "credit", credit, items, items / Prices.SHEET_TIMES.count(), Prices.LIQUID_PER_ITEM.count(), Prices.ENERGY_PER_ITEM.count());
    }

    /** One line about a Nexus for the library. Empty while it is out. */
    public Optional<Component> nexusLine() {
        return lit ? Optional.of(Component.translatable(NexusPlan.KEY + "burns", Math.round(nexus == null ? 0.0D : nexus.reach()))) : Optional.empty();
    }

    /** How each corner of a Nexus goes. */
    List<Gauge> nexusGauges(ServerLevel level, GreatFigure figure, GreatReading reading) {
        List<Gauge> gauges = new ArrayList<>();
        for (GreatReading.Corner corner : reading.corners()) {
            if (!lit || nexus == null || corner.question() == null || corner.given().isEmpty()) {
                continue;
            }
            Spot spot = figure.corner(corner.index());
            Mood mood = corner.right() ? Mood.WORKS : Mood.STOPPED;
            switch (corner.question()) {
                case WHERE -> gauges.add((level.getBlockEntity(nexus.chamber()) instanceof RuneAnchorBlockEntity chamber ? chamber.chamber().gauge(level, chamber, spot) : Optional.<Gauge>empty())
                        .orElseGet(() -> Gauge.state(spot, Mood.WAITS)));
                case HOW_MANY -> gauges.add(Gauge.state(spot, nexus.goals().map(pos -> report(pos, 0).state().mood()).orElse(mood)));
                case HOW_OFTEN -> {
                    int left = payer(level).map(RemainderCisternBlockEntity::amount).orElse(0);
                    gauges.add(free ? Gauge.state(spot, mood) : Gauge.of(spot, left > 0 || credit > 0 ? mood : Mood.WAITS, Gauge.Kind.REMAINDER,
                            left, RemainderSettings.current().cisternCapacity(), Gauge.number(left)));
                }
                default -> gauges.add(Gauge.state(spot, mood));
            }
        }
        return gauges;
    }

    /** Which triangles it is in, or what it needs to be in one. */
    private Component union(ServerPlayer player, Corner here) {
        ServerLevel level = player.serverLevel();
        List<Corner> near = NetworkCenters.neighbors(level, here);
        if (!near.isEmpty()) {
            TriangulationCorner.map(player, here, near);
            return Component.translatable(KEY + "joined", NetworkCenters.joined(level, here).size() + 1,
                    TriangulationCorner.list(here, TriangulationCorner.named(near)));
        }
        return gap(level, here);
    }

    /** What keeps a center without others from being in a triangle. */
    static Component gap(ServerLevel level, Corner here) {
        Survey.Gap gap = Survey.gap(here, NetworkCenters.corners(level).keySet());
        return switch (gap.problem()) {
            case ALONE -> Component.translatable(KEY + "alone", Math.round(here.reach()), gap.value());
            case TOO_FAR -> Component.translatable(KEY + "too_far", gap.value());
            case TOO_THIN -> Component.translatable(KEY + "too_thin", gap.value(), Survey.LEAST_ANGLE);
        };
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(LIT_TAG, lit);
        tag.putBoolean(FREE_TAG, free);
        tag.putInt(CREDIT_TAG, credit);
        tag.putBoolean(BROKEN_TAG, broken);
        ListTag switched = new ListTag();
        off.forEach(said -> {
            CompoundTag errand = new CompoundTag();
            errand.putLong(POS_TAG, said.pos().asLong());
            errand.putInt(INDEX_TAG, said.index());
            switched.add(errand);
        });
        tag.put(OFF_TAG, switched);
        tag.put(VALUES_TAG, values.save());
        tag.put(ORDERS_TAG, numbers(orders));
        tag.put(EMBERS_TAG, numbers(embers));
        return tag;
    }

    private static ListTag numbers(Map<PostId, Integer> numbers) {
        ListTag all = new ListTag();
        numbers.forEach((said, number) -> {
            CompoundTag one = new CompoundTag();
            one.putLong(POS_TAG, said.pos().asLong());
            one.putInt(INDEX_TAG, said.index());
            one.putInt(MORE_TAG, number);
            all.add(one);
        });
        return all;
    }

    private static void numbers(ListTag from, Map<PostId, Integer> to, int most) {
        to.clear();
        from.stream().map(CompoundTag.class::cast).forEach(one -> to.put(new PostId(BlockPos.of(one.getLong(POS_TAG)), one.getInt(INDEX_TAG)), Mth.clamp(one.getInt(MORE_TAG), 1, most)));
    }

    public void load(CompoundTag tag) {
        lit = tag.getBoolean(LIT_TAG);
        free = tag.getBoolean(FREE_TAG);
        credit = Math.max(0, tag.getInt(CREDIT_TAG));
        broken = tag.getBoolean(BROKEN_TAG);
        numbers(tag.getList(ORDERS_TAG, Tag.TAG_COMPOUND), orders, MOST_ORDERED);
        numbers(tag.getList(EMBERS_TAG, Tag.TAG_COMPOUND), embers, Integer.MAX_VALUE);
        values.load(tag.getList(VALUES_TAG, Tag.TAG_COMPOUND));
        off.clear();
        tag.getList(OFF_TAG, Tag.TAG_COMPOUND).forEach(errand -> off.add(new PostId(
                BlockPos.of(((CompoundTag) errand).getLong(POS_TAG)), ((CompoundTag) errand).getInt(INDEX_TAG))));
    }
}
