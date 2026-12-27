package com.mathmod.worldgen;

import com.mathmod.registry.ModStructurePieces;
import com.mathmod.ruin.Ruin;
import com.mathmod.ruin.RuinPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** The one piece of a small ruin. It leaves its place to any other structure that wants it. */
public final class SmallRuinPiece extends StructurePiece {
    private static final String RUIN_TAG = "ruin";
    private static final String ORIGIN_TAG = "origin";
    private static final String RULE_TAG = "rule";
    /** Chunks around the ruin where another structure may start and still reach it. All chunks that it lies in see these. */
    private static final int NEIGHBORS = 6;
    /** Blocks that stay free between the two. */
    private static final int APART = 4;

    private final Ruin ruin;
    private final BlockPos origin;
    /** As it was when the ruin was given its place, because its parts come one by one. */
    private final RuinPlan plan;

    public SmallRuinPiece(Ruin ruin, BlockPos origin) {
        this(ruin, origin, RuinPlan.of(ruin));
    }

    private SmallRuinPiece(Ruin ruin, BlockPos origin, RuinPlan plan) {
        super(ModStructurePieces.SMALL_RUIN.get(), 0, plan.reach(origin));
        this.ruin = ruin;
        this.plan = plan;
        this.origin = origin;
    }

    public SmallRuinPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(ModStructurePieces.SMALL_RUIN.get(), tag);
        ruin = Ruin.CODEC.byName(tag.getString(RUIN_TAG), Ruin.CORRESPONDENCE);
        origin = NbtUtils.readBlockPos(tag, ORIGIN_TAG).orElse(boundingBox.getCenter());
        plan = RuinPlan.load(ruin, tag.getString(RULE_TAG));
    }

    public Ruin ruin() {
        return ruin;
    }

    public BlockPos origin() {
        return origin;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString(RUIN_TAG, ruin.getSerializedName());
        tag.put(ORIGIN_TAG, NbtUtils.writeBlockPos(origin));
        tag.putString(RULE_TAG, plan.save());
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBounds,
                            ChunkPos chunk, BlockPos pivot) {
        if (!taken(level)) {
            plan.place(level, origin, chunkBounds, random);
        }
    }

    /** True when a part of another structure is here. Each chunk of the ruin finds the same, so it is never cut in half. */
    boolean taken(WorldGenLevel level) {
        BoundingBox place = boundingBox.inflatedBy(APART);
        ChunkPos middle = new ChunkPos(origin);
        for (int x = middle.x - NEIGHBORS; x <= middle.x + NEIGHBORS; x++) {
            for (int z = middle.z - NEIGHBORS; z <= middle.z + NEIGHBORS; z++) {
                for (StructureStart start : level.getChunk(x, z, ChunkStatus.STRUCTURE_STARTS).getAllStarts().values()) {
                    if (start.isValid() && start.getBoundingBox().intersects(place)
                            && start.getPieces().stream().anyMatch(piece -> !(piece instanceof SmallRuinPiece) && piece.getBoundingBox().intersects(place))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
