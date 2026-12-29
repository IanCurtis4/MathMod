package com.mathmod.item;

import com.mathmod.MathMod;
import com.mathmod.acquisition.MathModServerConfig;
import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.Pieces;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.errand.PropertyWords;
import com.mathmod.knowledge.KnowledgeKind;
import com.mathmod.knowledge.KnowledgeService;
import com.mathmod.knowledge.PlayerKnowledge;
import com.mathmod.registry.ModAttachments;
import com.mathmod.util.NamespacedId;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.minecraft.gametest.framework.GameTestServer;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * What the window of the chalk knows of a player: only what that player has done is made short. It keeps no magic from
 * anybody, because by hand, with ruler and compass, every symbol can be drawn from the start.
 *
 * @param all   true for everything, also what the mod gets later. Whoever played before the window learned has this
 * @param known the ids of {@link Pieces}
 */
public record ChalkPieces(boolean all, Set<String> known) {
    public static final ChalkPieces NONE = new ChalkPieces(false, Set.of());
    private static final String KEY = "chalk_piece.mathmod.";
    /** Far more than there are. */
    private static final int MOST = 1024;
    private static final int MOST_LETTERS = 128;
    public static final Codec<ChalkPieces> CODEC = RecordCodecBuilder.create(pieces -> pieces.group(
            Codec.BOOL.optionalFieldOf("all", false).forGetter(ChalkPieces::all),
            Codec.string(1, MOST_LETTERS).listOf(0, MOST).<Set<String>>xmap(TreeSet::new, List::copyOf).optionalFieldOf("known", Set.of()).forGetter(ChalkPieces::known)
    ).apply(pieces, ChalkPieces::new));

    public ChalkPieces {
        // In order, so that what is told of it does not change its order from one game to the next.
        known = Collections.unmodifiableSet(new TreeSet<>(known));
    }

    /** Players of the tests did not do anything yet, and most tests are not about that. */
    public static ChalkPieces atFirst(IAttachmentHolder holder) {
        return holder instanceof ServerPlayer player && player.getServer() instanceof GameTestServer ? new ChalkPieces(true, Set.of()) : NONE;
    }

    /** True when the window has nothing to learn from somebody. */
    public static boolean knowsAll(Player player) {
        return !MathModServerConfig.windowLearns() || player instanceof FakePlayer || player.hasInfiniteMaterials() || player.getData(ModAttachments.CHALK_PIECES).all();
    }

    /** True once a circle of theirs has worked. Until then there is nothing to make short. */
    public static boolean opens(Player player) {
        return knowsAll(player) || player.getData(ModAttachments.CHALK_PIECES).known().stream().anyMatch(piece -> piece.startsWith(Pieces.VERB));
    }

    /** All that somebody knows: what worked, the figures of the compass, and the symbols of the runes that a manuscript or an epiphany gave. */
    private static Set<String> known(Player player) {
        Set<String> known = new LinkedHashSet<>(player.getData(ModAttachments.CHALK_PIECES).known());
        LearnedShapes.of(player).shapes().forEach(shape -> known.add(Pieces.of(shape)));
        PlayerKnowledge knowledge = KnowledgeService.get(player);
        for (Sign sign : Sign.values()) {
            sign.rune().filter(rune -> knowledge.knows(KnowledgeKind.RUNE, NamespacedId.of(MathMod.MOD_ID, rune))).ifPresent(rune -> known.add(Pieces.of(sign)));
        }
        return Pieces.withStarts(known);
    }

    /** What the window may write around an Anchor: what the player knows, and what is drawn or guided there already. */
    public static Set<String> usable(Player player, RuneAnchorBlockEntity anchor) {
        Set<String> usable = known(player);
        ChalkDrawing floor = anchor.drawing();
        ChalkFunction.of(anchor.said()).ifPresent(function -> usable.addAll(Pieces.of(function)));
        ChalkFunction.of(anchor.plan().traced(floor)).ifPresent(function -> usable.addAll(Pieces.of(function)));
        return usable;
    }

    /** What a function has that is not among those, in the order in which it is told. */
    public static List<String> missing(ChalkFunction function, Set<String> usable) {
        return Pieces.of(function).stream().filter(piece -> !usable.contains(piece)).toList();
    }

    /** Remembers a circle that worked, or a Cipher that was learned, and says what is new. */
    public static void learn(ServerPlayer player, ChalkFunction function) {
        learn(player, Pieces.of(function));
    }

    /** The same for some pieces by their ids. */
    public static void learn(ServerPlayer player, Collection<String> pieces) {
        if (knowsAll(player)) {
            return;
        }
        ChalkPieces before = player.getData(ModAttachments.CHALK_PIECES);
        Set<String> next = new LinkedHashSet<>(before.known());
        if (!next.addAll(pieces) || next.size() > MOST) {
            return;
        }
        Set<String> had = known(player);
        boolean opened = opens(player);
        player.setData(ModAttachments.CHALK_PIECES, new ChalkPieces(false, next));
        List<String> news = known(player).stream().filter(piece -> !had.contains(piece)).toList();
        if (!news.isEmpty()) {
            player.sendSystemMessage(Component.translatable(KEY + (opened ? "learned" : "opened"), names(news)));
        }
    }

    /** For whoever played before, who loses nothing. */
    public static void learnAll(ServerPlayer player) {
        player.setData(ModAttachments.CHALK_PIECES, new ChalkPieces(true, Set.of()));
    }

    public static void forget(ServerPlayer player) {
        player.setData(ModAttachments.CHALK_PIECES, NONE);
    }

    public static Component names(Collection<String> pieces) {
        return ComponentUtils.formatList(pieces.stream().map(ChalkPieces::name).toList(), Component.literal(", "));
    }

    private static Component name(String piece) {
        String rest = piece.substring(piece.indexOf('/') + 1);
        return piece.startsWith(Pieces.SIGN) ? Sign.fromId(rest).<Component>map(sign -> Component.translatable(sign.translationKey())).orElseGet(() -> Component.literal(rest))
                : piece.startsWith(Pieces.VERB) ? Component.translatable("screen.mathmod.chalk_function.does." + rest)
                : piece.startsWith(Pieces.FRAME) ? Shape.fromId(rest).map(AnchorDrawing::name).orElseGet(() -> Component.literal(rest))
                : piece.startsWith(Pieces.PROPERTY) ? PropertyWords.name(rest) : Component.translatable(KEY + piece);
    }
}
