package com.mathmod.scene;

import com.mathmod.alloy.AlloyWords;
import com.mathmod.block.GreatArcs;
import com.mathmod.block.RitualSheetBlockEntity;
import com.mathmod.block.RuneAnchorBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieces;
import com.mathmod.dimension.DimensionConstantsServices;
import com.mathmod.drawing.ChalkPlan;
import com.mathmod.errand.NetworkWords;
import com.mathmod.figure.ChalkWave;
import com.mathmod.great.ChamberWords;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatFigures;
import com.mathmod.great.GreatProfile;
import com.mathmod.great.GreatReading;
import com.mathmod.great.GreatWords;
import com.mathmod.great.RollWords;
import com.mathmod.library.Gives;
import com.mathmod.library.RitualLibrary;
import com.mathmod.library.RitualTags;
import com.mathmod.network.LibraryPayload;
import com.mathmod.network.RitualScenePayload;
import com.mathmod.network.RitualStatePayload;
import com.mathmod.program.CircleProgram;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.registry.ModBlocks;
import com.mathmod.ritual.PieceAbove;
import com.mathmod.ritual.Ritual;
import com.mathmod.ritual.Rebounds;
import com.mathmod.ritual.RitualAltar;
import com.mathmod.ritual.RitualEffects;
import com.mathmod.ritual.RitualGauges;
import com.mathmod.ritual.RitualLinks;
import com.mathmod.scene.RitualScene.Gap;
import com.mathmod.screen.NetworkBoardMenu;
import com.mathmod.structure.Built;
import com.mathmod.structure.StructureScan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/** Reads the drawings of the world into scenes, for the players who look at them. Nothing is kept. */
public final class RitualScenes {
    private static final String KEY = "screen.mathmod.ritual_scene.";
    /** Blocks past the arm of a player at which a drawing can still be changed. */
    private static final double REACH = 8.0D;

    private RitualScenes() {
    }

    /** Opens the screen of the drawing that a player touched. */
    public static void open(ServerPlayer player, BlockPos pos) {
        send(player, pos, true);
    }

    /** @param open false for a screen that is already there, and only asks for news */
    public static void send(ServerPlayer player, BlockPos pos, boolean open) {
        if (mayLook(player, pos)) {
            read(player, pos).ifPresent(scene -> PacketDistributor.sendToPlayer(player, new RitualScenePayload(scene, open)));
        }
    }

    /** Only how the ritual goes, which an open screen asks for several times a second. */
    public static void sendState(ServerPlayer player, BlockPos pos) {
        if (mayLook(player, pos)) {
            gauges(player.serverLevel(), pos).ifPresent(gauges -> PacketDistributor.sendToPlayer(player, new RitualStatePayload(pos, gauges)));
        }
    }

    /** Shows the player what the note of this Anchor would wake. */
    public static void rehearse(ServerPlayer player, BlockPos pos) {
        if (mayLook(player, pos) && player.serverLevel().getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor && anchor.notes()) {
            ChalkWave.rehearse(player, anchor);
        }
    }

    /** Opens the library, with the nearest drawing in front, or the guide when there is none. @return false when there is none */
    public static boolean openLibrary(ServerPlayer player) {
        Optional<BlockPos> nearest = RitualLibrary.nearest(player);
        nearest.ifPresent(pos -> {
            open(player, pos);
            sendLibrary(player, true);
        });
        if (nearest.isEmpty()) {
            PacketDistributor.sendToPlayer(player, new LibraryPayload(List.of(), true));
        }
        return nearest.isPresent();
    }

    public static void sendLibrary(ServerPlayer player, boolean open) {
        RitualTags.forgetLost(player);
        PacketDistributor.sendToPlayer(player, new LibraryPayload(RitualLibrary.of(player), open));
    }

    private static Optional<List<Gauge>> gauges(ServerLevel level, BlockPos pos) {
        return switch (level.getBlockEntity(pos)) {
            case RuneAnchorBlockEntity anchor -> Optional.of(RitualGauges.of(level, anchor, true));
            case RitualSheetBlockEntity sheet -> Optional.of(RitualGauges.of(level, sheet));
            case null, default -> Optional.empty();
        };
    }

