package com.mathmod.item;

import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Curve;
import com.mathmod.drawing.DrawnFigures;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Rolling;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.great.GreatProfile;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.Stream;

/**
 * Ruler, compass, set square, string and toothed wheel. Each stroke takes two uses on the floor around an Anchor, or three with the last two, and an instrument only goes
 * on spots that the drawing already has. The compass also draws at once the figures that its player has built before.
 */
public class InstrumentItem extends Item {
    static final String KEY = "item.mathmod.instrument.";

    public enum Kind { RULER, COMPASS, SET_SQUARE, STRING, GEAR }

    private final Kind kind;

    public InstrumentItem(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    /** The set square never leaves chalk. The others do not while sneaking. */
    public boolean drawsGuide(Player player) {
        return kind == Kind.SET_SQUARE || player.isSecondaryUseActive();
    }

    /** The figure that a compass draws in place of a circle, if this player has learned it. */
    public static Optional<Shape> shape(ItemStack stack, Player player) {
        return Optional.ofNullable(stack.get(ModDataComponents.COMPASS_SHAPE.get()))
                .flatMap(Shape::fromId).filter(LearnedShapes.of(player).shapes()::contains);
    }

    /** The stroke from where the instrument lies to a spot, or all the sides of a learned figure. */
    public ChalkDrawing.Drawn draw(ChalkDrawing drawing, ItemStack stack, Player player, LaidInstrument laid, Spot spot) {
        boolean guide = drawsGuide(player);
        ChalkColor color = chalk(player).color();
        boolean waxed = chalk(player).waxed();
        return switch (kind) {
            case RULER -> drawing.line(laid.first(), spot, guide, color, waxed);
            case COMPASS -> shape(stack, player).map(shape -> drawing.figure(shape, laid.first(), spot, guide, color, waxed))
                    .orElseGet(() -> drawing.circle(laid.first(), spot, guide, color, waxed));
            case STRING -> drawing.curve(laid.line() ? Curve.Parabola.until(laid.first(), laid.second(), spot)
                    : ruler(player) ? Curve.Hyperbola.through(laid.first(), laid.second(), spot) : Curve.Ellipse.through(laid.first(), laid.second(), spot), guide, color, waxed);
            case GEAR -> wheel(drawing, laid).flatMap(wheel -> wheel.stroke(spot, guide, color, waxed)).map(drawing::stroke)
                    .orElseGet(() -> new ChalkDrawing.Drawn(drawing, ChalkDrawing.Problem.TOO_FAR));
            case SET_SQUARE -> drawing.perpendicular(new Stroke.Line(laid.first(), laid.second(), true), spot);
        };
    }

    /** The wheel that lies in a ring or around it, and waits for its hole. */
    public static Optional<Rolling> wheel(ChalkDrawing drawing, LaidInstrument laid) {
        return laid.isHalf() ? Optional.empty() : Optional.ofNullable(Rolling.lay(drawing, laid.first(), laid.second()).rolling());
    }

    /** With a ruler beside it the string keeps the difference of both ways, and not their sum. */
    private static boolean ruler(Player player) {
        return Stream.of(InteractionHand.values()).anyMatch(hand -> player.getItemInHand(hand).getItem() instanceof InstrumentItem item && item.kind == Kind.RULER);
    }

    /** The place of a straight line before a nail. */
    private static Spot foot(Stroke.Line line, Spot nail) {
        double x = line.to().x() - line.from().x();
        double z = line.to().z() - line.from().z();
        double share = ((nail.x() - line.from().x()) * x + (nail.z() - line.from().z()) * z) / (x * x + z * z);
        return new Spot(line.from().x() + x * share, line.from().z() + z * share);
    }

    /** The chalk in the other hand, or else white chalk from anywhere in the inventory. */
    public static ChalkItem chalk(Player player) {
        return ChalkItem.held(player).getItem() instanceof ChalkItem held ? held : ModItems.CHALK.get();
    }

    /** Lifts the instrument, so that it can be laid elsewhere. A compass that is not laid changes to its next figure. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean laid = stack.has(ModDataComponents.LAID_INSTRUMENT.get());
        if (!laid && kind == Kind.RULER && BarRow.guide(stack).isPresent() && (hand == InteractionHand.MAIN_HAND || !BarRow.builds(player.getMainHandItem()))) {
            // With bars in the other hand, a click that misses must not take the guide away.
            if (!level.isClientSide && !HeldButton.repeats(player)) {
                BarRow.lift(player, stack);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (!laid && kind != Kind.COMPASS) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide && !HeldButton.repeats(player)) {
            if (laid && GreatDrawing.profile(level, player, stack)) {
                return InteractionResultHolder.success(stack);
            }
            if (laid) {
                lift(stack, player);
            } else {
                change(stack, player);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Never PASS: that would go on to lift the instrument. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null || !player.getAbilities().mayBuild || !level.mayInteract(player, context.getClickedPos())) {
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide && !HeldButton.repeats(player)) {
            BlockHitResult hit = new BlockHitResult(
                    context.getClickLocation(), context.getClickedFace(), context.getClickedPos(), context.isInside());
            lay(level, player, context.getItemInHand(), hit);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private void lay(Level level, Player player, ItemStack stack, BlockHitResult hit) {
        LaidInstrument laid = stack.get(ModDataComponents.LAID_INSTRUMENT.get());
        if (kind == Kind.RULER && BarRow.guide(stack).filter(RowGuide::waits).isPresent() && BarRow.lay(level, player, stack, hit.getBlockPos())) {
            return;
        }
        if (kind == Kind.COMPASS && laid != null && (GreatDrawing.compass(level, player, stack, laid, hit) || GreatDrawing.profile(level, player, stack))
                || kind == Kind.RULER && (GreatDrawing.profile(level, player, stack) || GreatDrawing.ruler(level, player, stack, laid, hit))) {
            BarRow.forgetStart(stack);
            return;
        }
        if (kind == Kind.SET_SQUARE && setSquare(level, player, stack, laid, hit)) {
            return;
        }
        Optional<AnchorDrawing.Click> click = AnchorDrawing.click(level, hit, laid == null ? null : laid.anchor());
        // A ring goes first, so a wheel can also start where a line of blocks lies over one.
        if (kind == Kind.GEAR && (laid != null || click.flatMap(there -> ChalkDrawing.nearest(there.anchor().drawing().spots(), there.pointer(), AnchorDrawing.SNAP)
                .filter(spot -> Rolling.starts(there.anchor().drawing(), spot))).isEmpty()) && ContourWheels.use(level, player, stack, laid, hit.getBlockPos())) {
            return;
        }
        if (click.isEmpty()) {
            // The floor around an Anchor goes first, so a block of gems in it is still floor.
            if (kind != Kind.RULER || !BarRow.lay(level, player, stack, hit.getBlockPos())) {
                tell(player, kind == Kind.RULER && BarRow.guide(stack).filter(RowGuide::waits).isPresent() ? "row_waits" : "no_anchor");
            }
            return;
        }
        BarRow.forgetStart(stack);
        RuneAnchorBlockEntity anchor = click.get().anchor();
        Spot pointer = click.get().pointer();
        if (CipherScribe.refuses(player, anchor)) {
            return;
        }
        ChalkDrawing drawing = anchor.drawing();
        if (laid != null && !laid.anchor().equals(anchor.getBlockPos())) {
            laid = null;
        }
        if (kind == Kind.SET_SQUARE && player.isSecondaryUseActive()) {
            clearGuides(anchor, player, stack);
            return;
        }
        if (kind == Kind.SET_SQUARE && laid == null) {
            drawing.lineAt(pointer, AnchorDrawing.SNAP).ifPresentOrElse(
                    line -> layAt(stack, player, anchor.getBlockPos(), line.from(), line.to()), () -> tell(player, "no_line"));
            return;
        }
        Spot spot = ChalkDrawing.nearest(drawing.spots(), pointer, AnchorDrawing.SNAP).orElse(null);
        if (spot == null && kind == Kind.STRING && laid != null && laid.isHalf()) {
            Spot nail = laid.first();
            drawing.lineAt(pointer, AnchorDrawing.SNAP).ifPresentOrElse(line -> {
                stack.set(ModDataComponents.LAID_INSTRUMENT.get(), new LaidInstrument(anchor.getBlockPos(), nail, foot(line, nail), true));
                tell(player, "laid_string_line");
                sound(player, SoundEvents.CALCITE_HIT, 1.4F);
            }, () -> tell(player, "no_spot"));
        } else if (spot == null) {
            tell(player, "no_spot");
        } else if (laid == null && kind == Kind.GEAR && !Rolling.starts(drawing, spot)) {
            tell(player, "gear_no_ring");
        } else if (laid == null) {
            layAt(stack, player, anchor.getBlockPos(), spot, spot);
        } else if (kind != Kind.SET_SQUARE && spot.same(laid.first()) && !laid.line() && (kind != Kind.GEAR || laid.isHalf())) {
            lift(stack, player);
        } else if (kind == Kind.STRING && laid.isHalf()) {
            layAt(stack, player, anchor.getBlockPos(), laid.first(), spot);
        } else if (kind == Kind.GEAR && laid.isHalf()) {
            Rolling.Laid wheel = Rolling.lay(drawing, laid.first(), spot);
            if (wheel.problem() != null) {
                tell(player, "gear_" + wheel.problem().name().toLowerCase(Locale.ROOT), Rolling.MOST_PARTS);
            } else {
                stack.set(ModDataComponents.LAID_INSTRUMENT.get(), new LaidInstrument(anchor.getBlockPos(), laid.first(), spot));
                tell(player, wheel.rolling().inside() ? "gear_inside" : "gear_outside", wheel.rolling().parts(), wheel.rolling().laps());
                sound(player, SoundEvents.CALCITE_HIT, 1.4F);
            }
        } else {
            draw(level, player, stack, anchor, laid, spot);
        }
    }

    /** Over the middle of a great figure it says how the outline moves. @return false when this use is about no such figure */
    private boolean setSquare(Level level, Player player, ItemStack stack, @Nullable LaidInstrument laid, BlockHitResult hit) {
        if (GreatDrawing.middle(level, stack).isPresent()) {
            if (laid.anchor().equals(hit.getBlockPos())) {
                lift(stack, player);
            } else {
                GreatDrawing.profile(level, player, stack);
            }
            return true;
        }
        if (!(level.getBlockEntity(hit.getBlockPos()) instanceof RuneAnchorBlockEntity anchor) || anchor.great().isEmpty() || anchor.isDrill()) {
            return false;
        }
        if (anchor.profile().filter(GreatProfile::closes).isEmpty()) {
            tell(player, "great_no_outline");
        } else {
            layAt(stack, player, anchor.getBlockPos(), Spot.CENTER, Spot.CENTER);
        }
        return true;
    }

    private void draw(Level level, Player player, ItemStack stack, RuneAnchorBlockEntity anchor, LaidInstrument laid, Spot spot) {
        ChalkDrawing before = anchor.drawing();
        if (anchor.great().isPresent()) {
            tell(player, "great_here");
            return;
        }
        ChalkDrawing.Drawn drawn = draw(before, stack, player, laid, spot);
        if (drawn.problem() != null) {
            if (kind == Kind.RULER && drawn.problem() == ChalkDrawing.Problem.ALREADY_THERE) {
                stack.set(ModDataComponents.LAID_INSTRUMENT.get(), new LaidInstrument(anchor.getBlockPos(), spot, spot));
            }
            if (kind == Kind.GEAR && wheel(before, laid).filter(wheel -> wheel.holds(spot)).isEmpty()) {
                tell(player, wheel(before, laid).isEmpty() ? "gear_no_ring" : "gear_hole");
                return;
            }
            tell(player, kind == Kind.STRING && drawn.problem() == ChalkDrawing.Problem.TOO_SMALL ? laid.line() ? "string_on_line" : ruler(player) ? "string_even" : "string_tight" : drawn.problem().name().toLowerCase(Locale.ROOT));
            return;
        }
        List<Stroke> strokes = before.added(drawn.drawing());
        boolean guide = drawsGuide(player);
        int price = chalk(player, anchor, drawn, guide).orElse(-1);
        if (price < 0) {
            return;
        }
        if (kind == Kind.RULER) {
            // The next line starts where this one ends, so a figure takes one use for each corner.
            stack.set(ModDataComponents.LAID_INSTRUMENT.get(), new LaidInstrument(anchor.getBlockPos(), spot, spot));
        } else {
            stack.remove(ModDataComponents.LAID_INSTRUMENT.get());
        }
        if (guide) {
            tell(player, "drawn_guide");
        } else if (kind == Kind.GEAR && !(strokes.getFirst() instanceof Stroke.Bend bend && bend.curve() instanceof Curve.Wheels)) {
            // The wheel finds what another instrument draws, and only what came out of it is told.
            tell(player, "gear_" + (strokes.getFirst() instanceof Stroke.Line ? "line" : strokes.getFirst() instanceof Stroke.Circle ? "circle" : "ellipse"), price);
        } else {
            tell(player, "drawn", price);
        }
        sound(player, SoundEvents.CALCITE_PLACE, guide ? 1.6F : 1.0F);
        if (kind == Kind.RULER && !guide) {
            DrawnFigures.closed(before, drawn.drawing()).stream().filter(shape -> LearnedShapes.learn(player, shape)).forEach(shape -> {
                // In the chat, because the chalk that was spent is told above the hotbar.
                player.displayClientMessage(Component.translatable(KEY + "learned", AnchorDrawing.name(shape)), false);
                sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F);
            });
        }
    }

