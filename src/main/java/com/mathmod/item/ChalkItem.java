package com.mathmod.item;

import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.ChalkGlyphBlock;
import com.mathmod.block.GreatArcs;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.great.GreatFigures;
import com.mathmod.network.OpenSignsPayload;
import com.mathmod.program.AnchorProgramPreset;
import com.mathmod.program.ProgramMessageComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Draws lines on the floor, marks their corners, puts symbols on the drawing around an Anchor, and inscribes the chosen
 * theorem on one. Sneaking erases. Dyed chalk only gives its colour to what the instruments draw, and puts symbols there.
 */
public class ChalkItem extends ItemNameBlockItem {
    /** Blocks past the usual reach at which a symbol can still be chosen. */
    private static final double SIGN_REACH = 2.0D;

    private final ChalkColor color;

    public ChalkItem(Block line, ChalkColor color, Properties properties) {
        super(line, properties);
        this.color = color;
    }

    public ChalkColor color() {
        return color;
    }

    /** The chalk in either hand, or an empty stack. */
    public static ItemStack held(Player player) {
        return player.getMainHandItem().getItem() instanceof ChalkItem ? player.getMainHandItem()
                : player.getOffhandItem().getItem() instanceof ChalkItem ? player.getOffhandItem() : ItemStack.EMPTY;
    }

    /** Only white chalk inscribes theorems. */
    public static boolean holdsTheorem(ItemStack stack) {
        return stack.getItem() instanceof ChalkItem chalk && chalk.color == ChalkColor.WHITE;
    }

