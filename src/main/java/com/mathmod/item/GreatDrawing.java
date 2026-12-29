package com.mathmod.item;

import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.GreatArcs;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.DrawnPixels.Cell;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Spot;
import com.mathmod.great.ChamberWords;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatFigures;
import com.mathmod.great.GreatFigures.Part;
import com.mathmod.great.GreatProfile;
import com.mathmod.great.Outline;
import com.mathmod.great.OutlineWords;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.tables.Ranges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Draws the figures that go from Anchor to Anchor. A compass that lies on one Anchor and opens to another leaves a golden
 * guide, which costs nothing. Then the ruler from corner to corner, or chalk on the guide, traces one side at a time.
 */
final class GreatDrawing {
    private static final String RULER = "item.mathmod.instrument.";
    private static final String CHALK = "item.mathmod.chalk.";

    private GreatDrawing() {
    }

    // ---- compass

    /** @return false when this use is about no great figure */
    static boolean compass(Level level, Player player, ItemStack stack, LaidInstrument laid, BlockHitResult hit) {
        BlockPos corner = hit.getBlockPos();
        if (!laid.first().same(Spot.CENTER) || laid.anchor().equals(corner) || !(level.getBlockEntity(corner) instanceof RuneAnchorBlockEntity)
                || !(level.getBlockEntity(laid.anchor()) instanceof RuneAnchorBlockEntity middle)) {
            return false;
        }
        Cell cell = new Cell(corner.getX() - laid.anchor().getX(), corner.getZ() - laid.anchor().getZ());
        double radius = Math.hypot(cell.x(), cell.z());
        // Nearer than that, the player only goes on with another small drawing.
        if (radius <= ChalkDrawing.REACH) {
            return false;
        }
        Optional<Shape> shape = InstrumentItem.shape(stack, player);
        if (shape.isEmpty()) {
            tell(player, RULER, "great_needs_shape");
        } else if (corner.getY() != laid.anchor().getY()) {
            tell(player, RULER, "great_level");
        } else if (!GreatFigure.drawable(cell)) {
            tell(player, RULER, "great_radius", Ranges.FIGURE_LEAST.count(), Ranges.FIGURE_MOST.count(), Math.round(radius));
        } else if (middle.hasProgram() || middle.drawing().hasChalk()) {
            tell(player, RULER, "great_middle_used");
        } else if (middle.great().filter(figure -> !figure.traced().isEmpty()).isPresent()) {
            tell(player, RULER, "great_exists");
        } else {
            middle.setGreat(new GreatFigure(shape.get(), cell));
            stack.remove(ModDataComponents.LAID_INSTRUMENT.get());
            tell(player, RULER, "great_guide", AnchorDrawing.name(shape.get()));
            sound(player, SoundEvents.CALCITE_PLACE, 1.6F);
        }
        return true;
    }

    // ---- the outline that stands

    /** The Anchor in the middle of a great figure or of a Chamber that an instrument lies on. */
    static Optional<RuneAnchorBlockEntity> middle(Level level, ItemStack stack) {
        LaidInstrument laid = stack.get(ModDataComponents.LAID_INSTRUMENT.get());
        return laid != null && laid.first().same(Spot.CENTER) && level.isLoaded(laid.anchor())
                && level.getBlockEntity(laid.anchor()) instanceof RuneAnchorBlockEntity anchor && (anchor.great().isPresent() || anchor.isChamber()) ? Optional.of(anchor) : Optional.empty();
    }

