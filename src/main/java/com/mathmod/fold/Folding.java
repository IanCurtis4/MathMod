package com.mathmod.fold;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.cipher.Cipher;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Foldable;
import com.mathmod.drawing.Slice;
import com.mathmod.figure.AnchorFigure;
import com.mathmod.program.CastCooldown;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.CirclePrice;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramExecutor;
import com.mathmod.registry.ModItems;
import com.mathmod.ritual.CavalieriLathe;
import com.mathmod.ritual.CorrespondenceRitual;
import com.mathmod.ritual.EratosthenesGnomon;
import com.mathmod.ritual.FoldedSolid;
import com.mathmod.ritual.FoldedTrips;
import com.mathmod.ritual.HarmonicChoir.Chorus;
import com.mathmod.ritual.Ritual;
import com.mathmod.ritual.RitualAltar;
import com.mathmod.ritual.SightLine;
import com.mathmod.ritual.SunLine;
import com.mathmod.ritual.TriangulationCorner;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import com.mathmod.tables.TurnedOffRunes;
import com.mojang.datafixers.util.Either;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * Folds a ritual that is ready into a blank sheet, and casts a folded one. The place works once and is paid there, more than for
 * the same ritual on the floor. The sheet then does it once, wherever its holder is.
 */
public final class Folding {
    private static final String KEY = "fold.mathmod.";

    private Folding() {
    }

    // ---- at the Anchor

