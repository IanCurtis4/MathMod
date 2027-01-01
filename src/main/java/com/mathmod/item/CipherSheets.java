package com.mathmod.item;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieces;
import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.CipherBook;
import com.mathmod.cipher.CipherLimits;
import com.mathmod.cipher.SheetCipher;
import com.mathmod.cipher.WorldCipher;
import com.mathmod.cipher.WorldCiphers;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.PlaceGlyph;
import com.mathmod.figure.OverheadWords;
import com.mathmod.fold.FoldedMagic;
import com.mathmod.knowledge.KnowledgeKind;
import com.mathmod.knowledge.KnowledgeService;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.ritual.NodeSense;
import com.mathmod.solid.Rewriting;
import com.mathmod.solid.SolidForm;
import com.mathmod.util.NamespacedId;
import java.util.UUID;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;
import java.util.Optional;

/**
 * Passes Ciphers on. A sheet takes the copy of one that its writer knows, and whoever reads it knows it too. A player only
 * sends which one to write: what they know, and what a sheet says, is found out here.
 */
public final class CipherSheets {
    private static final String KEY = "cipher.mathmod.sheet.";
    /** Before the name of a Cipher, in what a player remembers of the places that taught one. */
    private static final String TAUGHT = "cipher/";

    private CipherSheets() {
    }

    public static Optional<SheetCipher> on(ItemStack stack) {
        return Optional.ofNullable(stack.get(ModDataComponents.SHEET_CIPHER.get()));
    }

    public static boolean isBlank(ItemStack stack) {
        return stack.is(ModItems.RITUAL_SHEET.get()) && on(stack).isEmpty() && RitualSheetItem.errand(stack).isEmpty() && !FoldedMagic.isOn(stack) && !BlueprintSheets.isOn(stack);
    }

    /** A sheet with it. Empty when it is too long for one. */
    public static Optional<ItemStack> sheet(Cipher cipher, boolean world) {
        return SheetCipher.of(cipher, world).map(copy -> {
            ItemStack sheet = new ItemStack(ModItems.RITUAL_SHEET.get());
            sheet.set(ModDataComponents.SHEET_CIPHER.get(), copy);
            return sheet;
        });
    }

    // ---- writing

    /** From the window of a blank sheet. */
    public static void write(ServerPlayer player, InteractionHand hand, String id) {
        ItemStack stack = player.getItemInHand(hand);
        Cipher cipher = CipherScribe.book(player).byId(id).orElse(null);
        if (cipher != null && isBlank(stack)) {
            write(player, stack, cipher);
        }
    }

    /** What is written on an Anchor, for whoever knows it. It is copied as they know it, without what fills its gaps there. */
    static void copy(ServerPlayer player, ItemStack stack, RuneAnchorBlockEntity anchor) {
        Cipher written = anchor.written().flatMap(there -> there.kept().cipher()).orElse(null);
        if (written == null || anchor.hides(player)) {
            player.displayClientMessage(anchor.cipherLine(player), true);
            return;
        }
        if (anchor.missingPixel().isPresent()) {
            CipherScribe.say(player, anchor);
            return;
        }
        write(player, stack, CipherScribe.book(player).byId(written.id()).orElse(written));
    }

    private static void write(ServerPlayer player, ItemStack stack, Cipher cipher) {
        ItemStack copy = sheet(cipher, false).orElse(null);
        if (copy == null) {
            tell(player, "too_long", cipher.name());
            return;
        }
        stack.consume(1, player);
        player.getInventory().placeItemBackInInventory(copy);
        tell(player, "written", cipher.name());
        turnPage(player);
    }

    /**
     * Under a hexagon in the air: a copy of the magic on this Anchor, with other answers. It is a Cipher of its own, so nothing
     * changes for those who know the first one.
     */
    static void rewrite(ServerPlayer player, ItemStack stack, RuneAnchorBlockEntity anchor) {
        SolidForm form = anchor.solid().orElseThrow();
        Rewriting says = form.rewriting().orElseThrow().said();
        if (says == null) {
            player.displayClientMessage(OverheadWords.line(form), true);
            return;
        }
        ChalkFunction before = anchor.circle().found() && anchor.missingPixel().isEmpty() && !anchor.network().speaks() ? ChalkFunction.dyed(anchor.circle()).orElse(null) : null;
        if (before == null) {
            tell(player, "rewrite.nothing");
            return;
        }
        ChalkFunction after = says.of(before, node -> NodeSense.under(player.serverLevel(), anchor.getBlockPos(), SolidPieces.place(anchor.getBlockPos(), node))).orElse(null);
        if (after == null) {
            tell(player, "rewrite.no_change");
            return;
        }
        // A name is what somebody could have typed, so it is no key.
        String name = anchor.written().flatMap(there -> there.kept().cipher()).map(written -> PlaceGlyph.next(written.name()))
                .orElse(player.clientInformation().language().startsWith("pt") ? "Reescrita" : "Rewritten");
        List<Cipher> own = CipherScribe.book(player).ciphers();
        while (taken(own, name)) {
            name = PlaceGlyph.next(name);
        }
        Cipher next = new Cipher(UUID.randomUUID().toString(), name, player.getGameProfile().getName(), Optional.empty(), List.of(), after);
        if (sheet(next, false).flatMap(CipherSheets::on).flatMap(SheetCipher::cipher).isEmpty()) {
            tell(player, "too_long", next.name());
            return;
        }
        write(player, stack, next);
        anchor.worked(player.serverLevel(), player);
    }

