package com.mathmod.ritual;

import com.mathmod.acquisition.MathModServerConfig;
import com.mathmod.block.GreatArcs;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RemainderSettings;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.Spot;
import com.mathmod.errand.ErrandReport.Mood;
import com.mathmod.great.ChamberSize;
import com.mathmod.great.ChamberWords;
import com.mathmod.great.GreatProfile;
import com.mathmod.great.Roll;
import com.mathmod.item.SealedChamberItem;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.CirclePrice;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.ritual.ChamberVault.Contents;
import com.mathmod.scene.Gauge;
import com.mathmod.scene.Gauge.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The Chamber of one Anchor. The solid that its arc would make says how much it keeps and what it costs, and nothing stands in
 * the solid. While something is wrong or nobody pays, it is locked and keeps all that it has.
 */
public final class GreatChamber {
    private static final String KEY = ChamberWords.KEY;
    private static final int HOUR = 60 * 60 * 20;
    private static final int MINUTE = 60 * 20;
    /** Beats between two tries to pay. */
    private static final int PAY_BEATS = 5;
    private static final int SIGNALS = 15;
    /** The level of the game for whoever takes care of a server. */
    private static final int OPERATOR = 2;
    private static final String LIT_TAG = "lit";
    private static final String FREE_TAG = "free";
    private static final String PAID_TAG = "paid";
    private static final String UNPAID_TAG = "unpaid";
    private static final String NUMBER_TAG = "number";

    public enum State {
        /** A player closed it, or never opened it. */
        CLOSED,
        OPEN,
        /** It waits for Remainder. */
        UNPAID,
        /** The arc or the drawing is gone. It opens by itself when they are back. */
        BROKEN,
        /** Its solid has too little room for what it keeps. */
        SMALL
    }

    private boolean lit;
    /** Opened by a player in creative mode, who never pays. */
    private boolean free;
    /** Ticks that are paid for and not used. They stay when it is closed. */
    private int paid;
    private boolean unpaid;
    /** Where the world keeps its items, or 0 for one that was never opened. */
    private int number;

    // Not saved.
    private int beats;
    /** What a comparator was last told. */
    private int told = -1;
    private boolean wasOpen;

    public boolean lit() {
        return lit;
    }

    public int number() {
        return number;
    }

    public int paid() {
        return paid;
    }

    private static ChamberSize size(GreatProfile profile) {
        return RemainderSettings.current().chamber(profile);
    }

    private Optional<Contents> contents(ServerLevel level, BlockPos pos) {
        return number == 0 ? Optional.empty() : ChamberVault.get(level).at(level, pos, number);
    }

    /** False when it already keeps more than this outline has room for. */
    public boolean fits(ServerLevel level, BlockPos pos, GreatProfile profile) {
        return contents(level, pos).map(contents -> contents.fits(size(profile))).orElse(true);
    }

    public Component tooSmall(ServerLevel level, BlockPos pos, GreatProfile profile) {
        Contents contents = contents(level, pos).orElseThrow();
        ChamberSize size = size(profile);
        return Component.translatable(KEY + "too_small", ChamberWords.number(contents.count()), contents.used(), ChamberWords.number(size.items()), size.kinds());
    }

    public State state(ServerLevel level, RuneAnchorBlockEntity anchor) {
        GreatProfile profile = anchor.profile().orElse(null);
        return !lit ? State.CLOSED : !anchor.isChamber() || profile == null || !profile.stands() ? State.BROKEN
                : !fits(level, anchor.getBlockPos(), profile) ? State.SMALL : unpaid || !free && paid <= 0 ? State.UNPAID : State.OPEN;
    }

    public boolean open(ServerLevel level, RuneAnchorBlockEntity anchor) {
        return state(level, anchor) == State.OPEN;
    }

    // ---- what a player does