    /** Takes one blank sheet of the stack, or says why not and takes nothing. */
    public static ProgramExecutionResult fold(ServerPlayer player, ItemStack stack, RuneAnchorBlockEntity anchor) {
        ServerLevel level = player.serverLevel();
        BlockPos pos = anchor.getBlockPos();
        if (anchor.hasProgram() || anchor.great().isPresent() || anchor.isRoll() || anchor.isChamber() || anchor.alloy().isPresent() || anchor.network().speaks()) {
            return failure("stays");
        }
        if (anchor.missingPixel().isPresent()) {
            return ProgramExecutionResult.failure("cipher.mathmod.broken", AnchorFigure.place(anchor.missingPixel().get()));
        }
        Optional<ProgramExecutionResult> off = anchor.turnedOff(level).map(ritual -> ritual.refusal());
        if (off.isPresent()) {
            return off.get();
        }
        RitualAltar altar = anchor.altar(level).orElse(null);
        if (!anchor.circle().speaks() && altar == null) {
            return failure("empty");
        }
        Optional<ProgramExecutionResult> silent = anchor.silent(level);
        if (silent.isPresent()) {
            return silent.get();
        }
        if (altar != null && !altar.complete()) {
            return ProgramExecutionResult.failure(altar.ritual().incomplete());
        }
        CircleReading now = anchor.now(level).orElseThrow();
        CirclePrice price;
        FoldedMagic magic;
        Chorus chorus = null;
        if (altar != null && altar.ritual() == Ritual.LATHE) {
            Slice slice = anchor.circle().slice().orElseThrow();
            Either<FoldedSolid, ProgramExecutionResult> solid = CavalieriLathe.fold(level, pos, slice, anchor.said(), anchor.itself().orElse(null), altar);
            if (solid.right().isPresent()) {
                return solid.right().get();
            }
            FoldedSolid whole = solid.left().orElseThrow();
            price = CavalieriLathe.price(slice, whole.size());
            magic = new FoldedMagic(Optional.of(Ritual.LATHE), Optional.empty(), Optional.empty(), 1.0D, Optional.empty(), Optional.of(whole));
        } else {
            Optional<ProgramExecutionResult> no = Foldable.refusal(now).map(Folding::failure).or(() -> ProgramExecutor.refusal(now, level));
            if (no.isPresent()) {
                return no.get();
            }
            ChalkFunction function = ChalkFunction.dyed(now).map(ChalkFunction::plain).orElse(null);
            if (function == null) {
                return failure("unreadable");
            }
            Optional<GlobalPos> home = Optional.empty();
            price = CirclePayment.price(now);
            if (altar != null && altar.ritual() == Ritual.TRIANGULATION) {
                if (!anchor.corner().shines(level, pos)) {
                    return failure("home.open");
                }
                home = Optional.of(GlobalPos.of(level.dimension(), pos));
                price = CirclePayment.again(price);
            } else if (altar != null && altar.ritual() == Ritual.GNOMON) {
                SunLine line = SunLine.of(now).orElseThrow();
                if (!anchor.gnomon().knows(line)) {
                    return failure("unmeasured");
                }
                price = EratosthenesGnomon.price(line);
            } else if (altar != null && altar.ritual() == Ritual.CHOIR) {
                chorus = Chorus.of(pos, altar).orElseThrow();
            }
            Optional<Cipher> cipher = anchor.written().flatMap(written -> written.kept().cipher())
                    .map(own -> new Cipher(own.id(), own.name(), own.author(), own.drawn(), List.of(), function));
            magic = new FoldedMagic(Optional.ofNullable(altar).map(RitualAltar::ritual), cipher, cipher.isPresent() ? Optional.empty() : Optional.of(function),
                    chorus == null ? 1.0D : chorus.gain(), home, Optional.empty());
        }
        ItemStack folded = new ItemStack(ModItems.RITUAL_SHEET.get());
        if (!magic.write(folded)) {
            return failure("unreadable");
        }
        ProgramExecutionResult paid = player.getAbilities().instabuild ? ProgramExecutionResult.success("block.mathmod.rune_anchor.circle.folded")
                : CirclePayment.fold(level, pos, price.times(Prices.FOLDED_TIMES.count()));
        if (!paid.success()) {
            return paid;
        }
        stack.consume(1, player);
        player.getInventory().placeItemBackInInventory(folded);
        anchor.glow(level);
        if (chorus != null) {
            chorus.sing(level);
        }
        level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1.0F, 0.8F);
        return paid;
    }

    // ---- in the hand

    /** Casts it and spends it. A refusal spends nothing. */
    public static ProgramExecutionResult cast(ServerPlayer player, ItemStack stack) {
        FoldedMagic magic = FoldedMagic.on(stack).orElse(null);
        if (magic == null) {
            return failure("later");
        }
        if (player.getCooldowns().isOnCooldown(ModItems.PROGRAMMED_TALISMAN.get()) || player.getCooldowns().isOnCooldown(stack.getItem())) {
            return failure("rests");
        }
        Optional<ProgramExecutionResult> off = magic.ritual().map(Ritual::switched).filter(ritual -> !ritual.on()).map(ritual -> ritual.refusal())
                .or(() -> magic.reading().flatMap(TurnedOffRunes::refusal));
        if (off.isPresent()) {
            return off.get();
        }
        CircleReading circle = magic.reading().orElse(null);
        if (circle == null) {
            return spent(player, stack, null, target(player).map(base -> magic.solid().orElseThrow().raise(player, base)).orElseGet(() -> failure("solid.aim")));
        }
        if (magic.is(Ritual.GNOMON)) {
            SunLine line = SunLine.of(circle).orElse(null);
            ItemStack sheet = stack.copyWithCount(1);
            return line == null ? failure("later") : FoldedTrips.start(player, line, () -> spendFrom(player, sheet, circle));
        }
        return spent(player, stack, circle, magic.is(Ritual.CORRESPONDENCE) ? CorrespondenceRitual.unfold(player, circle)
                : magic.is(Ritual.TRIANGULATION) ? TriangulationCorner.back(player, magic.home().orElseThrow(), new SightLine(circle))
                : ProgramExecutor.executeFolded(circle, player, magic.gain()));
    }

    private static ProgramExecutionResult spent(ServerPlayer player, ItemStack stack, @Nullable CircleReading circle, ProgramExecutionResult result) {
        if (result.success()) {
            spend(player, stack, circle);
        }
        return result;
    }

    /** The rest is the one of the talismans, and they share it. */
    private static void spend(ServerPlayer player, ItemStack stack, @Nullable CircleReading circle) {
        stack.consume(1, player);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.3F);
        if (!player.getAbilities().instabuild) {
            int ticks = circle == null ? CastCooldown.ticks(0) : ProgramExecutor.rest(circle);
            player.getCooldowns().addCooldown(ModItems.PROGRAMMED_TALISMAN.get(), ticks);
            player.getCooldowns().addCooldown(ModItems.RITUAL_SHEET.get(), ticks);
        }
    }

    /** After a trip that took a while the sheet may be in another place of the inventory, or in none. */
    private static boolean spendFrom(ServerPlayer player, ItemStack sheet, CircleReading circle) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack held = player.getInventory().getItem(slot);
            if (ItemStack.isSameItemSameComponents(held, sheet)) {
                spend(player, held, circle);
                return true;
            }
        }
        return false;
    }

    /** Where a solid would stand: on the block that the player looks at, or against it. */
    private static Optional<BlockPos> target(ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = player.serverLevel().clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(Ranges.BLINK.now())), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        return hit.getType() != HitResult.Type.BLOCK ? Optional.empty()
                : Optional.of(player.serverLevel().getBlockState(hit.getBlockPos()).canBeReplaced() ? hit.getBlockPos() : hit.getBlockPos().relative(hit.getDirection()));
    }

    private static ProgramExecutionResult failure(String message) {
        return ProgramExecutionResult.failure(KEY + message);
    }
}
