package com.mathmod.seal;

import com.mathmod.MathMod;
import com.mathmod.registry.ModBlocks;
import com.mathmod.seal.FarSide.Away;
import com.mathmod.seal.FarSide.Part;
import com.mathmod.solid.Carrying;
import com.mathmod.solid.Shears;
import com.mathmod.tables.Ranges;
import com.mathmod.terrain.Harvest;
import com.mathmod.terrain.TerrainRefusal;
import com.mathmod.terrain.TerrainRefusal.Why;
import com.mathmod.terrain.TerrainRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Takes all that stands in a box to another place, turned on the way, or none of it. What keeps something goes with all that is in
 * it, by the rules of the Seal. Nothing is ever copied: a block is taken and put in the same moment, or it is on the
 * {@link FarSide} and not in the world.
 */
public final class StructureWork {
    /** What goes with a structure although nobody would seal it alone: signs, beds and the like. */
    private static final TagKey<Block> WITH_STRUCTURES = TagKey.create(Registries.BLOCK, MathMod.id("moves_with_structures"));
    private static final TagKey<Block> REFUSED = TagKey.create(Registries.BLOCK, MathMod.id("structure_refused"));

    /** Where one block goes. @param from what it is now, and where */
    public record Way(Part from, BlockPos to, BlockState after) {
    }

    /**
     * @param ways    where all of them go. For a trip out of the world only {@link Way#from} counts
     * @param before  the quarters through the fourth axis that it had
     * @param after   those that it has then
     * @param refusal why nothing can go. The rest is there all the same, so that it can be shown
     */
    public record Plan(BoundingBox box, List<Way> ways, int before, int after, @Nullable BlockPos goal, Optional<TerrainRefusal> refusal) {
        public Plan {
            ways = List.copyOf(ways);
        }

        public boolean comes() {
            return before % 2 != 0;
        }

        public boolean leaves() {
            return after % 2 != 0;
        }
    }

    private StructureWork() {
    }

    /** @param goal where the middle of the floor comes to stand, or {@code null} for where it is */
    public static Plan plan(ServerLevel level, ServerPlayer player, BoundingBox box, Carrying said, @Nullable BlockPos goal) {
        Away away = FarSide.of(level).at(box).orElse(null);
        List<Part> parts;
        Optional<TerrainRefusal> no = Optional.empty();
        if (away == null) {
            parts = new ArrayList<>();
            for (BlockPos any : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                BlockPos pos = any.immutable();
                Optional<TerrainRefusal> outside = TerrainRules.place(level, player, pos);
                if (outside.isPresent()) {
                    return new Plan(box, List.of(), 0, 0, goal, outside);
                }
                BlockState state = level.getBlockState(pos);
                if (stays(state)) {
                    continue;
                }
                BlockEntity keeper = level.getBlockEntity(pos);
                CompoundTag data = keeper == null ? null : SealWork.saved(level, keeper).orElse(null);
                if (no.isEmpty()) {
                    no = kind(level, pos, state, keeper != null, data).map(why -> new TerrainRefusal(why, pos, state.getBlock().getName(), Harvest.shows(level, pos)));
                }
                parts.add(new Part(pos, state, data));
            }
        } else {
            parts = away.parts();
        }
        int before = away == null ? 0 : away.quarters();
        int after = said.outside(before);
        List<Way> ways = ways(level, box, parts, said, after, goal);
        if (no.isEmpty()) {
            no = parts.isEmpty() ? Optional.of(new TerrainRefusal(Why.NOTHING, null, null, true)) : after % 2 != 0 ? Optional.empty() : arrival(level, player, ways, away != null, goal);
        }
        return new Plan(box, ways, before, after, goal, no);
    }

    /** Air, and what lies there without being a part of anything. */
    private static boolean stays(BlockState state) {
        return state.isAir() || state.getBlock() instanceof LiquidBlock || state.is(ModBlocks.PLACE_SIGIL.get());
    }

    private static Optional<Why> kind(ServerLevel level, BlockPos pos, BlockState state, boolean keeps, @Nullable CompoundTag data) {
        if (state.getDestroySpeed(level, pos) < 0.0F) {
            return Optional.of(Why.UNBREAKABLE);
        }
        if (state.is(REFUSED) || state.is(Tags.Blocks.RELOCATION_NOT_SUPPORTED) || BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals(MathMod.MOD_ID)) {
            return Optional.of(Why.SEAL_REFUSED);
        }
        if (!keeps) {
            return state.hasBlockEntity() ? Optional.of(Why.SEAL_REFUSED) : Optional.empty();
        }
        return data == null ? Optional.of(Why.SEAL_REFUSED) : (state.is(WITH_STRUCTURES) ? Optional.<Why>empty() : SealRules.kind(level, pos, state)).or(() -> SealRules.data(data));
    }

