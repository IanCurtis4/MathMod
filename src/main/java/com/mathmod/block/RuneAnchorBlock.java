package com.mathmod.block;

import com.mathmod.ritual.Plotter;
import com.mathmod.alloy.AlloyWords;
import com.mathmod.program.EachCast;
import com.mathmod.cipher.CipherFloor;
import com.mathmod.cipher.WrittenCipher;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.Curve;
import com.mathmod.drawing.DrawnFigures;
import com.mathmod.drawing.Errand;
import com.mathmod.environment.EnvironmentalSampleReport;
import com.mathmod.errand.Falls;
import com.mathmod.errand.HeatEngine;
import com.mathmod.errand.Heater;
import com.mathmod.errand.HeightEngine;
import com.mathmod.errand.MatterEngine;
import com.mathmod.errand.NetworkWords;
import com.mathmod.figure.AnchorCircle;
import com.mathmod.figure.AnchorFigure;
import com.mathmod.figure.ChalkFigure;
import com.mathmod.figure.ChalkWave;
import com.mathmod.figure.OverheadWords;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatFigures;
import com.mathmod.great.GreatProfile;
import com.mathmod.great.GreatWords;
import com.mathmod.great.RollWords;
import com.mathmod.item.ChalkItem;
import com.mathmod.item.CipherScribe;
import com.mathmod.item.ContourWheels;
import com.mathmod.item.InstrumentItem;
import com.mathmod.item.LearnedItem;
import com.mathmod.item.PlumbItem;
import com.mathmod.item.SealedChamberItem;
import com.mathmod.item.TracerItem;
import com.mathmod.program.ChoirCast;
import com.mathmod.program.CipherValues;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.registry.ModBlockEntities;
import com.mathmod.ritual.Carriage;
import com.mathmod.ritual.GreatDrill;
import com.mathmod.ritual.GreatSpread;
import com.mathmod.ritual.GroundWork;
import com.mathmod.ritual.HarmonicChoir;
import com.mathmod.ritual.KeptCircle;
import com.mathmod.ritual.NetworkCenter;
import com.mathmod.ritual.NetworkCenters;
import com.mathmod.ritual.PathBook;
import com.mathmod.ritual.PathWords;
import com.mathmod.ritual.RitualAltar;
import com.mathmod.ritual.SightLine;
import com.mathmod.ritual.SunCourse;
import com.mathmod.ritual.SunHour;
import com.mathmod.ritual.SunLine;
import com.mathmod.ritual.Tracer;
import com.mathmod.ritual.TriangulationNet;
import com.mathmod.scene.RitualScenes;
import com.mathmod.seal.SealCircle;
import com.mathmod.seal.SealHaul;
import com.mathmod.tables.Ranges;
import com.mathmod.util.NamespacedId;
import com.mathmod.world.OwnWorlds;
import com.mathmod.world.WorldWords;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class RuneAnchorBlock extends BaseEntityBlock {
    public static final MapCodec<RuneAnchorBlock> CODEC = BlockBehaviour.simpleCodec(RuneAnchorBlock::new);

    /** The altar around the Anchor keeps its circle, and the time for it is paid. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public RuneAnchorBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor
                ? anchor.signalPower()
                : 0;
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return getSignal(state, level, pos, direction);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor
                && level instanceof ServerLevel serverLevel ? anchor.comparator(serverLevel) : 0;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor) {
            anchor.refreshSignal(level);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (level instanceof ServerLevel serverLevel && !state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor) {
                for (int slot = 0; slot < anchor.offerings().getSlots(); slot++) {
                    popResource(level, pos, anchor.offerings().getStackInSlot(slot));
                }
                anchor.melter().forget(serverLevel, pos);
                popResource(level, pos, anchor.chamber().seal(serverLevel, pos));
                anchor.written().flatMap(WrittenCipher::floor).ifPresent(pixels -> CipherFloor.erase(serverLevel, pos, pixels));
                anchor.profile().filter(GreatProfile::stands).ifPresent(profile -> GreatArcs.restore(serverLevel, pos, profile, null));
                anchor.passage().forget(serverLevel, pos);
                anchor.solid().ifPresent(solid -> SolidPieces.restore(serverLevel, pos, solid, null));
            }
            PathBook.of(serverLevel).forget(serverLevel, pos);
            TriangulationNet.of(serverLevel).remove(pos);
            NetworkCenters.drop(serverLevel, pos);
            NetworkCenters.changed(serverLevel, pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RuneAnchorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.RUNE_ANCHOR.get(),
                (tickLevel, pos, tickState, anchor) -> RuneAnchorBlockEntity.serverTick((ServerLevel) tickLevel, pos, anchor));
    }

    @Override
    protected ItemInteractionResult useItemOn(
            ItemStack stack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hitResult
    ) {
        if (stack.getItem() instanceof InstrumentItem || stack.getItem() instanceof PlumbItem || stack.getItem() instanceof TracerItem || stack.getItem() instanceof LearnedItem) {
            // The Anchor is the middle of the drawing: the instrument is laid on it instead of enacting the proof.
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.getItem() instanceof SealedChamberItem) {
            if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor
                    && anchor.chamber().unseal(serverPlayer.serverLevel(), anchor, serverPlayer, stack)) {
                stack.shrink(1);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!(stack.getItem() instanceof ChalkItem)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor) {
            ChalkItem.useOnAnchor(anchor, serverPlayer, stack);
        }

        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            BlockHitResult hitResult
    ) {
        if (!level.isClientSide && level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            if (level.getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor) {
                if (player.isSecondaryUseActive()) {
                    if ((anchor.hasProgram() || !anchor.leadsHome() && anchor.world().isEmpty() && !anchor.isDoorway() && !anchor.isShoal() && anchor.carrying().isEmpty() && anchor.singing().isEmpty())
                            && (anchor.drawing().hasChalk() || !anchor.hides(serverPlayer) && (anchor.great().isPresent() || anchor.hasCipher() && anchor.isCipherWhole()))) {
                        RitualScenes.open(serverPlayer, pos);
                    } else {
                        List<Component> lines = describe(serverPlayer, anchor);
                        lines.forEach(line -> serverPlayer.displayClientMessage(line, lines.size() == 1));
                    }
                } else {
                    ProgramExecutionResult result = anchor.execute(serverLevel, serverPlayer);
                    Optional<RitualAltar> incomplete = result.success() || anchor.turnedOff(serverLevel).isPresent() ? Optional.empty()
                            : anchor.altar(serverLevel).filter(altar -> !altar.complete());
                    // The report goes to the chat, which would cover the line above the hotbar.
                    incomplete.ifPresentOrElse(altar -> altar.report(serverPlayer, pos), () -> serverPlayer.displayClientMessage(
                            ProgramMessageComponents.executionResult(result),
                            !GreatDrill.shows(result) && !GroundWork.shows(result) && !Carriage.shows(result) && !Plotter.shows(result)
                    ));
                    if (!result.success() && !anchor.hasProgram() && anchor.missingPixel().isPresent()) {
                        AnchorCircle.pointAt(serverPlayer, pos, anchor.missingPixel().get());
                    } else if (!result.success() && anchor.program().filter(AnchorFigure::usedBy).isPresent()) {
                        AnchorFigure.pointAt(serverPlayer, pos, AnchorFigure.read(serverLevel, pos));
                    } else if (!anchor.hasProgram() && anchor.network().speaks()) {
                        AnchorCircle.pointAt(serverPlayer, pos, NetworkWords.trouble(anchor.network()));
                    } else if (!anchor.hasProgram()) {
                        AnchorCircle.pointAt(serverPlayer, pos, anchor.circle());
                    }
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** What an Anchor and its drawing do, cost and lack. What has a place in the world is also shown there. */
    public static List<Component> describe(ServerPlayer player, RuneAnchorBlockEntity anchor) {
        if (anchor.hides(player)) {
            // What it lacks or refused would tell what it does.
            return List.of(anchor.cipherLine(player));
        }
        List<Component> lines = new ArrayList<>(describeDrawing(player, anchor));
        // Whoever gets such a curve may see the pieces that made it.
        DrawnFigures.curves(anchor.said()).stream().filter(Curve.Traced.class::isInstance).map(curve -> Tracer.words(((Curve.Traced) curve).machine())).forEach(pieces -> {
            lines.add(Component.translatable(Tracer.KEY + "made_by"));
            lines.addAll(pieces);
        });
        lines.addAll(ContourWheels.describe(player.serverLevel(), anchor.getBlockPos(), anchor.said()));
        ServerLevel level = player.serverLevel();
        anchor.turnedOff(level).ifPresent(ritual -> lines.addFirst(ritual.line()));
        // A drawing that cannot be read says so by itself.
        if (anchor.hasProgram() || anchor.great().isPresent() || anchor.circle().trouble() == null && anchor.network().trouble() == null) {
            anchor.refusal().ifPresent(result -> lines.add(Component.translatable(
                    "block.mathmod.rune_anchor.last_refused", ProgramMessageComponents.executionResult(result))));
        }
        if (anchor.notes()) {
            ChalkWave.lacks(level, anchor.getBlockPos()).or(anchor::told).ifPresent(lines::add);
        }
        if (anchor.isCompared(level)) {
            AnchorState state = anchor.state(level);
            lines.add(Component.translatable("block.mathmod.rune_anchor.comparator", state.signal(), Component.translatable(state.translationKey())));
        }
        return lines;
    }

    private static List<Component> describeDrawing(ServerPlayer player, RuneAnchorBlockEntity anchor) {
        if (anchor.leadsHome()) {
            return List.of(Component.translatable(OwnWorlds.KEY + "leads_home"));
        }
        if (anchor.isPlotter() || anchor.plotter().draws()) {
            return anchor.plotter().describe(player, anchor);
        }
        if (!anchor.hasProgram() && anchor.world().isPresent()) {
            return WorldWords.describe(player.serverLevel(), anchor);
        }
        if (!anchor.hasProgram() && anchor.isDoorway()) {
            return anchor.passage().describe(player.serverLevel(), anchor);
        }
        if (!anchor.hasProgram() && anchor.carrying().isPresent()) {
            return anchor.carriage().describe(player, anchor);
        }
        if (!anchor.hasProgram() && anchor.isShoal()) {
            return anchor.slow().describe(anchor);
        }
        if (anchor.singing().isPresent()) {
            List<Component> sings = ChoirCast.describe(player.serverLevel(), anchor.getBlockPos(), anchor.singing().get(), player);
            anchor.solid().filter(form -> !form.lost().isEmpty()).ifPresent(form -> sings.add(1, OverheadWords.wound(form)));
            return sings;
        }
        if (!anchor.hasProgram() && anchor.great().isPresent()) {
            GreatFigure figure = anchor.great().get();
            return GreatWords.describe(figure, GreatFigures.read(player.serverLevel(), anchor.getBlockPos(), figure), GreatWords.Upright.of(anchor),
                    anchor.isSpread() ? GreatSpread.describe(player, anchor) : anchor.isMelter() ? anchor.melter().describe(player.serverLevel(), anchor) : anchor.isDescent() ? anchor.descent().describe(player.serverLevel(), anchor) : anchor.isDrill() ? anchor.drill().describe(player.serverLevel(), anchor) : anchor.isNexus(player.serverLevel()) ? anchor.center().describeNexus(player, anchor) : OverheadWords.ward(player.serverLevel(), anchor));
        }
        if (anchor.isChamber()) {
            return anchor.chamber().describe(player.serverLevel(), anchor);
        }
        if (anchor.alloy().isPresent()) {
            return AlloyWords.describe(anchor.alloy().get());
        }
        if (anchor.isRoll()) {
            return RollWords.describe(anchor.roll(), player);
        }
        if (anchor.isRebound()) {
            List<Component> lines = new ArrayList<>(anchor.rebounds().describe(player.serverLevel(), anchor));
            lines.add(AnchorDrawing.describe(anchor.said()));
            offerings(anchor).ifPresent(lines::add);
            return lines;
        }
        if (!anchor.hasProgram() && anchor.network().speaks()) {
            return describeNetwork(player, anchor);
        }
        if (!anchor.hasProgram() && anchor.missingPixel().isPresent()) {
            AnchorCircle.pointAt(player, anchor.getBlockPos(), anchor.missingPixel().get());
            return List.of(anchor.cipherLine(player), Component.translatable("cipher.mathmod.broken", AnchorFigure.place(anchor.missingPixel().get())));
        }
        boolean reads = !anchor.hasProgram() && anchor.circle().speaks();
        List<Component> turned = anchor.lathe().describe(player, anchor);
        List<Component> lines = new ArrayList<>(reads ? AnchorCircle.describe(anchor.circle(), () -> anchor.price(player.serverLevel()))
                : turned.isEmpty() ? List.of(theorem(anchor)) : turned);
        if (reads) {
            cipherLine(player, anchor).ifPresent(lines::addFirst);
            AnchorCircle.pointAt(player, anchor.getBlockPos(), anchor.circle());
            CipherValues.all(anchor.circle(), player.serverLevel(), anchor.getBlockPos())
                    .forEach((counts, value) -> lines.add(Component.translatable("cipher.mathmod.counts_now", counts.name(), value, Mark.MOST_DOTS)));
            lines.addAll(AnchorCircle.readings(anchor.circle(), player.serverLevel(), anchor.getBlockPos()));
            anchor.fallLine().filter(line -> anchor.circle().found()).ifPresent(line -> lines.addAll(AnchorCircle.fall(anchor.circle(), Falls.of(player.serverLevel(), anchor.getBlockPos(), line))));
            isolated(anchor).ifPresent(lines::add);
            signal(anchor).ifPresent(lines::add);
            if (SealHaul.says(anchor.circle())) {
                lines.add(Component.translatable("block.mathmod.rune_anchor.circle.sealed_here", SealHaul.around(player.serverLevel(), anchor.getBlockPos(), anchor.circle()).size(), Ranges.SEALS_CARRIED.count()));
            }
            if (SealCircle.says(anchor.circle())) {
                lines.add(Component.translatable("block.mathmod.rune_anchor.circle.seals_here", SealCircle.around(player.serverLevel(), anchor.getBlockPos(), anchor.circle()).size(), Ranges.SEALED_AT_ONCE.count()));
            }
            KeptCircle.of(anchor.now(player.serverLevel()).orElse(anchor.circle())).ifPresent(kept -> lines.addAll(anchor.ritual().describe(player, anchor.getBlockPos(), kept)));
            SightLine.of(anchor.circle()).ifPresent(line -> lines.addAll(anchor.corner().describe(player, anchor.getBlockPos(), line)));
            SunLine.of(anchor.circle()).ifPresent(line -> lines.addAll(anchor.gnomon().describe(player, anchor, line)));
            SunHour.of(anchor.circle()).ifPresent(hour -> lines.addAll(SunCourse.describe(player, anchor, hour)));
            lines.addAll(HarmonicChoir.describe(player.serverLevel(), anchor));
            lines.addAll(OverheadWords.describe(player.serverLevel(), anchor));
            lines.addAll(PathWords.describe(player.serverLevel(), anchor));
            lines.addAll(anchor.rebounds().describe(player.serverLevel(), anchor));
        }
        if (!reads || !anchor.circle().found()) {
            if (anchor.drawing().hasChalk()) {
                lines.add(AnchorDrawing.describe(anchor.said()));
            }
            if (!anchor.drawing().marks().isEmpty()) {
                lines.add(AnchorDrawing.describeMarks(anchor.drawing()));
            }
        }
        if (!reads && turned.isEmpty()) {
            figure(player, anchor).ifPresent(lines::add);
        }
        if (anchor.hasProgram() && anchor.circle().speaks()) {
            lines.add(Component.translatable("block.mathmod.rune_anchor.circle.silent"));
        }
        if (anchor.hasProgram()) {
            anchor.environmentalReport().ifPresent(report -> addEnvironmentalReport(lines, report));
        }
        offerings(anchor).ifPresent(lines::add);
        return lines;
    }

    /** The name of the Cipher here, or of the one that this circle is in some size. */
    private static Optional<Component> cipherLine(ServerPlayer player, RuneAnchorBlockEntity anchor) {
        if (anchor.hasCipher()) {
            return Optional.of(anchor.cipherLine(player));
        }
        return ChalkFunction.dyed(anchor.circle()).flatMap(function -> CipherScribe.book(player).ciphers().stream()
                .filter(cipher -> cipher.drawn().isEmpty() && cipher.isLike(function)).findFirst()).map(cipher -> Component.translatable("cipher.mathmod.is_like", cipher.name()));
    }

    private static Optional<Component> isolated(RuneAnchorBlockEntity anchor) {
        return anchor.isIsolated() ? Optional.of(Component.translatable("block.mathmod.rune_anchor.circle.fall_waxed")) : Optional.empty();
    }

    private static List<Component> describeNetwork(ServerPlayer player, RuneAnchorBlockEntity anchor) {
        BlockPos pos = anchor.getBlockPos();
        List<Component> lines = new ArrayList<>(NetworkWords.describe(player.serverLevel(), pos, anchor.network()));
        AnchorCircle.pointAt(player, pos, NetworkWords.trouble(anchor.network()));
        anchor.fallLine().filter(line -> anchor.network().found()).ifPresent(line -> {
            Falls falls = Falls.of(player.serverLevel(), pos, line);
            lines.add(AnchorCircle.fall(falls));
            lines.add(anchor.network().errands().stream().anyMatch(Errand::heats)
                    ? Component.translatable("block.mathmod.rune_anchor.circle.fall_oven", Heater.warm(player.serverLevel(), pos), Mark.MOST_DOTS, Heater.percent(player.serverLevel(), pos))
                    : Component.translatable("block.mathmod.rune_anchor.circle.fall_engine", HeatEngine.cold(player.serverLevel(), pos)));
        });
        anchor.network().errands().stream().filter(errand -> errand.drops() || errand.condenses()).findFirst().ifPresent(errand -> lines.add(errand.condenses() || MatterEngine.holds(player.serverLevel(), pos)
                ? MatterEngine.describe(player.serverLevel(), pos, errand) : HeightEngine.describe(player.serverLevel(), pos, errand)));
        isolated(anchor).ifPresent(lines::add);
        lines.addAll(PathWords.describe(player.serverLevel(), anchor));
        anchor.acting().flatMap(list -> NetworkCenters.of(player.serverLevel(), pos).flatMap(NetworkCenter::lists)
                .map(area -> EachCast.of(player.serverLevel(), pos, list, area, player))).ifPresent(cast -> lines.addAll(cast.describe()));
        if (NetworkCenter.says(anchor.network())) {
            lines.addAll(anchor.center().describe(player, pos, anchor.network(), anchor.altar(player.serverLevel())));
        }
        if (anchor.isGroundWork()) {
            lines.addAll(anchor.ground().describe(player.serverLevel(), anchor));
        }
        offerings(anchor).ifPresent(lines::add);
        return lines;
    }

    private static Optional<Component> offerings(RuneAnchorBlockEntity anchor) {
        Map<String, Integer> kept = new LinkedHashMap<>();
        for (int slot = 0; slot < anchor.offerings().getSlots(); slot++) {
            ItemStack stack = anchor.offerings().getStackInSlot(slot);
            if (!stack.isEmpty()) {
                kept.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount(), Integer::sum);
            }
        }
        return kept.isEmpty() ? Optional.empty()
                : Optional.of(Component.translatable("block.mathmod.rune_anchor.offerings", ProgramMessageComponents.selectors(kept)));
    }

    private static Component theorem(RuneAnchorBlockEntity anchor) {
        if (!anchor.hasProgram()) {
            return Component.translatable("block.mathmod.rune_anchor.status_empty");
        }
        Component presetName = anchor.programPreset()
                .map(preset -> Component.translatable(preset.displayNameKey()))
                .orElse(Component.translatable("block.mathmod.rune_anchor.preset.unknown"));
        int power = anchor.signalPower();
        return power > 0
                ? Component.translatable("block.mathmod.rune_anchor.status_signal", presetName, power, signalSeconds(anchor))
                : Component.translatable("block.mathmod.rune_anchor.status", presetName);
    }

    private static Optional<Component> signal(RuneAnchorBlockEntity anchor) {
        return anchor.signalPower() == 0 ? Optional.empty() : Optional.of(Component.translatable(
                "block.mathmod.rune_anchor.circle.status_signal", anchor.signalPower(), signalSeconds(anchor)));
    }

    private static long signalSeconds(RuneAnchorBlockEntity anchor) {
        return Math.max(1L, (anchor.signalRemainingTicks() + 19L) / 20L);
    }

    /** Also shown on an empty Anchor, so a drawing can be checked before the inscription. */
    private static Optional<Component> figure(ServerPlayer player, RuneAnchorBlockEntity anchor) {
        ChalkFigure.Reading reading = AnchorFigure.read(player.serverLevel(), anchor.getBlockPos());
        if (reading.problem() == ChalkFigure.Problem.NO_CORNERS
                && anchor.program().filter(AnchorFigure::usedBy).isEmpty()) {
            return Optional.empty();
        }
        AnchorFigure.pointAt(player, anchor.getBlockPos(), reading);
        return Optional.of(AnchorFigure.describe(reading));
    }

    private static void addEnvironmentalReport(List<Component> lines, EnvironmentalSampleReport report) {
        lines.add(Component.translatable(
                "block.mathmod.rune_anchor.environment_report.header",
                report.generation(), report.sampleCount(), report.signal(),
                channelName(report.dominantChannel())
        ));
        report.intensities().entrySet().stream().sorted(java.util.Map.Entry.comparingByKey()).forEach(entry ->
                lines.add(Component.translatable(
                        "block.mathmod.rune_anchor.environment_report.channel",
                        channelName(entry.getKey()),
                        Component.translatable("environment.mathmod.intensity." + entry.getValue().serializedName())
                ))
        );
    }

    private static Component channelName(NamespacedId channel) {
        return switch (channel.toString()) {
            case "mathmod:spatial", "mathmod:stability", "mathmod:vitality" ->
                    Component.translatable("environment.mathmod.channel." + channel.path());
            default -> Component.literal(channel.toString());
        };
    }
}
