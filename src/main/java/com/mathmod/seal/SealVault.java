package com.mathmod.seal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * What all the sealed blocks of a world keep, each under its number. Blocks and items have only the number, so a copy of one
 * keeps nothing more: whoever opens the number first has all of it.
 */
public final class SealVault extends SavedData {
    private static final String DATA_ID = "mathmod_seals";
    private static final String NEXT_TAG = "next";
    private static final String SEALS_TAG = "seals";
    private static final String NUMBER_TAG = "number";
    private static final String BLOCK_TAG = "block";
    private static final String DATA_TAG = "data";
    private static final String ITEMS_TAG = "items";
    private static final String DIMENSION_TAG = "dimension";
    private static final String POS_TAG = "pos";
    private static final String OPENED_TAG = "opened";
    /**
     * Ticks that what was opened is still kept for, which is more than the world takes to save itself. After a crash the sealed
     * block can be there again, and has to open again.
     */
    static final long KEPT_AFTER_OPENING = 20L * 60L * 20L;
    private static final long CLOSED = -1L;
    private static final Factory<SealVault> FACTORY = new Factory<>(SealVault::new, SealVault::load);

    private final Map<Integer, Sealed> seals = new TreeMap<>();
    private int next = 1;

    /** One block that was sealed. */
    public static final class Sealed {
        /** Both as they were saved, so that they wait for a mod that is not there. */
        private final CompoundTag block;
        private final CompoundTag data;
        private final int items;
        /** Where it stood last. {@code null} for one that is an item. The world is asked whether it still stands there. */
        @Nullable
        private GlobalPos home;
        private long opened = CLOSED;

        private Sealed(CompoundTag block, CompoundTag data, int items, @Nullable GlobalPos home) {
            this.block = block;
            this.data = data;
            this.items = items;
            this.home = home;
        }

        BlockState state() {
            return NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), block);
        }

        CompoundTag data() {
            return data.copy();
        }

        public Optional<GlobalPos> home() {
            return Optional.ofNullable(home);
        }

        public boolean opened() {
            return opened != CLOSED;
        }

        SealedContent content(int number) {
            return new SealedContent(number, block.copy(), items);
        }
    }

    public static SealVault get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_ID);
    }

    static GlobalPos home(ServerLevel level, BlockPos pos) {
        return GlobalPos.of(level.dimension(), pos.immutable());
    }

    /** @return its number */
    int keep(BlockState state, CompoundTag data, int items, GlobalPos home, long now) {
        seals.values().removeIf(sealed -> sealed.opened() && now - sealed.opened > KEPT_AFTER_OPENING);
        seals.put(next, new Sealed(NbtUtils.writeBlockState(state), data.copy(), items, home));
        setDirty();
        return next++;
    }

    /** For one that was not sealed in the end. */
    void forget(int number) {
        seals.remove(number);
        setDirty();
    }

    Optional<Sealed> find(int number) {
        return Optional.ofNullable(seals.get(number));
    }

    /** All that wait to be opened, by number. */
    public Map<Integer, Sealed> waiting() {
        Map<Integer, Sealed> waiting = new TreeMap<>(seals);
        waiting.values().removeIf(Sealed::opened);
        return waiting;
    }

    void settle(int number, GlobalPos home) {
        find(number).ifPresent(sealed -> {
            sealed.home = home;
            setDirty();
        });
    }

    /** It is an item from now on, wherever it was. */
    void release(int number) {
        find(number).ifPresent(sealed -> {
            sealed.home = null;
            sealed.opened = CLOSED;
            setDirty();
        });
    }

    void open(int number, GlobalPos home, long now) {
        find(number).ifPresent(sealed -> {
            sealed.home = home;
            sealed.opened = now;
            setDirty();
        });
    }

    /** It did not open after all. */
    void close(int number) {
        find(number).ifPresent(sealed -> {
            sealed.opened = CLOSED;
            setDirty();
        });
    }

    /** True when this number stands sealed at another place than this one. Looks there, which can load a chunk. */
    boolean standsElsewhere(MinecraftServer server, int number, @Nullable GlobalPos here) {
        GlobalPos home = find(number).flatMap(Sealed::home).orElse(null);
        return home != null && !home.equals(here) && stands(server, number, home);
    }

    static boolean stands(MinecraftServer server, int number, GlobalPos home) {
        ServerLevel level = server.getLevel(home.dimension());
        return level != null && level.getBlockEntity(home.pos()) instanceof SealedBlockEntity seal && seal.content().number() == number;
    }

    /**
     * Writes the vault to the disk now. What was sealed is out of its chunk, and a crash after that chunk is saved and before
     * this is would lose it.
     */
    static void flush(MinecraftServer server) {
        server.overworld().getDataStorage().save();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag all = new ListTag();
        seals.forEach((number, sealed) -> {
            CompoundTag saved = new CompoundTag();
            saved.putInt(NUMBER_TAG, number);
            saved.put(BLOCK_TAG, sealed.block);
            saved.put(DATA_TAG, sealed.data);
            saved.putInt(ITEMS_TAG, sealed.items);
            if (sealed.home != null) {
                saved.putString(DIMENSION_TAG, sealed.home.dimension().location().toString());
                saved.putLong(POS_TAG, sealed.home.pos().asLong());
            }
            if (sealed.opened()) {
                saved.putLong(OPENED_TAG, sealed.opened);
            }
            all.add(saved);
        });
        tag.put(SEALS_TAG, all);
        tag.putInt(NEXT_TAG, next);
        return tag;
    }

    static SealVault load(CompoundTag tag, HolderLookup.Provider registries) {
        SealVault vault = new SealVault();
        for (Tag one : tag.getList(SEALS_TAG, Tag.TAG_COMPOUND)) {
            CompoundTag saved = (CompoundTag) one;
            ResourceLocation dimension = saved.contains(DIMENSION_TAG) ? ResourceLocation.tryParse(saved.getString(DIMENSION_TAG)) : null;
            Sealed sealed = new Sealed(saved.getCompound(BLOCK_TAG), saved.getCompound(DATA_TAG), saved.getInt(ITEMS_TAG), dimension == null ? null
                    : GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dimension), BlockPos.of(saved.getLong(POS_TAG))));
            sealed.opened = saved.contains(OPENED_TAG) ? saved.getLong(OPENED_TAG) : CLOSED;
            int number = saved.getInt(NUMBER_TAG);
            vault.seals.put(number, sealed);
            vault.next = Math.max(vault.next, number + 1);
        }
        vault.next = Math.max(vault.next, tag.getInt(NEXT_TAG));
        return vault;
    }
}
