package com.mathmod.block;

import com.mathmod.structure.Likeness;
import com.mathmod.item.BlueprintSheets;
import com.mathmod.ritual.Plotter;
import com.mathmod.drawing.Luck;
import com.mathmod.alloy.AlloyWords;
import com.mathmod.program.EachCast;
import com.mathmod.errand.Falls;
import com.mathmod.errand.Beads;
import com.mathmod.drawing.Judgement;
import com.mathmod.drawing.Listing;
import com.mathmod.drawing.Sign;
import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.CipherBook;
import com.mathmod.cipher.CipherFloor;
import com.mathmod.cipher.CipherLook;
import com.mathmod.cipher.CipherPixels;
import com.mathmod.cipher.CipherText;
import com.mathmod.cipher.WrittenCipher;
import com.mathmod.drawing.AlloyDisc;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.ChalkPlan;
import com.mathmod.drawing.ChamberDrawing;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.FallLine;
import com.mathmod.drawing.NetworkReading;
import com.mathmod.drawing.RollDrawing;
import com.mathmod.drawing.Stroke;
import com.mathmod.errand.NetworkWords;
import com.mathmod.errand.RedstoneSpeaker;
import com.mathmod.drawing.Spot;
import com.mathmod.figure.AnchorCircle;
import com.mathmod.figure.AnchorFigure;
import com.mathmod.figure.ChalkWave;
import com.mathmod.figure.Freehand;
import com.mathmod.figure.HandFloor;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatFigures;
import com.mathmod.great.GreatProfile;
import com.mathmod.great.GreatReading;
import com.mathmod.great.Roll;
import com.mathmod.great.RollWords;
import com.mathmod.great.WardView;
import com.mathmod.program.CipherValues;
import com.mathmod.program.AnchorPresetConfig;
import com.mathmod.program.AnchorProgramPreset;
import com.mathmod.path.PathKind;
import com.mathmod.path.PathSigns;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.CirclePrice;
import com.mathmod.program.ItemSelectors;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramExecutor;
import com.mathmod.program.ProgramResources;
import com.mathmod.program.ProgramStorage;
import com.mathmod.environment.EnvironmentalSampleReport;
import com.mathmod.great.GreatVerb;
import com.mathmod.item.ChalkPieces;
import com.mathmod.item.WorkKinds;
import com.mathmod.knowledge.Experiments;
import com.mathmod.knowledge.Trial;
import com.mathmod.program.ChoirCast;
import com.mathmod.registry.ModAttachments;
import com.mathmod.registry.ModBlockEntities;
import com.mathmod.ritual.BlockHaul;
import com.mathmod.ritual.BlockTurn;
import com.mathmod.ritual.Carriage;
import com.mathmod.ritual.CavalieriLathe;
import com.mathmod.ritual.CorrespondenceRitual;
import com.mathmod.ritual.EratosthenesGnomon;
import com.mathmod.ritual.GreatChamber;
import com.mathmod.ritual.GreatDescent;
import com.mathmod.ritual.GreatDrill;
import com.mathmod.ritual.GreatMelter;
import com.mathmod.ritual.GreatSpread;
import com.mathmod.ritual.GreatWard;
import com.mathmod.ritual.GroundWork;
import com.mathmod.ritual.HarmonicChoir;
import com.mathmod.ritual.KeptCircle;
import com.mathmod.ritual.NetworkCenter;
import com.mathmod.ritual.NetworkCenters;
import com.mathmod.ritual.Ritual;
import com.mathmod.ritual.RitualAltar;
import com.mathmod.ritual.GreatRuinEpiphany;
import com.mathmod.ritual.MovedPush;
import com.mathmod.ritual.NodeSense;
import com.mathmod.ritual.Passage;
import com.mathmod.ritual.RitualEpiphany;
import com.mathmod.ritual.RitualGauges;
import com.mathmod.ritual.SightLine;
import com.mathmod.ritual.Rebounds;
import com.mathmod.ritual.SlowPlace;
import com.mathmod.ritual.PathBook;
import com.mathmod.ritual.PathWords;
import com.mathmod.ritual.SunCourse;
import com.mathmod.ritual.SunHour;
import com.mathmod.ritual.SunLine;
import com.mathmod.ritual.TriangulationCorner;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.scene.Gauge;
import com.mathmod.seal.SealCircle;
import com.mathmod.seal.SealHaul;
import com.mathmod.solid.Carrying;
import com.mathmod.solid.Doorway;
import com.mathmod.solid.Itself;
import com.mathmod.solid.Node;
import com.mathmod.solid.Overhead;
import com.mathmod.solid.Shoal;
import com.mathmod.solid.Singing;
import com.mathmod.solid.SolidForm;
import com.mathmod.solid.WorldCube;
import com.mathmod.tables.Ranges;
import com.mathmod.tables.RitualSwitch;
import com.mathmod.tables.TurnedOffRunes;
import com.mathmod.world.OwnWorlds;
import java.util.OptionalDouble;
import com.mojang.serialization.DataResult;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Supplier;

public class RuneAnchorBlockEntity extends BlockEntity implements RedstoneSpeaker {
    /** Stacks of offerings that an Anchor keeps, so that hoppers and networks can feed it. */
    public static final int OFFERINGS = 5;
    /** Ticks between two proofs started by chalk triggers. */
    public static final int TRIGGER_REST_TICKS = 5;
    /** Ticks between two looks at lines of blocks, whoever asks. */
    private static final int HAND_TICKS = 5;
    /** Ticks between two looks at the floor under the drawing, and between two beats of a ritual. */
    private static final int FLOOR_TICKS = CorrespondenceRitual.BEAT;
    /** A random tick picks one of the blocks of a section. */
    private static final int SECTION_BLOCKS = 4096;
    public static final String PROGRAM_TAG = "program";
    public static final String PROGRAM_PRESET_TAG = "program_preset";
    private static final String SIGNAL_POWER_TAG = "signal_power";
    private static final String SIGNAL_EXPIRES_AT_TAG = "signal_expires_at";
    private static final String ENVIRONMENTAL_REPORT_TAG = "environmental_report";
    public static final String DRAWING_TAG = "drawing";
    private static final String PLAN_TAG = "plan";
    /** The old chalk of a ruin. {@link com.mathmod.ruin.RuinPlan} writes it. */
    public static final String ANCIENT_TAG = "ancient";
    /** A village shows this ritual as an example. */
    public static final String SHOWN_TAG = "shown";
    private static final String GREAT_TAG = "great";
    private static final String PROFILE_TAG = "profile";
    private static final String SOLID_TAG = "solid";
    private static final String MOVED_TAG = "moved";
    private static final String GAUGES_TAG = "state";
    public static final String RITUAL_TAG = "correspondence";
    public static final String CORNER_TAG = "triangulation";
    public static final String SHADOWS_TAG = "gnomon";
    public static final String LATHE_TAG = "lathe";
    private static final String PLOTTER_TAG = "plotter";
    public static final String CENTER_TAG = "network";
    public static final String OFFERINGS_TAG = "offerings";
    private static final String WARD_TAG = "ward";
    private static final String CHAMBER_TAG = "chamber";
    private static final String DRILL_TAG = "drill";
    private static final String MELTER_TAG = "melter";
    private static final String DESCENT_TAG = "descent";
    private static final String HAUL_TAG = "block_haul";
    private static final String TURN_TAG = "block_turn";
    private static final String PASSAGE_TAG = "doorway";
    private static final String SLOW_TAG = "shoal";
    private static final String REBOUNDS_TAG = "rebounds";
    private static final String HOME_TAG = "leads_home";
    private static final String VEIL_TAG = "veil";
    private static final String VIEW_TAG = "ward_view";
    private static final String ROLL_TAG = "roll";
    private static final String PERSON_TAG = "person";
    private static final String NAME_TAG = "name";
    private static final String WORKS_TAG = "told_to_work";
    private static final String CIPHER_TAG = "cipher";
    private static final String LOOK_TAG = "cipher_look";
    private static final String PROVED_TAG = "proved";
    private static final String PIECE_WORKED_TAG = "piece_worked";
    private static final String ARC_WORKED_TAG = "arc_worked";
    private static final String CHANGED_TAG = "changed";

