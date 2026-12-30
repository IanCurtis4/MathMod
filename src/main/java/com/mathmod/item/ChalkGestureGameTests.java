package com.mathmod.item;

import com.mathmod.MathMod;
import com.mathmod.block.ChalkGlyphBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Spot;
import com.mathmod.network.OpenFunctionPayload;
import com.mathmod.network.OpenLinePayload;
import com.mathmod.network.OpenPlaceValuesPayload;
import com.mathmod.network.OpenSignsPayload;
import com.mathmod.program.AnchorProgramPreset;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.List;
import java.util.Optional;

/** What a click with chalk asks, what the answer does, and which answers the server refuses. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ChalkGestureGameTests {
    private static final String BATCH = "chalk_gestures_";
    /** Longer than the pause that tells two presses of the button apart. */
    private static final int PRESS_TICKS = 7;
    private static final int HEIGHT = 200;

    private ChalkGestureGameTests() {
    }

    @GameTest(template = "empty", batch = BATCH + 1)
    public static void chalkInTheAirShowsThePlaceAndChangesNothing(GameTestHelper helper) {
        BlockPos center = floor(helper);
        ServerPlayer player = player(helper, center);
        for (var chalk : List.of(ModItems.CHALK.get(), ModItems.DYED_CHALK.get(ChalkColor.DYED.getFirst()).get())) {
            ItemStack stack = new ItemStack(chalk, 8);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            InteractionResult result = player.gameMode.useItem(player, player.serverLevel(), stack, InteractionHand.MAIN_HAND);
            boolean white = chalk == ModItems.CHALK.get();
            helper.assertTrue(white ? result.consumesAction() : result == InteractionResult.PASS, "only white chalk does something in the air: " + result);
            helper.assertTrue(asked(player).equals(List.of(new OpenPlaceValuesPayload())), "white chalk opens the values of the place, and nothing else does: " + asked(player));
            helper.assertTrue(ItemStack.matches(player.getMainHandItem(), new ItemStack(chalk, 8)), "and stay as it was: " + player.getMainHandItem().getComponentsPatch());
        }
        finish(helper, center);
    }

    @GameTest(template = "empty", batch = BATCH + 2)
    public static void oldChalkForgetsItsTheoremAndStacks(GameTestHelper helper) {
        BlockPos center = floor(helper);
        var registries = helper.getLevel().registryAccess();
        // As a world of an older version saved it.
        CompoundTag saved = new CompoundTag();
        saved.putString("id", "mathmod:chalk");
        saved.putInt("count", 5);
        CompoundTag components = new CompoundTag();
        components.putString("mathmod:chalk_preset", AnchorProgramPreset.WARDING_PULSE.id());
        components.putString("minecraft:custom_name", Component.Serializer.toJson(Component.literal("Euclides"), registries));
        saved.put("components", components);
        ItemStack named = ItemStack.parse(registries, saved).orElse(ItemStack.EMPTY);
        helper.assertTrue(named.is(ModItems.CHALK.get()) && named.getCount() == 5, "old chalk must still load: " + named);
        helper.assertTrue(!named.has(ModDataComponents.CHALK_PRESET.get()) && named.has(DataComponents.CUSTOM_NAME),
                "without its theorem, and with everything else: " + named.getComponentsPatch());

        components.remove("minecraft:custom_name");
        ItemStack old = ItemStack.parse(registries, saved).orElse(ItemStack.EMPTY);
        helper.assertTrue(ItemStack.isSameItemSameComponents(old, new ItemStack(ModItems.CHALK.get())), "old chalk must be like new chalk: " + old.getComponentsPatch());
        ItemStack given = new ItemStack(ModItems.CHALK.get(), 2);
        given.applyComponents(DataComponentPatch.builder().set(ModDataComponents.CHALK_PRESET.get(), "anchor_pulse").build());
        helper.assertTrue(!given.has(ModDataComponents.CHALK_PRESET.get()), "a command must not bring the theorem back");

        ServerPlayer player = player(helper, center);
        player.getInventory().clearContent();
        player.getInventory().add(new ItemStack(ModItems.CHALK.get(), 3));
        player.getInventory().add(old);
        player.getInventory().add(given);
        helper.assertTrue(player.getInventory().getItem(0).getCount() == 10 && player.getInventory().getItem(1).isEmpty(), "old and new chalk must share a slot");
        finish(helper, center);
    }

    @GameTest(template = "empty", batch = BATCH + 3, timeoutTicks = 100)
    public static void chalkOnABareAnchorOpensTheWindow(GameTestHelper helper) {
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(helper.getLevel(), center);
        ServerPlayer player = player(helper, center);
        ItemStack dyed = new ItemStack(ModItems.DYED_CHALK.get(ChalkColor.DYED.getFirst()).get());
        helper.startSequence()
                .thenExecute(() -> {
                    use(player, center);
                    helper.assertTrue(asked(player).equals(List.of(new OpenFunctionPayload(center, ""))), "chalk must open the window: " + asked(player));
                    helper.assertTrue(!anchor.hasProgram(), "and inscribe nothing by itself");
                    use(player, center);
                    helper.assertTrue(asked(player).size() == 1, "a held button must open nothing more");
                    ChalkItem.inscribe(player, center, "offering_spark");
                })
                .thenExecuteAfter(PRESS_TICKS, () -> {
                    use(player, center);
                    helper.assertTrue(asked(player).getLast().equals(new OpenFunctionPayload(center, "offering_spark")), "the window must know the theorem that is there: " + asked(player));
                })
                .thenExecuteAfter(PRESS_TICKS, () -> {
                    player.setItemInHand(InteractionHand.MAIN_HAND, dyed);
                    use(player, center);
                    helper.assertTrue(asked(player).size() == 2, "dyed chalk has no theorems to offer");
                    anchor.setDrawing(ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(0.0D, -4.0D), false).drawing());
                })
                .thenExecuteAfter(PRESS_TICKS, () -> {
                    use(player, center);
                    helper.assertTrue(asked(player).size() == 3, "but on a drawing it still puts symbols");
                    finish(helper, center);
                });
    }

    @GameTest(template = "empty", batch = BATCH + 4)
    public static void everyTheoremOfTheListIsInscribed(GameTestHelper helper) {
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(helper.getLevel(), center);
        ServerPlayer player = player(helper, center);
        for (AnchorProgramPreset preset : AnchorProgramPreset.values()) {
            ChalkItem.inscribe(player, center, preset.id());
            helper.assertTrue(anchor.programPreset().equals(Optional.of(preset)) && anchor.program().equals(Optional.of(preset.graph())),
                    preset.id() + " must take the place of the one before: " + anchor.programPreset());
        }
        helper.assertTrue(player.getMainHandItem().getCount() == 8, "a theorem must not spend chalk");
        finish(helper, center);
    }

    @GameTest(template = "empty", batch = BATCH + 5)
    public static void theServerRefusesWhatThePaletteCannotAsk(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        BlockPos line = center.east(2);
        level.setBlockAndUpdate(line, ModBlocks.CHALK_GLYPH.get().defaultBlockState());
        ServerPlayer player = player(helper, center);
        String theorem = AnchorProgramPreset.ANCHOR_PULSE.id();

        for (String unknown : List.of("", "mathmod:anchor_pulse", "no_such_theorem")) {
            ChalkItem.inscribe(player, center, unknown);
        }
        ChalkItem.inscribe(player, line, theorem);
        ChalkItem.markLine(player, center, true);
        ChalkItem.markLine(player, center.west(2), true);
        nothingChanged(helper, anchor, line, "an unknown theorem or a wrong block");

        player.moveTo(center.getX() + 14.5D, center.getY(), center.getZ() + 0.5D);
        ask(player, center, line, theorem);
        nothingChanged(helper, anchor, line, "a player far away");

        player.moveTo(center.getX() + 0.5D, center.getY() + 1.0D, center.getZ() + 0.5D);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        ask(player, center, line, theorem);
        nothingChanged(helper, anchor, line, "a hand without chalk");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), 8));
        player.setGameMode(GameType.ADVENTURE);
        ask(player, center, line, theorem);
        nothingChanged(helper, anchor, line, "a player who may not build");

        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DYED_CHALK.get(ChalkColor.DYED.getFirst()).get()));
        ChalkItem.inscribe(player, center, theorem);
        nothingChanged(helper, anchor, line, "dyed chalk");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), 8));
        ask(player, center, line, theorem);
        helper.assertTrue(anchor.hasProgram() && isCorner(level, line), "the same requests must work for a player who may");
        finish(helper, center);
    }

    @GameTest(template = "empty", batch = BATCH + 6, timeoutTicks = 100)
    public static void aNewPressAsksForACornerAndHoldingDoesNot(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        ServerPlayer player = player(helper, center);
        helper.startSequence()
                .thenExecute(() -> {
                    use(player, center.below());
                    use(player, center);
                    helper.assertTrue(isLine(level, center) && !isCorner(level, center) && asked(player).isEmpty(), "holding the button must only draw");
                })
                .thenExecuteAfter(PRESS_TICKS, () -> {
                    use(player, center);
                    helper.assertTrue(asked(player).equals(List.of(new OpenLinePayload(center))), "a new press must ask: " + asked(player));
                    helper.assertTrue(!isCorner(level, center), "and mark nothing by itself");
                    level.setBlockAndUpdate(center, level.getBlockState(center).setValue(ChalkGlyphBlock.TRIGGER, true));
                    ChalkItem.markLine(player, center, true);
                    helper.assertTrue(isCorner(level, center), "the answer must mark the corner");
                    ChalkItem.markLine(player, center, true);
                    helper.assertTrue(isCorner(level, center), "the same answer again must not take the mark away");
                    use(player, center.east().below());
                    BlockState marked = level.getBlockState(center);
                    helper.assertTrue(isCorner(level, center) && marked.getValue(ChalkGlyphBlock.TRIGGER), "a new neighbour must take neither the mark nor the trigger away");
                    ChalkItem.markLine(player, center, false);
                    helper.assertTrue(isLine(level, center) && !isCorner(level, center) && level.getBlockState(center).getValue(ChalkGlyphBlock.TRIGGER),
                            "the other answer must leave the line, and its trigger");
                    helper.assertTrue(ChalkPurse.count(player, ModItems.CHALK.get()) == 8 * ChalkPurse.whole() - 2, "a mark must not spend chalk");
                    finish(helper, center);
                });
    }

    private static void ask(ServerPlayer player, BlockPos anchor, BlockPos line, String theorem) {
        ChalkItem.inscribe(player, anchor, theorem);
        ChalkItem.markLine(player, line, true);
    }

    private static void nothingChanged(GameTestHelper helper, RuneAnchorBlockEntity anchor, BlockPos line, String who) {
        helper.assertTrue(!anchor.hasProgram() && isLine(helper.getLevel(), line) && !isCorner(helper.getLevel(), line), who + " must change nothing");
    }

    /** The screens of chalk that the server opened for a player without a client, in order. */
    static List<CustomPacketPayload> asked(ServerPlayer player) {
        var connection = player.connection.getConnection();
        connection.flushChannel();
        return ((EmbeddedChannel) connection.channel()).outboundMessages().stream()
                .filter(ClientboundCustomPayloadPacket.class::isInstance).map(packet -> ((ClientboundCustomPayloadPacket) packet).payload())
                .filter(payload -> payload instanceof OpenSignsPayload || payload instanceof OpenFunctionPayload || payload instanceof OpenLinePayload
                        || payload instanceof OpenPlaceValuesPayload).toList();
    }

    private static BlockPos floor(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos center = new BlockPos((origin.getX() & ~15) + 8, HEIGHT, (origin.getZ() & ~15) + 8);
        clear(helper.getLevel(), center);
        BlockPos.betweenClosed(center.offset(-5, -1, -5), center.offset(5, -1, 5))
                .forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
        return center;
    }

    private static RuneAnchorBlockEntity anchor(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        return (RuneAnchorBlockEntity) level.getBlockEntity(pos);
    }

    private static ServerPlayer player(GameTestHelper helper, BlockPos near) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(near.getX() + 0.5D, near.getY() + 1.0D, near.getZ() + 0.5D);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), 8));
        return player;
    }

    private static void use(ServerPlayer player, BlockPos pos) {
        player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos).relative(Direction.UP, 0.5D), Direction.UP, pos, false));
    }

    private static boolean isLine(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).is(ModBlocks.CHALK_GLYPH.get());
    }

    private static boolean isCorner(ServerLevel level, BlockPos pos) {
        return isLine(level, pos) && level.getBlockState(pos).getValue(ChalkGlyphBlock.CORNER);
    }

    private static void clear(ServerLevel level, BlockPos center) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-5, -1, -5), center.offset(5, 2, 5))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private static void finish(GameTestHelper helper, BlockPos center) {
        clear(helper.getLevel(), center);
        helper.succeed();
    }
}
