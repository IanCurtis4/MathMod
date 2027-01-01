package com.mathmod.item;

import com.mathmod.drawing.Listing;
import com.mathmod.cipher.CipherText;
import com.mathmod.cipher.Cipher;
import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.ChalkGlyphBlock;
import com.mathmod.block.GreatArcs;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SurfaceChalkBlock;
import com.mathmod.ritual.PathWords;
import com.mathmod.cipher.CipherFloor;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.figure.AnchorCircle;
import com.mathmod.figure.AnchorFigure;
import com.mathmod.figure.ChalkLine;
import com.mathmod.figure.Freehand;
import com.mathmod.great.GreatFigures;
import com.mathmod.network.OpenFunctionPayload;
import com.mathmod.network.OpenLinePayload;
import com.mathmod.network.OpenPlaceValuesPayload;
import com.mathmod.network.OpenSignsPayload;
import com.mathmod.program.AnchorProgramPreset;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.registry.ModBlocks;
import com.mathmod.ritual.Tracer;
import com.mathmod.registry.ModItems;
import com.mathmod.tables.Prices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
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

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Draws lines on the floor and erases them while sneaking. On what is already there it asks what goes in that place: a
 * corner on a line, a symbol on the drawing around an Anchor, and a symbol or a ready theorem on the Anchor itself. In the
 * air it does nothing. Dyed chalk only gives its colour to what the instruments draw, and never inscribes a theorem.
 */
public class ChalkItem extends ItemNameBlockItem {
    /** Blocks past the usual reach at which a symbol can still be chosen. */
    private static final double SIGN_REACH = 2.0D;

    private final ChalkColor color;
    private final boolean waxed;

    public ChalkItem(Block line, ChalkColor color, boolean waxed, Properties properties) {
        super(line, properties);
        this.color = color;
        this.waxed = waxed;
    }

    /** Waxed chalk draws in still water and nothing washes it off, but it closes a drawing to what is around it. */
    public boolean waxed() {
        return waxed;
    }

    public static boolean isWaxed(ItemStack stack) {
        return stack.getItem() instanceof ChalkItem chalk && chalk.waxed;
    }

    /** True for chalk whose lines neither rain nor a finger takes away. */
    public static boolean stays(ItemStack stack) {
        return isWaxed(stack) || ChalkPowder.in(stack).isPresent();
    }

    /** The white chalk that a player writes with: what is in the hand, or else the plain one. */
    static ChalkItem white(Player player) {
        return held(player).getItem() instanceof ChalkItem chalk && chalk.color == ChalkColor.WHITE ? chalk : ModItems.CHALK.get();
    }

