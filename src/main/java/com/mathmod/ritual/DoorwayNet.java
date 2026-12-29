package com.mathmod.ritual;

import com.mathmod.block.RuneAnchorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Where the open doorways of all dimensions are, by their address. It keeps nothing loaded: the other side is only looked at
 * when somebody goes there, or when a third one asks for the same address.
 */
public final class DoorwayNet extends SavedData {
    private static final String DATA_ID = "mathmod_doorways";
    private static final String DOORS_TAG = "doors";
    private static final String ADDRESS_TAG = "address";
    private static final String PLACE_TAG = "place";
    /** Two sides, and no third one could take the place of either. */
    private static final int SIDES = 2;
    private static final Factory<DoorwayNet> FACTORY = new Factory<>(DoorwayNet::new, DoorwayNet::load);

    private final Map<String, List<GlobalPos>> doors = new HashMap<>();

    private DoorwayNet() {
    }

    public static DoorwayNet of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_ID);
    }

    /** @return false when two others have that address already */
    boolean open(MinecraftServer server, String address, GlobalPos place) {
        List<GlobalPos> known = doors.computeIfAbsent(address, any -> new ArrayList<>());
        if (known.contains(place)) {
            return true;
        }
        if (known.size() >= SIDES) {
            known.removeIf(other -> standing(server, address, other).isEmpty());
        }
        if (known.size() >= SIDES) {
            return false;
        }
        known.add(place);
        setDirty();
        return true;
    }

    void close(String address, GlobalPos place) {
        List<GlobalPos> known = doors.get(address);
        if (known != null && known.remove(place)) {
            if (known.isEmpty()) {
                doors.remove(address);
            }
            setDirty();
        }
    }

    /** Where the other side was the last time that anybody knew. */
    Optional<GlobalPos> across(String address, GlobalPos place) {
        return doors.getOrDefault(address, List.of()).stream().filter(other -> !other.equals(place)).findFirst();
    }

    /** The Anchor of an open side, which is loaded for this. */
    static Optional<RuneAnchorBlockEntity> standing(MinecraftServer server, String address, GlobalPos place) {
        ServerLevel level = server.getLevel(place.dimension());
        return level != null && level.getBlockEntity(place.pos()) instanceof RuneAnchorBlockEntity anchor && anchor.passage().isOpenAs(level, anchor, address) ? Optional.of(anchor) : Optional.empty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        doors.forEach((address, places) -> places.forEach(place -> GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, place).result().ifPresent(saved -> {
            CompoundTag one = new CompoundTag();
            one.putString(ADDRESS_TAG, address);
            one.put(PLACE_TAG, saved);
            list.add(one);
        })));
        tag.put(DOORS_TAG, list);
        return tag;
    }

    private static DoorwayNet load(CompoundTag tag, HolderLookup.Provider registries) {
        DoorwayNet net = new DoorwayNet();
        for (Tag any : tag.getList(DOORS_TAG, Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) any;
            GlobalPos.CODEC.parse(NbtOps.INSTANCE, one.get(PLACE_TAG)).result()
                    .ifPresent(place -> net.doors.computeIfAbsent(one.getString(ADDRESS_TAG), address -> new ArrayList<>()).add(place));
        }
        return net;
    }
}
