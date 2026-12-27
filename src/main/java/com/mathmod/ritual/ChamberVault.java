package com.mathmod.ritual;

import com.mathmod.great.ChamberSize;
import com.mathmod.great.Roll;
import com.mathmod.item.SealedChamberItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * What all the Chambers of a world keep, each under its number. It is saved with the world and not with a block or an item, so a
 * Chamber that is taken down goes with its number only.
 */
public final class ChamberVault extends SavedData {
    private static final String DATA_ID = "mathmod_chambers";
    private static final String NEXT_TAG = "next";
    private static final String CHAMBERS_TAG = "chambers";
    private static final String NUMBER_TAG = "number";
    private static final String DIMENSION_TAG = "dimension";
    private static final String POS_TAG = "pos";
    private static final String OWNER_TAG = "owner";
    private static final String OWNER_NAME_TAG = "owner_name";
    private static final String KINDS_TAG = "kinds";
    private static final String ITEM_TAG = "item";
    private static final String COUNT_TAG = "count";
    private static final Factory<ChamberVault> FACTORY = new Factory<>(ChamberVault::new, ChamberVault::load);

    private final Map<Integer, Contents> chambers = new HashMap<>();
    private int next = 1;

    /** What one Chamber keeps. Each kind has a slot of its own, which stays where it is while there is something in it. */
    public final class Contents {
        /** Where it stands, or {@code null} while it is sealed. Only there can it be opened, so one number is never in two places. */
        @Nullable
        private GlobalPos home;
        /** Whose it is, or {@code null} for one that no hand has opened since Chambers have owners. */
        @Nullable
        private Roll.Signature owner;
        private final List<ItemStack> slots = new ArrayList<>();
        /** Kinds of a mod that is not there now. They take room, and come back with it. */
        private final List<CompoundTag> unknown = new ArrayList<>();
        /** Kept beside the slots, because networks ask for them all the time. */
        private int count;
        private int used;

        private Contents(@Nullable GlobalPos home) {
            this.home = home;
        }

        Optional<Roll.Signature> owner() {
            return Optional.ofNullable(owner);
        }

        /** Does nothing when it is somebody's already. */
        void own(Roll.Signature person) {
            if (owner == null) {
                owner = person;
                setDirty();
            }
        }

        public boolean sealed() {
            return home == null;
        }

        public int count() {
            return count;
        }

        public int used() {
            return used;
        }

        public boolean isEmpty() {
            return used() == 0;
        }

        /** True when a solid of this size has room for all of it. */
        public boolean fits(ChamberSize size) {
            if (!size.holds(count(), used())) {
                return false;
            }
            if (slots.size() > size.kinds() - unknown.size()) {
                slots.removeIf(ItemStack::isEmpty);
            }
            return true;
        }

        /** Slots of a Chamber of this size, those that are empty too. */
        int slots(ChamberSize size) {
            return size.kinds() - unknown.size();
        }

        ItemStack at(int slot) {
            return slot >= 0 && slot < slots.size() ? slots.get(slot) : ItemStack.EMPTY;
        }

        /** @return how many went in */
        int put(ChamberSize size, int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty() || slot < 0 || slot >= slots(size)) {
                return 0;
            }
            ItemStack there = at(slot);
            if (there.isEmpty() ? slots.stream().anyMatch(kind -> ItemStack.isSameItemSameComponents(kind, stack)) : !ItemStack.isSameItemSameComponents(there, stack)) {
                // Another slot has this one's kind, or this slot has another kind.
                return 0;
            }
            int fits = Math.min(stack.getCount(), Math.max(0, size.items() - count()));
            if (simulate || fits == 0) {
                return fits;
            }
            if (there.isEmpty()) {
                while (slots.size() <= slot) {
                    slots.add(ItemStack.EMPTY);
                }
                slots.set(slot, stack.copyWithCount(fits));
                used++;
            } else {
                there.grow(fits);
            }
            count += fits;
            setDirty();
            return fits;
        }

        /** No more than one stack at once, as from every inventory. */
        ItemStack take(int slot, int most, boolean simulate) {
            ItemStack there = at(slot);
            int taken = Math.min(most, Math.min(there.getCount(), there.getMaxStackSize()));
            if (there.isEmpty() || taken <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack out = there.copyWithCount(taken);
            if (!simulate) {
                there.shrink(taken);
                count -= taken;
                if (there.isEmpty()) {
                    slots.set(slot, ItemStack.EMPTY);
                    used--;
                }
                setDirty();
            }
            return out;
        }
    }