    /**
     * Puts new strokes on the floor and takes the chalk for them, or says why not.
     *
     * @return the blocks of chalk that it took, or nothing when nothing was drawn
     */
    public static OptionalInt chalk(Player player, RuneAnchorBlockEntity anchor, ChalkDrawing.Drawn drawn, boolean guide) {
        return chalk(player, anchor, drawn, guide, 0);
    }

    /** @param more blocks of chalk that the instrument takes beside those on the floor */
    static OptionalInt chalk(Player player, RuneAnchorBlockEntity anchor, ChalkDrawing.Drawn drawn, boolean guide, int more) {
        Level level = player.level();
        if (anchor.great().isPresent()) {
            tell(player, "great_here");
            return OptionalInt.empty();
        }
        if (drawn.problem() != null) {
            tell(player, drawn.problem().name().toLowerCase(Locale.ROOT));
            return OptionalInt.empty();
        }
        List<Stroke> strokes = anchor.drawing().added(drawn.drawing());
        int price = strokes.stream().mapToInt(Stroke::chalk).sum() + (guide ? 0 : more);
        if (!guide && !strokes.stream().allMatch(stroke -> AnchorDrawing.carries(level, anchor.getBlockPos(), DrawnPixels.cells(stroke)))) {
            tell(player, "no_floor");
            return OptionalInt.empty();
        }
        if (!guide && strokes.stream().anyMatch(stroke -> ChalkItem.crossesValue(player, anchor.getBlockPos(), DrawnPixels.cells(stroke)))) {
            return OptionalInt.empty();
        }
        ChalkItem chalk = chalk(player);
        if (!guide && strokes.stream().anyMatch(stroke -> ChalkItem.washes(player, chalk, anchor.getBlockPos(), DrawnPixels.cells(stroke)))) {
            return OptionalInt.empty();
        }
        if (!player.hasInfiniteMaterials() && ChalkPurse.count(player, chalk) < price) {
            tell(player, "no_chalk", price, chalk.getDescription());
            return OptionalInt.empty();
        }
        if (!player.hasInfiniteMaterials() && price > 0) {
            ChalkPurse.take(player, chalk, price);
        }
        anchor.setDrawing(drawn.drawing());
        return OptionalInt.of(price);
    }