    private static boolean taken(List<Cipher> own, String name) {
        return own.stream().anyMatch(cipher -> PlaceGlyph.same(cipher.name(), name));
    }

    // ---- reading

    /** Whoever reads it knows it from now on, and the sheet is spent. When that cannot be, the sheet stays. */
    static void read(ServerPlayer player, ItemStack stack) {
        SheetCipher sheet = on(stack).orElse(null);
        Cipher cipher = sheet == null ? null : sheet.cipher().map(copy -> told(player, copy, sheet.world())).orElse(null);
        if (cipher == null) {
            player.displayClientMessage(Component.translatable("cipher.mathmod.later"), true);
            return;
        }
        CipherBook book = CipherScribe.book(player);
        Cipher known = known(book, cipher).orElse(null);
        if (known != null) {
            tell(player, "known", known.name());
            return;
        }
        CipherBook.Problem problem = book.clash(cipher, CipherLimits.current()).orElse(null);
        if (problem != null) {
            player.displayClientMessage(Component.translatable(KEY + "clash." + problem.refusal().name().toLowerCase(Locale.ROOT), problem.other()), true);
            return;
        }
        CipherScribe.know(player, book.with(cipher), cipher);
        stack.consume(1, player);
        player.displayClientMessage(cipher.author().isEmpty() ? text("learned", cipher.name()) : text("learned.by", cipher.name(), cipher.author()), true);
        turnPage(player);
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7F, 1.2F);
    }

    /** The same one, or one that looks and does the same. */
    private static Optional<Cipher> known(CipherBook book, Cipher cipher) {
        return book.byId(cipher.id()).or(() -> book.ciphers().stream()
                .filter(own -> own.drawn().equals(cipher.drawn()) && own.function().equals(cipher.function())).findFirst());
    }

    /** One of the world has a name in the language of whoever learns it. */
    private static Cipher told(ServerPlayer player, Cipher copy, boolean world) {
        return world ? WorldCiphers.byId(copy.id()).map(known -> known.told(copy, player.clientInformation().language())).orElse(copy) : copy;
    }

    // ---- places

    /**
     * What a ritual or a giant ruin teaches to a player who made it work, once for each player. When the Field Ledger has no
     * room for it, it comes on a sheet, so nobody loses it.
     */
    public static void teach(ServerPlayer player, String place) {
        for (WorldCipher taught : WorldCiphers.taughtBy(place)) {
            NamespacedId memory = NamespacedId.of(MathMod.MOD_ID, TAUGHT + taught.id().replace(':', '/'));
            if (KnowledgeService.get(player).knows(KnowledgeKind.EPIPHANY, memory)) {
                continue;
            }
            KnowledgeService.replace(player, KnowledgeService.get(player).grant(KnowledgeKind.EPIPHANY, memory));
            Cipher cipher = told(player, taught.cipher(), true);
            CipherBook book = CipherScribe.book(player);
            if (known(book, cipher).isPresent()) {
                continue;
            }
            if (book.clash(cipher, CipherLimits.current()).isEmpty()) {
                CipherScribe.know(player, book.with(cipher), cipher);
                player.sendSystemMessage(text("taught", cipher.name(), cipher.author()));
            } else {
                sheet(taught.cipher(), true).ifPresent(player.getInventory()::placeItemBackInInventory);
                player.sendSystemMessage(text("taught.sheet", cipher.name(), cipher.author()));
            }
        }
    }

    // ---- words

    /** Its name for whoever holds the sheet. */
    static Component name(SheetCipher sheet, Cipher cipher) {
        return sheet.world() ? Component.translatableWithFallback(key(cipher), cipher.name()) : Component.literal(cipher.name());
    }

    static Component maker(SheetCipher sheet, Cipher cipher) {
        return sheet.world() ? Component.translatableWithFallback(key(cipher) + ".author", cipher.author()) : Component.literal(cipher.author());
    }

    /** Its name on a folded sheet. Only those of the world have a namespace, and their names follow the language. */
    public static Component name(Cipher cipher) {
        return cipher.id().indexOf(':') < 0 ? Component.literal(cipher.name()) : Component.translatableWithFallback(key(cipher), cipher.name());
    }

    private static String key(Cipher cipher) {
        return "cipher.world." + cipher.id().replace(':', '.').replace('/', '.');
    }

    private static Component text(String name, Object... arguments) {
        return Component.translatable(KEY + name, arguments);
    }

    private static void tell(Player player, String name, Object... arguments) {
        player.displayClientMessage(text(name, arguments), true);
    }

    private static void turnPage(Player player) {
        player.level().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.0F);
    }
}