    public static ChamberVault get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_ID);
    }

    /** What the Chamber at a place keeps. Empty for a number that belongs to another place, as in a copy of the Anchor. */
    Optional<Contents> at(ServerLevel level, BlockPos pos, int number) {
        return Optional.ofNullable(chambers.get(number)).filter(contents -> home(level, pos).equals(contents.home));
    }

    /** What a sealed Chamber keeps. */
    public Optional<Contents> sealed(int number) {
        return Optional.ofNullable(chambers.get(number)).filter(Contents::sealed);
    }

    int create(ServerLevel level, BlockPos pos) {
        chambers.put(next, new Contents(home(level, pos)));
        setDirty();
        return next++;
    }

    /** @return the item that takes it away, or nothing when there is nothing in it */
    ItemStack seal(ServerLevel level, BlockPos pos, int number) {
        Contents contents = at(level, pos, number).orElse(null);
        if (contents == null) {
            return ItemStack.EMPTY;
        }
        setDirty();
        if (contents.isEmpty()) {
            chambers.remove(number);
            return ItemStack.EMPTY;
        }
        contents.home = null;
        return SealedChamberItem.of(number);
    }

    /** The one that stands there now is empty, and this one takes its place. */
    void settle(ServerLevel level, BlockPos pos, int number, int before) {
        if (at(level, pos, before).filter(Contents::isEmpty).isPresent()) {
            chambers.remove(before);
        }
        chambers.get(number).home = home(level, pos);
        setDirty();
    }

    private static GlobalPos home(ServerLevel level, BlockPos pos) {
        return GlobalPos.of(level.dimension(), pos.immutable());
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag all = new ListTag();
        chambers.forEach((number, contents) -> {
            CompoundTag saved = new CompoundTag();
            saved.putInt(NUMBER_TAG, number);
            if (contents.home != null) {
                saved.putString(DIMENSION_TAG, contents.home.dimension().location().toString());
                saved.putLong(POS_TAG, contents.home.pos().asLong());
            }
            if (contents.owner != null) {
                saved.putUUID(OWNER_TAG, contents.owner.id());
                saved.putString(OWNER_NAME_TAG, contents.owner.name());
            }
            ListTag kinds = new ListTag();
            contents.slots.stream().filter(stack -> !stack.isEmpty()).forEach(stack -> {
                CompoundTag kind = new CompoundTag();
                kind.put(ITEM_TAG, stack.copyWithCount(1).save(registries));
                kind.putInt(COUNT_TAG, stack.getCount());
                kinds.add(kind);
            });
            contents.unknown.forEach(kind -> kinds.add(kind.copy()));
            saved.put(KINDS_TAG, kinds);
            all.add(saved);
        });
        tag.put(CHAMBERS_TAG, all);
        tag.putInt(NEXT_TAG, next);
        return tag;
    }

    static ChamberVault load(CompoundTag tag, HolderLookup.Provider registries) {
        ChamberVault vault = new ChamberVault();
        for (Tag one : tag.getList(CHAMBERS_TAG, Tag.TAG_COMPOUND)) {
            CompoundTag saved = (CompoundTag) one;
            ResourceLocation dimension = saved.contains(DIMENSION_TAG) ? ResourceLocation.tryParse(saved.getString(DIMENSION_TAG)) : null;
            Contents contents = vault.new Contents(dimension == null ? null
                    : GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dimension), BlockPos.of(saved.getLong(POS_TAG))));
            if (saved.hasUUID(OWNER_TAG)) {
                contents.owner = new Roll.Signature(saved.getUUID(OWNER_TAG), saved.getString(OWNER_NAME_TAG));
            }
            for (Tag kept : saved.getList(KINDS_TAG, Tag.TAG_COMPOUND)) {
                CompoundTag kind = (CompoundTag) kept;
                int count = kind.getInt(COUNT_TAG);
                ItemStack stack = ItemStack.parse(registries, kind.getCompound(ITEM_TAG)).orElse(ItemStack.EMPTY);
                if (stack.isEmpty()) {
                    contents.unknown.add(kind.copy());
                } else if (count > 0) {
                    contents.slots.add(stack.copyWithCount(count));
                } else {
                    continue;
                }
                contents.count += count;
                contents.used++;
            }
            vault.chambers.put(saved.getInt(NUMBER_TAG), contents);
            vault.next = Math.max(vault.next, saved.getInt(NUMBER_TAG) + 1);
        }
        vault.next = Math.max(vault.next, tag.getInt(NEXT_TAG));
        return vault;
    }
}
