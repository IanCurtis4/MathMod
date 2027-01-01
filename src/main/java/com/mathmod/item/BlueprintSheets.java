package com.mathmod.item;

import com.mathmod.block.GreatArcBlockEntity;
import com.mathmod.block.GreatArcs;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieceBlockEntity;
import com.mathmod.block.SolidPieces;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatFigures;
import com.mathmod.great.GreatProfile;
import com.mathmod.great.GreatProfile.Drawn;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.solid.Edge;
import com.mathmod.solid.Node;
import com.mathmod.structure.Blueprint;
import com.mathmod.tables.Ranges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Keeps the form of a magic that works on a ritual sheet, and shows it over another Anchor. Whoever builds it puts every block by
 * hand: a sheet never puts one and never takes one.
 */
public final class BlueprintSheets {
    public static final String KEY = "item.mathmod.blueprint.";
    private static final String NODES_TAG = "nodes";
    private static final String EDGES_TAG = "edges";
    private static final String PROFILE_TAG = "profile";
    private static final String FIGURE_TAG = "figure";

    private BlueprintSheets() {
    }

    public static boolean isOn(ItemStack stack) {
        return stack.has(ModDataComponents.BLUEPRINT.get());
    }

    /** Empty also for one that no work could have. */
    public static Optional<Blueprint> on(ItemStack stack) {
        CustomData kept = stack.get(ModDataComponents.BLUEPRINT.get());
        return kept == null ? Optional.empty() : load(kept.copyTag());
    }