    private static List<Way> ways(ServerLevel level, BoundingBox box, List<Part> parts, Carrying said, int after, @Nullable BlockPos goal) {
        // The middle block of the floor, which every turn leaves where it is.
        BlockPos middle = new BlockPos(box.minX() + box.getXSpan() / 2, box.minY(), box.minZ() + box.getZSpan() / 2);
        BlockPos stands = goal == null ? middle : goal;
        boolean mirrored = after == 2;
        List<Way> ways = new ArrayList<>();
        for (Part part : parts) {
            int x = mirrored && said.alongX() ? box.minX() + box.maxX() - part.at().getX() : part.at().getX();
            int z = mirrored && !said.alongX() ? box.minZ() + box.maxZ() - part.at().getZ() : part.at().getZ();
            int up = part.at().getY() - box.minY();
            double degrees = said.degrees(up, box.getYSpan());
            Shears.Cell cell = Shears.turn(x - middle.getX(), z - middle.getZ(), degrees);
            BlockState state = mirrored ? part.state().mirror(said.alongX() ? Mirror.FRONT_BACK : Mirror.LEFT_RIGHT) : part.state();
            BlockPos to = stands.offset(cell.x(), up, cell.z());
            ways.add(new Way(part, to, state.rotate(level, to, Rotation.values()[Shears.quarters(degrees)])));
        }
        return ways;
    }

    /** Why they cannot stand where they would go. */
    private static Optional<TerrainRefusal> arrival(ServerLevel level, ServerPlayer player, List<Way> ways, boolean fromAway, @Nullable BlockPos goal) {
        Set<BlockPos> left = new HashSet<>();
        if (!fromAway) {
            ways.forEach(way -> left.add(way.from().at()));
        }
        Map<BlockPos, BlockState> stand = new HashMap<>();
        AABB all = null;
        for (Way way : ways) {
            stand.put(way.to(), way.after());
            AABB one = new AABB(way.to());
            all = all == null ? one : all.minmax(one);
        }
        List<Entity> there = null;
        for (Way way : ways) {
            BlockPos to = way.to();
            Optional<TerrainRefusal> outside = TerrainRules.place(level, player, to);
            if (outside.isPresent()) {
                return outside;
            }
            if (there == null) {
                there = level.getEntities((Entity) null, all, entity -> entity.blocksBuilding && !entity.isRemoved());
            }
            BlockState now = level.getBlockState(to);
            boolean free = left.contains(to) || now.canBeReplaced() && !now.hasBlockEntity() && !BuiltInRegistries.BLOCK.getKey(now.getBlock()).getNamespace().equals(MathMod.MOD_ID)
                    // The sigil that says where to gives way to what comes.
                    || to.equals(goal) && now.is(ModBlocks.PLACE_SIGIL.get());
            if (!free || inTheWay(level, way, there)) {
                return Optional.of(TerrainRefusal.at(Why.NO_ROOM, to));
            }
            BlockPos part = partner(way.after(), to);
            if (part != null && !(stand.get(part) != null && stand.get(part).is(way.after().getBlock()) && to.equals(partner(stand.get(part), part)))) {
                return Optional.of(new TerrainRefusal(Why.ATTACHED, way.from().at(), way.from().state().getBlock().getName(), true));
            }
        }
        return Optional.empty();
    }

    private static boolean inTheWay(ServerLevel level, Way way, List<Entity> there) {
        if (there.isEmpty()) {
            return false;
        }
        VoxelShape shape = way.after().getCollisionShape(level, way.to()).move(way.to().getX(), way.to().getY(), way.to().getZ());
        return there.stream().anyMatch(entity -> Shapes.joinIsNotEmpty(shape, Shapes.create(entity.getBoundingBox()), BooleanOp.AND));
    }

