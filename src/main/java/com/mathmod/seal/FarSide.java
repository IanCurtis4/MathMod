package com.mathmod.seal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * What went out of a dimension through the fourth axis. It is still in its place, and only no longer in the slice that anybody
 * sees, so the place is what it is found by: any piece that names the same two corners can bring it back.
 */
public final class FarSide extends SavedData {
    private static final String DATA_ID = "mathmod_far_side";
    private static final String ALL_TAG = "structures";
    private static final String BOX_TAG = "box";
    private static final String QUARTERS_TAG = "quarters";
    private static final String KINDS_TAG = "kinds";
    private static final String BLOCKS_TAG = "blocks";
    private static final String KEEPERS_TAG = "keepers";
    private static final String AT_TAG = "at";
    private static final String DATA_TAG = "data";
    private static final int NUMBERS = 4;

    /** One block, with what is in it. @param at its place when it was in the world */
    public record Part(BlockPos at, BlockState state, @Nullable CompoundTag data) {
    }

    /** @param quarters how far around it is, 1 or 3 */
    public record Away(BoundingBox box, int quarters, List<Part> parts) {
        public Away {
            parts = List.copyOf(parts);
        }
    }

    private final List<Away> all = new ArrayList<>();

    private FarSide() {
    }

    public static FarSide of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(FarSide::new, (tag, registries) -> load(tag, level)), DATA_ID);
    }

    public Optional<Away> at(BoundingBox box) {
        return all.stream().filter(away -> away.box().equals(box)).findFirst();
    }

    /** In place of what is known about that box. @param away {@code null} for nothing */
    void put(BoundingBox box, @Nullable Away away) {
        all.removeIf(other -> other.box().equals(box));
        if (away != null) {
            all.add(away);
        }
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Away away : all) {
            CompoundTag one = new CompoundTag();
            BoundingBox box = away.box();
            one.putIntArray(BOX_TAG, new int[]{box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()});
            one.putInt(QUARTERS_TAG, away.quarters());
            ListTag kinds = new ListTag();
            Map<BlockState, Integer> known = new HashMap<>();
            ListTag keepers = new ListTag();
            int[] blocks = new int[away.parts().size() * NUMBERS];
            for (int i = 0; i < away.parts().size(); i++) {
                Part part = away.parts().get(i);
                int kind = known.computeIfAbsent(part.state(), state -> {
                    kinds.add(NbtUtils.writeBlockState(state));
                    return kinds.size() - 1;
                });
                blocks[i * NUMBERS] = part.at().getX();
                blocks[i * NUMBERS + 1] = part.at().getY();
                blocks[i * NUMBERS + 2] = part.at().getZ();
                blocks[i * NUMBERS + 3] = kind;
                if (part.data() != null) {
                    CompoundTag keeper = new CompoundTag();
                    keeper.putInt(AT_TAG, i);
                    keeper.put(DATA_TAG, part.data().copy());
                    keepers.add(keeper);
                }
            }
            one.put(KINDS_TAG, kinds);
            one.putIntArray(BLOCKS_TAG, blocks);
            one.put(KEEPERS_TAG, keepers);
            list.add(one);
        }
        tag.put(ALL_TAG, list);
        return tag;
    }

    /** What would be there after a restart. For tests. */
    public static FarSide reloaded(ServerLevel level) {
        return load(of(level).save(new CompoundTag(), level.registryAccess()), level);
    }

    private static FarSide load(CompoundTag tag, ServerLevel level) {
        FarSide far = new FarSide();
        for (Tag any : tag.getList(ALL_TAG, Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) any;
            int[] box = one.getIntArray(BOX_TAG);
            List<BlockState> kinds = one.getList(KINDS_TAG, Tag.TAG_COMPOUND).stream()
                    .map(kind -> NbtUtils.readBlockState(level.holderLookup(Registries.BLOCK), (CompoundTag) kind)).toList();
            Map<Integer, CompoundTag> keepers = new HashMap<>();
            for (Tag keeper : one.getList(KEEPERS_TAG, Tag.TAG_COMPOUND)) {
                keepers.put(((CompoundTag) keeper).getInt(AT_TAG), ((CompoundTag) keeper).getCompound(DATA_TAG));
            }
            int[] blocks = one.getIntArray(BLOCKS_TAG);
            List<Part> parts = new ArrayList<>();
            for (int i = 0; i * NUMBERS < blocks.length; i++) {
                int at = i * NUMBERS;
                parts.add(new Part(new BlockPos(blocks[at], blocks[at + 1], blocks[at + 2]), kinds.get(blocks[at + 3]), keepers.get(i)));
            }
            far.all.add(new Away(new BoundingBox(box[0], box[1], box[2], box[3], box[4], box[5]), one.getInt(QUARTERS_TAG), parts));
        }
        return far;
    }
}
