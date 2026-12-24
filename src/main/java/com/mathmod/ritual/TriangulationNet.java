package com.mathmod.ritual;

import com.mathmod.ritual.Survey.Corner;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Where the marked corners of a dimension are, so that an Anchor knows of those that are not loaded. It keeps nothing
 * loaded. A traveler finds out whether the other corner still stands.
 */
public final class TriangulationNet extends SavedData {
    private static final String DATA_ID = "mathmod_triangulation";
    private static final String CORNERS_TAG = "corners";
    private static final Factory<TriangulationNet> FACTORY = new Factory<>(TriangulationNet::new, TriangulationNet::load);

    private final Map<BlockPos, Corner> corners = new LinkedHashMap<>();
    /** Grows with every change, so that an Anchor only works out its neighbors when it has to. */
    private int version;

    private TriangulationNet() {
    }

    public static TriangulationNet of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, DATA_ID);
    }

    public Optional<Corner> at(BlockPos anchor) {
        return Optional.ofNullable(corners.get(anchor));
    }

    Collection<Corner> corners() {
        return corners.values();
    }

    int version() {
        return version;
    }

    void put(BlockPos anchor, Corner corner) {
        if (!corner.equals(corners.put(anchor.immutable(), corner))) {
            changed();
        }
    }

    /** @return true when there was one */
    public boolean remove(BlockPos anchor) {
        boolean marked = corners.remove(anchor) != null;
        if (marked) {
            changed();
        }
        return marked;
    }

    private void changed() {
        version++;
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Corner corner : corners.values()) {
            CompoundTag entry = new CompoundTag();
            entry.putInt("x", corner.x());
            entry.putInt("y", corner.y());
            entry.putInt("z", corner.z());
            entry.putDouble("reach", corner.reach());
            entry.putString("witness", corner.witness());
            list.add(entry);
        }
        tag.put(CORNERS_TAG, list);
        return tag;
    }

    static TriangulationNet load(CompoundTag tag, HolderLookup.Provider registries) {
        TriangulationNet net = new TriangulationNet();
        for (Tag entry : tag.getList(CORNERS_TAG, Tag.TAG_COMPOUND)) {
            CompoundTag corner = (CompoundTag) entry;
            net.corners.put(new BlockPos(corner.getInt("x"), corner.getInt("y"), corner.getInt("z")),
                    new Corner(corner.getInt("x"), corner.getInt("y"), corner.getInt("z"), corner.getDouble("reach"), corner.getString("witness")));
        }
        return net;
    }
}
