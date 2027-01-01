package com.mathmod.item;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.knowledge.KnowledgeKind;
import com.mathmod.knowledge.KnowledgeService;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.util.NamespacedId;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/** The kinds of works whose form a sheet can keep, by what they do and never by how they look, and who has made one work. */
public final class WorkKinds {
    private static final String MEMORY = "work/";
    /** How the answer of a rehearsal ends, which does nothing yet. */
    private static final String LOOK = "look";

    private WorkKinds() {
    }

    /** @param air true for the piece in the air, false for the arc that stands. Empty when it says nothing */
    public static Optional<String> of(ServerLevel level, RuneAnchorBlockEntity anchor, boolean air) {
        if (anchor.hasProgram() || anchor.leadsHome()) {
            return Optional.empty();
        }
        return Optional.ofNullable(air ? piece(anchor) : arc(level, anchor));
    }

    @Nullable
    private static String piece(RuneAnchorBlockEntity anchor) {
        return anchor.solid().isEmpty() ? null : anchor.world().isPresent() ? "world" : anchor.isDoorway() ? "doorway" : anchor.carrying().isPresent() ? "carrying" : anchor.isShoal() ? "shoal"
                : anchor.singing().isPresent() ? "singing" : anchor.itself().isPresent() ? "itself" : anchor.overhead().isPresent() ? "overhead"
                : anchor.solid().get().rewriting().isPresent() ? "rewriting" : null;
    }

    @Nullable
    private static String arc(ServerLevel level, RuneAnchorBlockEntity anchor) {
        if (anchor.profile().filter(profile -> profile.stands()).isEmpty()) {
            return null;
        }
        return anchor.isChamber() ? "chamber" : anchor.great().isEmpty() ? null : anchor.isSpread() ? "spread" : anchor.isMelter() ? "melting" : anchor.isDescent() ? "descent"
                : anchor.isDrill() ? "drill" : anchor.isNexus(level) ? "nexus" : "ward";
    }

    /** True for what an Anchor answers when its magic acted. */
    public static boolean acted(ProgramExecutionResult result) {
        return result.success() && !result.missed() && !result.messageKey().endsWith(LOOK);
    }

    public static boolean knows(ServerPlayer player, String kind) {
        return KnowledgeService.get(player).knows(KnowledgeKind.EPIPHANY, memory(kind));
    }

    public static void learn(@Nullable ServerPlayer player, String kind) {
        if (player != null && !(player instanceof FakePlayer) && !knows(player, kind)) {
            KnowledgeService.replace(player, KnowledgeService.get(player).grant(KnowledgeKind.EPIPHANY, memory(kind)));
        }
    }

    private static NamespacedId memory(String kind) {
        return NamespacedId.of(MathMod.MOD_ID, MEMORY + kind);
    }
}