    /** Opens it, or closes it. */
    public ProgramExecutionResult touch(ServerLevel level, RuneAnchorBlockEntity anchor, @Nullable ServerPlayer toucher) {
        BlockPos pos = anchor.getBlockPos();
        Contents before = contents(level, pos).orElse(null);
        if (!allows(level, pos, before, toucher)) {
            return notYours(before, toucher);
        }
        if (lit) {
            lit = false;
            free = false;
            unpaid = false;
            level.playSound(null, pos, SoundEvents.VAULT_CLOSE_SHUTTER, SoundSource.BLOCKS, 1.0F, 0.8F);
            changed(level, anchor);
            return ProgramExecutionResult.success(KEY + "closed");
        }
        ProgramExecutionResult refusal = refusal(level, anchor);
        if (refusal != null) {
            return refusal;
        }
        GreatProfile profile = anchor.profile().orElseThrow();
        boolean creative = toucher != null && toucher.getAbilities().instabuild;
        if (!creative && paid <= 0) {
            paid = pay(level, pos, profile);
            if (paid <= 0) {
                return ProgramExecutionResult.failure(KEY + "no_payment", RemainderSettings.current().amethystPrice());
            }
        }
        if (contents(level, pos).isEmpty()) {
            number = ChamberVault.get(level).create(level, pos);
        }
        own(level, pos, toucher);
        lit = true;
        free = creative;
        unpaid = false;
        beats = 0;
        level.playSound(null, pos, SoundEvents.VAULT_OPEN_SHUTTER, SoundSource.BLOCKS, 1.0F, 0.8F);
        changed(level, anchor);
        ChamberSize size = size(profile);
        return new ProgramExecutionResult(true, KEY + "opened", List.of(ChamberWords.number(size.items()), size.kinds(), ChamberWords.hourly(size.perHour())), Map.of(), Map.of());
    }

    // ---- whose it is

    /** Operators can always help. Nobody, as redstone, is not the owner. */
    private static boolean allows(ServerLevel level, BlockPos pos, @Nullable Contents contents, @Nullable ServerPlayer person) {
        ChamberRule rule = MathModServerConfig.chamberOpensFor();
        Roll.Signature owner = contents == null ? null : contents.owner().orElse(null);
        if (owner == null || rule.allows(false, false)) {
            return true;
        }
        if (AutomaticMagic.is(person)) {
            return false;
        }
        return person.hasPermissions(OPERATOR) || rule.allows(owner.id().equals(person.getUUID()),
                AutomaticMagic.rolls(level, pos).stream().anyMatch(roll -> roll.owns(owner.id()) && roll.has(person.getUUID())));
    }

    private static ProgramExecutionResult notYours(Contents contents, @Nullable ServerPlayer person) {
        String name = contents.owner().orElseThrow().name();
        return ProgramExecutionResult.failure(KEY + (AutomaticMagic.is(person) ? "needs_hand" : rule("not_yours")), name);
    }

    /** What is said where only the owner may, and where a signature is enough too. */
    private static String rule(String key) {
        return MathModServerConfig.chamberOpensFor() == ChamberRule.OWNER ? key : key + ".signed";
    }

    private void own(ServerLevel level, BlockPos pos, @Nullable ServerPlayer person) {
        if (!AutomaticMagic.is(person)) {
            contents(level, pos).ifPresent(contents -> contents.own(new Roll.Signature(person.getUUID(), person.getGameProfile().getName())));
        }
    }

    /** What it lacks to be opened, or {@code null}. */
    @Nullable
    private ProgramExecutionResult refusal(ServerLevel level, RuneAnchorBlockEntity anchor) {
        BlockPos pos = anchor.getBlockPos();
        GreatProfile profile = anchor.profile().orElse(null);
        if (profile == null) {
            return ProgramExecutionResult.failure(KEY + "no_profile");
        }
        if (!profile.stands()) {
            int missing = profile.missing(GreatArcs.standing(level, pos, profile)).size();
            return missing > 0 ? ProgramExecutionResult.failure(KEY + "no_arc", missing) : ProgramExecutionResult.failure(KEY + "arc_chalk");
        }
        if (!fits(level, pos, profile)) {
            Contents contents = contents(level, pos).orElseThrow();
            return ProgramExecutionResult.failure(KEY + "holds_more", ChamberWords.number(contents.count()), contents.used());
        }
        return null;
    }

    /** Puts a sealed Chamber into this one, which has to be empty and large enough. @return true when the item is used up */
    public boolean unseal(ServerLevel level, RuneAnchorBlockEntity anchor, ServerPlayer player, ItemStack stack) {
        BlockPos pos = anchor.getBlockPos();
        ChamberVault vault = ChamberVault.get(level);
        Contents sealed = vault.sealed(SealedChamberItem.number(stack)).orElse(null);
        GreatProfile profile = anchor.profile().filter(GreatProfile::stands).orElse(null);
        String problem = !anchor.isChamber() ? "needs_chamber" : profile == null ? "needs_arc" : sealed == null ? "nothing_sealed"
                : contents(level, pos).filter(contents -> !contents.isEmpty()).isPresent() ? "not_empty" : null;
        if (problem != null) {
            tell(player, Component.translatable(KEY + problem));
            return false;
        }
        for (Contents one : contents(level, pos).map(there -> List.of(there, sealed)).orElse(List.of(sealed))) {
            if (!allows(level, pos, one, player)) {
                tell(player, ProgramMessageComponents.executionResult(notYours(one, player)));
                return false;
            }
        }
        ChamberSize size = size(profile);
        if (!sealed.fits(size)) {
            tell(player, Component.translatable(KEY + "too_small", ChamberWords.number(sealed.count()), sealed.used(), ChamberWords.number(size.items()), size.kinds()));
            return false;
        }
        int next = SealedChamberItem.number(stack);
        vault.settle(level, pos, next, number);
        number = next;
        own(level, pos, player);
        level.playSound(null, pos, SoundEvents.VAULT_INSERT_ITEM, SoundSource.BLOCKS, 1.0F, 0.8F);
        changed(level, anchor);
        tell(player, Component.translatable(KEY + "unsealed", ChamberWords.number(sealed.count()), sealed.used()));
        return true;
    }

