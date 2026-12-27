package com.mathmod.worldgen;

import com.mathmod.MathMod;
import com.mathmod.ruin.Ruin;
import com.mathmod.ruin.SmallRuins;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.ChunkResult;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Looks for the nearest ruin that no map leads to, a little in each tick. The search of the game holds the server until it is
 * done, which took up to 5 seconds. This one asks for one place after another, and lets the game work them out in the background.
 */
public final class RuinSearch {
    /** Safety, not balance: how long one tick goes on before the rest waits for the next one. */
    private static final long NANOS_PER_TICK = 2_000_000L;
    private static final int TRIES = 3;
    /** Keeps what was asked for until it is ready. */
    private static final TicketType<ChunkPos> TICKET = TicketType.create("mathmod_ruin_search", Comparator.comparingLong(ChunkPos::toLong), 1_200);

    public record Found(Ruin ruin, BlockPos origin, StructureStart start) {
    }

    private record Place(ChunkPos chunk, RandomSpreadStructurePlacement placement, Map<Structure, Ruin> ruins, double distance) {
    }

    private final ServerLevel level;
    private final List<Place> places = new ArrayList<>();
    private int next;
    /** The first place from {@link #next} on where a ruin may be. */
    private CompletableFuture<Integer> skipping;
    private volatile boolean stopped;
    private int tries;
    private Found candidate;
    private ChunkStatus asked;
    private CompletableFuture<ChunkResult<ChunkAccess>> answer;
    private Found found;

    /** @param blocks how far to look, along the ground */
    public RuinSearch(ServerLevel level, BlockPos from, List<Ruin> ruins, int blocks) {
        this.level = level;
        if (!level.structureManager().shouldGenerateStructures()) {
            return;
        }
        Registry<Structure> structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        Map<RandomSpreadStructurePlacement, Map<Structure, Ruin>> placements = new LinkedHashMap<>();
        for (Ruin ruin : ruins.stream().filter(SmallRuins::generates).toList()) {
            Optional<Holder.Reference<Structure>> structure = structures.getHolder(id(ruin));
            structure.ifPresent(holder -> state.getPlacementsForStructure(holder).forEach(placement -> {
                if (placement instanceof RandomSpreadStructurePlacement spread) {
                    placements.computeIfAbsent(spread, any -> new LinkedHashMap<>()).put(holder.value(), ruin);
                }
            }));
        }
        ChunkPos here = new ChunkPos(from);
        placements.forEach((placement, kinds) -> {
            int cells = blocks / (placement.spacing() * 16) + 1;
            for (int x = -cells; x <= cells; x++) {
                for (int z = -cells; z <= cells; z++) {
                    ChunkPos chunk = placement.getPotentialStructureChunk(state.getLevelSeed(), here.x + x * placement.spacing(), here.z + z * placement.spacing());
                    double distance = Math.hypot(chunk.getMiddleBlockX() - from.getX(), chunk.getMiddleBlockZ() - from.getZ());
                    if (distance <= blocks) {
                        places.add(new Place(chunk, placement, kinds, distance));
                    }
                }
            }
        });
        places.sort(Comparator.comparingDouble(Place::distance));
    }

    private static ResourceKey<Structure> id(Ruin ruin) {
        return ResourceKey.create(Registries.STRUCTURE, MathMod.id("small_ruin_" + ruin.getSerializedName()));
    }

