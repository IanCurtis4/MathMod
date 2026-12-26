package com.mathmod.worldgen;

import com.mathmod.registry.ModStructures;
import com.mathmod.registry.ModVillagers;
import com.mathmod.ruin.Ruin;
import com.mathmod.ruin.SanctuaryPlan;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.FrontAndTop;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.JigsawBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.List;

/**
 * The house of a Mathemagician as one of the houses of a village: with a door to the street, a resident, and the sanctuary of
 * one tradition behind it. {@link SanctuaryPlan} knows its blocks.
 */
public final class MathemagicianVillageElement extends StructurePoolElement {
    public static final MapCodec<MathemagicianVillageElement> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ruin.CODEC.fieldOf("tradition").validate(MathemagicianVillageElement::fits).forGetter(element -> element.tradition),
            projectionCodec()
    ).apply(instance, MathemagicianVillageElement::new));
    /** What a street and a house call the place where they meet. */
    private static final String MEETING = "minecraft:building_entrance";

    private final Ruin tradition;

    public MathemagicianVillageElement(Ruin tradition, StructureTemplatePool.Projection projection) {
        super(projection);
        this.tradition = tradition;
    }

    private static DataResult<Ruin> fits(Ruin tradition) {
        return tradition == Ruin.TRIANGULATION ? DataResult.error(() -> "three corners do not fit in a yard")
                : DataResult.success(tradition);
    }

    public Ruin tradition() {
        return tradition;
    }

    @Override
    public Vec3i getSize(StructureTemplateManager templates, Rotation rotation) {
        Vec3i size = SanctuaryPlan.SIZE;
        return rotation == Rotation.NONE || rotation == Rotation.CLOCKWISE_180 ? size : new Vec3i(size.getZ(), size.getY(), size.getX());
    }

    @Override
    public List<StructureTemplate.StructureBlockInfo> getShuffledJigsawBlocks(StructureTemplateManager templates, BlockPos origin, Rotation rotation, RandomSource random) {
        CompoundTag tag = new CompoundTag();
        tag.putString("name", MEETING);
        tag.putString("target", MEETING);
        tag.putString("pool", "minecraft:empty");
        tag.putString("final_state", "minecraft:air");
        tag.putString("joint", "aligned");
        return List.of(new StructureTemplate.StructureBlockInfo(SanctuaryPlan.at(SanctuaryPlan.ENTRANCE, origin, rotation),
                Blocks.JIGSAW.defaultBlockState().setValue(JigsawBlock.ORIENTATION, FrontAndTop.NORTH_UP).rotate(rotation), tag));
    }

    @Override
    public BoundingBox getBoundingBox(StructureTemplateManager templates, BlockPos origin, Rotation rotation) {
        return SanctuaryPlan.box(origin, rotation);
    }

    @Override
    public boolean place(StructureTemplateManager templates, WorldGenLevel level, StructureManager structures, ChunkGenerator generator, BlockPos origin, BlockPos pivot,
                         Rotation rotation, BoundingBox bounds, RandomSource random, LiquidSettings liquids, boolean keepJigsaws) {
        if (structures.startsForStructure(new ChunkPos(bounds.getCenter()), structure -> true).stream().anyMatch(start -> givesWay(start.getPieces(), origin))) {
            return false;
        }
        SanctuaryPlan.of(tradition).place(level, origin, rotation, bounds, random);
        BlockPos home = SanctuaryPlan.at(SanctuaryPlan.RESIDENT, origin, rotation);
        if (bounds.isInside(home)) {
            settle(level, home, land(tradition));
        }
        return true;
    }

    /**
     * True when a later part of the same village runs over the house that starts here. The game keeps the parts of a village out of
     * one another, but a street follows the ground, and may end up on a house although it was planned above or below it. Some
     * streets bring a field with them. A ritual with a road through it does not work, so then there is no house at all. Each
     * chunk finds the same, so it is never cut in half.
     */
    public static boolean givesWay(List<StructurePiece> pieces, BlockPos origin) {
        BoundingBox place = null;
        for (StructurePiece piece : pieces) {
            if (place != null && piece.getBoundingBox().intersects(place.minX(), place.minZ(), place.maxX(), place.maxZ())) {
                return true;
            }
            if (piece instanceof PoolElementStructurePiece house && house.getElement() instanceof MathemagicianVillageElement && house.getPosition().equals(origin)) {
                place = piece.getBoundingBox();
            }
        }
        return false;
    }

    /** The people of a tradition, also where their village reaches into another land. */
    private static VillagerType land(Ruin tradition) {
        return switch (tradition) {
            case GNOMON -> VillagerType.DESERT;
            case CHOIR -> VillagerType.SAVANNA;
            case LATHE -> VillagerType.TAIGA;
            case NETWORK -> VillagerType.SNOW;
            default -> VillagerType.PLAINS;
        };
    }

    private static void settle(WorldGenLevel level, BlockPos home, VillagerType land) {
        Villager villager = EntityType.VILLAGER.create(level.getLevel());
        if (villager == null) {
            return;
        }
        villager.moveTo(home.getX() + 0.5D, home.getY(), home.getZ() + 0.5D, 0.0F, 0.0F);
        villager.finalizeSpawn(level, level.getCurrentDifficultyAt(home), MobSpawnType.STRUCTURE, null);
        villager.setVillagerData(new VillagerData(land, ModVillagers.MATHEMAGICIAN.get(), 1));
        // Without any experience, a villager that did not find its workplace yet gives up its profession.
        villager.setVillagerXp(1);
        villager.setPersistenceRequired();
        level.addFreshEntityWithPassengers(villager);
    }

    @Override
    public StructurePoolElementType<?> getType() {
        return ModStructures.MATHEMAGICIAN_IN_VILLAGE.get();
    }

    @Override
    public String toString() {
        return "Mathemagician[" + tradition.getSerializedName() + "]";
    }
}