    /** What the library lists, or the player can change. */
    public static boolean mayLook(ServerPlayer player, BlockPos pos) {
        return (reaches(player, pos) || RitualLibrary.lists(player, pos))
                && !(player.serverLevel().getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor && anchor.hides(player));
    }

    /** From nearby, or through a board that lists it. */
    public static boolean reaches(ServerPlayer player, BlockPos pos) {
        return player.serverLevel().isLoaded(pos) && (player.canInteractWithBlock(pos, REACH)
                || player.containerMenu instanceof NetworkBoardMenu board && board.stillValid(player) && board.shows(pos));
    }

    public static Optional<RitualScene> read(ServerPlayer player, BlockPos pos) {
        return switch (player.serverLevel().getBlockEntity(pos)) {
            case RuneAnchorBlockEntity anchor -> Optional.of(anchor(player, anchor).under(PieceAbove.of(player.serverLevel(), anchor)));
            case RitualSheetBlockEntity sheet -> sheet.errand().map(errand -> {
                List<Component> words = new ArrayList<>(List.of(PieceLinks.figure(0, NetworkWords.errand(errand))));
                if (!errand.stores()) {
                    words.add(NetworkWords.report(player.serverLevel(), pos, 0, errand).line());
                }
                return new RitualScene(pos, true, sheet.getBlockState().getBlock().getName(), words, sheet.drawing(), ChalkPlan.NONE, true, 0, 0, List.of(),
                        RitualGauges.of(player.serverLevel(), sheet), RitualEffects.of(player.serverLevel(), sheet), RitualLinks.of(player, sheet));
            });
            case null, default -> Optional.empty();
        };
    }

    private static RitualScene anchor(ServerPlayer player, RuneAnchorBlockEntity anchor) {
        ServerLevel level = player.serverLevel();
        BlockPos pos = anchor.getBlockPos();
        List<Component> words = new ArrayList<>(RuneAnchorBlock.describe(player, anchor));
        if (!anchor.hasProgram() && anchor.great().isPresent()) {
            return great(player, anchor, anchor.great().get(), words);
        }
        if (anchor.isChamber()) {
            return chamber(player, anchor, words);
        }
        Optional<RitualAltar> altar = anchor.altar(level);
        altar.filter(standing -> !standing.complete()).ifPresent(standing -> words.addAll(standing.lines(DimensionConstantsServices.forLevel(level))));
        if (altar.isEmpty() && !anchor.hasProgram() && anchor.circle().found()) {
            ProgramMessageComponents.dimensionStrengths(CircleProgram.of(anchor.circle()), DimensionConstantsServices.forPlace(level, pos.getCenter())).ifPresent(words::add);
        }
        String title = altar.map(RitualAltar::ritual).map(Ritual::titleKey).orElseGet(() -> KEY
                + (anchor.isGroundWork() ? anchor.network().harvest().isPresent() ? "haul" : "turn" : !anchor.hasProgram() && anchor.network().speaks() ? "network" : !anchor.hasProgram() && anchor.circle().found() ? "circle" : "drawing"));
        return new RitualScene(pos, false, altar.isEmpty() && !anchor.hasProgram() && anchor.hasCipher() ? anchor.cipherLine(player) : Component.translatable(anchor.isRoll() ? RollWords.TITLE : anchor.alloy().isPresent() ? AlloyWords.TITLE : anchor.isRebound() && altar.isEmpty() ? Rebounds.KEY + "title" : title), words, anchor.said(), anchor.plan(), !anchor.hasProgram(),
                altar.map(standing -> standing.rule().radius()).orElse(0), altar.map(standing -> standing.rule().height()).orElse(0),
                Stream.concat(altar.map(standing -> gaps(pos, standing)).orElse(List.of()).stream(), lost(anchor)).limit(RitualScene.MOST_GAPS).toList(), RitualGauges.of(level, anchor, true), RitualEffects.of(player, anchor),
                RitualLinks.of(player, anchor));
    }

    private static RitualScene chamber(ServerPlayer player, RuneAnchorBlockEntity anchor, List<Component> words) {
        Optional<GreatProfile> profile = anchor.profile();
        return new RitualScene(anchor.getBlockPos(), false, Component.translatable(ChamberWords.TITLE), words, anchor.drawing(), anchor.plan(), true,
                profile.map(GreatProfile::radius).orElse(0), profile.map(guide -> guide.top() + 1).orElse(0), over(player.serverLevel(), anchor).toList(),
                RitualGauges.of(player.serverLevel(), anchor, true), Effect.NONE, RitualLinks.of(player, anchor));
    }