    public static BlueprintGuide guide(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.BLUEPRINT_GUIDE.get(), BlueprintGuide.NONE);
    }

    /** As it is shown now: turned, and as large as somebody chose. */
    public static Optional<Blueprint> shown(ItemStack stack) {
        BlueprintGuide guide = guide(stack);
        return on(stack).map(form -> form.larger(guide.times()).turned(guide.quarters()));
    }

    /** The sheet in a hand, or while a hand goes on with a piece, the first one in the bag that is shown somewhere. */
    public static ItemStack shownBy(Player player) {
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        if (shows(main) || shows(off)) {
            return shows(main) ? main : off;
        }
        return !BarRow.builds(main) && !BarRow.builds(off) ? ItemStack.EMPTY : player.getInventory().items.stream().filter(BlueprintSheets::shows).findFirst().orElse(ItemStack.EMPTY);
    }

    private static boolean shows(ItemStack stack) {
        return isOn(stack) && guide(stack).anchor().isPresent();
    }

    public static CompoundTag save(Blueprint form) {
        CompoundTag tag = new CompoundTag();
        if (form.isPiece()) {
            tag.putIntArray(NODES_TAG, SolidPieces.numbers(form.nodes()));
            tag.putIntArray(EDGES_TAG, SolidPieces.numbers(form.edges().stream().flatMap(edge -> java.util.stream.Stream.of(edge.from(), edge.to())).toList()));
        }
        form.profile().ifPresent(profile -> {
            CompoundTag kept = new CompoundTag();
            GreatArcs.save(profile, kept);
            tag.put(PROFILE_TAG, kept);
        });
        form.figure().ifPresent(figure -> tag.put(FIGURE_TAG, GreatFigures.save(figure)));
        return tag;
    }

    public static Optional<Blueprint> load(CompoundTag tag) {
        List<Node> ends = SolidPieces.nodes(tag.getIntArray(EDGES_TAG));
        List<Edge> edges = new ArrayList<>();
        for (int i = 0; i + 1 < ends.size(); i += 2) {
            edges.add(new Edge(ends.get(i), ends.get(i + 1)));
        }
        return Optional.of(new Blueprint(SolidPieces.nodes(tag.getIntArray(NODES_TAG)), edges, GreatArcs.load(tag.getCompound(PROFILE_TAG)).filter(any -> tag.contains(PROFILE_TAG)),
                GreatFigures.load(tag.getCompound(FIGURE_TAG)))).filter(Blueprint::isSound);
    }

    // ---- taking a form

    /** The form of what stands over an Anchor, a piece in the air or an arc. */
    public static Optional<Blueprint> standing(RuneAnchorBlockEntity anchor, boolean air) {
        return air ? anchor.solid().map(solid -> solid.reading().solid()).map(Blueprint::of)
                : anchor.profile().filter(GreatProfile::stands).map(profile -> Blueprint.of(profile, anchor.great()));
    }

    /** A blank sheet on a part of a piece in the air, or of an arc. */
    static void record(ServerPlayer player, ItemStack stack, BlockPos pos) {
        BlockEntity part = player.level().getBlockEntity(pos);
        BlockPos middle = part instanceof SolidPieceBlockEntity piece && piece.piece() != null ? piece.piece().middle(pos)
                : part instanceof GreatArcBlockEntity arc && arc.piece() != null ? arc.piece().middle(pos) : null;
        if (middle == null || !player.level().isLoaded(middle) || !(player.level().getBlockEntity(middle) instanceof RuneAnchorBlockEntity anchor)) {
            tell(player, "no_work");
            return;
        }
        if (!player.level().mayInteract(player, middle)) {
            return;
        }
        boolean air = part instanceof SolidPieceBlockEntity;
        Blueprint form = standing(anchor, air).orElse(null);
        String kind = WorkKinds.of(player.serverLevel(), anchor, air).orElse(null);
        if (form == null || kind == null || !anchor.hasWorked(air)) {
            tell(player, "not_yet");
            return;
        }
        if (!WorkKinds.knows(player, kind)) {
            tell(player, "not_you");
            return;
        }
        ItemStack copy = stack.copyWithCount(1);
        copy.set(ModDataComponents.BLUEPRINT.get(), CustomData.of(save(form)));
        stack.consume(1, player);
        player.getInventory().placeItemBackInInventory(copy);
        tell(player, "taken");
        sound(player, 1.0F);
    }

    // ---- showing it

    /** On an Anchor: here, or where it is shown already, a quarter turn on. */
    static void show(ServerPlayer player, ItemStack stack, RuneAnchorBlockEntity anchor) {
        put(player, stack, anchor, guide(stack).at(GlobalPos.of(player.level().dimension(), anchor.getBlockPos())));
    }

    /** The next size, and after the last one its own again. */
    static void grow(ServerPlayer player, ItemStack stack) {
        Blueprint form = on(stack).orElse(null);
        if (form == null) {
            tell(player, "later");
            return;
        }
        BlueprintGuide guide = guide(stack);
        int next = guide.times() + 1;
        int most = Ranges.BLUEPRINT_TIMES.count();
        Component refusal = next > most ? Component.translatable(KEY + "most", most)
                : form.larger(next).problem().<Component>map(problem -> Component.translatable(KEY + "problem." + problem.name().toLowerCase(java.util.Locale.ROOT), Blueprint.limit(problem))).orElse(null);
        BlueprintGuide chosen = guide.times(refusal == null ? next : 1);
        RuneAnchorBlockEntity anchor = anchor(player.level(), chosen).orElse(null);
        if (refusal == null && anchor != null) {
            // It says what it lacks there, or why it cannot be there.
            put(player, stack, anchor, chosen);
            return;
        }
        if (anchor == null || !chosen.equals(guide) && !put(player, stack, anchor, chosen)) {
            stack.set(ModDataComponents.BLUEPRINT_GUIDE.get(), chosen.anchor().isPresent() && anchor == null ? chosen.rolledUp() : chosen);
        }
        player.displayClientMessage(refusal == null ? Component.translatable(KEY + "times", next)
                : Component.translatable(KEY + (guide.times() == 1 ? "no_larger" : "own_size"), next, refusal), true);
    }

    /** In the air: nothing is shown any more. */
    static void rollUp(ServerPlayer player, ItemStack stack) {
        if (guide(stack).anchor().isPresent()) {
            stack.set(ModDataComponents.BLUEPRINT_GUIDE.get(), guide(stack).rolledUp());
            tell(player, "rolled_up");
        }
    }

    /** @return false when it cannot be there, which leaves everything as it was */
    private static boolean put(ServerPlayer player, ItemStack stack, RuneAnchorBlockEntity anchor, BlueprintGuide guide) {
        Blueprint form = on(stack).map(any -> any.larger(guide.times()).turned(guide.quarters())).orElse(null);
        if (form == null) {
            tell(player, "later");
            return false;
        }
        if (!player.getAbilities().mayBuild || !player.level().mayInteract(player, anchor.getBlockPos())) {
            return false;
        }
        Component problem = form.problem().<Component>map(why -> Component.translatable(KEY + "problem." + why.name().toLowerCase(java.util.Locale.ROOT), Blueprint.limit(why)))
                .orElseGet(() -> form.isPiece() ? pieceProblem(player.level(), anchor, form) : floorProblem(player.serverLevel(), anchor, form));
        if (problem != null) {
            player.displayClientMessage(problem, true);
            return false;
        }
        if (!form.isPiece()) {
            // The same golden guide that a compass leaves, which costs nothing.
            form.figure().filter(figure -> anchor.great().filter(there -> same(there, figure)).isEmpty()).ifPresent(anchor::setGreat);
            anchor.setProfile(form.profile().orElseThrow());
        }
        stack.set(ModDataComponents.BLUEPRINT_GUIDE.get(), guide);
        player.displayClientMessage(form.isPiece() ? BlueprintPlace.of(player.level(), anchor.getBlockPos(), form).line() : Component.translatable(KEY + "guide"), true);
        sound(player, 1.4F);
        return true;
    }

    @Nullable
    private static Component pieceProblem(Level level, RuneAnchorBlockEntity anchor, Blueprint form) {
        int top = form.nodes().stream().mapToInt(Node::y).max().orElseThrow();
        return anchor.solid().isPresent() ? Component.translatable(KEY + "piece_stands")
                : level.isOutsideBuildHeight(anchor.getBlockPos().getY() + top) ? Component.translatable(KEY + "too_high") : null;
    }

    /** What keeps a compass from leaving the same guide here. */
    @Nullable
    private static Component floorProblem(ServerLevel level, RuneAnchorBlockEntity anchor, Blueprint form) {
        GreatProfile profile = form.profile().orElseThrow();
        if (anchor.profile().filter(GreatProfile::stands).isPresent()) {
            return Component.translatable("item.mathmod.instrument.great_arc_stands");
        }
        if (level.isOutsideBuildHeight(anchor.getBlockPos().getY() + profile.top())) {
            return Component.translatable(KEY + "too_high");
        }
        if (form.figure().isEmpty()) {
            return !anchor.isChamber() ? Component.translatable(KEY + "needs_chamber")
                    : anchor.chamber().fits(level, anchor.getBlockPos(), profile) ? null : anchor.chamber().tooSmall(level, anchor.getBlockPos(), profile);
        }
        if (anchor.hasProgram() || anchor.drawing().hasChalk()) {
            return Component.translatable("item.mathmod.instrument.great_middle_used");
        }
        GreatFigure figure = form.figure().get();
        return anchor.great().filter(there -> !there.traced().isEmpty() && !same(there, figure)).isPresent() ? Component.translatable("item.mathmod.instrument.great_exists") : null;
    }

    private static boolean same(GreatFigure one, GreatFigure other) {
        return one.shape().equals(other.shape()) && one.first().equals(other.first());
    }

    private static Optional<RuneAnchorBlockEntity> anchor(Level level, BlueprintGuide guide) {
        return guide.anchor().filter(at -> at.dimension().equals(level.dimension()) && level.isLoaded(at.pos()))
                .flatMap(at -> level.getBlockEntity(at.pos()) instanceof RuneAnchorBlockEntity anchor ? Optional.of(anchor) : Optional.empty());
    }

    // ---- words

    static Component name(ItemStack stack) {
        return Component.translatable(KEY + on(stack).map(form -> form.isPiece() ? "name.piece" : form.figure().isPresent() ? "name.figure" : "name.arc").orElse("name"));
    }

    /** What it takes to build it as it is shown now. */
    static List<Component> materials(ItemStack stack) {
        Blueprint form = shown(stack).orElse(null);
        if (form == null) {
            return List.of(Component.translatable(KEY + "later"));
        }
        List<Component> lines = new ArrayList<>();
        if (form.isPiece()) {
            lines.add(Component.translatable(KEY + "takes.piece", form.nodes().size(), form.bars().size()));
        }
        form.figure().ifPresent(figure -> lines.add(Component.translatable(KEY + "takes.figure", figure.corners(), form.floorChalk())));
        form.profile().ifPresent(profile -> lines.add(Component.translatable(KEY + "takes.arc", profile.missing(List.of()).size(), profile.chalk(Drawn.FIRST))));
        if (guide(stack).times() > 1) {
            lines.add(Component.translatable(KEY + "times", guide(stack).times()));
        }
        return lines;
    }

    static void tell(Player player, String message) {
        player.displayClientMessage(Component.translatable(KEY + message), true);
    }

    private static void sound(ServerPlayer player, float pitch) {
        player.level().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, pitch);
    }
}