    /** A line on the floor is made of white chalk, so that is its item. */
    @Override
    public void registerBlocks(Map<Block, Item> items, Item item) {
        if (color == ChalkColor.WHITE) {
            super.registerBlocks(items, item);
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand) {
        ItemStack stack = player.getItemInHand(usedHand);
        if (!holdsTheorem(stack)) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide) {
            AnchorProgramPreset nextPreset = ChalkPresetStorage.cycle(stack);
            player.displayClientMessage(Component.translatable(
                    "item.mathmod.chalk.mode_changed",
                    Component.translatable(nextPreset.displayNameKey())
            ), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** A refused use returns FAIL, because PASS would go on to change the theorem in the air. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (level.getBlockEntity(context.getClickedPos()) instanceof RuneAnchorBlockEntity anchor) {
            if (player instanceof ServerPlayer serverPlayer) {
                useOnAnchor(anchor, serverPlayer, context.getItemInHand());
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        boolean onLine = level.getBlockState(context.getClickedPos()).is(getBlock());
        if (context.isSecondaryUseActive()) {
            if (guided(level, context, true)) {
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            if (!onLine) {
                return eraseDrawn(level, context) ? InteractionResult.sidedSuccess(level.isClientSide) : InteractionResult.FAIL;
            }
            if (!level.isClientSide) {
                level.destroyBlock(context.getClickedPos(), false, player);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        boolean held = !level.isClientSide && player != null && HeldButton.repeats(player);
        if (!held && guided(level, context, false)) {
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (onLine && context.getClickedFace() == Direction.UP) {
            if (held) {
                return InteractionResult.FAIL;
            }
            if (!level.isClientSide) {
                markCorner(level, context.getClickedPos(), player);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        // A held button is a line being drawn, which may cross a drawing. Only the server can tell, so it corrects the client.
        Optional<AnchorDrawing.Click> spot = held ? Optional.empty() : AnchorDrawing.markSpot(level, hit(context));
        if (spot.isPresent()) {
            if (player instanceof ServerPlayer serverPlayer) {
                PacketDistributor.sendToPlayer(serverPlayer, new OpenSignsPayload(spot.get().anchor().getBlockPos(), spot.get().pointer()));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (color != ChalkColor.WHITE) {
            if (!held && player instanceof ServerPlayer) {
                tell(player, "dyed_by_hand");
            }
            return InteractionResult.FAIL;
        }
        InteractionResult drawn = place(new BlockPlaceContext(context));
        if (!drawn.consumesAction() && !level.isClientSide && player != null) {
            player.displayClientMessage(Component.translatable("item.mathmod.chalk.draw_hint"), true);
        }
        return drawn;
    }

    /** True when the click is on a golden guide, which is then traced, or taken off. So is a side of a great figure in chalk. */
    private static boolean guided(Level level, UseOnContext context, boolean forget) {
        AnchorDrawing.Click click = AnchorDrawing.click(level, hit(context), null)
                .filter(found -> ChalkGuide.under(found.anchor(), found.pointer())).orElse(null);
        RuneAnchorBlockEntity arc = click != null ? null : GreatArcs.anchorOf(level, context.getClickedPos()).orElse(null);
        if (arc != null) {
            if (context.getPlayer() instanceof ServerPlayer player) {
                if (forget) {
                    GreatDrawing.eraseProfile(player, arc);
                } else {
                    GreatDrawing.fuse(player, arc);
                }
            }
            return true;
        }
        GreatFigures.Part side = click != null ? null : GreatDrawing.side(level, hit(context), forget).orElse(null);
        if (side != null && context.getPlayer() instanceof ServerPlayer player) {
            if (forget) {
                GreatDrawing.erase(player, side.middle(), side.index());
            } else {
                GreatDrawing.trace(player, side);
            }
        }
        if (click != null && context.getPlayer() instanceof ServerPlayer player) {
            if (forget) {
                ChalkGuide.forget(click.anchor(), click.pointer());
            } else {
                ChalkGuide.trace(click.anchor(), click.pointer(), player, context.getItemInHand());
            }
        }
        return click != null || side != null;
    }

    private static BlockHitResult hit(UseOnContext context) {
        return new BlockHitResult(context.getClickLocation(), context.getClickedFace(), context.getClickedPos(), context.isInside());
    }

    /** Chalk rubs out the symbol under it, or else the stroke of ruler or compass. */
    private static boolean eraseDrawn(Level level, UseOnContext context) {
        AnchorDrawing.Click click = AnchorDrawing.click(level, hit(context), null).orElse(null);
        if (click == null) {
            return false;
        }
        ChalkDrawing drawing = click.anchor().drawing();
        Mark mark = drawing.markAt(click.pointer(), AnchorDrawing.SNAP).orElse(null);
        Stroke stroke = drawing.strokeAt(click.pointer(), AnchorDrawing.TOUCH).orElse(null);
        if (mark == null && stroke == null) {
            return false;
        }
        if (!level.isClientSide && click.anchor().isAncient(mark != null ? mark : stroke)) {
            if (context.getPlayer() != null) {
                tell(context.getPlayer(), "ancient");
            }
        } else if (!level.isClientSide) {
            erase(click.anchor(), mark != null ? drawing.without(mark) : drawing.without(stroke), context.getClickedPos());
        }
        return true;
    }

    private static void erase(RuneAnchorBlockEntity anchor, ChalkDrawing left, BlockPos at) {
        anchor.setDrawing(left);
        anchor.getLevel().playSound(null, at, SoundEvents.CALCITE_BREAK, SoundSource.BLOCKS, 0.6F, 1.4F);
    }

    /** Puts a symbol on a spot, for a player who chose it with chalk in the hand. */
    public static void drawSign(ServerPlayer player, BlockPos pos, Spot near, Sign sign, int dots, String matter) {
        RuneAnchorBlockEntity anchor = reached(player, pos, near);
        if (anchor == null) {
            return;
        }
        ChalkDrawing drawing = anchor.drawing();
        Spot spot = ChalkDrawing.nearest(drawing.markSpots(), near, AnchorDrawing.TOUCH).orElse(null);
        if (spot == null) {
            tell(player, "sign_lost");
            return;
        }
        if (!Matters.known(sign, matter)) {
            tell(player, "sign_no_item");
            return;
        }
        Mark mark = new Mark(spot, sign, dots, matter);
        ChalkDrawing.Drawn drawn = drawing.mark(mark);
        if (drawn.problem() != null) {
            if (drawn.problem() != ChalkDrawing.Problem.ALREADY_THERE) {
                tell(player, "sign_" + drawn.problem().name().toLowerCase(Locale.ROOT));
            }
            return;
        }
        if (!AnchorDrawing.carries(player.level(), pos, DrawnPixels.cells(mark))) {
            tell(player, "sign_no_floor");
            return;
        }
        // Dots are only a touch of the same chalk.
        if (drawing.markAt(spot, Spot.SAME).filter(before -> before.sign() == sign && before.matter().equals(mark.matter())).isEmpty()) {
            held(player).consume(1, player);
        }
        anchor.setDrawing(drawn.drawing());
        if (anchor.isChamber()) {
            tell(player, "chamber_reads");
        } else if (anchor.isRoll()) {
            tell(player, "roll_reads");
        } else if ((anchor.circle().found() || anchor.network().found()) && !anchor.hasProgram()) {
            tell(player, "circle_reads");
        }
        player.level().playSound(null, pos.offset((int) Math.round(spot.x()), 0, (int) Math.round(spot.z())),
                SoundEvents.CALCITE_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
    }

    /** Inscribes the theorem of the chalk on an Anchor that has a drawing around it. */
    public static void inscribe(ServerPlayer player, BlockPos pos) {
        RuneAnchorBlockEntity anchor = reached(player, pos, Spot.CENTER);
        if (anchor != null) {
            inscribe(anchor, player, held(player));
        }
    }

    /** The Anchor of a request, or {@code null} when the player can no longer use chalk there. */
    private static RuneAnchorBlockEntity reached(ServerPlayer player, BlockPos pos, Spot spot) {
        BlockPos under = pos.offset((int) Math.round(spot.x()), 0, (int) Math.round(spot.z()));
        return !held(player).isEmpty() && player.getAbilities().mayBuild && player.canInteractWithBlock(under, SIGN_REACH)
                && player.level().isLoaded(pos) && player.level().mayInteract(player, under)
                && player.level().getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor ? anchor : null;
    }

    private static void tell(Player player, String message) {
        player.displayClientMessage(Component.translatable("item.mathmod.chalk." + message), true);
    }

    private static void markCorner(Level level, BlockPos pos, Player player) {
        BlockState marked = level.getBlockState(pos).cycle(ChalkGlyphBlock.CORNER);
        level.setBlockAndUpdate(pos, marked);
        level.playSound(null, pos, SoundEvents.CALCITE_HIT, SoundSource.BLOCKS, 1.0F, 1.2F);
        if (player != null) {
            player.displayClientMessage(Component.translatable(marked.getValue(ChalkGlyphBlock.CORNER)
                    ? "item.mathmod.chalk.corner_marked" : "item.mathmod.chalk.corner_cleared"), true);
        }
    }

    /** The Anchor is the middle of its drawing, so chalk there also chooses a symbol. The palette then offers the theorem. */
    public static void useOnAnchor(RuneAnchorBlockEntity anchor, ServerPlayer player, ItemStack stack) {
        if (anchor.great().isPresent()) {
            if (player.isSecondaryUseActive()) {
                GreatDrawing.erase(player, anchor, null);
            } else {
                tell(player, "great_middle");
            }
            return;
        }
        Mark middle = anchor.drawing().markAt(Spot.CENTER, Spot.SAME).orElse(null);
        if (ChalkGuide.under(anchor, Spot.CENTER)) {
            if (player.isSecondaryUseActive()) {
                ChalkGuide.forget(anchor, Spot.CENTER);
            } else {
                ChalkGuide.trace(anchor, Spot.CENTER, player, stack);
            }
        } else if (player.isSecondaryUseActive() && middle != null) {
            erase(anchor, anchor.drawing().without(middle), anchor.getBlockPos());
        } else if (player.isSecondaryUseActive()) {
            tell(player, anchor.clearProgram() ? "anchor_cleared" : "anchor_clear_empty");
        } else if (anchor.drawing().hasChalk()) {
            PacketDistributor.sendToPlayer(player, new OpenSignsPayload(anchor.getBlockPos(), Spot.CENTER));
        } else {
            inscribe(anchor, player, stack);
        }
    }

    private static void inscribe(RuneAnchorBlockEntity anchor, ServerPlayer player, ItemStack stack) {
        if (!holdsTheorem(stack)) {
            tell(player, "only_white");
            return;
        }
        if (anchor.great().isPresent()) {
            tell(player, "great_middle");
            return;
        }
        AnchorProgramPreset preset = ChalkPresetStorage.get(stack);
        player.displayClientMessage(Component.translatable(
                anchor.setProgram(preset) ? preset.saveMessageKey() : "item.mathmod.chalk.anchor_invalid"), true);
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            TooltipContext context,
            List<Component> tooltipComponents,
            TooltipFlag tooltipFlag
    ) {
        if (color != ChalkColor.WHITE) {
            addDyedText(tooltipComponents);
            return;
        }
        AnchorProgramPreset preset = ChalkPresetStorage.get(stack);
        tooltipComponents.add(ItemTooltipStyles.identity(Component.translatable(
                "item.mathmod.chalk.tooltip.mode",
                Component.translatable(preset.displayNameKey())
        )));
        tooltipComponents.add(ItemTooltipStyles.primaryAction(
                Component.translatable("item.mathmod.chalk.tooltip.action.draw")
        ));
        tooltipComponents.add(ItemTooltipStyles.primaryAction(
                Component.translatable("item.mathmod.chalk.tooltip.action.mark")
        ));
        tooltipComponents.add(ItemTooltipStyles.primaryAction(
                Component.translatable("item.mathmod.chalk.tooltip.action.sign")
        ));
        tooltipComponents.add(ItemTooltipStyles.secondaryAction(
                Component.translatable("item.mathmod.chalk.tooltip.action.cycle")
        ));
        tooltipComponents.add(ItemTooltipStyles.primaryAction(
                Component.translatable("item.mathmod.chalk.tooltip.action.inscribe")
        ));
        tooltipComponents.add(ItemTooltipStyles.destructiveAction(
                Component.translatable("item.mathmod.chalk.tooltip.action.erase")
        ));
    }

    private void addDyedText(List<Component> lines) {
        lines.add(ItemTooltipStyles.identity(Component.translatable(
                "item.mathmod.chalk.tooltip.quantity", ProgramMessageComponents.attribute(color.id()))));
        lines.add(ItemTooltipStyles.detail(Component.translatable("item.mathmod.chalk.tooltip.dyed")));
        lines.add(ItemTooltipStyles.primaryAction(Component.translatable("item.mathmod.chalk.tooltip.action.instrument")));
        lines.add(ItemTooltipStyles.primaryAction(Component.translatable("item.mathmod.chalk.tooltip.action.sign")));
        lines.add(ItemTooltipStyles.destructiveAction(Component.translatable("item.mathmod.chalk.tooltip.action.erase_drawn")));
    }
}