    /** Refuses plain chalk where there is water, and tells why. */
    static boolean washes(Player player, ChalkItem chalk, BlockPos anchor, Collection<DrawnPixels.Cell> cells) {
        if (chalk.waxed || !AnchorDrawing.wet(player.level(), anchor, cells)) {
            return false;
        }
        tell(player, "needs_wax");
        return true;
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
    public static boolean inscribes(ItemStack stack) {
        return stack.getItem() instanceof ChalkItem chalk && chalk.color == ChalkColor.WHITE;
    }

    /** A line on the floor is made of white chalk, so that is its item. */
    @Override
    public void registerBlocks(Map<Block, Item> items, Item item) {
        if (color == ChalkColor.WHITE && !waxed) {
            super.registerBlocks(items, item);
        }
    }

    /**
     * The game calls this for every stack that it loads, receives or copies, so the theorem of old chalk goes away before
     * anybody can see it.
     */
    @Override
    public void verifyComponentsAfterLoad(ItemStack stack) {
        super.verifyComponentsAfterLoad(stack);
        ChalkPresetStorage.forget(stack);
    }

    /** A refused use returns FAIL, so that the other hand does not act in its place. */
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
        if (level.getBlockState(context.getClickedPos()).is(ModBlocks.SOLID_PIECE.get())) {
            if (player instanceof ServerPlayer serverPlayer && !HeldButton.repeats(player)) {
                NodeScribe.use(serverPlayer, context.getClickedPos(), context.isSecondaryUseActive());
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.getBlockState(context.getClickedPos()).is(ModBlocks.TRACER_CRANK.get())) {
            if (player instanceof ServerPlayer serverPlayer && !HeldButton.repeats(player)) {
                Tracer.turn(serverPlayer, context.getClickedPos(), context.isSecondaryUseActive());
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.getBlockState(context.getClickedPos()).is(ModBlocks.PLACE_SIGIL.get())) {
            if (player instanceof ServerPlayer serverPlayer) {
                if (context.isSecondaryUseActive()) {
                    PlaceScribe.erase(serverPlayer, context.getClickedPos());
                } else if (!HeldButton.repeats(player)) {
                    openValues(serverPlayer);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.getBlockState(context.getClickedPos()).is(ModBlocks.CIPHER_PIXEL.get())) {
            if (player instanceof ServerPlayer serverPlayer) {
                if (context.isSecondaryUseActive()) {
                    level.destroyBlock(context.getClickedPos(), false, player);
                } else if (!HeldButton.repeats(player)) {
                    CipherFloor.anchorOf(level, context.getClickedPos()).ifPresent(anchor -> CipherScribe.say(serverPlayer, anchor));
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.getBlockState(context.getClickedPos()).is(ModBlocks.SURFACE_CHALK.get())) {
            if (level instanceof ServerLevel serverLevel && player != null) {
                if (context.isSecondaryUseActive()) {
                    level.destroyBlock(context.getClickedPos(), false, player);
                } else if (!HeldButton.repeats(player)) {
                    PathWords.arrives(serverLevel, context.getClickedPos()).ifPresent(arrives -> player.displayClientMessage(arrives, true));
                }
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
            if (player instanceof ServerPlayer serverPlayer) {
                if (signed(level, context.getClickedPos())) {
                    markLine(serverPlayer, context.getClickedPos(), true);
                } else {
                    level.destroyBlock(context.getClickedPos(), false, player);
                }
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
            if (player instanceof ServerPlayer serverPlayer) {
                PacketDistributor.sendToPlayer(serverPlayer, AnchorDrawing.handSpot(level, context.getClickedPos())
                        .<CustomPacketPayload>map(place -> new OpenSignsPayload(place.anchor().getBlockPos(), place.pointer(), ""))
                        .orElseGet(() -> new OpenLinePayload(context.getClickedPos())));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        // A held button is a line being drawn, which may cross a drawing. Only the server can tell, so it corrects the client.
        Optional<AnchorDrawing.Click> spot = held ? Optional.empty() : AnchorDrawing.markSpot(level, hit(context));
        if (spot.isPresent()) {
            if (player instanceof ServerPlayer serverPlayer) {
                PacketDistributor.sendToPlayer(serverPlayer, new OpenSignsPayload(spot.get().anchor().getBlockPos(), spot.get().pointer(), ""));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (color != ChalkColor.WHITE) {
            if (!held && player instanceof ServerPlayer) {
                tell(player, "dyed_by_hand");
            }
            return InteractionResult.FAIL;
        }
        BlockPlaceContext line = new BlockPlaceContext(context);
        BlockPos at = line.getClickedPos();
        InteractionResult drawn = place(line);
        if (drawn.consumesAction() && player instanceof ServerPlayer serverPlayer) {
            CipherScribe.lineDrawn(serverPlayer, at);
        }
        if (!drawn.consumesAction() && !level.isClientSide && player != null) {
            boolean wet = !level.getFluidState(at).isEmpty();
            tell(player, !wet ? "draw_hint" : waxed ? "needs_still" : "needs_wax");
        }
        return drawn;
    }

    /** Beside a wall and under a ceiling, a line that has no floor goes on them. */
    @Nullable
    @Override
    protected BlockState getPlacementState(BlockPlaceContext context) {
        BlockState floor = super.getPlacementState(context);
        return floor != null || context.getClickedFace() == Direction.UP ? floor
                : SurfaceChalkBlock.on(ModBlocks.SURFACE_CHALK.get().defaultBlockState(), context.getLevel(), context.getClickedPos(), context.getClickedFace().getOpposite()).orElse(null);
    }

    /**
     * A line takes a block of it, and not the whole chalk. Whoever guards the place says no only after this, and then the game
     * gives back what was in the hand, so the chalk is taken once the line is known to stay.
     */
    @Override
    public InteractionResult place(BlockPlaceContext context) {
        ItemStack stack = context.getItemInHand();
        int before = stack.getCount();
        BlockPos at = context.getClickedPos();
        BlockState there = context.getLevel().getBlockState(at);
        InteractionResult drawn = super.place(context);
        if (stack.getCount() < before) {
            stack.setCount(before);
            if (context.getPlayer() instanceof ServerPlayer player) {
                Level level = context.getLevel();
                // The last block of a Cipher turns into one of its pixels at once.
                ChalkPurse.owe(player, this, () -> !level.getBlockState(at).equals(there));
            }
        }
        return drawn;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return ChalkPurse.inUse(stack);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.clamp(Math.round((float) MAX_BAR_WIDTH * ChalkPurse.left(stack) / ChalkPurse.whole(stack)), 1, MAX_BAR_WIDTH);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return color.rgb();
    }

    /** The hand does not dip at each block of a line. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean slotChanged) {
        return slotChanged || !before.is(after.getItem());
    }

    /** In the air, chalk is about no drawing, so it shows what the place knows. A line that is drawn past the floor opens nothing. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (color != ChalkColor.WHITE || held(player) != stack) {
            return InteractionResultHolder.pass(stack);
        }
        if (player instanceof ServerPlayer serverPlayer && !HeldButton.repeats(player)) {
            openValues(serverPlayer);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private void openValues(ServerPlayer player) {
        if (color != ChalkColor.WHITE) {
            tell(player, "only_white");
        } else {
            PacketDistributor.sendToPlayer(player, new OpenPlaceValuesPayload());
        }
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
        drawSign(player, pos, near, sign, dots, matter, Matters.known(sign, matter));
    }

    /** A Cipher of the player, with its open number, in a circle that rolls along a list, or one that acts on each creature there. */
    public static void drawCipher(ServerPlayer player, BlockPos pos, Spot near, String id) {
        CipherScribe.book(player).byId(id).filter(cipher -> cipher.isFunction() || cipher.actsOnEach()).map(CipherText::open).filter(text -> text.length() <= CipherText.MOST_LETTERS)
                .ifPresent(text -> drawSign(player, pos, near, Sign.CIPHER, 0, text, true));
    }

    private static void drawSign(ServerPlayer player, BlockPos pos, Spot near, Sign sign, int dots, String matter, boolean known) {
        RuneAnchorBlockEntity anchor = reached(player, pos, near);
        if (anchor == null || CipherScribe.refuses(player, anchor)) {
            return;
        }
        ChalkDrawing drawing = anchor.drawing();
        BlockPos line = handLine(player, anchor, near);
        if (line != null && (anchor.hasProgram() || anchor.great().isPresent())) {
            tell(player, "sign_lost");
            return;
        }
        Spot spot = line != null ? new Spot(line.getX() - pos.getX(), line.getZ() - pos.getZ())
                : ChalkDrawing.nearest(drawing.markSpots(), near, AnchorDrawing.TOUCH).orElse(null);
        if (spot == null) {
            tell(player, "sign_lost");
            return;
        }
        if (!known) {
            tell(player, "sign_no_item");
            return;
        }
        if (sign == Sign.CIPHER && !Listing.rollsAt(drawing, spot)) {
            tell(player, "sign_lost");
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
        if (crossesValue(player, pos, DrawnPixels.cells(mark)) || washes(player, (ChalkItem) held(player).getItem(), pos, DrawnPixels.cells(mark))) {
            return;
        }
        // Dots are only a touch of the same chalk.
        if (drawing.markAt(spot, Spot.SAME).filter(before -> before.sign() == sign && before.matter().equals(mark.matter())).isEmpty() && !paySymbol(player, held(player))) {
            return;
        }
        if (line != null && !player.level().getBlockState(line).getValue(ChalkGlyphBlock.CORNER)) {
            player.level().setBlockAndUpdate(line, player.level().getBlockState(line).setValue(ChalkGlyphBlock.CORNER, true));
        }
        anchor.setDrawing(drawn.drawing());
        if (anchor.isChamber()) {
            tell(player, "chamber_reads");
        } else if (anchor.isRoll()) {
            tell(player, "roll_reads");
        } else if (anchor.alloy().isPresent() || sign == Sign.REBOUND && anchor.isRebound()) {
            tell(player, "circle_reads");
        } else if ((anchor.circle().found() || anchor.network().found()) && !anchor.hasProgram()) {
            tell(player, "circle_reads");
        }
        player.level().playSound(null, pos.offset((int) Math.round(spot.x()), 0, (int) Math.round(spot.z())),
                SoundEvents.CALCITE_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
    }

    /** The block of a line that a symbol goes on, or {@code null} when the spot belongs to ruler and compass. */
    private static BlockPos handLine(ServerPlayer player, RuneAnchorBlockEntity anchor, Spot near) {
        BlockPos pos = anchor.getBlockPos().offset((int) Math.round(near.x()), 0, (int) Math.round(near.z()));
        return Freehand.onBlock(anchor.drawing(), near) && ChalkLine.isChalk(player.serverLevel(), pos) ? pos : null;
    }

    /** True for a corner of a line with a symbol of the Anchor that a hand would write to. */
    private static boolean signed(Level level, BlockPos line) {
        return AnchorDrawing.handSpot(level, line).filter(place -> place.anchor().drawing().markAt(place.pointer(), Spot.SAME).isPresent()).isPresent();
    }

    /** Inscribes the theorem that a player chose from the list of an Anchor. An unknown one does nothing. */
    public static void inscribe(ServerPlayer player, BlockPos pos, String theorem) {
        AnchorProgramPreset preset = AnchorProgramPreset.fromId(theorem).orElse(null);
        RuneAnchorBlockEntity anchor = preset == null ? null : reached(player, pos, Spot.CENTER);
        if (anchor == null || CipherScribe.refuses(player, anchor)) {
            return;
        }
        if (!inscribes(held(player))) {
            tell(player, "only_white");
        } else if (anchor.great().isPresent()) {
            tell(player, "great_middle");
        } else {
            player.displayClientMessage(Component.translatable(
                    anchor.setProgram(preset) ? preset.saveMessageKey() : "item.mathmod.chalk.anchor_invalid"), true);
        }
    }

    /** Makes a line drawn block by block a corner without a symbol, or a plain line again, for a player who chose it with chalk in the hand. */
    public static void markLine(ServerPlayer player, BlockPos pos, boolean corner) {
        if (!mayChalk(player, pos)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        BlockState line = level.getBlockState(pos);
        if (!line.is(ModBlocks.CHALK_GLYPH.get())) {
            return;
        }
        if (AnchorDrawing.forgetSigns(level, pos)) {
            level.playSound(null, pos, SoundEvents.CALCITE_BREAK, SoundSource.BLOCKS, 0.6F, 1.4F);
        }
        if (line.getValue(ChalkGlyphBlock.CORNER) == corner) {
            return;
        }
        level.setBlockAndUpdate(pos, line.setValue(ChalkGlyphBlock.CORNER, corner));
        level.playSound(null, pos, SoundEvents.CALCITE_HIT, SoundSource.BLOCKS, 1.0F, 1.2F);
        tell(player, corner ? "corner_marked" : "corner_cleared");
    }

    /** The Anchor of a request, or {@code null} when the player can no longer use chalk there. */
    static RuneAnchorBlockEntity reached(ServerPlayer player, BlockPos pos, Spot spot) {
        BlockPos under = pos.offset((int) Math.round(spot.x()), 0, (int) Math.round(spot.z()));
        return mayChalk(player, under) && player.level().isLoaded(pos) && player.level().getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor ? anchor : null;
    }

    /** True when a player is near enough to use chalk on a place. */
    public static boolean reaches(Player player, BlockPos place) {
        return player.canInteractWithBlock(place, SIGN_REACH);
    }

    /** True for a player with chalk in the hand who can still reach a place and change it. */
    static boolean mayChalk(ServerPlayer player, BlockPos place) {
        return !held(player).isEmpty() && player.getAbilities().mayBuild && reaches(player, place)
                && player.level().isLoaded(place) && player.level().mayInteract(player, place);
    }

    /** Refuses chalk that would go over the sigil of a value, and shows the player where that is. */
    static boolean crossesValue(Player player, BlockPos anchor, Collection<DrawnPixels.Cell> cells) {
        DrawnPixels.Cell cell = AnchorDrawing.valueUnder(player.level(), anchor, cells).orElse(null);
        if (cell == null) {
            return false;
        }
        Spot spot = new Spot(cell.x(), cell.z());
        if (player instanceof ServerPlayer serverPlayer) {
            AnchorCircle.pointAt(serverPlayer, anchor, spot);
        }
        player.displayClientMessage(Component.translatable("item.mathmod.chalk.crosses_value", AnchorFigure.place(spot)), true);
        return true;
    }

    static void tell(Player player, String message) {
        player.displayClientMessage(Component.translatable("item.mathmod.chalk." + message), true);
    }

    /**
     * White chalk on an Anchor opens the window of its function, which starts with what the floor says by now. A drawing that
     * says something else, or nothing yet, may wait for the symbol in its middle, so there the palette opens, as with dyed
     * chalk. A held button is a line that reaches the Anchor, and opens nothing.
     */
    public static void useOnAnchor(RuneAnchorBlockEntity anchor, ServerPlayer player, ItemStack stack) {
        // What was written last goes first, and white chalk may still write a Cipher into an empty middle.
        if (anchor.great().isPresent() && !anchor.hasCipher() && (player.isSecondaryUseActive() || !inscribes(stack) || !anchor.takesCipher())) {
            if (player.isSecondaryUseActive()) {
                GreatDrawing.erase(player, anchor, null);
            } else {
                tell(player, "great_middle");
            }
            return;
        }
        if (anchor.hasCipher() && !anchor.hasProgram()) {
            if (player.isSecondaryUseActive()) {
                CipherScribe.erase(player, anchor);
            } else if (!HeldButton.repeats(player) && !(inscribes(stack) && CipherScribe.ask(player, anchor))) {
                CipherScribe.say(player, anchor);
            }
            return;
        }
        Mark middle = anchor.drawing().markAt(Spot.CENTER, Spot.SAME).orElse(null);
        // The window can trace a whole guide at once, so it stays within reach until the strokes are there.
        if (ChalkGuide.under(anchor, Spot.CENTER) && !anchor.plan().whole()) {
            if (player.isSecondaryUseActive()) {
                ChalkGuide.forget(anchor, Spot.CENTER);
            } else {
                ChalkGuide.trace(anchor, Spot.CENTER, player, stack);
            }
        } else if (player.isSecondaryUseActive() && middle != null) {
            erase(anchor, anchor.drawing().without(middle), anchor.getBlockPos());
        } else if (player.isSecondaryUseActive()) {
            tell(player, anchor.clearProgram() ? "anchor_cleared" : "anchor_clear_empty");
        } else if (HeldButton.repeats(player)) {
            return;
        } else if (!anchor.drawing().hasChalk() && !inscribes(stack)) {
            tell(player, "only_white");
        } else if (inscribes(stack) && opensFunction(anchor)) {
            PacketDistributor.sendToPlayer(player, new OpenFunctionPayload(anchor.getBlockPos(), anchor.programPreset().map(AnchorProgramPreset::id).orElse("")));
        } else {
            PacketDistributor.sendToPlayer(player, new OpenSignsPayload(anchor.getBlockPos(), Spot.CENTER,
                    anchor.programPreset().map(AnchorProgramPreset::id).orElse("")));
        }
    }

    private static boolean opensFunction(RuneAnchorBlockEntity anchor) {
        return !anchor.drawing().hasChalk() || anchor.plan().whole() || ChalkFunction.of(anchor.said()).isPresent();
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            TooltipContext context,
            List<Component> tooltipComponents,
            TooltipFlag tooltipFlag
    ) {
        tooltipComponents.add(ItemTooltipStyles.detail(Component.translatable("item.mathmod.chalk.tooltip.left", ChalkPurse.left(stack), ChalkPurse.whole(stack), Prices.BLOCKS_PER_SYMBOL.count())));
        if (ChalkPurse.inUse(stack)) {
            tooltipComponents.add(ItemTooltipStyles.detail(Component.translatable("item.mathmod.chalk.tooltip.in_use")));
        }
        if (waxed) {
            tooltipComponents.add(ItemTooltipStyles.detail(Component.translatable("item.mathmod.chalk.tooltip.waxed")));
            tooltipComponents.add(ItemTooltipStyles.detail(Component.translatable("item.mathmod.chalk.tooltip.waxed_closed")));
        }
        if (color != ChalkColor.WHITE) {
            addDyedText(tooltipComponents);
            return;
        }
        tooltipComponents.add(ItemTooltipStyles.primaryAction(
                Component.translatable("item.mathmod.chalk.tooltip.action.draw")
        ));
        tooltipComponents.add(ItemTooltipStyles.primaryAction(
                Component.translatable("item.mathmod.chalk.tooltip.action.mark")
        ));
        tooltipComponents.add(ItemTooltipStyles.primaryAction(
                Component.translatable("item.mathmod.chalk.tooltip.action.sign")
        ));
        tooltipComponents.add(ItemTooltipStyles.primaryAction(
                Component.translatable("item.mathmod.chalk.tooltip.action.inscribe")
        ));
        tooltipComponents.add(ItemTooltipStyles.primaryAction(
                Component.translatable("item.mathmod.chalk.tooltip.action.values")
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

    /** Takes the chalk for one symbol. False when there is too little, which it says. */
    static boolean paySymbol(ServerPlayer player, ItemStack chalk) {
        int price = Prices.BLOCKS_PER_SYMBOL.count();
        if (player.hasInfiniteMaterials()) {
            return true;
        }
        Item kind = chalk.getItem();
        if (ChalkPurse.count(player, kind) < price) {
            player.displayClientMessage(Component.translatable("item.mathmod.chalk.sign_no_chalk", price), true);
            return false;
        }
        ChalkPurse.take(player, kind, price);
        return true;
    }
}