    private static void tell(ServerPlayer player, Component message) {
        player.displayClientMessage(message, true);
    }

    /** The Anchor is gone. @return the item that takes all of it away, or nothing */
    public ItemStack seal(ServerLevel level, BlockPos pos) {
        ItemStack sealed = number == 0 ? ItemStack.EMPTY : ChamberVault.get(level).seal(level, pos, number);
        number = 0;
        lit = false;
        return sealed;
    }

    private void changed(ServerLevel level, RuneAnchorBlockEntity anchor) {
        anchor.setChanged();
        NetworkCenters.changed(level, anchor.getBlockPos());
    }

    // ---- what it costs

    /** Pays for the next second. @return true when something changed that has to be saved */
    public boolean beat(ServerLevel level, RuneAnchorBlockEntity anchor) {
        if (!lit) {
            return false;
        }
        BlockPos pos = anchor.getBlockPos();
        boolean save = false;
        State state = state(level, anchor);
        if (state == State.OPEN && !free) {
            paid = Math.max(0, paid - CorrespondenceRitual.BEAT);
            save = true;
        }
        if ((state == State.OPEN || state == State.UNPAID) && !free && paid <= 0 && (!unpaid || beats++ % PAY_BEATS == 0)) {
            paid = pay(level, pos, anchor.profile().orElseThrow());
            if (paid <= 0 && !unpaid) {
                level.playSound(null, pos, SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 0.7F);
            }
            unpaid = paid <= 0;
            save = true;
        }
        boolean now = open(level, anchor);
        if (now != wasOpen) {
            wasOpen = now;
            NetworkCenters.changed(level, pos);
        }
        int signal = signal(level, anchor);
        if (signal != told) {
            told = signal;
            level.updateNeighbourForOutputSignal(pos, anchor.getBlockState().getBlock());
        }
        return save;
    }

    /** From the Cistern of its Nexus, from the nearest one, or a whole shard. @return the ticks that it lasts, or 0 when nobody could pay */
    private static int pay(ServerLevel level, BlockPos pos, GreatProfile profile) {
        int unit = Math.max(1, (int) (HOUR / size(profile).perHour()));
        if (NetworkCenters.of(level, pos).flatMap(center -> center.payer(level)).or(() -> RemainderCisternBlockEntity.nearest(level, pos, null, near -> near.amount() > 0))
                .filter(cistern -> cistern.take(1)).isPresent()) {
            return unit;
        }
        int units = RemainderSettings.current().amethystPrice();
        return CirclePayment.turn(level, pos, new CirclePrice(units, Map.of(), Map.of(), Map.of())).success() ? units * unit : 0;
    }

    // ---- what hoppers and networks reach

    /** Its items. Without room or payment it has no slots, but it stays the same inventory for who knows it already. */
    public IItemHandler handler(RuneAnchorBlockEntity anchor) {
        return new Items(anchor);
    }

    /** A slot has as many of its kind as there are, but gives no more than one stack at once. */
    private final class Items implements IItemHandler {
        private final RuneAnchorBlockEntity anchor;

        private Items(RuneAnchorBlockEntity anchor) {
            this.anchor = anchor;
        }

        @Nullable
        private Contents opened() {
            return !anchor.isRemoved() && anchor.getLevel() instanceof ServerLevel level && open(level, anchor) ? contents(level, anchor.getBlockPos()).orElse(null) : null;
        }

        private ChamberSize room() {
            return size(anchor.profile().orElseThrow());
        }

