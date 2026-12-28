package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.item.CipherSheets;
import com.mathmod.drawing.Shape;
import com.mathmod.item.LearnedShapes;
import com.mathmod.knowledge.DiscoveryDefinition;
import com.mathmod.knowledge.EpiphanyDefinition;
import com.mathmod.knowledge.KnowledgeDefinitions;
import com.mathmod.knowledge.KnowledgeGrant;
import com.mathmod.knowledge.KnowledgeKind;
import com.mathmod.knowledge.KnowledgeService;
import com.mathmod.knowledge.PlayerKnowledge;
import com.mathmod.util.NamespacedId;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.util.List;
import java.util.Locale;

/**
 * The epiphany of a place: whoever makes a ritual work for the first time, in a ruin or at home, finds out something of the
 * tradition that built it. Each person has it once for each ritual, whoever else had it there before.
 */
public final class RitualEpiphany {
    /** Before the name of the ritual, in what a player remembers. */
    static final String PLACE = "place/";

    private RitualEpiphany() {
    }

    /**
     * What a ritual teaches. Runes and theorems are those of a manuscript or an epiphany of the same tradition, which stay the
     * other way to them. The Boundary Builders have none, and teach the compass their figures.
     */
    private static List<KnowledgeGrant> grants(Ritual ritual) {
        return switch (ritual) {
            case CORRESPONDENCE -> discovery(KnowledgeDefinitions.BOUND_MEASURE);
            case NETWORK -> discovery(KnowledgeDefinitions.LEDGER_OF_REMAINDERS);
            case GNOMON, TRIANGULATION -> discovery(KnowledgeDefinitions.ROTATED_HORIZON);
            case CHOIR -> KnowledgeDefinitions.epiphany(KnowledgeDefinitions.HARMONIC_MOTION).map(EpiphanyDefinition::grants).orElse(List.of());
            // It is the other half of what the shadows teach.
            case SUN, LATHE -> List.of();
        };
    }

    private static List<Shape> shapes(Ritual ritual) {
        return switch (ritual) {
            case TRIANGULATION -> List.of(new Shape(3, 1));
            case LATHE -> List.of(new Shape(4, 1), new Shape(6, 1));
            default -> List.of();
        };
    }

    private static List<KnowledgeGrant> discovery(NamespacedId id) {
        return KnowledgeDefinitions.discovery(id).map(DiscoveryDefinition::grants).orElse(List.of());
    }

    public static NamespacedId id(Ritual ritual) {
        return NamespacedId.of(MathMod.MOD_ID, PLACE + ritual.name().toLowerCase(Locale.ROOT));
    }

    public static boolean has(ServerPlayer player, Ritual ritual) {
        return KnowledgeService.get(player).knows(KnowledgeKind.EPIPHANY, id(ritual));
    }

    /**
     * Teaches a player who just made this ritual work. Nothing happens the second time, or where a village shows a ritual that
     * somebody else made.
     */
    public static void reach(ServerPlayer player, BlockPos anchor, Ritual ritual) {
        teach(player, anchor, id(ritual), ritual == Ritual.GNOMON ? "solar_angle" : PLACE.replace('/', '.') + ritual.name().toLowerCase(Locale.ROOT), grants(ritual), shapes(ritual));
    }

    /** @param title the middle of the key of what the epiphany is called */
    static void teach(ServerPlayer player, BlockPos anchor, NamespacedId id, String title, List<KnowledgeGrant> grants, List<Shape> shapes) {
        if (player instanceof FakePlayer || player.level().getBlockEntity(anchor) instanceof RuneAnchorBlockEntity block && block.isShown()) {
            return;
        }
        if (!KnowledgeService.get(player).knows(KnowledgeKind.EPIPHANY, id)) {
            find(player, id, title, grants, shapes);
        }
        // By itself, because whoever had the epiphany before there were Ciphers learns one too.
        CipherSheets.teach(player, id.path().substring(PLACE.length()));
    }

    private static void find(ServerPlayer player, NamespacedId id, String title, List<KnowledgeGrant> grants, List<Shape> shapes) {
        PlayerKnowledge before = KnowledgeService.get(player);
        PlayerKnowledge known = before;
        for (KnowledgeGrant grant : grants) {
            known = known.grant(grant.kind(), grant.id());
        }
        boolean news = !known.equals(before);
        KnowledgeService.replace(player, known.grant(KnowledgeKind.EPIPHANY, id));
        List<Shape> learned = shapes.stream().filter(shape -> LearnedShapes.learn(player, shape)).toList();
        Component name = Component.translatable("epiphany.mathmod." + title + ".title");
        player.sendSystemMessage(Component.translatable("knowledge.mathmod.epiphany." + (news ? "complete" : learned.isEmpty() ? "known" : "place"), name));
        learned.forEach(shape -> player.sendSystemMessage(Component.translatable("item.mathmod.instrument.learned", AnchorDrawing.name(shape))));
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.4F);
    }
}
