package com.mathmod.item;

import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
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

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Ruler, compass and set square. Each stroke takes two uses on the floor around an Anchor, and an instrument only goes
 * on spots that the drawing already has.
 */
public class InstrumentItem extends Item {
    /** Blocks of stroke that one piece of chalk draws. */
    public static final double BLOCKS_PER_CHALK = 8.0D;
    private static final String KEY = "item.mathmod.instrument.";

    public enum Kind { RULER, COMPASS, SET_SQUARE }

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

    /** The stroke from where the instrument lies to a spot. */
    public ChalkDrawing.Drawn draw(ChalkDrawing drawing, LaidInstrument laid, Spot spot, boolean guide) {
        return switch (kind) {
            case RULER -> drawing.line(laid.first(), spot, guide);
            case COMPASS -> drawing.circle(laid.first(), spot, guide);
            case SET_SQUARE -> drawing.perpendicular(new Stroke.Line(laid.first(), laid.second(), true), spot);
        };
    }

    public static int price(Stroke stroke) {
        return stroke.guide() ? 0 : (int) Math.ceil(stroke.length() / BLOCKS_PER_CHALK - Spot.SAME);
    }

    /** Lifts the instrument, so that it can be laid elsewhere. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.has(ModDataComponents.LAID_INSTRUMENT.get())) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide) {
            lift(stack, player);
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
        Optional<AnchorDrawing.Click> click = AnchorDrawing.click(level, hit, laid == null ? null : laid.anchor());
        if (click.isEmpty()) {
            tell(player, "no_anchor");
            return;
        }
        RuneAnchorBlockEntity anchor = click.get().anchor();
        Spot pointer = click.get().pointer();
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
        if (spot == null) {
            tell(player, "no_spot");
        } else if (laid == null) {
            layAt(stack, player, anchor.getBlockPos(), spot, spot);
        } else if (kind != Kind.SET_SQUARE && spot.same(laid.first())) {
            lift(stack, player);
        } else {
            draw(level, player, stack, anchor, laid, spot);
        }
    }

    private void draw(Level level, Player player, ItemStack stack, RuneAnchorBlockEntity anchor, LaidInstrument laid, Spot spot) {
        ChalkDrawing.Drawn drawn = draw(anchor.drawing(), laid, spot, drawsGuide(player));
        if (drawn.problem() != null) {
            if (kind == Kind.RULER && drawn.problem() == ChalkDrawing.Problem.ALREADY_THERE) {
                stack.set(ModDataComponents.LAID_INSTRUMENT.get(), new LaidInstrument(anchor.getBlockPos(), spot, spot));
            }
            tell(player, drawn.problem().name().toLowerCase(Locale.ROOT));
            return;
        }
        Stroke stroke = drawn.drawing().strokes().getLast();
        int price = price(stroke);
        if (!stroke.guide() && !AnchorDrawing.carries(level, anchor.getBlockPos(), DrawnPixels.cells(stroke))) {
            tell(player, "no_floor");
            return;
        }
        if (!player.hasInfiniteMaterials() && player.getInventory().countItem(ModItems.CHALK.get()) < price) {
            tell(player, "no_chalk", price);
            return;
        }
        if (!player.hasInfiniteMaterials() && price > 0) {
            player.getInventory().clearOrCountMatchingItems(item -> item.is(ModItems.CHALK.get()), price, player.inventoryMenu.getCraftSlots());
        }
        anchor.setDrawing(drawn.drawing());
        if (kind == Kind.RULER) {
            // The next line starts where this one ends, so a figure takes one use for each corner.
            stack.set(ModDataComponents.LAID_INSTRUMENT.get(), new LaidInstrument(anchor.getBlockPos(), spot, spot));
        } else {
            stack.remove(ModDataComponents.LAID_INSTRUMENT.get());
        }
        if (stroke.guide()) {
            tell(player, "drawn_guide");
        } else {
            tell(player, "drawn", price);
        }
        sound(player, SoundEvents.CALCITE_PLACE, stroke.guide() ? 1.6F : 1.0F);
    }

    private void layAt(ItemStack stack, Player player, BlockPos anchor, Spot first, Spot second) {
        stack.set(ModDataComponents.LAID_INSTRUMENT.get(), new LaidInstrument(anchor, first, second));
        tell(player, "laid_" + kind.name().toLowerCase(Locale.ROOT));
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

    private static void tell(Player player, String message, Object... arguments) {
        player.displayClientMessage(Component.translatable(KEY + message, arguments), true);
    }

    private static void sound(Player player, SoundEvent sound, float pitch) {
        player.level().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 0.6F, pitch);
    }

    /** The first spot is kept on the item, and that must not look like a new item in the hand. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean slotChanged) {
        return slotChanged || before.getItem() != after.getItem();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(ItemTooltipStyles.identity(Component.translatable(getDescriptionId() + ".tooltip")));
        lines.add(ItemTooltipStyles.primaryAction(Component.translatable(getDescriptionId() + ".tooltip.use")));
        lines.add(kind == Kind.SET_SQUARE
                ? ItemTooltipStyles.destructiveAction(Component.translatable(KEY + "tooltip.clear"))
                : ItemTooltipStyles.secondaryAction(Component.translatable(KEY + "tooltip.guide")));
        lines.add(ItemTooltipStyles.secondaryAction(Component.translatable(KEY + "tooltip.lift")));
    }
}
