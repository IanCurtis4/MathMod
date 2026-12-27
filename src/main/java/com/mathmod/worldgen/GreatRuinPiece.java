package com.mathmod.worldgen;

import com.mathmod.registry.ModStructurePieces;
import com.mathmod.ruin.GreatRuin;
import com.mathmod.ruin.GreatRuinPlan;
import com.mathmod.ruin.GreatRuins;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import java.util.List;

/**
 * The one piece of a giant ruin. It is too wide to see all that stands near it, so it cannot leave its place to others as a
 * small one does. Each chunk leaves alone what belongs to another structure there, and small ruins make room for it.
 */
public final class GreatRuinPiece extends StructurePiece {
    private static final String RUIN_TAG = "ruin";
    private static final String RULE_TAG = "rule";
    private static final String ORIGIN_TAG = "origin";

    private final GreatRuin ruin;
    private final BlockPos origin;
    private final GreatRuinPlan plan;

    public GreatRuinPiece(GreatRuin ruin, BlockPos origin) {
        this(ruin, origin, new GreatRuinPlan(ruin, GreatRuins.rule(ruin)));
    }

    private GreatRuinPiece(GreatRuin ruin, BlockPos origin, GreatRuinPlan plan) {
        super(ModStructurePieces.GREAT_RUIN.get(), 0, plan.box(origin));
        this.ruin = ruin;
        this.origin = origin;
        this.plan = plan;
    }

    public GreatRuinPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(ModStructurePieces.GREAT_RUIN.get(), tag);
        ruin = GreatRuin.of(tag.getString(RUIN_TAG)).orElse(GreatRuin.DOME);
        origin = NbtUtils.readBlockPos(tag, ORIGIN_TAG).orElse(boundingBox.getCenter());
        plan = GreatRuinPlan.load(ruin, tag.getString(RULE_TAG));
    }

    public GreatRuin ruin() {
        return ruin;
    }

    public BlockPos origin() {
        return origin;
    }

    public GreatRuinPlan plan() {
        return plan;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString(RUIN_TAG, ruin.id());
        tag.putString(RULE_TAG, plan.save());
        tag.put(ORIGIN_TAG, NbtUtils.writeBlockPos(origin));
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBounds,
                            ChunkPos chunk, BlockPos pivot) {
        List<BoundingBox> taken = structures.startsForStructure(chunk, structure -> !(structure instanceof GreatRuinStructure || structure instanceof SmallRuinStructure))
                .stream().flatMap(start -> start.getPieces().stream()).map(StructurePiece::getBoundingBox).filter(box -> box.intersects(chunkBounds) && box.intersects(boundingBox)).toList();
        plan.place(level, origin, chunkBounds, random, taken);
    }
}
