package com.mathmod.worldgen;

import com.mathmod.registry.ModStructures;
import com.mathmod.ruin.GreatRuin;
import com.mathmod.ruin.GreatRuins;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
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
 * A giant ruin on dry ground that is flat in the middle and not too steep around. Its biomes and both slopes are in
 * {@code worldgen/structure/great_ruin_*.json}, how often one is tried in {@code worldgen/structure_set/great_ruins.json}, and
 * all the rest in {@code mathmod/great_ruins}.
 */
public final class GreatRuinStructure extends Structure {
    // Safety, not balance: neither is more than the foundation can answer for.
    private static final int STEEPEST = 6;
    private static final int STEEPEST_AROUND = 16;
    /** From the middle to where the ground under the chalk is measured. */
    private static final int LOOK = 8;
    private static final int SIDES = 8;

    private static final Codec<GreatRuin> RUIN = Codec.STRING.comapFlatMap(
            id -> GreatRuin.of(id).map(DataResult::success).orElseGet(() -> DataResult.error(() -> "Unknown giant ruin: " + id)), GreatRuin::id);
    public static final MapCodec<GreatRuinStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance),
            RUIN.fieldOf("ruin").forGetter(structure -> structure.ruin),
            Codec.intRange(0, STEEPEST).fieldOf("steepest_ground").forGetter(structure -> structure.steepest),
            Codec.intRange(0, STEEPEST_AROUND).fieldOf("steepest_around").forGetter(structure -> structure.around)
    ).apply(instance, GreatRuinStructure::new));

    private final GreatRuin ruin;
    private final int steepest;
    private final int around;

    public GreatRuinStructure(StructureSettings settings, GreatRuin ruin, int steepest, int around) {
        super(settings);
        this.ruin = ruin;
        this.steepest = steepest;
        this.around = around;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!GreatRuins.rule(ruin).enabled()) {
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
        if (middle < sea || !level(context, x, z, middle, LOOK, 4, steepest) || !level(context, x, z, middle, GreatRuins.rule(ruin).radius(), SIDES, around)) {
            return Optional.empty();
        }
        BlockPos origin = new BlockPos(x, middle + 1, z);
        return Optional.of(new GenerationStub(origin, builder -> builder.addPiece(new GreatRuinPiece(ruin, origin))));
    }

    /** True when the ground is dry in a ring around the middle, and never farther up or down than this. */
    private static boolean level(GenerationContext context, int x, int z, int middle, int radius, int sides, int steepest) {
        for (int side = 0; side < sides; side++) {
            double turn = Math.PI * 2.0D * side / sides;
            int ground = height(context, x + (int) Math.round(Math.cos(turn) * radius), z + (int) Math.round(Math.sin(turn) * radius));
            if (ground < context.chunkGenerator().getSeaLevel() || Math.abs(ground - middle) > steepest) {
                return false;
            }
        }
        return true;
    }

    /** The highest block of the ground or of the water, before anything grows on it. */
    private static int height(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.GREAT_RUIN.get();
    }
}