    /** Any firm block will do for the outline that stands, so its places are only framed. */
    private static Stream<Gap> over(ServerLevel level, RuneAnchorBlockEntity anchor) {
        BlockPos pos = anchor.getBlockPos();
        return anchor.profile().filter(guide -> !guide.stands()).stream().flatMap(guide -> guide.missing(GreatArcs.standing(level, pos, guide)).stream()
                .map(cell -> GreatArcs.place(pos, guide, cell)).map(place -> new Gap(place, Blocks.AIR, !level.getBlockState(place).canBeReplaced())));
    }

    private static RitualScene great(ServerPlayer player, RuneAnchorBlockEntity anchor, GreatFigure figure, List<Component> words) {
        ServerLevel level = player.serverLevel();
        BlockPos pos = anchor.getBlockPos();
        GreatReading reading = GreatFigures.read(level, pos, figure);
        List<Double> rooms = GreatFigures.rooms(level, pos, figure);
        double room = rooms.stream().mapToDouble(Double::doubleValue).max().orElseThrow();
        List<Gap> gaps = reading.corners().stream().flatMap(corner -> {
            BlockPos place = GreatFigures.place(pos, figure, corner.index());
            boolean stands = level.getBlockState(place).is(ModBlocks.RUNE_ANCHOR.get());
            boolean cistern = corner.question() != null && corner.question().takes() == Gives.REMAINDER;
            return corner.given().isPresent() ? corner.right() ? Stream.<Gap>empty() : Stream.of(new Gap(place, Blocks.AIR, true))
                    : stands && !cistern ? Stream.<Gap>empty()
                    : Stream.of(new Gap(place, cistern ? ModBlocks.REMAINDER_CISTERN.get() : ModBlocks.RUNE_ANCHOR.get(), !level.getBlockState(place).canBeReplaced()));
        }).toList();
        Optional<GreatProfile> profile = anchor.profile();
        return new RitualScene(pos, false, Component.translatable(GreatWords.titleKey(reading)), words, figure.sides(true, rooms), ChalkPlan.NONE, true,
                (int) Math.ceil(figure.radius() + room), profile.map(circle -> circle.top() + 1).orElse(1), Stream.concat(gaps.stream(), over(level, anchor)).toList(), RitualGauges.of(level, anchor, true), Effect.NONE, RitualLinks.of(player, anchor),
                Optional.of(new RitualScene.Great(figure, rooms, reading.corners().stream().sorted(Comparator.comparing(GreatReading.Corner::index)).map(GreatReading.Corner::given).toList(), profile, anchor.isSpread(), anchor.spread().verb())), Optional.empty());
    }

    /** What breaks the symmetry, and what answers for the ritual but not as it should. */
    private static List<Gap> gaps(BlockPos anchor, RitualAltar altar) {
        return Stream.concat(
                altar.lacks().stream().flatMap(lack -> lack.cells().stream()).map(mismatch -> gap(anchor, mismatch)),
                altar.testimony().agree() ? Stream.<Gap>empty()
                        : altar.testimony().wrong().stream().map(cell -> new Gap(StructureScan.at(anchor, cell), Blocks.AIR, true)))
                .limit(RitualScene.MOST_GAPS).toList();
    }

    /** Chalk that is gone from a piece that still holds. */
    private static Stream<Gap> lost(RuneAnchorBlockEntity anchor) {
        return anchor.solid().stream().flatMap(form -> form.lost().stream().map(node -> new Gap(SolidPieces.place(anchor.getBlockPos(), node),
                (form.nodes().contains(node) ? ModBlocks.CHALK_NODE : ModBlocks.CHALK_BAR).get(), false)));
    }

    private static Gap gap(BlockPos anchor, Built.Mismatch mismatch) {
        Block expected = mismatch.expected() == null ? Blocks.AIR : BuiltInRegistries.BLOCK.get(ResourceLocation.parse(mismatch.expected()));
        return new Gap(StructureScan.at(anchor, mismatch.cell()), expected, mismatch.found() != null);
    }
}