    private static void change(ItemStack stack, Player player) {
        LearnedShapes learned = LearnedShapes.of(player);
        if (learned.shapes().isEmpty()) {
            tell(player, "nothing_learned");
            return;
        }
        Optional<Shape> next = learned.after(shape(stack, player).orElse(null));
        if (next.isPresent()) {
            stack.set(ModDataComponents.COMPASS_SHAPE.get(), next.get().id());
        } else {
            stack.remove(ModDataComponents.COMPASS_SHAPE.get());
        }
        tell(player, "traces", AnchorDrawing.name(next.orElse(null)));
        sound(player, SoundEvents.CALCITE_HIT, 1.8F);
    }

    private void layAt(ItemStack stack, Player player, BlockPos anchor, Spot first, Spot second) {
        stack.set(ModDataComponents.LAID_INSTRUMENT.get(), new LaidInstrument(anchor, first, second));
        Shape shape = kind == Kind.COMPASS ? shape(stack, player).orElse(null) : null;
        RuneAnchorBlockEntity middle = GreatDrawing.middle(player.level(), stack).orElse(null);
        if (middle != null && kind == Kind.SET_SQUARE) {
            tell(player, "laid_great_set_square");
        } else if (middle != null && (kind == Kind.COMPASS || kind == Kind.RULER && !middle.isDrill())) {
            tell(player, middle.isChamber() ? kind == Kind.COMPASS ? "laid_chamber" : "laid_chamber_ruler" : kind == Kind.COMPASS ? "laid_great" : "laid_great_ruler");
        } else if (shape == null) {
            tell(player, "laid_" + kind.name().toLowerCase(Locale.ROOT) + (kind != Kind.STRING || first.same(second) ? "" : ruler(player) ? "_ruler" : "_second"));
        } else {
            tell(player, "laid_shape", AnchorDrawing.name(shape));
        }
        sound(player, SoundEvents.CALCITE_HIT, 1.4F);
    }