    /** The other half of a block that is two, or {@code null}. */
    @Nullable
    private static BlockPos partner(BlockState state, BlockPos pos) {
        if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
            return state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
        }
        if (state.hasProperty(BlockStateProperties.BED_PART)) {
            return pos.relative(BedBlock.getConnectedDirection(state));
        }
        return state.getBlock() instanceof ChestBlock && state.getValue(BlockStateProperties.CHEST_TYPE) != ChestType.SINGLE ? pos.relative(ChestBlock.getConnectedDirection(state)) : null;
    }

    /** Does all of it, or leaves everything as it was. @param plan one without a refusal, made in this tick */
    public static Optional<TerrainRefusal> commit(ServerLevel level, ServerPlayer player, Plan plan) {
        if (plan.refusal().isPresent()) {
            return plan.refusal();
        }
        if (!plan.comes()) {
            for (Way way : plan.ways()) {
                if (CommonHooks.fireBlockBreak(level, player.gameMode.getGameModeForPlayer(), player, way.from().at(), way.from().state()).isCanceled()) {
                    return Optional.of(TerrainRefusal.at(Why.PROTECTED, way.from().at()));
                }
            }
            for (Way way : plan.ways()) {
                BlockEntity keeper = level.getBlockEntity(way.from().at());
                if (keeper != null) {
                    SealWork.closeMenus(level, keeper);
                }
            }
        }
        // Whoever was asked, or had something open, may have changed something.
        for (Way way : plan.ways()) {
            BlockPos at = way.from().at();
            BlockEntity keeper = plan.comes() ? null : level.getBlockEntity(at);
            if (!plan.comes() && (!level.getBlockState(at).equals(way.from().state()) || (keeper == null) != (way.from().data() == null)
                    || keeper != null && !SealWork.saved(level, keeper).equals(Optional.of(way.from().data())))) {
                return Optional.of(TerrainRefusal.at(Why.CHANGED, at));
            }
        }
        FarSide far = FarSide.of(level);
        Away old = far.at(plan.box()).orElse(null);
        Map<BlockPos, BlockState> before = new LinkedHashMap<>();
        List<Way> gone = new ArrayList<>();
        if (!plan.comes()) {
            for (Way way : plan.ways()) {
                BlockPos at = way.from().at();
                before.put(at, way.from().state());
                gone.add(way);
                if (!SealWork.quietly(level, at, () -> clear(level, at, Blocks.AIR.defaultBlockState()))) {
                    return Optional.of(back(level, Map.of(), gone, TerrainRefusal.at(Why.CHANGED, at)));
                }
            }
        }
        if (plan.leaves()) {
            far.put(plan.box(), new Away(plan.box(), plan.after(), plan.ways().stream().map(Way::from).toList()));
        } else {
            Map<BlockPos, BlockState> replaced = new LinkedHashMap<>();
            List<BlockSnapshot> snapshots = new ArrayList<>();
            for (Way way : plan.ways()) {
                BlockPos to = way.to();
                replaced.put(to, level.getBlockState(to));
                before.putIfAbsent(to, level.getBlockState(to));
                snapshots.add(BlockSnapshot.create(level.dimension(), level, to));
                if (!SealWork.quietly(level, to, () -> put(level, to, way.after(), way.from().data()))) {
                    return Optional.of(back(level, replaced, gone, TerrainRefusal.at(Why.CHANGED, to)));
                }
            }
            if (EventHooks.onMultiBlockPlace(player, snapshots, Direction.UP)) {
                return Optional.of(back(level, replaced, gone, TerrainRefusal.at(Why.PROTECTED, snapshots.getFirst().getPos())));
            }
            if (old != null) {
                far.put(plan.box(), null);
            }
        }
        before.forEach((pos, state) -> SealWork.tell(level, player, pos, state, level.getBlockState(pos)));
        if (plan.leaves() || plan.comes()) {
            // The blocks and what is known about the far side go to the disk together, so that a crash neither loses nor doubles them.
            level.save(null, false, false);
        }
        return Optional.empty();
    }

    private static boolean clear(ServerLevel level, BlockPos pos, BlockState after) {
        level.removeBlockEntity(pos);
        level.setBlock(pos, after, SealWork.SILENT);
        return level.getBlockState(pos).equals(after);
    }

    private static boolean put(ServerLevel level, BlockPos pos, BlockState state, @Nullable CompoundTag data) {
        level.removeBlockEntity(pos);
        if (data != null) {
            return SealWork.put(level, pos, state, data);
        }
        level.setBlock(pos, state, SealWork.SILENT);
        return level.getBlockState(pos).is(state.getBlock());
    }

    /** Puts everything back where it was. @return why nothing went, or that this could not be put right */
    private static TerrainRefusal back(ServerLevel level, Map<BlockPos, BlockState> replaced, List<Way> gone, TerrainRefusal why) {
        TerrainRefusal said = why;
        for (BlockPos pos : replaced.keySet().stream().toList().reversed()) {
            SealWork.quietly(level, pos, () -> clear(level, pos, replaced.get(pos)));
        }
        for (Way way : gone) {
            BlockPos at = way.from().at();
            if (!SealWork.quietly(level, at, () -> put(level, at, way.from().state(), way.from().data()))) {
                MathMod.LOGGER.error("Magic could not put {} back at {} in {}. It had {}", way.from().state(), at, level.dimension().location(), way.from().data());
                said = TerrainRefusal.at(Why.BROKEN, at);
            }
        }
        return said;
    }

    /** The box between two corners. Empty when it is larger than what may go at once. */
    public static Optional<BoundingBox> box(BlockPos one, BlockPos other) {
        BoundingBox box = BoundingBox.fromCorners(one, other);
        int side = Ranges.STRUCTURE_SIDE.count();
        return box.getXSpan() > side || box.getYSpan() > side || box.getZSpan() > side ? Optional.empty() : Optional.of(box);
    }
}
