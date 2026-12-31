package com.mathmod.item;

import com.mathmod.network.OpenGapsPayload;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.cipher.Gap;
import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.CipherBook;
import com.mathmod.cipher.CipherFloor;
import com.mathmod.cipher.CipherLimits;
import com.mathmod.cipher.CipherPixels;
import com.mathmod.cipher.CipherText;
import com.mathmod.cipher.KeptCipher;
import com.mathmod.cipher.WrittenCipher;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.PlaceGlyph;
import com.mathmod.drawing.Spot;
import com.mathmod.figure.AnchorCircle;
import com.mathmod.figure.AnchorFigure;
import com.mathmod.great.GreatFigures;
import com.mathmod.registry.ModAttachments;
import com.mathmod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Keeps circles as Ciphers and writes them with chalk. A player only sends which one, its name and its pixels: whether the
 * circle has worked, what the floor allows and what it costs is found out here again.
 */
public final class CipherScribe {
    private static final String KEY = "cipher.mathmod.";

    /** What keeps a Cipher from being written. */
    public enum Obstacle {
        /** The Anchor has a drawing, a theorem or another Cipher. */
        IN_USE,
        /** It looks like its circle, so on the floor that is what is drawn. */
        AS_CIRCLE,
        NO_FLOOR,
        /** The drawing of another Anchor is in the way. */
        OTHERS,
        /** The sigil of a value is in the way. */
        ON_VALUE,
        NO_CHALK;

        public String translationKey() {
            return KEY + "write." + name().toLowerCase(Locale.ROOT);
        }
    }

    private CipherScribe() {
    }

    public static CipherBook book(Player player) {
        return player.getData(ModAttachments.CIPHERS);
    }

    // ---- what a player knows

    /** What of the circle around an Anchor could be kept. Empty until it has worked, and for one that chalk could not write again. */
    public static Optional<ChalkFunction> keepable(RuneAnchorBlockEntity anchor) {
        return anchor.isProved() ? ChalkFunction.dyed(anchor.circle()).filter(function -> function.plain().fits()) : Optional.empty();
    }

