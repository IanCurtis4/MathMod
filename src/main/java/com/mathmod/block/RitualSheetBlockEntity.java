package com.mathmod.block;

import com.mathmod.drawing.Luck;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Errand;
import com.mathmod.errand.BlockPlaces;
import com.mathmod.errand.ItemPlace;
import com.mathmod.errand.RedstoneSpeaker;
import com.mathmod.registry.ModBlockEntities;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.ritual.NetworkCenters;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/** The drawing on a sheet, which the network around it reads. Clients get it too, to show the figure. */
public class RitualSheetBlockEntity extends BlockEntity implements RedstoneSpeaker {
    public static final String DRAWING_TAG = "drawing";
    private static final String SIGNAL_TAG = "signal";
    private static final String UNTIL_TAG = "signal_until";

    private CustomData drawing = CustomData.EMPTY;
    /** What the drawing says, read once. */
    private Optional<Errand> errand = Optional.empty();
    private Luck luck = Luck.NONE;
    private double until;
    private TimedRedstoneSignal signal = TimedRedstoneSignal.off();

    public RitualSheetBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RITUAL_SHEET.get(), pos, state);
    }

    public Optional<Errand> errand() {
        return errand;
    }

    public Luck luck() {
        return luck;
    }

    public ChalkDrawing drawing() {
        return SheetDrawing.load(drawing);
    }

    /** The side of the block that the sheet is on. */
    public ItemPlace place() {
        Direction out = getBlockState().getValue(RitualSheetBlock.FACING);
        return new ItemPlace(worldPosition.relative(out.getOpposite()), out, true);
    }

    /** What it means by "here": its block, unless it names others. */
    public List<ItemPlace> places() {
        return errand.map(said -> BlockPlaces.of(level, worldPosition, said, List.of(place()), until)).orElse(List.of(place()));
    }

    @Override
    public int signalPower() {
        return level == null ? signal.power() : signal.powerAt(level.getGameTime());
    }

    @Override
    public void activateSignal(ServerLevel level, int power, int ticks) {
        int before = signal.power();
        signal = TimedRedstoneSignal.activate(level.getGameTime(), power, ticks);
        setChanged();
        if (before != signal.power()) {
            tellNeighbors(level);
        }
        rest(level);
    }

    /** Ends the signal when its time is over, or looks again later. */
    void rest(ServerLevel level) {
        long left = signal.remainingTicks(level.getGameTime());
        if (left > 0L) {
            level.scheduleTick(worldPosition, getBlockState().getBlock(), (int) left);
        } else if (signal.power() > 0) {
            signal = TimedRedstoneSignal.off();
            setChanged();
            tellNeighbors(level);
        }
    }

    /** Also those of its block, which the signal goes through. */
    private void tellNeighbors(ServerLevel level) {
        level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
        level.updateNeighborsAt(place().pos(), getBlockState().getBlock());
    }

    public void copy(ChalkDrawing copied) {
        show(SheetDrawing.save(copied));
        setChanged();
        if (level instanceof ServerLevel serverLevel) {
            NetworkCenters.changed(serverLevel, worldPosition);
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private void show(CustomData next) {
        drawing = next;
        errand = SheetDrawing.errand(next);
        luck = SheetDrawing.luck(next);
        until = SheetDrawing.until(next);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel serverLevel) {
            NetworkCenters.changed(serverLevel, worldPosition);
            rest(serverLevel);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        show(CustomData.of(tag.getCompound(DRAWING_TAG)));
        signal = new TimedRedstoneSignal(Mth.clamp(tag.getInt(SIGNAL_TAG), 0, 15), Math.max(0L, tag.getLong(UNTIL_TAG)));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(DRAWING_TAG, drawing.copyTag());
        if (signal.power() > 0) {
            tag.putInt(SIGNAL_TAG, signal.power());
            tag.putLong(UNTIL_TAG, signal.expiresAt());
        }
    }

    /** From the item, when it is placed. */
    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        show(input.getOrDefault(ModDataComponents.SHEET_DRAWING.get(), CustomData.EMPTY));
    }

    /** To the item, when it is taken off. */
    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (!drawing.isEmpty()) {
            components.set(ModDataComponents.SHEET_DRAWING.get(), drawing);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove(DRAWING_TAG);
        tag.remove(SIGNAL_TAG);
        tag.remove(UNTIL_TAG);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