    /** @return false when the player does not look at the air over such an Anchor */
    static boolean profile(Level level, Player player, ItemStack stack) {
        RuneAnchorBlockEntity middle = middle(level, stack).orElse(null);
        GreatProfile aimed = middle == null ? null : GreatAim.at(middle, stack, player.getEyePosition(), player.getLookAngle(), player.isSecondaryUseActive()).orElse(null);
        if (aimed == null) {
            return false;
        }
        if (!player.getAbilities().mayBuild || !level.mayInteract(player, middle.getBlockPos())) {
            return true;
        }
        boolean moves = ((InstrumentItem) stack.getItem()).kind() == InstrumentItem.Kind.SET_SQUARE;
        if (moves) {
            // The blocks stay as they are. Only what the outline does changes.
            if (!aimed.passes()) {
                tell(player, RULER, "great_passes_axis");
                return true;
            }
            middle.setProfile(aimed);
            player.displayClientMessage(OutlineWords.motion("motion.now", aimed, middle.great().get(), false), true);
            sound(player, SoundEvents.CALCITE_PLACE, 1.6F);
            return true;
        }
        if (middle.profile().filter(GreatProfile::stands).isPresent()) {
            tell(player, RULER, "great_arc_stands");
            return true;
        }
        if (middle.isChamber() && level instanceof ServerLevel serverLevel && !middle.chamber().fits(serverLevel, middle.getBlockPos(), aimed)) {
            player.displayClientMessage(middle.chamber().tooSmall(serverLevel, middle.getBlockPos(), aimed), true);
            return true;
        }
        middle.setProfile(aimed);
        if (aimed.outline().filter(outline -> outline.waits() || outline.open() && ((InstrumentItem) stack.getItem()).kind() == InstrumentItem.Kind.RULER).isEmpty()) {
            // An open outline waits for the next corner.
            stack.remove(ModDataComponents.LAID_INSTRUMENT.get());
        }
        int missing = aimed.missing(GreatArcs.standing(level, middle.getBlockPos(), aimed)).size();
        if (aimed.dives()) {
            tell(player, RULER, "great_pole", Math.round(aimed.reach(middle.great().get())), missing);
        } else if (middle.isDrill()) {
            tell(player, RULER, "great_tip", aimed.radius(), Math.round(aimed.reach(middle.great().get())), missing);
        } else if (middle.great().isPresent() && aimed.outline().isPresent()) {
            player.displayClientMessage(OutlineWords.shell("guide", aimed, middle.great().get(), missing, middle.isSpread()), true);
        } else if (middle.great().isPresent()) {
            tell(player, RULER, "great_profile", aimed.radius(), Math.round(aimed.reach(middle.great().get())), missing);
        } else {
            player.displayClientMessage(ChamberWords.size("guide", aimed, missing), true);
        }
        sound(player, SoundEvents.CALCITE_PLACE, 1.6F);
        return true;
    }

