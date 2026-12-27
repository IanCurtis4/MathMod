package com.mathmod.worldgen;

import com.mathmod.registry.ModStructures;
import com.mathmod.ruin.Ruin;
import com.mathmod.ruin.RuinPlan;
import com.mathmod.ruin.SmallRuins;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * A small ruin on flat and dry ground. Its biomes and the steepest ground are in {@code worldgen/structure/small_ruin_*.json},
 * and how often one is tried in {@code worldgen/structure_set/small_ruins.json}, so a data pack can change all of it.
 */
public final class SmallRuinStructure extends Structure {
    /** Safety, not balance: a floor is not cut deeper into a hill than its foundation can answer for. */
    private static final int STEEPEST = 6;
    /** From the middle to the places where the ground is measured. */
    private static final int LOOK = 7;

    public static final MapCodec<SmallRuinStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance),
            Ruin.CODEC.fieldOf("ruin").forGetter(structure -> structure.ruin),
            Codec.intRange(0, STEEPEST).fieldOf("steepest_ground").forGetter(structure -> structure.steepest)
    ).apply(instance, SmallRuinStructure::new));

    private final Ruin ruin;
    private final int steepest;

    public SmallRuinStructure(StructureSettings settings, Ruin ruin, int steepest) {
        super(settings);
        this.ruin = ruin;
        this.steepest = steepest;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!SmallRuins.generates(ruin)) {
            return Optional.empty();
        }
        ChunkPos chunk = context.chunkPos();
        int x = chunk.getMiddleBlockX();
        int z = chunk.getMiddleBlockZ();
        int sea = context.chunkGenerator().getSeaLevel();
        // To ask for a biome costs much less than to ask how high the ground is, and most places have another one.
        if (!context.validBiome().test(context.biomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(sea), QuartPos.fromBlock(z), context.randomState().sampler()))) {
            return Optional.empty();
        }
        int middle = height(context, x, z);
        int lowest = middle;
        int highest = middle;
        for (int side = 0; side < 4 && lowest >= sea && highest - lowest <= steepest; side++) {
            int ground = height(context, x + (side % 2 == 0 ? -LOOK : LOOK), z + (side < 2 ? -LOOK : LOOK));
            lowest = Math.min(lowest, ground);
            highest = Math.max(highest, ground);
        }
        // Water counts as ground here, and never stands higher than the block under the sea level.
        if (lowest < sea || highest - lowest > steepest) {
            return Optional.empty();
        }
        BlockPos origin = new BlockPos(x, middle + 1, z);
        return Optional.of(new GenerationStub(origin, builder -> builder.addPiece(new SmallRuinPiece(ruin, origin))));
    }

    /** The highest block of the ground or of the water, before anything grows on it. */
    private static int height(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.SMALL_RUIN.get();
    }
}