    private ProgramGraph program;
    private String programPresetId = "";
    private TimedRedstoneSignal signal = TimedRedstoneSignal.off();
    private EnvironmentalSampleReport environmentalReport;
    private long triggerRestUntil;
    /** Beats that are left for each errand here that works only when called. Not saved. */
    private final Map<Integer, Integer> called = new HashMap<>();
    /** Why the last try did nothing. Not saved. */
    @Nullable
    private ProgramExecutionResult refusal;
    /** What became of the last note that it sent. Not saved. */
    @Nullable
    private Component told;
    /** What a comparator was last told, or -1. */
    private int toldState = -1;
    private ChalkDrawing drawing = ChalkDrawing.EMPTY;
    /** The part of the drawing that turned to stone long ago: rain and chalk leave it as it is, and it is read like any other. */
    private ChalkDrawing ancient = ChalkDrawing.EMPTY;
    private boolean shown;
    /** The symbol that stands here for a whole circle. There is no other drawing then. */
    @Nullable
    private WrittenCipher cipher;
    /** False while a pixel of it is missing. */
    private boolean cipherWhole = true;
    /** What a client is told of it. */
    @Nullable
    private CipherLook cipherLook;
    /** The circle has worked as it is now, so it may be kept as a Cipher. */
    private boolean proved;
    /** True when the piece in the air, or the arc, has worked in the form that it has now. */
    private boolean pieceWorked;
    private boolean arcWorked;
    /** @see #changed() */
    private int changed;
    /** The golden guide on the floor, which says nothing yet. */
    private ChalkPlan plan = ChalkPlan.NONE;
    /** The figure between Anchors that this one is the middle of. It has no other drawing then. */
    @Nullable
    private GreatFigure great;
    /** What stands over a great figure or over a Chamber, or its guide. */
    @Nullable
    private GreatProfile profile;
    /** The piece in the air over this Anchor, or {@code null}. */
    @Nullable
    private SolidForm solid;
    private final MovedPush moved = new MovedPush();
    private final NodeSense sense = new NodeSense();
    /** The blocks under each side of it. */
    private final Map<Integer, List<DrawnPixels.Cell>> greatFloor = new HashMap<>();
    private final GreatWard ward = new GreatWard();
    private final GreatDrill drill = new GreatDrill();
    private final GreatMelter melter = new GreatMelter();
    private final GreatDescent descent = new GreatDescent();
    private final BlockHaul haul = new BlockHaul();
    private final BlockTurn turn = new BlockTurn();
    private final Passage passage = new Passage();
    private final Carriage carriage = new Carriage();
    private final SlowPlace slow = new SlowPlace();
    private final Rebounds rebounds = new Rebounds();
    private boolean leadsHome;
    /** On clients: whether the doorway over it is open. */
    private boolean veiled;
    private final GreatChamber chamber = new GreatChamber();
    private final IItemHandler chamberItems = chamber.handler(this);
    /** What the server told about the Ward, or on the server what it told last. Not saved. */
    @Nullable
    private WardView wardView;
    /** The Anchors of the client that show a Ward. Only its own thread uses this. */
    private static final Set<RuneAnchorBlockEntity> WARDS = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Set<RuneAnchorBlockEntity> DOORWAYS = Collections.newSetFromMap(new WeakHashMap<>());
    /** Who signed here. It counts while the drawing of a Roll lies around, and stays when rain washes that off. */
    private Roll roll = Roll.EMPTY;
    /** How the ritual goes, as everybody near sees it on the floor. Not saved. */
    private List<Gauge> gauges = List.of();
    /** What the drawing says, read once for each drawing. */
    private CircleReading circle;
    /** What it says to a network, when it is about matter. */
    private NetworkReading network;
    /** What stands beside the drawing and reads the place, or {@code null} before anybody asked. */
    private Optional<FallLine> fallLine;
    /** The lines of blocks that have symbols of this drawing, as they were at the last look. Not saved. */
    @Nullable
    private HandFloor handFloor;
    /** What those lines are meant to be, or {@code null} when none has a symbol. */
    @Nullable
    private Freehand hand;
    /** The line that goes out of the circle, and what the drawing is without its symbols, or {@code null}. */
    @Nullable
    private PathSigns.Found path;
    private boolean asksHand;
    private long lookedAt;
    /** The lines say something else since the last beat. */
    private boolean handChanged;
    /** The blocks under each chalk stroke and symbol of the drawing. */
    private final Map<Object, List<DrawnPixels.Cell>> floor = new IdentityHashMap<>();
    private final CorrespondenceRitual ritual = new CorrespondenceRitual();
    private final TriangulationCorner corner = new TriangulationCorner();
    private final HarmonicChoir choir = new HarmonicChoir();
    private final EratosthenesGnomon gnomon = new EratosthenesGnomon();
    private final CavalieriLathe lathe = new CavalieriLathe();
    private final Plotter plotter = new Plotter();
    private final NetworkCenter center = new NetworkCenter();
    private final ItemStackHandler offerings = new ItemStackHandler(OFFERINGS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return ItemSelectors.matches(stack, AnchorPresetConfig.sacrificeSelector()) || !ProgramResources.materialsMatching(stack).isEmpty();
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    /** What a network last told it. Only a change does something. */
    private boolean toldToWork;

    public RuneAnchorBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.RUNE_ANCHOR.get(), pos, blockState);
    }

    public Optional<ProgramGraph> program() {
        return Optional.ofNullable(program);
    }

    public Optional<AnchorProgramPreset> programPreset() {
        Optional<AnchorProgramPreset> savedPreset = AnchorProgramPreset.fromId(programPresetId);
        if (savedPreset.isPresent()) {
            return savedPreset;
        }
        return AnchorProgramPreset.infer(program);
    }

    public boolean hasProgram() {
        return program != null;
    }

    public Optional<EnvironmentalSampleReport> environmentalReport() { return Optional.ofNullable(environmentalReport); }

    public void setEnvironmentalReport(EnvironmentalSampleReport report) {
        environmentalReport = report;
        setChanged();
    }

    public boolean setProgram(ProgramGraph program) {
        return setProgram(program, "");
    }

    public boolean setProgram(AnchorProgramPreset preset) {
        return setProgram(preset.graph(), preset.id());
    }

    public boolean setProgram(ProgramGraph program, String presetId) {
        if (!ProgramStorage.validateExecutable(program).valid()) {
            return false;
        }
        if (level instanceof ServerLevel serverLevel && signal.power() > 0) {
            setSignal(serverLevel, TimedRedstoneSignal.off());
        }
        this.program = program;
        this.programPresetId = presetId == null ? "" : presetId;
        this.environmentalReport = null;
        this.refusal = null;
        forgetRitual();
        setChanged();
        tellComparator();
        return true;
    }

    public boolean clearProgram() {
        if (program == null) {
            return false;
        }
        program = null;
        programPresetId = "";
        environmentalReport = null;
        refusal = null;
        if (level instanceof ServerLevel serverLevel) {
            setSignal(serverLevel, TimedRedstoneSignal.off());
        }
        setChanged();
        tellComparator();
        return true;
    }

    @Override
    public int signalPower() {
        return level == null ? signal.power() : signal.powerAt(level.getGameTime());
    }

    public long signalRemainingTicks() {
        return level == null ? 0L : signal.remainingTicks(level.getGameTime());
    }

    @Override
    public void activateSignal(ServerLevel level, int power, int durationTicks) {
        setSignal(level, TimedRedstoneSignal.activate(level.getGameTime(), power, durationTicks));
    }

    public void refreshSignal(ServerLevel level) {
        long remaining = signal.remainingTicks(level.getGameTime());
        if (remaining <= 0L) {
            if (signal.power() != 0) {
                setSignal(level, TimedRedstoneSignal.off());
            }
            tellComparator();
            return;
        }
        level.scheduleTick(worldPosition, getBlockState().getBlock(), (int) Math.min(Integer.MAX_VALUE, remaining));
    }

    private void setSignal(ServerLevel level, TimedRedstoneSignal nextSignal) {
        boolean staleStoredSignal = signal.power() > 0 && signal.powerAt(level.getGameTime()) == 0;
        int previousPower = signal.powerAt(level.getGameTime());
        signal = nextSignal;
        int nextPower = signal.powerAt(level.getGameTime());
        setChanged();
        if (previousPower != nextPower || staleStoredSignal) {
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
        refreshSignal(level);
        tellComparator();
    }

    // ---- what a comparator reads

    public AnchorState state(ServerLevel level) {
        if (plotter.draws()) {
            return plotter.shines() ? AnchorState.WORKS : AnchorState.WAITS;
        }
        if (isDoorway()) {
            return passage.shines() ? AnchorState.WORKS : passage.open() ? AnchorState.WAITS : AnchorState.resting(true, true, refusal);
        }
        if (isShoal()) {
            return slow.shines() ? AnchorState.WORKS : slow.on() ? AnchorState.WAITS : AnchorState.resting(true, true, refusal);
        }
        if (ground().digs()) {
            return ground().shines() ? AnchorState.WORKS : AnchorState.WAITS;
        }
        boolean matter = !hasProgram() && great == null && network().speaks();
        if (signalPower() > 0 || ritual.shines() || moved.shines() || pathShines() || lathe.shines() || center.works() || ward.shines() || melter.shines()
                || matter && network().trouble() == null && !isGroundWork() && NetworkCenters.of(level, worldPosition).isPresent() || measures(level)) {
            return AnchorState.WORKS;
        }
        if (ritual.lit() || moved.lit() || pathLit() || lathe.turns() || center.lit() || ward.lit() || melter.lit()) {
            return AnchorState.WAITS;
        }
        boolean readable = hasProgram() || great != null || isRoll() || (matter ? network().trouble() == null : circle().trouble() == null);
        return AnchorState.resting(speaks() || matter || circle().slice().isPresent(), readable, refusal);
    }

    /** True while the Gnomon around it does not know all of its hours. */
    private boolean measures(ServerLevel level) {
        return RitualSwitch.GNOMON.on() && !hasProgram() && great == null && !gnomon.shines() && SunLine.of(circle()).isPresent() && altar(level).filter(RitualAltar::complete).isPresent();
    }

    /** How full a Chamber is, or how far a drill has come. Empty for any other Anchor, where the state is told instead. */
    private OptionalInt measure(ServerLevel level) {
        return isChamber() ? OptionalInt.of(chamber.signal(level, this)) : isMelter() ? OptionalInt.of(melter.signal()) : isDescent() ? OptionalInt.of(descent.signal())
                : isDrill() ? OptionalInt.of(drill.signal()) : OptionalInt.empty();
    }

    public int comparator(ServerLevel level) {
        return measure(level).orElseGet(() -> state(level).signal());
    }

    /** What a network measures here: the signal that the Anchor gives, and not its state. */
    public int strength(ServerLevel level) {
        return measure(level).orElseGet(this::signalPower);
    }

    /** True when the state of this Anchor is told, and a comparator stands beside it. */
    public boolean isCompared(ServerLevel level) {
        return measure(level).isEmpty() && Direction.Plane.HORIZONTAL.stream().anyMatch(side -> level.getBlockState(worldPosition.relative(side)).is(Blocks.COMPARATOR));
    }

    private void tellComparator() {
        if (!(level instanceof ServerLevel serverLevel) || isRemoved() || isChamber() || isDrill() || isMelter()) {
            // Those tell it themselves.
            toldState = -1;
            return;
        }
        int now = state(serverLevel).signal();
        if (now != toldState) {
            toldState = now;
            serverLevel.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    /** What was put in for the next payment. Each payment takes from the floor first. */
    public ItemStackHandler offerings() {
        return offerings;
    }

    /**
     * Starts or stops for a network. A theorem or a circle without a ritual acts once, each time that the word changes to yes.
     * The center of a network does not listen, because it could never wake itself again.
     */
    public void work(ServerLevel level, boolean works) {
        if (toldToWork == works || NetworkCenter.says(network())) {
            return;
        }
        toldToWork = works;
        setChanged();
        if (works) {
            if (!lathe.turns() && !plotter.draws() && !drill.digs() && !descent.active() && !ground().digs()) {
                trigger(level, null);
            }
        } else if (program == null && (ritual.lit() || moved.lit() || pathLit() || lathe.turns() || plotter.draws() || ward.lit() || melter.lit() || chamber.lit() || drill.digs() || ground().digs())) {
            execute(level);
        }
    }

    /** What the chalk circle around this Anchor says. */
    public CircleReading circle() {
        look(false);
        if (circle == null) {
            circle = cipher != null ? cipher.reading(cipherWhole) : hand != null ? hand.circle(hasWay()) : CircleReading.of(exact(), List.of(), hasWay());
        }
        return circle;
    }

    /** What it says with the Ciphers that count in their places, as they count now. Empty while one of them counts nothing. */
    public Optional<CircleReading> now(ServerLevel level) {
        Overhead over = overhead().orElse(null);
        return written(level).map(written -> {
            if (over == null || !written.found()) {
                return written;
            }
            OptionalDouble heard = sense.heard(level, worldPosition, over);
            return heard.isEmpty() ? written : over.at(written, level.getGameTime(), heard.getAsDouble());
        });
    }

    /** How much a piece over it leaves of a part, up to 1. */
    public double share(ServerLevel level, Sign part) {
        Overhead over = overhead().filter(any -> any.part() == part).orElse(null);
        OptionalDouble heard = over == null ? OptionalDouble.empty() : sense.heard(level, worldPosition, over);
        return heard.isEmpty() ? 1.0D : over.share(level.getGameTime(), heard.getAsDouble());
    }

    public NodeSense sense() {
        return sense;
    }

    /** The same without what a piece over it changes, which is what is paid. */
    public Optional<CircleReading> written(ServerLevel level) {
        return CipherValues.now(circle(), level, worldPosition);
    }

    /** How the magic here goes into itself, when the piece over it says so. */
    public Optional<Itself> itself() {
        return solid().flatMap(SolidForm::itself).map(Itself.Found::said);
    }

    /** The magics that act from the nodes of the piece over it. */
    public Optional<Singing> singing() {
        return hasProgram() ? Optional.empty() : solid().flatMap(SolidForm::singing);
    }

    /** What the piece over it says about this circle. */
    public Optional<Overhead> overhead() {
        return solid().map(form -> form.overhead().said());
    }

    public MovedPush moved() {
        return moved;
    }

    /** True when the piece over it keeps the circle going. */
    public boolean isMovedPush(ServerLevel level) {
        return !hasProgram() && great == null && !isRoll() && !isChamber() && alloy().isEmpty() && !network().speaks() && overhead().filter(Overhead::moves).isPresent()
                && MovedPush.goesOn(circle()) && altar(level).isEmpty();
    }

    /** @param mark {@code null} to wipe it off */
    public void writeNode(Node node, @Nullable Mark mark) {
        if (solid != null) {
            setSolid(solid.with(node, mark));
        }
    }

    /** The same with what a fall adds to it, which is what acts. It belongs to this place, so what goes elsewhere takes {@link #now}. */
    public Optional<CircleReading> helped(ServerLevel level) {
        return now(level).map(now -> now.supported(fallLine().map(line -> Falls.of(level, worldPosition, line).fall().support()).orElse(0)));
    }

    /** The line that reads the place on both of its ends, when nothing is wrong with it. Wax keeps out all that falls. */
    public Optional<FallLine> fallLine() {
        look(false);
        if (fallLine == null) {
            fallLine = cipher != null || said().waxed() ? Optional.empty() : FallLine.in(said()).line();
        }
        return fallLine;
    }

    /** True for a line like that which some waxed chalk of the drawing keeps from working. */
    public boolean isIsolated() {
        return cipher == null && said().waxed() && FallLine.in(said()).line().isPresent();
    }

    /** The lines of blocks with symbols of this drawing, as the exact drawing that they stand for. Empty without them. */
    public Optional<Freehand> hand() {
        look(false);
        return Optional.ofNullable(hand);
    }

    /** What is drawn around this Anchor as the reader gets it: each corner drawn by hand is where it is meant to be. For a Cipher, its circle. */
    public ChalkDrawing said() {
        look(false);
        return cipher != null ? cipher.said(cipherWhole) : hand().map(Freehand::said).orElseGet(this::exact);
    }

    /** The drawing without the symbols on a line that goes out of it. */
    private ChalkDrawing exact() {
        return path == null ? drawing : path.drawing();
    }

    private boolean hasWay() {
        return path != null && path.signs().hasWay();
    }

    /** The symbols on the line of blocks that goes out of the circle. */
    public Optional<PathSigns> path() {
        look(false);
        return Optional.ofNullable(path).map(PathSigns.Found::signs);
    }

    /** What goes along the line out of this circle, or empty when nothing does. */
    public Optional<PathKind> pathKind(ServerLevel level) {
        if (path().filter(signs -> signs.problem().isEmpty()).isEmpty() || hasProgram() || great != null || isRoll() || isChamber() || alloy().isPresent()) {
            return Optional.empty();
        }
        if (network().speaks()) {
            return !network().errands().isEmpty() && network().errands().stream().allMatch(errand -> errand.gathers() || errand.ofLiving() && errand.place() == Sign.HERE)
                    ? Optional.of(PathKind.PLACE) : Optional.empty();
        }
        if (PathBook.counts(circle())) {
            return Optional.of(PathKind.PLACE);
        }
        if (MovedPush.goesOn(circle())) {
            return altar(level).isEmpty() ? Optional.of(PathKind.PUSH) : Optional.empty();
        }
        return KeptCircle.of(circle()).isPresent() && altar(level).filter(altar -> altar.ritual() == Ritual.CORRESPONDENCE).isPresent() ? Optional.of(PathKind.STATE) : Optional.empty();
    }

    /** True for a circle whose pushes go along a line. */
    public boolean isPath(ServerLevel level) {
        return pathKind(level).filter(PathKind.PUSH::equals).isPresent();
    }

    private boolean pathLit() {
        return level instanceof ServerLevel serverLevel && PathBook.of(serverLevel).lit(worldPosition);
    }

    private boolean pathShines() {
        return level instanceof ServerLevel serverLevel && PathBook.of(serverLevel).shines(worldPosition);
    }

    /**
     * Looks at the lines of blocks again. Nothing tells an Anchor about them, so what is older than a moment is not trusted.
     *
     * @param now true to trust nothing
     */
    private void look(boolean now) {
        if (cipher != null) {
            lookAtPixels(now);
            return;
        }
        if (!asksHand || level == null || great != null) {
            return;
        }
        long time = level.getGameTime();
        if (!now && handFloor != null && time >= lookedAt && time - lookedAt < HAND_TICKS) {
            return;
        }
        // Half a line at the edge of what is loaded would look like an open one, and put out a ritual.
        if (!level.hasChunksAt(worldPosition.offset(-Freehand.REACH, 0, -Freehand.REACH), worldPosition.offset(Freehand.REACH, 0, Freehand.REACH))) {
            return;
        }
        lookedAt = time;
        HandFloor next = HandFloor.of(level, worldPosition, drawing);
        if (next.equals(handFloor)) {
            return;
        }
        boolean first = handFloor == null;
        CircleReading before = circle;
        NetworkReading said = network;
        handFloor = next;
        path = PathSigns.in(drawing, next.drawn(), next.signed()).orElse(null);
        hand = (path == null ? next : next.only(path.drawn())).read(exact()).orElse(null);
        circle = null;
        fallLine = null;
        network = null;
        handChanged |= !first && !(circle().equals(before) && network().equals(said));
    }

    private void lookAtPixels(boolean now) {
        CipherPixels meant = cipher.floor().orElse(null);
        if (meant == null || level == null || !now && level.getGameTime() >= lookedAt && level.getGameTime() - lookedAt < HAND_TICKS) {
            return;
        }
        lookedAt = level.getGameTime();
        boolean whole = CipherFloor.missing(level, worldPosition, meant).isEmpty();
        if (whole != cipherWhole) {
            cipherWhole = whole;
            circle = null;
            fallLine = null;
            handChanged = true;
        }
    }

    /** What the drawing around this Anchor says to a network of items. */
    public NetworkReading network() {
        look(false);
        if (network == null) {
            network = hand != null ? hand.network() : NetworkReading.of(exact());
        }
        return network;
    }

    /** True when there is something to enact: an inscribed theorem, a circle with symbols or a great figure. */
    public boolean speaks() {
        return hasProgram() || leadsHome || world().isPresent() || isDoorway() || carrying().isPresent() || isShoal() || singing().isPresent() || great != null || isRoll() || isChamber() || alloy().isPresent() || circle().speaks();
    }

    /** What stands around this Anchor for the ritual of its circle. Empty when nothing like an altar does. */
    public Optional<RitualAltar> altar(ServerLevel level) {
        return hasProgram() || great != null ? Optional.empty() : network().speaks()
                ? NetworkCenter.says(network()) ? RitualAltar.network(level, worldPosition) : Optional.empty()
                : RitualAltar.read(level, worldPosition, circle(), lathe.roof());
    }

    /** The ritual that is to be done here, when the server turned it off. A Chamber that was opened once is never kept closed. */
    public Optional<RitualSwitch> turnedOff(ServerLevel level) {
        return RitualSwitch.off().isEmpty() ? Optional.empty() : ritualHere(level).filter(here -> !here.on());
    }

    private Optional<RitualSwitch> ritualHere(ServerLevel level) {
        if (hasProgram() || leadsHome) {
            return Optional.empty();
        }
        if (isPlotter()) {
            return Optional.of(RitualSwitch.PLOTTER);
        }
        if (world().isPresent()) {
            return Optional.of(RitualSwitch.WORLD);
        }
        if (isDoorway()) {
            return Optional.of(RitualSwitch.DOORWAY);
        }
        if (carrying().isPresent()) {
            return Optional.of(RitualSwitch.STRUCTURE);
        }
        if (isShoal()) {
            return Optional.of(RitualSwitch.SHOAL);
        }
        if (singing().isPresent()) {
            return Optional.of(RitualSwitch.SOLID_CHOIR);
        }
        if (isRebound()) {
            return Optional.of(RitualSwitch.REBOUND);
        }
        if (great == null && isRoll()) {
            return Optional.empty();
        }
        if (isSpread()) {
            return Optional.of(RitualSwitch.SPREAD);
        }
        if (great != null) {
            return isMelter() ? Optional.of(RitualSwitch.MELTING) : isDescent() ? Optional.of(RitualSwitch.DESCENT) : isDrill() ? Optional.of(RitualSwitch.DRILL) : isNexus(level) ? Optional.of(RitualSwitch.NEXUS)
                    : ward.lit() || GreatFigures.read(level, worldPosition, great).verb().isPresent() ? Optional.of(RitualSwitch.WARD) : Optional.empty();
        }
        if (isChamber()) {
            return chamber.number() == 0 ? Optional.of(RitualSwitch.CHAMBER) : Optional.empty();
        }
        return network().speaks() ? NetworkCenter.says(network()) ? Optional.of(RitualSwitch.NETWORK) : network().harvest().map(any -> RitualSwitch.BLOCK_HAUL)
                .or(() -> network().turning().map(any -> RitualSwitch.BLOCK_TURN))
                : ritual.lit() ? Optional.of(RitualSwitch.CORRESPONDENCE) : lathe.turns() ? Optional.of(RitualSwitch.LATHE)
                : altar(level).map(altar -> altar.ritual().switched());
    }

    /** True when a touch would only put something out, which nobody is kept from. */
    private boolean ends() {
        return plotter.draws() || ritual.lit() || moved.lit() || pathLit() || lathe.turns() || center.lit() || ward.lit() || melter.lit() || drill.digs() || descent.ends() || ground().digs() || passage.open() || slow.on();
    }

    public GreatWard ward() {
        return ward;
    }

    public GreatDrill drill() {
        return drill;
    }

    /** True for a great figure around a Cipher, which then says what the figure does. */
    public boolean isSpread() {
        return great != null && !hasProgram() && hasCipher();
    }

    /** False while something of the great figure here is at work, which a Cipher would make another one of. */
    public boolean takesCipher() {
        return great == null || !ward.lit() && !center.lit() && !melter.lit() && !drill.digs() && !descent.active() && wardView == null;
    }

    /** What stands in the middle of the great figure here. */
    public GreatReading.Middle spread() {
        return isSpread() ? new GreatReading.Middle(true, GreatSpread.verb(circle())) : GreatReading.Middle.EMPTY;
    }

    /** True for a great triangle, which is always a drill unless a Cipher stands in it. */
    public boolean isDrill() {
        return great != null && !isSpread() && great.shape().equals(GreatVerb.DRILL.shape());
    }

    public GreatMelter melter() {
        return melter;
    }

    /** True for a great hexagon, which is always a crucible unless a Cipher stands in it. */
    public boolean isMelter() {
        return great != null && !isSpread() && great.shape().equals(GreatVerb.MELTING.shape());
    }

    public GreatDescent descent() {
        return descent;
    }

    public BlockHaul haul() {
        return haul;
    }

    public BlockTurn turn() {
        return turn;
    }

    /** The work on blocks that goes on, or else the one that the drawing is about. */
    public GroundWork<?> ground() {
        return turn.digs() || !haul.digs() && network().turning().isPresent() ? turn : haul;
    }

    /** True for a drawing that somebody has to start by hand, because it takes blocks out of the ground or turns them into others. */
    public boolean isGroundWork() {
        return !hasProgram() && great == null && network().errands().stream().anyMatch(Errand::byHand);
    }

    /** True for a great triangle with a pole over it, or the guide of one. Without that it is the drill that stays on one floor. */
    public boolean isDescent() {
        return isDrill() && profile != null && profile.dives();
    }

    /** The mixture that is drawn here. Empty for one that cannot be read. */
    public Optional<AlloyDisc> alloy() {
        return hasProgram() || great != null ? Optional.empty() : AlloyDisc.of(drawing);
    }

    /** True for the drawing of a Chamber, also before anything stands over it. */
    public boolean isChamber() {
        return !hasProgram() && great == null && ChamberDrawing.is(drawing);
    }

    public GreatChamber chamber() {
        return chamber;
    }

    /** True when the great figure around this Anchor is the center of a network, and not a Ward. */
    public boolean isNexus(ServerLevel level) {
        return great != null && !isDrill() && !isMelter() && !isSpread() && (center.lit() || !ward.lit() && GreatFigures.read(level, worldPosition, great).verb().filter(GreatVerb.NEXUS::equals).isPresent());
    }

    /** What hoppers, pipes and networks reach: the items of a Chamber, or else the offerings. */
    public IItemHandler items() {
        return isChamber() ? chamberItems : offerings;
    }

    /** True for the drawing that people sign. */
    public boolean isRoll() {
        return !hasProgram() && great == null && RollDrawing.is(drawing);
    }

    /** Those who signed, or nobody while there is no Roll around this Anchor. */
    public Roll roll() {
        return isRoll() ? roll : Roll.EMPTY;
    }

    public void setRoll(Roll next) {
        roll = next;
        setChanged();
    }

    private ProgramExecutionResult sign(ServerLevel level, @Nullable ServerPlayer signer) {
        if (signer == null || signer instanceof FakePlayer) {
            return ProgramExecutionResult.failure(RollWords.KEY + "in_person");
        }
        if (roll.has(signer.getUUID())) {
            return ProgramExecutionResult.failure(RollWords.KEY + "already");
        }
        if (roll.full()) {
            return ProgramExecutionResult.failure(RollWords.KEY + "full", Roll.MOST);
        }
        boolean first = roll.isEmpty();
        setRoll(roll.signed(signer.getUUID(), signer.getGameProfile().getName()));
        AnchorCircle.glow(level, worldPosition, drawing);
        return ProgramExecutionResult.success(RollWords.KEY + (first ? "signed_first" : "signed"));
    }

    /** The Anchors around a player on the client that show a Ward. */
    public static List<RuneAnchorBlockEntity> shownWards() {
        WARDS.removeIf(anchor -> anchor.isRemoved() || anchor.wardView == null);
        return new ArrayList<>(WARDS);
    }

    /** The Anchors around a player on the client with an open doorway. */
    public static List<RuneAnchorBlockEntity> shownDoorways() {
        DOORWAYS.removeIf(anchor -> anchor.isRemoved() || !anchor.veiled);
        return new ArrayList<>(DOORWAYS);
    }

    public Passage passage() {
        return passage;
    }

    /** The piece in the air, when things can go through it. */
    public Optional<Doorway> doorway() {
        return solid().flatMap(SolidForm::doorway).map(Doorway.Found::said);
    }

    /** What the piece in the air takes somewhere, whatever is drawn below it. */
    public Optional<Carrying> carrying() {
        return solid().flatMap(SolidForm::carrying).map(Carrying.Found::said);
    }

    public Carriage carriage() {
        return carriage;
    }

    /** The world that is in the piece in the air. */
    public Optional<WorldCube.Found> world() {
        return solid().flatMap(SolidForm::world);
    }

    /** From now on a touch takes everybody back who came into this world. */
    public void leadHome() {
        leadsHome = true;
        setChanged();
    }

    public boolean leadsHome() {
        return leadsHome;
    }

    /** What the piece in the air does to the clocks around it. */
    public Optional<Shoal> shoal() {
        return solid().flatMap(SolidForm::shoal).map(Shoal.Found::said);
    }

    public Optional<Shoal.Problem> shoalProblem() {
        return solid().flatMap(SolidForm::shoal).map(Shoal.Found::problem);
    }

    /** True when a touch is about that piece, whatever is drawn below it. */
    public boolean isShoal() {
        return slow.on() || shoal().isPresent();
    }

    public Rebounds rebounds() {
        return rebounds;
    }

    /** True for a drawing whose strokes turn things, and that says nothing else. */
    public boolean isRebound() {
        return !rebounds.said(this).isEmpty() && !circle().speaks() && !network().speaks() && !isRoll() && !isChamber();
    }

    public SlowPlace slow() {
        return slow;
    }

    public Optional<Doorway.Problem> doorwayProblem() {
        return solid().flatMap(SolidForm::doorway).map(Doorway.Found::problem);
    }

    /** True when a touch is about the doorway, whatever is drawn below it. */
    public boolean isDoorway() {
        return passage.open() || doorway().isPresent();
    }

    public Optional<WardView> wardView() {
        return Optional.ofNullable(wardView);
    }

    public CorrespondenceRitual ritual() {
        return ritual;
    }

    public TriangulationCorner corner() {
        return corner;
    }

    public HarmonicChoir choir() {
        return choir;
    }

    public EratosthenesGnomon gnomon() {
        return gnomon;
    }

    public Plotter plotter() {
        return plotter;
    }

    /** True for an Anchor that says nothing by itself, with the three rows of a Plotter. Any chalk makes it something else. */
    public boolean isPlotter() {
        return level != null && !hasProgram() && !leadsHome && drawing.isEmpty() && great == null && cipher == null && solid().isEmpty() && profile().isEmpty() && !isRoll()
                && Plotter.rows(level, worldPosition).isPresent();
    }

    public CavalieriLathe lathe() {
        return lathe;
    }

    public NetworkCenter center() {
        return center;
    }

    /** True when the ritual already took what the runes of the circle spend, and will not ask for it again. */
    public boolean ritualPaid() {
        return ritual.lit() || corner.paid();
    }

    /** What the next use of the circle costs. A ritual may ask for more than the circle says, or have a part of it already. */
    public CirclePrice price(ServerLevel level) {
        CircleReading said = (overhead().filter(Overhead::moves).isPresent() ? written(level) : now(level)).orElse(circle());
        CirclePrice price = CirclePayment.price(said);
        if (altar(level).filter(altar -> altar.ritual() == Ritual.TRIANGULATION).isPresent() && !corner.marked(level, worldPosition)) {
            // To mark a corner takes nothing away, and leaves nothing to chance.
            return corner.paid() ? CirclePayment.again(price) : CirclePayment.price(said.with(Luck.NONE));
        }
        if (SealHaul.says(circle())) {
            return CirclePayment.price(said, whole -> SealHaul.price(corner.paid() ? CirclePayment.again(whole) : whole, SealHaul.around(level, worldPosition, circle())));
        }
        if (SealCircle.says(circle())) {
            return CirclePayment.price(said, whole -> SealCircle.price(whole, SealCircle.around(level, worldPosition, circle())));
        }
        if (ritualPaid()) {
            return CirclePayment.again(price);
        }
        Optional<SunHour> hour = SunHour.of(circle());
        if (hour.isPresent()) {
            return SunCourse.price(level, hour.get());
        }
        return SunLine.of(circle()).filter(line -> altar(level).isPresent()).map(EratosthenesGnomon::price).orElse(price);
    }

    private void forgetRitual() {
        if (level instanceof ServerLevel serverLevel) {
            ritual.forget(serverLevel, worldPosition);
            moved.forget(serverLevel, worldPosition);
            PathBook.of(serverLevel).forget(serverLevel, worldPosition);
            corner.forget(serverLevel, worldPosition);
            choir.forget();
            gnomon.forget();
            lathe.forget();
            plotter.forget();
            center.forget(serverLevel, worldPosition);
            shine(serverLevel);
        }
    }

    /** The block itself says from afar whether the altar is at work. */
    private void shine(ServerLevel level) {
        BlockState state = level.getBlockState(worldPosition);
        boolean shines = ritual.shines() || moved.shines() || pathShines() || corner.shines(level, worldPosition) || choir.shines()
                || gnomon.shines() || lathe.shines() || plotter.shines() || center.works() || ward.shines() || melter.shines() || drill.shines() || descent.shines() || ground().shines() || passage.shines() || slow.shines() || rebounds.shines(this) || chamber.lit() && chamber.open(level, this);
        if (state.getBlock() instanceof RuneAnchorBlock && state.getValue(RuneAnchorBlock.LIT) != shines) {
            level.setBlockAndUpdate(worldPosition, state.setValue(RuneAnchorBlock.LIT, shines));
        }
    }

    public ProgramExecutionResult execute(ServerLevel level) {
        return execute(level, null);
    }

    /**
     * Enacts the inscribed theorem or, without one, what the circle says. With an altar around, the circle starts its
     * ritual, or puts it out.
     *
     * @param toucher who touched the Anchor or stepped on its trigger, when it is a player
     */
    public ProgramExecutionResult execute(ServerLevel level, @Nullable ServerPlayer toucher) {
        return execute(level, toucher, new ChalkWave(toucher));
    }

    /** @param wave what this belongs to, which goes on when the circle has a note */
    private ProgramExecutionResult execute(ServerLevel level, @Nullable ServerPlayer toucher, ChalkWave wave) {
        look(true);
        settleHand(level);
        // An altar that goes out has not acted.
        boolean starts = !ritual.lit() && !moved.lit() && !pathLit() && !lathe.turns();
        Trial tried = toucher != null && starts && !isShown() && !hides(toucher) ? Experiments.of(level, this).orElse(null) : null;
        ProgramExecutionResult result = enact(level, toucher);
        starts &= !result.missed();
        if (tried != null) {
            Experiments.note(toucher, tried, result);
        }
        if (result.success() && starts) {
            prove(level);
        }
        if (toucher != null && result.success() && starts && isProved() && !isShown()) {
            ChalkFunction.of(said()).ifPresent(function -> ChalkPieces.learn(toucher, function));
        }
        learn(level, toucher, result);
        if (WorkKinds.acted(result)) {
            worked(level, toucher);
        }
        refusal = result.success() || isRoll() || isPlotter() ? null : result;
        told = null;
        int woken = result.success() && starts && notes() ? wave.goOn(level, this) : 0;
        if (toucher != null && result.success() && starts && great == null) {
            GreatRuinEpiphany.reach(toucher, this, woken);
        }
        tellComparator();
        return result;
    }

    /** Remembers that this circle works, until it says something else. The window of the chalk is told. */
    private void prove(ServerLevel level) {
        if (!proved && cipher == null && !hasProgram() && great == null && !isRoll() && !isChamber() && !network().speaks() && circle().found()) {
            proved = true;
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Remembers that what stands here works, and who made it work, for a sheet that is to keep its form. */
    public void worked(ServerLevel level, @Nullable ServerPlayer toucher) {
        WorkKinds.of(level, this, true).ifPresent(kind -> {
            pieceWorked = true;
            WorkKinds.learn(toucher, kind);
            noteForm(toucher, true);
            setChanged();
        });
        WorkKinds.of(level, this, false).ifPresent(kind -> {
            arcWorked = true;
            WorkKinds.learn(toucher, kind);
            noteForm(toucher, false);
            setChanged();
        });
    }

    private void noteForm(@Nullable ServerPlayer toucher, boolean air) {
        if (toucher != null) {
            BlueprintSheets.standing(this, air).ifPresent(form -> Experiments.note(toucher, Likeness.of(form)));
        }
    }

    /** @param air true for the piece in the air, false for the arc that stands */
    public boolean hasWorked(boolean air) {
        return air ? pieceWorked : arcWorked;
    }

    /** True for a circle that has worked as it is now. */
    public boolean isProved() {
        return proved && cipher == null && !hasProgram() && great == null;
    }

    public void glow(ServerLevel level) {
        AnchorCircle.glow(level, worldPosition, drawing);
        if (cipher != null) {
            CipherFloor.glow(level, worldPosition, cipher);
        }
    }

    /** Whoever makes a ritual work finds out what it is about. The Gnomon and the Lathe know by themselves when they do. */
    private void learn(ServerLevel level, @Nullable ServerPlayer toucher, ProgramExecutionResult result) {
        if (toucher == null || hasProgram() || great != null) {
            return;
        }
        if (corner.shines(level, worldPosition)) {
            RitualEpiphany.reach(toucher, worldPosition, Ritual.TRIANGULATION);
        } else if (ritual.lit()) {
            RitualEpiphany.reach(toucher, worldPosition, Ritual.CORRESPONDENCE);
        } else if (center.lit()) {
            RitualEpiphany.reach(toucher, worldPosition, Ritual.NETWORK);
        } else if (result.success() && choir.shines()) {
            RitualEpiphany.reach(toucher, worldPosition, Ritual.CHOIR);
        }
    }

    private ProgramExecutionResult enact(ServerLevel level, @Nullable ServerPlayer toucher) {
        if (program != null) {
            return ProgramExecutor.executeFromAnchor(program, level, Vec3.atCenterOf(worldPosition));
        }
        if (leadsHome) {
            return toucher == null ? ProgramExecutionResult.failure(OwnWorlds.KEY + "in_person") : OwnWorlds.leave(toucher);
        }
        Optional<RitualSwitch> none = turnedOff(level);
        if (none.isPresent() && !ends()) {
            return none.get().refusal();
        }
        if (plotter.draws() || isPlotter()) {
            ProgramExecutionResult result = plotter.touch(level, this, toucher);
            if (result.success()) {
                shine(level);
                setChanged();
            }
            return result;
        }
        if (world().isPresent()) {
            WorldCube.Found found = world().get();
            return found.said() == null ? ProgramExecutionResult.failure(OwnWorlds.KEY + "problem." + found.problem().name().toLowerCase(java.util.Locale.ROOT))
                    : OwnWorlds.enter(level, this, found.said(), toucher);
        }
        if (isDoorway()) {
            ProgramExecutionResult result = passage.touch(level, this, toucher);
            if (result.success()) {
                shine(level);
                setChanged();
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            }
            return result;
        }
        if (carrying().isPresent()) {
            ProgramExecutionResult result = carriage.touch(level, this, toucher);
            if (result.success()) {
                shine(level);
            }
            return result;
        }
        if (isShoal()) {
            ProgramExecutionResult result = slow.touch(level, this);
            if (result.success()) {
                shine(level);
                setChanged();
            }
            return result;
        }
        if (singing().isPresent()) {
            ProgramExecutionResult result = ChoirCast.of(level, worldPosition, singing().get(), toucher).act();
            if (result.success()) {
                glow(level);
            }
            return result;
        }
        if (isSpread()) {
            ProgramExecutionResult result = GreatSpread.touch(level, this, toucher);
            if (result.success()) {
                glow(level);
                setChanged();
            }
            return result;
        }
        if (great != null) {
            ProgramExecutionResult result = isMelter() ? melter.touch(level, this) : isDescent() ? descent.touch(level, this, toucher) : isDrill() ? drill.touch(level, this, toucher) : isNexus(level) ? center.touchNexus(level, this, toucher) : ward.touch(level, this, toucher);
            if (result.success()) {
                shine(level);
                show(level);
                setChanged();
            }
            return result;
        }
        if (cipher != null && !circle().speaks()) {
            return cipherWhole ? ProgramExecutionResult.failure("cipher.mathmod.later") : ProgramExecutionResult.failure("cipher.mathmod.broken", AnchorFigure.place(missingPixel().orElse(Spot.CENTER)));
        }
        if (isRoll()) {
            return sign(level, toucher);
        }
        if (isChamber()) {
            ProgramExecutionResult result = chamber.touch(level, this, toucher);
            if (result.success()) {
                AnchorCircle.glow(level, worldPosition, drawing);
                shine(level);
                show(level);
            }
            return result;
        }
        if (alloy().isPresent()) {
            return ProgramExecutionResult.failure(AlloyWords.KEY + "only_says");
        }
        if (isRebound()) {
            return ProgramExecutionResult.failure(Rebounds.KEY + "by_itself");
        }
        if (network().speaks()) {
            return executeNetwork(level, toucher);
        }
        if (pathLit()) {
            ProgramExecutionResult out = PathBook.of(level).touch(level, this, toucher);
            shine(level);
            return out;
        }
        if (ritual.lit() || moved.lit() || lathe.turns()) {
            ProgramExecutionResult out = moved.lit() ? moved.putOut(level, worldPosition) : ritual.lit() ? ritual.putOut(level, worldPosition) : lathe.stop(level, worldPosition);
            shine(level);
            setChanged();
            return out;
        }
        Optional<RitualAltar> altar = altar(level);
        if (!circle().speaks() && altar.isEmpty()) {
            return ProgramExecutionResult.failure("block.mathmod.rune_anchor.empty");
        }
        Optional<Component> lost = PathWords.problem(level, this);
        if (lost.isPresent()) {
            return ProgramExecutionResult.failure(((net.minecraft.network.chat.contents.TranslatableContents) lost.get().getContents()).getKey());
        }
        Optional<ProgramExecutionResult> silent = silent(level);
        if (silent.isPresent()) {
            return silent.get();
        }
        if (isPath(level)) {
            ProgramExecutionResult result = PathBook.of(level).touch(level, this, toucher);
            if (result.success()) {
                glow(level);
                shine(level);
                setChanged();
            }
            return result;
        }
        if (isMovedPush(level)) {
            ProgramExecutionResult result = moved.light(level, this, toucher);
            if (result.success()) {
                glow(level);
                shine(level);
                setChanged();
            }
            return result;
        }
        CircleReading now = helped(level).orElseThrow();
        ProgramExecutionResult result = altar
                .map(standing -> switch (standing.ritual()) {
                    // What is kept has no end, and its level is no dot of a fall.
                    case CORRESPONDENCE -> ritual.light(level, worldPosition, new KeptCircle(written(level).orElseThrow()), standing, toucher);
                    case TRIANGULATION -> corner.touch(level, worldPosition, new SightLine(circle()), standing, toucher);
                    case CHOIR -> choir.touch(level, worldPosition, now, standing, toucher);
                    case GNOMON -> gnomon.touch(level, worldPosition, SunLine.of(circle()).orElseThrow(), standing, toucher);
                    case SUN -> SunCourse.touch(level, worldPosition, SunHour.of(circle()).orElseThrow(), standing, toucher);
                    case NETWORK -> throw new IllegalStateException("a drawing about matter has its own way");
                    case LATHE -> lathe.touch(level, worldPosition, circle().slice().orElseThrow(), drawing, itself().orElse(null), standing, toucher);
                })
                .orElseGet(() -> ProgramExecutor.executeCircle(now, level, worldPosition, toucher));
        if (result.success()) {
            glow(level);
            shine(level);
            setChanged();
        }
        return result;
    }

    /** Why the circle here says nothing that could happen now. Empty when {@link #now} has something to say. */
    public Optional<ProgramExecutionResult> silent(ServerLevel level) {
        if (circle().trouble() != null) {
            return Optional.of(AnchorCircle.refusal(circle().trouble()));
        }
        CircleReading now = now(level).orElse(null);
        Optional<ProgramExecutionResult> off = TurnedOffRunes.refusal(now == null ? circle() : now);
        return off.isPresent() || now != null ? off : Optional.of(countsNothing(level));
    }

    private ProgramExecutionResult countsNothing(ServerLevel level) {
        return AnchorCircle.readsNothing(circle(), level, worldPosition).orElseGet(() -> ProgramExecutionResult.failure("cipher.mathmod.counts_nothing", CipherValues.all(circle(), level, worldPosition).entrySet().stream()
                .filter(value -> value.getValue() == 0).map(value -> value.getKey().name()).findFirst().orElse("")));
    }

    /** How many creatures the list here changed the last time that it acted, from 0 to 8. */
    public int changed() {
        return changed;
    }

    /** The list here with a Cipher that acts, when it is one. */
    public Optional<Listing> acting() {
        return hasProgram() || great != null ? Optional.empty() : network().list().filter(list -> list.act().isPresent());
    }

    /** @param really false to change nothing */
    private ProgramExecutionResult actOnEach(ServerLevel level, Listing list, @Nullable ServerPlayer toucher, boolean really) {
        NetworkCenter near = NetworkCenters.of(level, worldPosition).orElse(null);
        Beads.Area area = near == null ? null : near.lists().orElse(null);
        if (area == null || near.off(worldPosition, 0)) {
            return ProgramExecutionResult.failure("errand.mathmod.state." + (area == null ? "asleep" : "off"));
        }
        EachCast cast = EachCast.of(level, worldPosition, list, area, toucher);
        if (!really) {
            return cast.rehearse();
        }
        ProgramExecutionResult result = cast.act();
        if (result.success()) {
            changed = cast.changed();
            glow(level);
            setChanged();
        }
        return result;
    }

    /** Lights the center of a network or puts it out. Any other drawing about matter works by itself, and only says how it goes. */
    private ProgramExecutionResult executeNetwork(ServerLevel level, @Nullable ServerPlayer toucher) {
        if (network().trouble() != null) {
            return NetworkWords.failure(network().trouble());
        }
        if (acting().isPresent()) {
            return actOnEach(level, acting().get(), toucher, true);
        }
        if (isGroundWork()) {
            ProgramExecutionResult result = ground().touch(level, this, toucher);
            if (result.success()) {
                shine(level);
                setChanged();
            }
            return result;
        }
        if (waitsForCall()) {
            for (int i = 0; i < network().errands().size(); i++) {
                called.put(i, Ranges.CALL_TIMES.count());
            }
            shine(level);
            return ProgramExecutionResult.success(NetworkCenters.of(level, worldPosition).isPresent() ? "errand.mathmod.called" : "errand.mathmod.state.asleep");
        }
        if (!NetworkCenter.says(network())) {
            return ProgramExecutionResult.success(NetworkCenters.of(level, worldPosition).isPresent() ? "errand.mathmod.by_itself" : "errand.mathmod.state.asleep");
        }
        ProgramExecutionResult result = center.touch(level, worldPosition, network(), altar(level).orElse(null), toucher);
        if (result.success()) {
            shine(level);
            setChanged();
        }
        return result;
    }

    /** True for a circle with a note in its middle, which tells other Anchors once it has acted. */
    public boolean notes() {
        return !hasProgram() && great == null && !network().speaks() && circle().found() && circle().notice().isPresent();
    }

    /** True when a note of another Anchor could make this one act. Nobody signs, digs or trades by it. */
    public boolean hears() {
        return speaks() && !isRoll() && !isDrill() && alloy().isEmpty() && (hasProgram() || great != null || !network().speaks() || NetworkCenter.says(network()) || acting().isPresent() || waitsForCall());
    }

    /** True for the drawing of an errand that does nothing until a touch, a trigger or a note calls it. */
    private boolean waitsForCall() {
        return network().errands().stream().anyMatch(Errand::waits);
    }

    /** Uses up one beat of the last call. False when none is left. */
    public boolean answersCall(int errand) {
        int left = called.getOrDefault(errand, 0);
        if (left > 0) {
            called.put(errand, left - 1);
        }
        return left > 0;
    }

    /** What became of the last note that it sent. Empty when it sent none, or was changed since. */
    public Optional<Component> told() {
        return Optional.ofNullable(told);
    }

    public void told(Component next) {
        told = next;
    }

    /** True for a moment after a trigger or a note made it act. */
    public boolean rests(ServerLevel level) {
        return level.getGameTime() < triggerRestUntil;
    }

    /** True while something is lit that a trigger leaves as it is. */
    private boolean isLit() {
        return plotter.draws() || ritual.lit() || moved.lit() || pathLit() || center.lit() || ward.lit() || melter.lit() || chamber.lit() || drill.digs() || descent.active() || ground().digs() || passage.open() || slow.on();
    }

    /**
     * What would come of a note or a touch now. Nothing is spent and nothing happens. Only circles, with the Altar of
     * Correspondence, can be foreseen.
     */
    public ProgramExecutionResult rehearse(ServerLevel level, ServerPlayer toucher) {
        Optional<RitualSwitch> none = turnedOff(level);
        if (none.isPresent()) {
            return none.get().refusal();
        }
        if (isLit()) {
            return ProgramExecutionResult.success("wave.mathmod.rehearsal.lit");
        }
        if (acting().isPresent()) {
            return actOnEach(level, acting().get(), toucher, false);
        }
        if (singing().isPresent()) {
            return ChoirCast.of(level, worldPosition, singing().get(), toucher).rehearse();
        }
        if (isSpread()) {
            return GreatSpread.rehearse(level, this, toucher);
        }
        if (hasProgram() || great != null || isChamber() || network().speaks()) {
            return ProgramExecutionResult.success("wave.mathmod.rehearsal.unknown");
        }
        Optional<ProgramExecutionResult> silent = silent(level);
        if (silent.isPresent()) {
            return silent.get();
        }
        CircleReading now = helped(level).orElseThrow();
        RitualAltar altar = altar(level).orElse(null);
        if (altar == null) {
            return ProgramExecutor.rehearseCircle(now, level, worldPosition, toucher);
        }
        return switch (altar.ritual()) {
            case CORRESPONDENCE -> ritual.rehearse(level, worldPosition, new KeptCircle(written(level).orElseThrow()), altar, toucher);
            default -> ProgramExecutionResult.success("wave.mathmod.rehearsal.unknown");
        };
    }

    public boolean trigger(ServerLevel level, @Nullable ServerPlayer stepper) {
        return trigger(level, stepper, new ChalkWave(stepper));
    }

    /**
     * Enacts the proof for a step on a chalk trigger, or for a note. False when it is refused, or while the Anchor rests from
     * the last step. A lit altar stays lit.
     */
    public boolean trigger(ServerLevel level, @Nullable ServerPlayer stepper, ChalkWave wave) {
        if (isLit()) {
            return true;
        }
        if (isRoll() || isDrill() || isGroundWork() || leadsHome || world().isPresent() || isDoorway() || carrying().isPresent()) {
            // Nobody signs by a step, or lets a drill dig without a look at its way.
            return false;
        }
        if (rests(level)) {
            return false;
        }
        triggerRestUntil = level.getGameTime() + TRIGGER_REST_TICKS;
        ProgramExecutionResult result = execute(level, stepper, wave);
        if (!result.success()) {
            level.sendParticles(ParticleTypes.SMOKE, worldPosition.getX() + 0.5D, worldPosition.getY() + 1.05D, worldPosition.getZ() + 0.5D,
                    3, 0.15D, 0.02D, 0.15D, 0.0D);
        }
        return result.success();
    }

    /** Why the last try did nothing, by hand or not. Empty after one that worked. */
    public Optional<ProgramExecutionResult> refusal() {
        return Optional.ofNullable(refusal);
    }

    /** What was drawn around this Anchor with ruler and compass. Clients are told this and the guide, and nothing else about the Anchor. */
    public ChalkDrawing drawing() {
        return drawing;
    }

    /** True where a village shows a ritual that somebody else made. It serves everyone, and teaches nobody by itself. */
    public boolean isShown() {
        return shown && isAncient();
    }

    /** True for a stroke or a symbol of the old chalk of a ruin. */
    public boolean isAncient(Object chalk) {
        return ancient.strokes().contains(chalk) || ancient.marks().contains(chalk);
    }

    /** True while all that is drawn here is old. */
    public boolean isAncient() {
        return !drawing.isEmpty() && drawing.strokes().stream().allMatch(this::isAncient) && drawing.marks().stream().allMatch(this::isAncient);
    }

    public ChalkPlan plan() {
        return plan;
    }

    public List<Gauge> gauges() {
        return gauges;
    }

    /** Tells the players around only when they would see a difference. */
    private void show(ServerLevel level) {
        // The corners of the circle of a Cipher are nowhere on the floor.
        List<Gauge> now = cipher != null ? List.of() : RitualGauges.of(level, this, false).stream().map(Gauge::coarse)
                .map(gauge -> hand == null ? gauge : gauge.at(hand.real(gauge.spot()))).toList();
        WardView seen = ward.view(level).orElse(null);
        if (!now.equals(gauges) || !Objects.equals(seen, wardView)) {
            gauges = now;
            wardView = seen;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public Optional<GreatFigure> great() {
        return Optional.ofNullable(great);
    }

    /** @param next {@code null} for none */
    public void setGreat(@Nullable GreatFigure next) {
        if (great == null && next != null && profile != null) {
            // It was left over from a Chamber that is not drawn here any more.
            undoArc();
            profile = null;
        }
        if (level instanceof ServerLevel serverLevel && great != null && (next == null || !next.shape().equals(great.shape()) || !next.first().equals(great.first()))) {
            drill.forget(serverLevel, worldPosition);
            melter.forget(serverLevel, worldPosition);
            descent.forget(serverLevel, worldPosition);
        }
        arcWorked &= great != null && next != null && next.shape().equals(great.shape()) && next.first().equals(great.first());
        great = next;
        greatFloor.clear();
        plan = next == null ? plan : ChalkPlan.NONE;
        if (next == null) {
            undoArc();
            profile = null;
            if (level instanceof ServerLevel serverLevel) {
                ward.forget(serverLevel, worldPosition);
                center.forget(serverLevel, worldPosition);
                wardView = null;
                shine(serverLevel);
            }
        }
        refusal = null;
        setChanged();
        tellComparator();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public Optional<GreatProfile> profile() {
        return Optional.ofNullable(profile);
    }

    /** @param next {@code null} for none. The blocks of an arc are not changed */
    public void setProfile(@Nullable GreatProfile next) {
        arcWorked &= next != null && profile != null && next.with(GreatProfile.Drawn.NOTHING).equals(profile.with(GreatProfile.Drawn.NOTHING));
        profile = next;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** The arc becomes blocks again, and its chalk a guide. */
    public void undoArc() {
        if (profile != null && profile.stands() && level instanceof ServerLevel serverLevel) {
            GreatArcs.restore(serverLevel, worldPosition, profile, null);
            setProfile(profile.with(GreatProfile.Drawn.NOTHING));
        }
    }

    public Optional<SolidForm> solid() {
        return Optional.ofNullable(solid);
    }

    /** @param next {@code null} for none. The blocks are not changed */
    public void setSolid(@Nullable SolidForm next) {
        pieceWorked &= next != null && solid != null && next.nodes().equals(solid.nodes()) && next.chalk().equals(solid.chalk());
        solid = next;
        if (level instanceof ServerLevel serverLevel && passage.open() && doorway().isEmpty()) {
            passage.forget(serverLevel, worldPosition);
            shine(serverLevel);
        }
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** The piece in the air becomes blocks again. */
    public void undoSolid() {
        if (solid != null && level instanceof ServerLevel serverLevel) {
            SolidPieces.restore(serverLevel, worldPosition, solid, null);
            setSolid(null);
        }
    }

    /** Chalk goes with the floor under it, but not with the rain: nobody can build a roof over a figure that large. */
    private void checkGreatFloor(ServerLevel level) {
        GreatFigure left = great;
        for (int side : great.traced()) {
            if (!AnchorDrawing.carries(level, worldPosition, greatFloor.computeIfAbsent(side, any -> List.copyOf(great.floor(any))))) {
                left = left.without(side);
            }
        }
        if (left != great) {
            setGreat(left);
        }
    }

    /** A piece may have gone away while this Anchor was not loaded. */
    private void checkArc(ServerLevel level) {
        if (profile != null && profile.stands() && !GreatArcs.whole(level, worldPosition, profile)) {
            undoArc();
        }
        if (solid != null && !SolidPieces.whole(level, worldPosition, solid)) {
            undoSolid();
        }
    }

    public void setPlan(ChalkPlan next) {
        plan = next.kept(drawing);
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public void setDrawing(ChalkDrawing next) {
        CircleReading before = circle();
        NetworkReading said = network();
        boolean kept = isChamber();
        boolean turned = rebounds.shines(this);
        showDrawing(next);
        if (level instanceof ServerLevel serverLevel && turned != rebounds.shines(this)) {
            shine(serverLevel);
        }
        if (level instanceof ServerLevel serverLevel && kept != isChamber()) {
            // Another inventory opens here now.
            serverLevel.invalidateCapabilities(worldPosition);
            NetworkCenters.changed(serverLevel, worldPosition);
            shine(serverLevel);
        }
        if (!circle().equals(before) || !network().equals(said)) {
            changed = 0;
            saysOther();
        }
        setChanged();
        tellComparator();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // ---- the Cipher

    /** The symbol that stands here for a whole circle, as whoever drew it knew it. Only the server knows it. */
    public Optional<WrittenCipher> written() {
        return Optional.ofNullable(cipher);
    }

    /** What everybody sees of it. */
    public Optional<CipherLook> cipherLook() {
        return cipher != null ? Optional.of(CipherLook.of(cipher)) : Optional.ofNullable(cipherLook);
    }

    public boolean hasCipher() {
        return cipher != null || cipherLook != null;
    }

    /** False while a pixel of it is missing. */
    public boolean isCipherWhole() {
        look(false);
        return cipherWhole;
    }

    /** The first pixel that is not on the floor. */
    public Optional<Spot> missingPixel() {
        return level == null || cipher == null ? Optional.empty() : cipher.floor().flatMap(meant -> CipherFloor.missing(level, worldPosition, meant)).map(CipherPixels.Pixel::spot);
    }

    /** @param next {@code null} for none. The pixels on the floor are not changed */
    public void setCipher(@Nullable WrittenCipher next) {
        cipher = next;
        cipherWhole = true;
        path = null;
        circle = null;
        fallLine = null;
        network = null;
        plan = ChalkPlan.NONE;
        gauges = List.of();
        told = null;
        look(true);
        handChanged = false;
        saysOther();
        setChanged();
        tellComparator();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** True for a player who sees a Cipher here and does not know what it does. Whoever reads chalk understands one that looks like its circle. */
    public boolean hides(Player player) {
        if (hasProgram()) {
            return false;
        }
        CipherBook book = player.getData(ModAttachments.CIPHERS);
        if (cipher != null) {
            return cipher.kept().cipher().filter(known -> book.knows(known) || known.drawn().isEmpty() && !hidesInside(known.function(), book)).isEmpty();
        }
        return drawing.marks().stream().filter(mark -> mark.sign() == Sign.CIPHER).flatMap(mark -> CipherText.any(mark.matter()).stream()).anyMatch(inside -> hides(inside, book));
    }

    /** What is inside of one that a player knows is known too, because its copy has it. */
    private static boolean hidesInside(ChalkFunction function, CipherBook book) {
        return CipherText.inside(function).anyMatch(inside -> hides(inside, book));
    }

    private static boolean hides(Cipher inside, CipherBook book) {
        return !book.knows(inside) && !book.holds(inside) && (inside.drawn().isPresent() || hidesInside(inside.function(), book));
    }

    /** What the symbol is to a player, in one line. */
    public Component cipherLine(Player player) {
        if (cipher == null) {
            return hides(player) ? Component.translatable("cipher.mathmod.unknown_inside") : Component.empty();
        }
        Cipher known = cipher.cipher().orElse(null);
        return known == null ? Component.translatable("cipher.mathmod.later") : hides(player) ? Component.translatable("cipher.mathmod.unknown")
                : known.author().isEmpty() ? Component.translatable("cipher.mathmod.named", known.name()) : Component.translatable("cipher.mathmod.named_by", known.name(), known.author());
    }

    /** The drawing says something else than it did. */
    private void saysOther() {
        proved = false;
        forgetRitual();
        if (program == null) {
            refusal = null;
        }
        if (level instanceof ServerLevel serverLevel) {
            NetworkCenters.changed(serverLevel, worldPosition);
        }
    }

    /** A line of blocks changed what the drawing says, which ends its ritual as chalk of ruler and compass would. */
    private void settleHand(ServerLevel level) {
        if (handChanged) {
            handChanged = false;
            saysOther();
            told = null;
            shine(level);
            setChanged();
            tellComparator();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private void showDrawing(ChalkDrawing next) {
        drawing = next.unmeasured();
        asksHand = HandFloor.asks(next);
        handFloor = null;
        hand = null;
        path = null;
        handChanged = false;
        plan = plan.kept(next);
        gauges = List.of();
        told = null;
        circle = null;
        fallLine = null;
        network = null;
        floor.keySet().removeIf(chalk -> next.strokes().stream().noneMatch(kept -> kept == chalk)
                && next.marks().stream().noneMatch(kept -> kept == chalk));
    }

    /** Chalk goes with the floor under it, and rain washes it off about as fast as a chalk line made of blocks. */
    static void serverTick(ServerLevel level, BlockPos pos, RuneAnchorBlockEntity anchor) {
        anchor.passage.tick(level, anchor);
        if (anchor.slow.tick(level, anchor)) {
            anchor.setChanged();
        }
        if (anchor.drawing.isEmpty() && anchor.great == null && anchor.cipher == null && !anchor.passage.open() && !anchor.slow.on() && !anchor.plotter.draws()) {
            return;
        }
        int tick = (int) Math.floorMod(level.getGameTime() + pos.hashCode(), (long) FLOOR_TICKS);
        if (anchor.center.lit() && anchor.center.tick(level, pos, anchor.network(), tick)) {
            anchor.setChanged();
        }
        if (anchor.ward.lit()) {
            anchor.ward.tick(level, pos);
        }
        if (anchor.rebounds.tick(level, anchor)) {
            anchor.setChanged();
        }
        if (anchor.moved.lit() && anchor.moved.tick(level, anchor)) {
            anchor.setChanged();
            if (!anchor.moved.lit()) {
                anchor.shine(level);
            }
        }
        if (level.getGameTime() % HAND_TICKS == 0L && (anchor.path().isPresent() || PathBook.of(level).has(pos))) {
            PathBook.of(level).follow(level, anchor);
            anchor.shine(level);
        }
        if (tick != 0) {
            return;
        }
        if (anchor.great != null) {
            anchor.checkGreatFloor(level);
        }
        anchor.checkArc(level);
        ChalkDrawing left = anchor.drawing;
        for (Stroke stroke : anchor.drawing.strokes()) {
            if (!stroke.guide() && anchor.washedOff(level, stroke, () -> DrawnPixels.cells(stroke))) {
                left = left.without(stroke);
            }
        }
        for (Mark mark : anchor.drawing.marks()) {
            if (anchor.washedOff(level, mark, () -> DrawnPixels.cells(mark))) {
                left = left.without(mark);
            }
        }
        if (left != anchor.drawing) {
            anchor.setDrawing(left);
        }
        // Rain falls on the one on top of the Anchor as on any symbol there. The pixels on the floor are blocks of their own.
        if (anchor.cipher != null && !anchor.cipher.large() && anchor.washedOff(level, anchor.cipher, () -> Set.of(new DrawnPixels.Cell(0, 0)))) {
            anchor.setCipher(null);
        }
        anchor.look(true);
        anchor.settleHand(level);
        anchor.beat(level);
    }

    /** One beat of the ritual around this Anchor, if one is lit. */
    public void beat(ServerLevel level) {
        // While a Cipher counts nothing the altar waits, and what is paid stays.
        if (ritual.lit() && now(level).filter(now -> ritual.beat(level, worldPosition, now, written(level).orElse(now), drawing)).isPresent()) {
            setChanged();
        }
        if (ward.beat(level, this)) {
            setChanged();
        }
        if (drill.beat(level, this)) {
            setChanged();
        }
        if (melter.beat(level, this)) {
            setChanged();
        }
        if (descent.beat(level, this)) {
            setChanged();
        }
        if (haul.beat(level, this) | turn.beat(level, this)) {
            setChanged();
        }
        if (passage.beat(level, this)) {
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
        if (chamber.beat(level, this)) {
            setChanged();
        }
        corner.beat(level, worldPosition, this);
        choir.beat(level, worldPosition, this);
        if (gnomon.beat(level, worldPosition, this)) {
            setChanged();
        }
        if (lathe.beat(level, worldPosition, this)) {
            setChanged();
        }
        if (plotter.beat(level, this)) {
            setChanged();
        }
        shine(level);
        show(level);
        tellComparator();
    }

    private boolean washedOff(ServerLevel level, Object chalk, Supplier<Set<DrawnPixels.Cell>> under) {
        List<DrawnPixels.Cell> cells = floor.computeIfAbsent(chalk, drawn -> List.copyOf(under.get()));
        if (!AnchorDrawing.carries(level, worldPosition, cells)) {
            return true;
        }
        if (isAncient(chalk)) {
            return false;
        }
        int randomTicks = level.getGameRules().getInt(GameRules.RULE_RANDOMTICKING) * FLOOR_TICKS;
        DrawnPixels.Cell drop = cells.get(level.random.nextInt(cells.size()));
        // On the block of the Anchor the rain falls on top of it.
        BlockPos wet = worldPosition.offset(drop.x(), drop.x() == 0 && drop.z() == 0 ? 1 : 0, drop.z());
        return level.random.nextInt(SECTION_BLOCKS) < randomTicks && level.isRainingAt(wet);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.put(DRAWING_TAG, AnchorDrawing.save(drawing));
        tag.put(PLAN_TAG, AnchorDrawing.save(plan));
        saveAncient(tag);
        if (cipher != null) {
            tag.put(LOOK_TAG, CipherLook.of(cipher).save());
        }
        if (isProved()) {
            tag.putBoolean(PROVED_TAG, true);
        }
        if (great != null) {
            tag.put(GREAT_TAG, GreatFigures.save(great));
            if (wardView != null) {
                tag.put(VIEW_TAG, wardView.save());
            }
        }
        saveProfile(tag);
        if (passage.shines()) {
            tag.putBoolean(VEIL_TAG, true);
        }
        if (!gauges.isEmpty()) {
            tag.put(GAUGES_TAG, Gauge.save(gauges));
        }
        return tag;
    }

    private void saveAncient(CompoundTag tag) {
        if (!ancient.isEmpty()) {
            tag.put(ANCIENT_TAG, AnchorDrawing.save(ancient));
        }
    }

    private void saveProfile(CompoundTag tag) {
        if (profile != null) {
            CompoundTag saved = new CompoundTag();
            GreatArcs.save(profile, saved);
            tag.put(PROFILE_TAG, saved);
        }
        if (solid != null) {
            tag.put(SOLID_TAG, SolidPieces.save(solid));
        }
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        program = null;
        programPresetId = "";
        signal = TimedRedstoneSignal.off();
        environmentalReport = null;
        showDrawing(AnchorDrawing.load(tag.getList(DRAWING_TAG, Tag.TAG_COMPOUND)));
        cipher = tag.contains(CIPHER_TAG) ? WrittenCipher.CODEC.parse(NbtOps.INSTANCE, tag.get(CIPHER_TAG)).result().orElse(null) : null;
        cipherWhole = true;
        cipherLook = tag.contains(LOOK_TAG) ? CipherLook.load(tag.getCompound(LOOK_TAG)) : null;
        proved = tag.getBoolean(PROVED_TAG);
        pieceWorked = tag.getBoolean(PIECE_WORKED_TAG);
        arcWorked = tag.getBoolean(ARC_WORKED_TAG);
        changed = Math.clamp(tag.getInt(CHANGED_TAG), 0, Judgement.YES);
        ancient = AnchorDrawing.load(tag.getList(ANCIENT_TAG, Tag.TAG_COMPOUND));
        plan = AnchorDrawing.loadPlan(tag.getCompound(PLAN_TAG)).kept(drawing);
        great = GreatFigures.load(tag.getCompound(GREAT_TAG)).orElse(null);
        greatFloor.clear();
        profile = GreatArcs.load(tag.getCompound(PROFILE_TAG)).orElse(null);
        SolidForm loaded = SolidPieces.load(tag.getCompound(SOLID_TAG));
        solid = loaded != null && loaded.equals(solid) ? solid : loaded;
        shown = tag.getBoolean(SHOWN_TAG);
        gauges = Gauge.load(tag.getList(GAUGES_TAG, Tag.TAG_COMPOUND));
        ward.load(tag.getCompound(WARD_TAG));
        drill.load(tag.getCompound(DRILL_TAG));
        melter.load(tag.getCompound(MELTER_TAG), registries);
        descent.load(tag.getCompound(DESCENT_TAG));
        haul.load(tag.getCompound(HAUL_TAG));
        turn.load(tag.getCompound(TURN_TAG));
        passage.load(tag.getCompound(PASSAGE_TAG));
        slow.load(tag.getCompound(SLOW_TAG));
        rebounds.load(tag.getInt(REBOUNDS_TAG));
        leadsHome = tag.getBoolean(HOME_TAG);
        veiled = tag.getBoolean(VEIL_TAG);
        if (veiled) {
            // Only clients are told this.
            DOORWAYS.add(this);
        }
        chamber.load(tag.getCompound(CHAMBER_TAG));
        wardView = tag.contains(VIEW_TAG) ? WardView.load(tag.getCompound(VIEW_TAG)).orElse(null) : null;
        if (wardView != null) {
            // Only clients are told a view.
            WARDS.add(this);
        }
        roll = new Roll(tag.getList(ROLL_TAG, Tag.TAG_COMPOUND).stream().map(CompoundTag.class::cast).filter(signed -> signed.hasUUID(PERSON_TAG))
                .map(signed -> new Roll.Signature(signed.getUUID(PERSON_TAG), signed.getString(NAME_TAG))).limit(Roll.MOST).toList());
        ritual.load(tag.getCompound(RITUAL_TAG));
        moved.load(tag.getCompound(MOVED_TAG));
        corner.load(tag.getCompound(CORNER_TAG));
        gnomon.load(tag.getCompound(SHADOWS_TAG));
        lathe.load(tag.getCompound(LATHE_TAG));
        plotter.load(tag.getCompound(PLOTTER_TAG));
        center.load(tag.getCompound(CENTER_TAG));
        if (tag.contains(OFFERINGS_TAG)) {
            offerings.deserializeNBT(registries, tag.getCompound(OFFERINGS_TAG));
        }
        toldToWork = tag.getBoolean(WORKS_TAG);
        if (tag.contains(PROGRAM_TAG)) {
            DataResult<ProgramGraph> result = ProgramGraph.CODEC.parse(NbtOps.INSTANCE, tag.get(PROGRAM_TAG));
            program = result.result().orElse(null);
        }
        if (tag.contains(PROGRAM_PRESET_TAG)) {
            programPresetId = tag.getString(PROGRAM_PRESET_TAG);
        }
        if (program != null && programPresetId.isBlank()) {
            programPresetId = AnchorProgramPreset.infer(program)
                    .map(AnchorProgramPreset::id)
                    .orElse("");
        }
        if (tag.contains(SIGNAL_POWER_TAG) && tag.contains(SIGNAL_EXPIRES_AT_TAG)) {
            int power = Math.max(0, Math.min(15, tag.getInt(SIGNAL_POWER_TAG)));
            long expiresAt = Math.max(0L, tag.getLong(SIGNAL_EXPIRES_AT_TAG));
            signal = new TimedRedstoneSignal(power, expiresAt);
        }
        if (tag.contains(ENVIRONMENTAL_REPORT_TAG)) {
            environmentalReport = EnvironmentalSampleReport.load(tag.getCompound(ENVIRONMENTAL_REPORT_TAG)).orElse(null);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        plotter.save().ifPresent(saved -> tag.put(PLOTTER_TAG, saved));
        if (program != null) {
            ProgramGraph.CODEC.encodeStart(NbtOps.INSTANCE, program)
                    .result()
                    .ifPresent(encoded -> tag.put(PROGRAM_TAG, encoded));
        }
        if (!programPresetId.isBlank()) {
            tag.putString(PROGRAM_PRESET_TAG, programPresetId);
        }
        if (signal.power() > 0) {
            tag.putInt(SIGNAL_POWER_TAG, signal.power());
            tag.putLong(SIGNAL_EXPIRES_AT_TAG, signal.expiresAt());
        }
        if (environmentalReport != null) {
            tag.put(ENVIRONMENTAL_REPORT_TAG, environmentalReport.save());
        }
        tag.put(OFFERINGS_TAG, offerings.serializeNBT(registries));
        tag.putBoolean(WORKS_TAG, toldToWork);
        if (shown) {
            tag.putBoolean(SHOWN_TAG, true);
        }
        if (great != null) {
            tag.put(GREAT_TAG, GreatFigures.save(great));
            tag.put(WARD_TAG, ward.save());
            tag.put(DRILL_TAG, drill.save());
            tag.put(MELTER_TAG, melter.save(registries));
            tag.put(DESCENT_TAG, descent.save());
        }
        haul.save().ifPresent(saved -> tag.put(HAUL_TAG, saved));
        turn.save().ifPresent(saved -> tag.put(TURN_TAG, saved));
        if (leadsHome) {
            tag.putBoolean(HOME_TAG, true);
        }
        slow.save().ifPresent(saved -> tag.put(SLOW_TAG, saved));
        if (rebounds.left() > 0) {
            tag.putInt(REBOUNDS_TAG, rebounds.left());
        }
        passage.save().ifPresent(saved -> tag.put(PASSAGE_TAG, saved));
        if (cipher != null) {
            WrittenCipher.CODEC.encodeStart(NbtOps.INSTANCE, cipher).result().ifPresent(saved -> tag.put(CIPHER_TAG, saved));
        }
        if (proved) {
            tag.putBoolean(PROVED_TAG, true);
        }
        if (pieceWorked) {
            tag.putBoolean(PIECE_WORKED_TAG, true);
        }
        if (arcWorked) {
            tag.putBoolean(ARC_WORKED_TAG, true);
        }
        if (changed > 0) {
            tag.putInt(CHANGED_TAG, changed);
        }
        if (great != null || !drawing.isEmpty()) {
            tag.put(CENTER_TAG, center.save());
        }
        saveProfile(tag);
        tag.put(CHAMBER_TAG, chamber.save());
        if (!roll.isEmpty()) {
            ListTag signed = new ListTag();
            for (Roll.Signature signature : roll.signatures()) {
                CompoundTag one = new CompoundTag();
                one.putUUID(PERSON_TAG, signature.id());
                one.putString(NAME_TAG, signature.name());
                signed.add(one);
            }
            tag.put(ROLL_TAG, signed);
        }
        if (!plan.isEmpty()) {
            tag.put(PLAN_TAG, AnchorDrawing.save(plan));
        }
        if (!drawing.isEmpty()) {
            tag.put(DRAWING_TAG, AnchorDrawing.save(drawing));
            saveAncient(tag);
        }
        if (!drawing.isEmpty() || cipher != null) {
            tag.put(RITUAL_TAG, ritual.save());
            if (moved.lit() || moved.paid() != 0.0D) {
                tag.put(MOVED_TAG, moved.save());
            }
            tag.put(CORNER_TAG, corner.save());
            tag.put(SHADOWS_TAG, gnomon.save());
            tag.put(LATHE_TAG, lathe.save());
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel serverLevel) {
            refreshSignal(serverLevel);
            if (program != null && signal.power() == 0) {
                // It has no beat, and a comparator may still say why it was refused before the world was closed.
                serverLevel.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
            }
        }
    }
}