    /** Goes on for a moment. @return true when the search is over */
    public boolean tick() {
        long start = System.nanoTime();
        while (found == null && next < places.size() && System.nanoTime() - start < NANOS_PER_TICK) {
            Place place = places.get(next);
            if (answer == null) {
                if (candidate == null) {
                    if (skipping == null) {
                        int first = next;
                        skipping = CompletableFuture.supplyAsync(() -> possible(first), Util.backgroundExecutor());
                    }
                    if (!skipping.isDone()) {
                        return false;
                    }
                    next = skipping.isCompletedExceptionally() ? places.size() : skipping.join();
                    if (next >= places.size()) {
                        break;
                    }
                    place = places.get(next);
                }
                ask(place.chunk(), candidate == null ? ChunkStatus.STRUCTURE_STARTS : ChunkStatus.STRUCTURE_REFERENCES);
                return false;
            }
            if (!answer.isDone()) {
                return false;
            }
            ChunkAccess chunk = answer.isCompletedExceptionally() ? null : answer.join().orElse(null);
            answer = null;
            if (chunk == null) {
                // The game gave this place up. It is asked again, but not for ever.
                if (++tries >= TRIES) {
                    skip(place);
                }
            } else if (candidate == null) {
                candidate = in(place, chunk);
                if (candidate == null) {
                    skip(place);
                }
            } else {
                // Its neighbors are known now, and a ruin gives way to any other structure.
                if (stands(candidate)) {
                    found = candidate;
                }
                skip(place);
            }
        }
        return found != null || next >= places.size();
    }

    private void skip(Place place) {
        release(place.chunk());
        candidate = null;
        tries = 0;
        next++;
        skipping = null;
    }

    /** Runs in the background, as the making of the world itself does. It looks at the land, and at nothing that is already built. */
    private int possible(int first) {
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        int at = first;
        while (at < places.size() && !stopped) {
            Place place = places.get(at);
            if (place.placement().isStructureChunk(state, place.chunk().x, place.chunk().z) && place.ruins().keySet().stream().anyMatch(structure ->
                    structure.findValidGenerationPoint(new Structure.GenerationContext(level.registryAccess(), generator, generator.getBiomeSource(), state.randomState(),
                            level.getStructureManager(), state.getLevelSeed(), place.chunk(), level, structure.biomes()::contains)).isPresent())) {
                return at;
            }
            at++;
        }
        return at;
    }

    private Found in(Place place, ChunkAccess chunk) {
        for (Map.Entry<Structure, Ruin> kind : place.ruins().entrySet()) {
            StructureStart start = level.structureManager().getStartForStructure(SectionPos.bottomOf(chunk), kind.getKey(), chunk);
            if (start != null && start.isValid() && start.canBeReferenced()) {
                for (StructurePiece piece : start.getPieces()) {
                    if (piece instanceof SmallRuinPiece ruin) {
                        return new Found(kind.getValue(), ruin.origin(), start);
                    }
                }
            }
        }
        return null;
    }

    private boolean stands(Found ruin) {
        return ruin.start().getPieces().stream().noneMatch(piece -> piece instanceof SmallRuinPiece small && small.taken(level));
    }

    /** Asked from the server thread, the game would wait for the answer. Asked from another one, it goes on. */
    private void ask(ChunkPos chunk, ChunkStatus status) {
        release(chunk);
        asked = status;
        level.getChunkSource().addRegionTicket(TICKET, chunk, distance(status), chunk);
        answer = CompletableFuture.supplyAsync(() -> level.getChunkSource().getChunkFuture(chunk.x, chunk.z, status, true), Util.backgroundExecutor())
                .thenCompose(future -> future);
    }

    private void release(ChunkPos chunk) {
        if (asked != null) {
            level.getChunkSource().removeRegionTicket(TICKET, chunk, distance(asked), chunk);
            asked = null;
        }
    }

    private static int distance(ChunkStatus status) {
        return ChunkLevel.byStatus(FullChunkStatus.FULL) - ChunkLevel.byStatus(status);
    }

    /** Lets go of what was asked for, when nobody waits for the answer any more. */
    public void stop() {
        stopped = true;
        if (next < places.size()) {
            release(places.get(next).chunk());
        }
        next = places.size();
    }

    public ServerLevel level() {
        return level;
    }

    /** The ruin, after the end of the search, or nothing. */
    public Optional<Found> found() {
        return Optional.ofNullable(found);
    }

    /** From now on, a map leads there, and no other one will. False when another search was faster. */
    public static boolean reserve(ServerLevel level, Found ruin) {
        if (!ruin.start().canBeReferenced()) {
            return false;
        }
        level.structureManager().addReference(ruin.start());
        return true;
    }
}