    /** Chalk climbs the blocks, and they become one arc. */
    static void fuse(ServerPlayer player, RuneAnchorBlockEntity middle) {
        GreatProfile profile = middle.profile().orElseThrow();
        BlockPos pos = middle.getBlockPos();
        if (!player.getAbilities().mayBuild || !player.level().mayInteract(player, pos)) {
            return;
        }
        if (profile.stands()) {
            tell(player, RULER, "already_there");
            return;
        }
        if (ChalkItem.held(player).getItem() instanceof ChalkItem held && held.color() != ChalkColor.WHITE) {
            tell(player, RULER, "great_white");
            return;
        }
        if (!profile.closes()) {
            player.displayClientMessage(OutlineWords.unclosed(profile), true);
            return;
        }
        List<GreatProfile.Cell> standing = GreatArcs.standing(player.level(), pos, profile);
        GreatProfile.Drawn part = profile.ready(standing);
        if (part == GreatProfile.Drawn.NOTHING) {
            List<GreatProfile.Cell> missing = profile.missing(standing);
            Vec3 gap = GreatArcs.place(pos, profile, missing.getFirst()).getCenter();
            player.serverLevel().sendParticles(player, ParticleTypes.END_ROD, true, gap.x, gap.y, gap.z, 16, 0.2D, 0.2D, 0.2D, 0.0D);
            tell(player, CHALK, "great_arc_missing", missing.size());
            return;
        }
        ChalkItem chalk = ChalkItem.white(player);
        int price = profile.chalk(part);
        if (!player.hasInfiniteMaterials() && player.getInventory().countItem(chalk) < price) {
            tell(player, RULER, "no_chalk", price, chalk.getDescription());
            return;
        }
        if (!GreatArcs.fuse(player.serverLevel(), middle, part, player)) {
            tell(player, CHALK, "great_arc_guarded");
            return;
        }
        if (!player.hasInfiniteMaterials()) {
            player.getInventory().clearOrCountMatchingItems(item -> item.is(chalk), price, player.inventoryMenu.getCraftSlots());
        }
        tell(player, CHALK, part == GreatProfile.Drawn.ALL ? "great_arc_whole" : "great_arc_half", price);
        sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F);
    }

    /** Chalk takes the arc apart, down to its guide, and then the guide too. */
    static void eraseProfile(ServerPlayer player, RuneAnchorBlockEntity middle) {
        if (!player.getAbilities().mayBuild || !player.level().mayInteract(player, middle.getBlockPos())) {
            return;
        }
        if (middle.profile().filter(GreatProfile::stands).isPresent()) {
            middle.undoArc();
            tell(player, CHALK, "great_arc_undone");
        } else {
            middle.setProfile(null);
            tell(player, CHALK, "great_profile_forgotten");
        }
        sound(player, SoundEvents.CALCITE_BREAK, 1.4F);
    }

    // ---- ruler

    /** @return false when this use is about no great figure */
    static boolean ruler(Level level, Player player, ItemStack stack, LaidInstrument laid, BlockHitResult hit) {
        BlockPos place = place(level, hit);
        List<Part> here = place == null ? List.of() : GreatFigures.cornersAt(level, place);
        if (here.isEmpty()) {
            return false;
        }
        boolean anchor = level.getBlockEntity(place) instanceof RuneAnchorBlockEntity;
        List<Part> from = laid == null ? List.of() : GreatFigures.cornersAt(level, laid.anchor().offset((int) Math.round(laid.first().x()), 0, (int) Math.round(laid.first().z())));
        boolean known = false;
        for (Part start : from) {
            for (Part end : here) {
                if (start.middle() == end.middle() && start.index() != end.index()) {
                    known = true;
                    var side = start.figure().sideBetween(start.index(), end.index());
                    if (side.isPresent()) {
                        if (trace(player, new Part(start.middle(), side.getAsInt()))) {
                            lay(stack, place, end, anchor);
                        }
                        return true;
                    }
                }
            }
        }
        if (known) {
            lay(stack, place, here.getFirst(), anchor);
            tell(player, RULER, "great_no_side");
            return true;
        }
        if (anchor) {
            // It is the middle of its own drawing too, and only the next use tells which one is meant.
            return false;
        }
        lay(stack, place, here.getFirst(), false);
        tell(player, RULER, "laid_ruler");
        sound(player, SoundEvents.CALCITE_HIT, 1.4F);
        return true;
    }

    /** The next side starts where this one ends. A corner without an Anchor is a spot of the figure. */
    private static void lay(ItemStack stack, BlockPos place, Part corner, boolean anchor) {
        Spot spot = corner.figure().corner(corner.index());
        stack.set(ModDataComponents.LAID_INSTRUMENT.get(), anchor ? new LaidInstrument(place.immutable(), Spot.CENTER, Spot.CENTER)
                : new LaidInstrument(corner.middle().getBlockPos(), spot, spot));
    }

    /** The block that a click is for: an Anchor, or the one above a floor. */
    private static BlockPos place(Level level, BlockHitResult hit) {
        return level.getBlockEntity(hit.getBlockPos()) instanceof RuneAnchorBlockEntity ? hit.getBlockPos()
                : hit.getDirection() == Direction.UP ? BlockPos.containing(hit.getLocation().x, Math.round(hit.getLocation().y), hit.getLocation().z) : null;
    }

    // ---- chalk

    /** The side under chalk: a guide to trace, or while it erases, any one. */
    static Optional<Part> side(Level level, BlockHitResult hit, boolean erases) {
        Vec3 point = hit.getLocation();
        return hit.getDirection() != Direction.UP ? Optional.empty()
                : GreatFigures.sideAt(level, point.x, (int) Math.round(point.y), point.z).filter(part -> erases || !part.figure().traced().contains(part.index()));
    }

    /** Chalk rubs a side out, down to its guide. The guide goes as a whole, when no side is left. */
    static void erase(Player player, RuneAnchorBlockEntity middle, Integer side) {
        if (!player.getAbilities().mayBuild || !player.level().mayInteract(player, middle.getBlockPos())) {
            return;
        }
        GreatFigure figure = middle.great().orElseThrow();
        if (side != null && figure.traced().contains(side)) {
            middle.setGreat(figure.without(side));
            tell(player, CHALK, "great_side_erased");
        } else if (!figure.traced().isEmpty()) {
            tell(player, CHALK, "great_keep");
            return;
        } else {
            middle.setGreat(null);
            tell(player, CHALK, "great_forgotten");
        }
        sound(player, SoundEvents.CALCITE_BREAK, 1.4F);
    }

    /** @return false when the side is still a guide */
    static boolean trace(Player player, Part side) {
        RuneAnchorBlockEntity middle = side.middle();
        GreatFigure figure = side.figure();
        BlockPos pos = middle.getBlockPos();
        if (!player.getAbilities().mayBuild || !player.level().mayInteract(player, pos)) {
            return false;
        }
        if (figure.traced().contains(side.index())) {
            tell(player, RULER, "already_there");
            return true;
        }
        if (ChalkItem.held(player).getItem() instanceof ChalkItem chalk && chalk.color() != ChalkColor.WHITE) {
            tell(player, RULER, "great_white");
            return false;
        }
        Optional<Cell> gap = figure.floor(side.index()).stream().filter(cell -> !AnchorDrawing.carries(player.level(), pos, Set.of(cell))).findFirst();
        if (gap.isPresent()) {
            if (player instanceof ServerPlayer looking) {
                looking.serverLevel().sendParticles(looking, ParticleTypes.END_ROD, true, pos.getX() + gap.get().x() + 0.5D, pos.getY() + 0.6D,
                        pos.getZ() + gap.get().z() + 0.5D, 16, 0.05D, 0.3D, 0.05D, 0.0D);
            }
            tell(player, RULER, "great_no_floor");
            return false;
        }
        if (ChalkItem.crossesValue(player, pos, figure.floor(side.index()))) {
            return false;
        }
        ChalkItem chalk = ChalkItem.white(player);
        if (ChalkItem.washes(player, chalk, pos, figure.floor(side.index()))) {
            return false;
        }
        int price = figure.side(side.index()).chalk();
        if (!player.hasInfiniteMaterials()) {
            if (player.getInventory().countItem(chalk) < price) {
                tell(player, RULER, "no_chalk", price, chalk.getDescription());
                return false;
            }
            player.getInventory().clearOrCountMatchingItems(item -> item.is(chalk), price, player.inventoryMenu.getCraftSlots());
        }
        GreatFigure next = figure.with(side.index());
        middle.setGreat(next);
        if (next.closed()) {
            tell(player, RULER, "great_closed", price);
        } else {
            tell(player, RULER, "great_traced", price, next.corners() - next.traced().size());
        }
        sound(player, SoundEvents.CALCITE_PLACE, 1.0F);
        return true;
    }

    private static void tell(Player player, String key, String message, Object... arguments) {
        player.displayClientMessage(Component.translatable(key + message, arguments), true);
    }

    private static void sound(Player player, SoundEvent sound, float pitch) {
        player.level().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 0.6F, pitch);
    }
}