    private static void lift(ItemStack stack, Player player) {
        stack.remove(ModDataComponents.LAID_INSTRUMENT.get());
        tell(player, "lifted");
    }

    private static void clearGuides(RuneAnchorBlockEntity anchor, Player player, ItemStack stack) {
        ChalkDrawing left = anchor.drawing().withoutGuides();
        stack.remove(ModDataComponents.LAID_INSTRUMENT.get());
        if (left.strokes().size() == anchor.drawing().strokes().size()) {
            tell(player, "no_guides");
            return;
        }
        anchor.setDrawing(left);
        tell(player, "guides_cleared");
        sound(player, SoundEvents.CALCITE_BREAK, 1.4F);
    }

    static void tell(Player player, String message, Object... arguments) {
        player.displayClientMessage(Component.translatable(KEY + message, arguments), true);
    }

    static void sound(Player player, SoundEvent sound, float pitch) {
        player.level().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 0.6F, pitch);
    }

    /** The first spot is kept on the item, and that must not look like a new item in the hand. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean slotChanged) {
        return slotChanged || before.getItem() != after.getItem();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(ItemTooltipStyles.identity(Optional.ofNullable(stack.get(ModDataComponents.COMPASS_SHAPE.get())).flatMap(Shape::fromId)
                .map(shape -> Component.translatable(KEY + "traces", AnchorDrawing.name(shape)))
                .orElseGet(() -> Component.translatable(getDescriptionId() + ".tooltip"))));
        lines.add(ItemTooltipStyles.primaryAction(Component.translatable(getDescriptionId() + ".tooltip.use")));
        if (kind == Kind.RULER) {
            lines.add(ItemTooltipStyles.primaryAction(Component.translatable(getDescriptionId() + ".tooltip.row")));
        }
        if (kind == Kind.GEAR) {
            lines.add(ItemTooltipStyles.primaryAction(Component.translatable(getDescriptionId() + ".tooltip.side")));
            lines.add(ItemTooltipStyles.primaryAction(Component.translatable(getDescriptionId() + ".tooltip.contour")));
        }
        if (kind == Kind.STRING) {
            lines.add(ItemTooltipStyles.primaryAction(Component.translatable(getDescriptionId() + ".tooltip.line")));
            lines.add(ItemTooltipStyles.primaryAction(Component.translatable(getDescriptionId() + ".tooltip.ruler")));
        }
        lines.add(kind == Kind.SET_SQUARE
                ? ItemTooltipStyles.destructiveAction(Component.translatable(KEY + "tooltip.clear"))
                : ItemTooltipStyles.secondaryAction(Component.translatable(KEY + "tooltip.guide")));
        if (kind != Kind.SET_SQUARE) {
            lines.add(ItemTooltipStyles.secondaryAction(Component.translatable(KEY + "tooltip.color")));
        }
        lines.add(ItemTooltipStyles.secondaryAction(Component.translatable(KEY + (kind == Kind.COMPASS ? "tooltip.change" : "tooltip.lift"))));
    }
}