    /** @param id nothing for a new one, from the circle around the Anchor. @param pixels empty for one that looks like its circle. @param open the questions that stay open */
    public static void keep(ServerPlayer player, BlockPos pos, String id, String said, Optional<CipherPixels> pixels, List<Gap> open) {
        CipherBook book = book(player);
        String name = PlaceGlyph.clean(said);
        Cipher next;
        if (id.isEmpty()) {
            RuneAnchorBlockEntity anchor = ChalkItem.reached(player, pos, Spot.CENTER);
            if (anchor == null) {
                return;
            }
            ChalkFunction function = keepable(anchor).orElse(null);
            if (function == null) {
                tell(player, anchor.isProved() ? "keep.unreadable" : "keep.unproved");
                return;
            }
            next = new Cipher(UUID.randomUUID().toString(), name, player.getGameProfile().getName(), pixels, open, function);
        } else {
            Cipher known = book.byId(id).orElse(null);
            if (known == null) {
                return;
            }
            next = known.looking(name, pixels, open);
        }
        if (open.size() > CipherLimits.current().mostGaps() || open.stream().distinct().count() < open.size() || !Gap.of(next.function().plain()).containsAll(open)) {
            // The window offers no such ones.
            return;
        }
        CipherBook.Problem problem = book.problem(id, name, pixels, CipherLimits.current()).orElse(null);
        if (problem != null) {
            player.displayClientMessage(Component.translatable(problem.refusal().translationKey(), problem.other()), true);
            return;
        }
        know(player, book.with(next), next);
        tell(player, id.isEmpty() ? "kept" : "changed", name);
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7F, 1.2F);
    }

    /** Puts a Cipher into the book. Whoever knows it knows what it is made of. */
    static void know(ServerPlayer player, CipherBook book, Cipher cipher) {
        player.setData(ModAttachments.CIPHERS, book);
        ChalkPieces.learn(player, cipher.function());
    }

    /** What is written somewhere stays, because each Anchor has its own copy. */
    public static void forget(ServerPlayer player, String id) {
        CipherBook book = book(player);
        book.byId(id).ifPresent(known -> {
            player.setData(ModAttachments.CIPHERS, book.without(id));
            tell(player, "forgotten", known.name());
        });
    }

    /** True when each Cipher in a function is as this player knows it, or stands there already. */
    static boolean knowsInside(Player player, RuneAnchorBlockEntity anchor, ChalkFunction function) {
        CipherBook book = book(player);
        List<Cipher> there = ChalkFunction.of(anchor.said()).map(said -> CipherText.inside(said).toList()).orElse(List.of());
        return CipherText.inside(function).allMatch(inside -> there.contains(inside) || book.holds(inside));
    }

    // ---- chalk

    /** The chalk that it takes. One that looks like its circle takes what the circle takes. */
    public static int price(Player player, RuneAnchorBlockEntity anchor, Cipher cipher, boolean large) {
        CipherLimits limits = CipherLimits.current();
        return !large ? limits.chalkSmall() : cipher.drawn().map(pixels -> pixels.blocks() * limits.chalkPerPixel())
                .orElseGet(() -> ChalkScribe.work(player, anchor, cipher.function().plain()).plan().chalk());
    }

    /** The window asks this too, for what the client knows of the floor. */
    public static Optional<Obstacle> obstacle(Player player, RuneAnchorBlockEntity anchor, Cipher cipher, boolean large) {
        if (anchor.hasCipher() || anchor.hasProgram() || !anchor.takesCipher() || !anchor.drawing().isEmpty()) {
            return Optional.of(Obstacle.IN_USE);
        }
        if (large && cipher.drawn().isEmpty()) {
            return Optional.of(Obstacle.AS_CIRCLE);
        }
        Obstacle floor = large ? floorProblem(player, anchor.getBlockPos(), cipher.drawn().orElseThrow()) : null;
        return floor != null ? Optional.of(floor)
                : !player.hasInfiniteMaterials() && ChalkPurse.count(player, ChalkItem.white(player)) < price(player, anchor, cipher, large) ? Optional.of(Obstacle.NO_CHALK) : Optional.empty();
    }

    private static Obstacle floorProblem(Player player, BlockPos anchor, CipherPixels pixels) {
        Level level = player.level();
        List<DrawnPixels.Cell> cells = pixels.pixels().stream().map(pixel -> new DrawnPixels.Cell(pixel.x(), pixel.z())).toList();
        if (AnchorDrawing.valueUnder(level, anchor, cells).isPresent()) {
            return Obstacle.ON_VALUE;
        }
        BlockState chalk = ModBlocks.CIPHER_PIXEL.get().defaultBlockState();
        for (CipherPixels.Pixel pixel : pixels.pixels()) {
            BlockPos pos = CipherFloor.place(anchor, pixel);
            if (level.isLoaded(pos) && level.getBlockState(pos).is(ModBlocks.CIPHER_PIXEL.get()) || GreatFigures.chalkAt(level, pos)) {
                return Obstacle.OTHERS;
            }
            if (!level.isLoaded(pos) || !level.getBlockState(pos).isAir() || !chalk.canSurvive(level, pos) || level.isOutsideBuildHeight(pos)
                    || !level.getWorldBorder().isWithinBounds(pos) || !level.mayInteract(player, pos)) {
                return Obstacle.NO_FLOOR;
            }
        }
        return AnchorDrawing.touchesOthers(level, anchor, cells) ? Obstacle.OTHERS : null;
    }

    public static void write(ServerPlayer player, BlockPos pos, String id, boolean large) {
        write(player, pos, id, large, 0);
    }

    /** @param turn quarters of a turn, clockwise. Only a large one in pixels has any */
    public static void write(ServerPlayer player, BlockPos pos, String id, boolean large, int turn) {
        RuneAnchorBlockEntity anchor = ChalkItem.reached(player, pos, Spot.CENTER);
        Cipher known = book(player).byId(id).orElse(null);
        int turned = known != null && large && known.drawn().isPresent() ? Math.floorMod(turn, 4) : 0;
        Cipher cipher = known == null ? null : known.turned(turned);
        if (anchor == null || cipher == null) {
            return;
        }
        if (!ChalkItem.inscribes(ChalkItem.held(player))) {
            ChalkItem.tell(player, "only_white");
            return;
        }
        Obstacle obstacle = obstacle(player, anchor, cipher, large).orElse(null);
        if (obstacle == Obstacle.AS_CIRCLE) {
            ChalkScribe.write(player, pos, cipher.function().plain(), true);
            return;
        }
        if (obstacle != null) {
            player.displayClientMessage(Component.translatable(obstacle.translationKey(), price(player, anchor, cipher, large)), true);
            return;
        }
        if (large && !lay(player, pos, cipher.drawn().orElseThrow())) {
            player.displayClientMessage(Component.translatable(Obstacle.NO_FLOOR.translationKey()), true);
            return;
        }
        int price = price(player, anchor, cipher, large);
        if (!player.hasInfiniteMaterials()) {
            ChalkItem chalk = ChalkItem.white(player);
            ChalkPurse.take(player, chalk, price);
        }
        anchor.setCipher(new WrittenCipher(KeptCipher.of(known), large, false, turned));
        tell(player, "written", cipher.name(), price);
        ask(player, anchor);
        player.level().playSound(null, pos, SoundEvents.CALCITE_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
    }

    /** All the pixels or none, and whoever guards the place is asked. */
    private static boolean lay(ServerPlayer player, BlockPos anchor, CipherPixels pixels) {
        ServerLevel level = player.serverLevel();
        List<BlockSnapshot> before = new ArrayList<>();
        for (CipherPixels.Pixel pixel : pixels.pixels()) {
            BlockPos pos = CipherFloor.place(anchor, pixel);
            before.add(BlockSnapshot.create(level.dimension(), level, pos));
            level.setBlock(pos, ModBlocks.CIPHER_PIXEL.get().defaultBlockState(), Block.UPDATE_ALL);
        }
        if (!EventHooks.onMultiBlockPlace(player, before, Direction.UP)) {
            return true;
        }
        before.reversed().forEach(snapshot -> snapshot.restore(Block.UPDATE_ALL));
        return false;
    }

    /**
     * A block of a line was drawn. With it, the lines around an Anchor may be the symbol of a Cipher that this player knows,
     * and one that is almost there shows what is wrong. For anybody else they are only lines.
     */
    static void lineDrawn(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        RuneAnchorBlockEntity mended = CipherFloor.anchorOf(level, pos).orElse(null);
        if (mended != null && level.getFluidState(pos).isEmpty()) {
            fill(level, pos);
            say(player, mended);
            return;
        }
        CipherBook book = book(player);
        if (book.ciphers().stream().allMatch(cipher -> cipher.drawn().isEmpty())) {
            return;
        }
        int leastDifference = CipherLimits.current().leastDifference();
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-CipherPixels.HALF, 0, -CipherPixels.HALF), pos.offset(CipherPixels.HALF, 0, CipherPixels.HALF))) {
            if (!level.isLoaded(at) || !(level.getBlockEntity(at) instanceof RuneAnchorBlockEntity anchor) || anchor.hasCipher() || anchor.hasProgram()
                    || !anchor.takesCipher() || !anchor.drawing().isEmpty()) {
                continue;
            }
            BlockPos middle = anchor.getBlockPos();
            CipherPixels lines = CipherFloor.lines(level, middle);
            CipherBook.Meant found = book.meant(lines, leastDifference).orElse(null);
            if (found == null) {
                continue;
            }
            Cipher meant = found.cipher();
            CipherPixels pixels = found.pixels();
            Spot wrong = lines.wrong(pixels).map(CipherPixels.Pixel::spot).orElse(null);
            if (wrong == null) {
                pixels.pixels().forEach(pixel -> fill(level, CipherFloor.place(middle, pixel)));
                anchor.setCipher(new WrittenCipher(KeptCipher.of(meant), true, true, found.turn()));
                tell(player, "drawn", meant.name());
                level.playSound(null, middle, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7F, 1.0F);
            } else {
                boolean missing = pixels.has((int) wrong.x(), (int) wrong.z());
                tell(player, missing ? "almost" : "almost_over", meant.name(), pixels.difference(lines), AnchorFigure.place(wrong));
                AnchorCircle.pointAt(player, middle, wrong);
            }
            return;
        }
    }

    private static void fill(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, ModBlocks.CIPHER_PIXEL.get().defaultBlockState());
    }

    /** Opens the window with what the Cipher on an Anchor asks, for whoever knows it. @return false when it asks nothing */
    static boolean ask(ServerPlayer player, RuneAnchorBlockEntity anchor) {
        Cipher cipher = anchor.written().flatMap(WrittenCipher::cipher).filter(written -> !written.gaps().isEmpty()).orElse(null);
        if (cipher == null || !anchor.isCipherWhole() || anchor.hides(player)) {
            return false;
        }
        PacketDistributor.sendToPlayer(player, new OpenGapsPayload(anchor.getBlockPos(), cipher));
        return true;
    }

    /** Answers the gaps of the Cipher on an Anchor. All of them together take one touch of chalk. */
    public static void fill(ServerPlayer player, BlockPos pos, List<Answer.Symbol> fills) {
        RuneAnchorBlockEntity anchor = ChalkItem.reached(player, pos, Spot.CENTER);
        WrittenCipher written = anchor == null ? null : anchor.written().orElse(null);
        Cipher before = written == null ? null : written.cipher().orElse(null);
        if (before == null || anchor.hasProgram() || anchor.hides(player) || before.gaps().isEmpty() || fills.size() != before.gaps().size()) {
            return;
        }
        if (!ChalkItem.inscribes(ChalkItem.held(player))) {
            ChalkItem.tell(player, "only_white");
            return;
        }
        WrittenCipher next = written.filled(fills);
        if (!next.cipher().orElseThrow().fills().equals(fills)) {
            // Something of another type. No choice of the window leads here.
            return;
        }
        if (before.fills().equals(fills)) {
            return;
        }
        int price = CipherLimits.current().chalkFill();
        if (!player.hasInfiniteMaterials()) {
            if (ChalkPurse.count(player, ChalkItem.white(player)) < price) {
                tell(player, "write.no_chalk", price);
                return;
            }
            ChalkItem chalk = ChalkItem.white(player);
            ChalkPurse.take(player, chalk, price);
        }
        anchor.setCipher(next);
        tell(player, "filled", before.name(), price);
        player.level().playSound(null, pos, SoundEvents.CALCITE_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
    }

    /** What the symbol on an Anchor is, and the pixel that it lacks. */
    static void say(ServerPlayer player, RuneAnchorBlockEntity anchor) {
        Spot missing = anchor.missingPixel().orElse(null);
        if (missing == null) {
            player.displayClientMessage(anchor.cipherLine(player), true);
        } else {
            tell(player, "broken", AnchorFigure.place(missing));
            AnchorCircle.pointAt(player, anchor.getBlockPos(), missing);
        }
    }

    static void erase(ServerPlayer player, RuneAnchorBlockEntity anchor) {
        anchor.written().flatMap(WrittenCipher::floor).ifPresent(pixels -> CipherFloor.erase(player.serverLevel(), anchor.getBlockPos(), pixels));
        anchor.setCipher(null);
        tell(player, "erased");
        player.level().playSound(null, anchor.getBlockPos(), SoundEvents.CALCITE_BREAK, SoundSource.BLOCKS, 0.6F, 1.4F);
    }

    /** Refuses another drawing where a Cipher stands. */
    public static boolean refuses(Player player, RuneAnchorBlockEntity anchor) {
        if (anchor.hasCipher()) {
            tell(player, "in_the_way");
        }
        return anchor.hasCipher();
    }

    private static void tell(Player player, String message, Object... arguments) {
        player.displayClientMessage(Component.translatable(KEY + message, arguments), true);
    }
}