        @Override
        public int getSlots() {
            Contents contents = opened();
            return contents == null ? 0 : contents.slots(room());
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            Contents contents = opened();
            return contents == null ? ItemStack.EMPTY : contents.at(slot).copy();
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            Contents contents = opened();
            if (contents == null || !isItemValid(slot, stack)) {
                return stack;
            }
            int put = contents.put(room(), slot, stack, simulate);
            return put == 0 ? stack : stack.copyWithCount(stack.getCount() - put);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            Contents contents = opened();
            return contents == null ? ItemStack.EMPTY : contents.take(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return opened() == null ? 0 : room().items();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return !(stack.getItem() instanceof SealedChamberItem) && anchor.getLevel() instanceof ServerLevel level
                    && NetworkCenters.of(level, anchor.getBlockPos()).map(center -> center.takes(stack)).orElse(true);
        }
    }

    // ---- what it shows

    /** From 0 to 15, as a chest tells a comparator. */
    public int signal(ServerLevel level, RuneAnchorBlockEntity anchor) {
        Contents contents = contents(level, anchor.getBlockPos()).filter(any -> open(level, anchor)).orElse(null);
        return contents == null || contents.isEmpty() ? 0 : 1 + Mth.floor((SIGNALS - 1.0D) * contents.count() / size(anchor.profile().orElseThrow()).items());
    }

    public List<Component> describe(ServerLevel level, RuneAnchorBlockEntity anchor) {
        BlockPos pos = anchor.getBlockPos();
        List<Component> lines = new ArrayList<>();
        ProgramExecutionResult refusal = refusal(level, anchor);
        State state = state(level, anchor);
        if (lit || refusal == null) {
            lines.add(line(state));
        }
        if (refusal != null) {
            lines.add(Component.translatable(refusal.messageKey(), refusal.messageArguments().toArray()));
        }
        GreatProfile profile = anchor.profile().orElse(null);
        ChamberSize size = profile == null ? null : size(profile);
        if (size != null) {
            Contents contents = contents(level, pos).orElse(null);
            lines.add(Component.translatable(KEY + "shape", ChamberWords.shape(profile)));
            lines.add(Component.translatable(KEY + "items", ChamberWords.number(contents == null ? 0 : contents.count()), ChamberWords.number(size.items())));
            lines.add(Component.translatable(KEY + "kinds", contents == null ? 0 : contents.used(), size.kinds()));
            lines.add(free ? Component.translatable(KEY + "free") : Component.translatable(KEY + "price", ChamberWords.hourly(size.perHour())));
        }
        if (paid > 0 && !free) {
            lines.add(Component.translatable(KEY + "paid", Math.ceilDiv(paid, MINUTE)));
        }
        if (number > 0) {
            lines.add(Component.translatable(KEY + "number", number));
        }
        if (!MathModServerConfig.chamberOpensFor().allows(false, false)) {
            contents(level, pos).flatMap(Contents::owner).ifPresent(owner -> lines.add(Component.translatable(KEY + rule("owner"), owner.name())));
        }
        return lines;
    }

    private static Component line(State state) {
        return Component.translatable(KEY + "state." + Gauge.id(state));
    }

    public Component line(ServerLevel level, RuneAnchorBlockEntity anchor) {
        return line(state(level, anchor));
    }

    public Mood mood(ServerLevel level, RuneAnchorBlockEntity anchor) {
        return switch (state(level, anchor)) {
            case OPEN -> Mood.WORKS;
            case CLOSED -> Mood.WAITS;
            case UNPAID, BROKEN, SMALL -> Mood.STOPPED;
        };
    }

    /** How much of its room is taken, on its symbol. */
    public Optional<Gauge> gauge(ServerLevel level, RuneAnchorBlockEntity anchor, Spot spot) {
        return !lit ? Optional.empty() : contents(level, anchor.getBlockPos()).filter(any -> anchor.profile().isPresent()).map(contents -> {
            int all = size(anchor.profile().get()).items();
            return Gauge.of(spot, mood(level, anchor), Kind.KEPT, contents.count(), all, Gauge.number(contents.count()));
        });
    }

    // ---- saving

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(LIT_TAG, lit);
        tag.putBoolean(FREE_TAG, free);
        tag.putInt(PAID_TAG, paid);
        tag.putBoolean(UNPAID_TAG, unpaid);
        tag.putInt(NUMBER_TAG, number);
        return tag;
    }

    public void load(CompoundTag tag) {
        lit = tag.getBoolean(LIT_TAG);
        free = tag.getBoolean(FREE_TAG);
        paid = Math.max(0, tag.getInt(PAID_TAG));
        unpaid = tag.getBoolean(UNPAID_TAG);
        number = Math.max(0, tag.getInt(NUMBER_TAG));
    }
}
