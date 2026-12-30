package com.mathmod.place;

import com.mathmod.item.ChalkPurse;
import com.mathmod.MathMod;
import com.mathmod.block.PlaceSigilBlockEntity;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Kind;
import com.mathmod.drawing.PlaceGlyph;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.item.ChalkScribe;
import com.mathmod.item.PlaceScribe;
import com.mathmod.language.RuneTypeExpression;
import com.mathmod.network.WriteFunctionPayload;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramExecutor;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import com.mathmod.tables.Prices;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.List;
import java.util.Optional;

/** Points that the place knows: how chalk keeps them, who may do it, and what a circle does with them. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PlaceValueGameTests {
    private static final String BATCH = "place_value_";
    private static final int HEIGHT = 180;
    private static final int RADIUS = 12;
    private static final int STACK = 40;
    /** The same in blocks of line. */
    private static final int CHALK = STACK * ChalkPurse.whole();

    private PlaceValueGameTests() {
    }

    @GameTest(template = "empty", batch = BATCH + 1)
    public static void placeValueKeepsTheBlockUnderTheFeetAndTheOneInView(GameTestHelper helper) {
        BlockPos center = floor(helper);
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper, center);
        PlaceScribe.write(player, false, "  casa ");
        helper.assertTrue(PlaceValues.around(level, center).equals(List.of(new PlaceValues.Known(center, new PlaceValue("casa", new PlaceValue.Point(center, level.dimension()))))),
                "the point must be the block of the player: " + PlaceValues.around(level, center));
        helper.assertTrue(chalk(player) == CHALK - Prices.BLOCKS_PER_SIGIL.count(), "for one symbol");

        look(player, center.offset(6, -1, 0));
        PlaceScribe.write(player, true, "mina");
        BlockPos mine = center.offset(6, 0, 0);
        helper.assertTrue(PlaceValues.named(level, center, "MINA").map(PlaceValues.Known::sigil).equals(Optional.of(mine)), "the point in view must be over the block: " + PlaceValues.around(level, center));
        helper.assertTrue(PlaceValues.around(level, mine).getFirst().value().name().equals("mina"), "the nearest comes first");

        int left = chalk(player);
        player.moveTo(center.getX() + 3.5D, center.getY(), center.getZ() + 3.5D);
        PlaceScribe.write(player, false, "Casa");
        PlaceScribe.write(player, false, " ");
        player.setXRot(-90.0F);
        PlaceScribe.write(player, true, "nuvem");
        level.setBlockAndUpdate(center.offset(3, -1, 3), Blocks.AIR.defaultBlockState());
        PlaceScribe.write(player, false, "poço");
        helper.assertTrue(PlaceValues.around(level, center).size() == 2 && chalk(player) == left, "a name that is taken, no name, the sky and a hole must keep nothing: " + PlaceValues.around(level, center));
        finish(helper, center);
    }

    @GameTest(template = "empty", batch = BATCH + 2)
    public static void placeValueIsRefusedByTheServer(GameTestHelper helper) {
        BlockPos center = floor(helper);
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper, center);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        PlaceScribe.write(player, false, "casa");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), STACK));
        player.setGameMode(GameType.ADVENTURE);
        PlaceScribe.write(player, false, "casa");
        player.setGameMode(GameType.SURVIVAL);
        RuneAnchorBlockEntity anchor = anchor(level, center.north(3));
        anchor.setDrawing(push("casa").drawing());
        player.moveTo(center.getX() + 0.5D, center.getY(), center.getZ() - 6.0D + 0.5D);
        PlaceScribe.write(player, false, "casa");
        helper.assertTrue(PlaceValues.around(level, center).isEmpty() && chalk(player) == CHALK, "no chalk, no leave to build and chalk of an Anchor must keep nothing: " + PlaceValues.around(level, center));

        player.moveTo(center.getX() + 0.5D, center.getY(), center.getZ() + 9.5D);
        PlaceScribe.write(player, false, "casa");
        BlockPos sigil = center.south(9);
        helper.assertTrue(PlaceValues.around(level, center).size() == 1, "and then it must work");
        player.setGameMode(GameType.ADVENTURE);
        PlaceScribe.erase(player, sigil);
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(center.getX() + 0.5D, center.getY(), center.getZ() - 5.5D);
        PlaceScribe.erase(player, sigil);
        helper.assertTrue(PlaceValues.around(level, center).size() == 1, "from far away, or without leave to build, it must stay");
        player.moveTo(center.getX() + 0.5D, center.getY(), center.getZ() + 6.5D);
        player.setShiftKeyDown(true);
        player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atBottomCenterOf(sigil), Direction.UP, sigil, false));
        helper.assertTrue(PlaceValues.around(level, center).isEmpty() && level.getBlockState(sigil).isAir(), "sneaking with chalk must forget it");
        finish(helper, center);
    }

    @GameTest(template = "empty", batch = BATCH + 3)
    public static void placeValueGivesACircleItsWay(GameTestHelper helper) {
        BlockPos center = floor(helper);
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ServerPlayer player = player(helper, center.south());
        ChalkFunction function = push("casa");
        ChalkScribe.write(player, center, function, true);
        helper.assertTrue(anchor.drawing().isEmpty() && chalk(player) == CHALK, "a name that the place does not know must not be drawn");

        BlockPos home = center.offset(10, 0, 0);
        level.setBlockAndUpdate(home, ModBlocks.PLACE_SIGIL.get().defaultBlockState());
        ((PlaceSigilBlockEntity) level.getBlockEntity(home)).write(new PlaceValue("casa", new PlaceValue.Point(home, level.dimension())));
        ChalkScribe.write(player, center, function, true);
        helper.assertTrue(function.isSaidBy(anchor.drawing()), "with the point it must be drawn: " + anchor.drawing());

        player.setGameMode(GameType.CREATIVE);
        player.setDeltaMovement(Vec3.ZERO);
        ProgramExecutionResult result = run(level, center, player, anchor);
        Vec3 moved = player.getDeltaMovement();
        helper.assertTrue(result.success() && moved.x > 0.1D && Math.abs(moved.z) < 0.01D && Math.abs(moved.y) < 0.11D, "it must push toward the point in the east: " + result + " " + moved);

        level.setBlockAndUpdate(home, Blocks.AIR.defaultBlockState());
        player.setDeltaMovement(Vec3.ZERO);
        ProgramExecutionResult lost = run(level, center, player, anchor);
        helper.assertTrue(!lost.success() && player.getDeltaMovement().equals(Vec3.ZERO) && lost.toString().contains("forgotten") && lost.toString().contains("casa"),
                "without the chalk it must stop, and say which name is missing: " + lost);
        finish(helper, center);
    }

    @GameTest(template = "empty", batch = BATCH + 4)
    public static void placeValueReachesSixtyFourBlocksAndIsSaved(GameTestHelper helper) {
        BlockPos center = floor(helper);
        ServerLevel level = helper.getLevel();
        level.setBlockAndUpdate(center, ModBlocks.PLACE_SIGIL.get().defaultBlockState());
        PlaceSigilBlockEntity sigil = (PlaceSigilBlockEntity) level.getBlockEntity(center);
        PlaceValue value = new PlaceValue("casa", new PlaceValue.Point(center, level.dimension()));
        sigil.write(value);
        helper.assertTrue(PlaceValues.named(level, center.above(PlaceValues.REACH), "casa").isPresent() && PlaceValues.named(level, center.above(PlaceValues.REACH + 1), "casa").isEmpty(),
                "a value must be known up to its reach, and no farther");

        var registries = level.registryAccess();
        PlaceSigilBlockEntity loaded = new PlaceSigilBlockEntity(center, sigil.getBlockState());
        CompoundTag saved = sigil.saveWithoutMetadata(registries);
        loaded.loadWithComponents(saved, registries);
        helper.assertTrue(loaded.value().equals(Optional.of(value)), "it must be saved: " + saved);
        // A type of a later version says nothing, and is not lost.
        CompoundTag later = saved.copy();
        later.getCompound("place_value").getCompound("value").putString("kind", "later");
        loaded.loadWithComponents(later, registries);
        helper.assertTrue(loaded.value().isEmpty() && loaded.saveWithoutMetadata(registries).equals(later), "an unknown type must stay as it was: " + loaded.saveWithoutMetadata(registries));

        CompoundTag function = saved.copy();
        CompoundTag type = new CompoundTag();
        type.putString("kind", "function");
        type.put("parameter_type", saved.getCompound("place_value").getCompound("type"));
        type.put("result_type", saved.getCompound("place_value").getCompound("type"));
        helper.assertTrue(PlaceTypes.CODEC.parse(NbtOps.INSTANCE, type).getOrThrow().equals(RuneTypeExpression.function(PlaceTypes.POINT, PlaceTypes.POINT)), "a type is a tree: " + type);
        function.getCompound("place_value").put("type", type);
        loaded.loadWithComponents(function, registries);
        helper.assertTrue(loaded.value().isEmpty(), "a point that says it is a function must not be used");

        level.setBlockAndUpdate(center.below(), Blocks.AIR.defaultBlockState());
        helper.assertTrue(level.getBlockState(center).isAir() && PlaceValues.around(level, center).isEmpty(), "without its floor the sigil must go");
        finish(helper, center);
    }

    @GameTest(template = "empty", batch = BATCH + 5)
    public static void placeValueNamesAreSentWholeOrRefused(GameTestHelper helper) {
        WriteFunctionPayload sent = new WriteFunctionPayload(BlockPos.ZERO, push("casa da Ana"), true);
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        WriteFunctionPayload.STREAM_CODEC.encode(buffer, sent);
        helper.assertTrue(WriteFunctionPayload.STREAM_CODEC.decode(buffer).equals(sent) && buffer.readableBytes() == 0, "the name must arrive");
        for (String name : List.of("", " casa", "a".repeat(PlaceGlyph.MOST_LETTERS - 1) + "\n")) {
            FriendlyByteBuf bad = new FriendlyByteBuf(Unpooled.buffer());
            WriteFunctionPayload.STREAM_CODEC.encode(bad, new WriteFunctionPayload(BlockPos.ZERO, push(name), true));
            boolean refused = false;
            try {
                WriteFunctionPayload.STREAM_CODEC.decode(bad);
            } catch (DecoderException exception) {
                refused = true;
            }
            helper.assertTrue(refused, "this is not a name: " + name);
        }
        helper.succeed();
    }

    private static ProgramExecutionResult run(ServerLevel level, BlockPos center, ServerPlayer player, RuneAnchorBlockEntity anchor) {
        return ProgramExecutor.executeCircle(anchor.circle(), level, center, player);
    }

    private static ChalkFunction push(String name) {
        return new ChalkFunction(List.of(new Phrase(Kind.PUSH, Spot.CENTER,
                List.of(new Answer.Symbol(Sign.SELF, 0), new Answer.Symbol(Sign.TOWARD, 0, name), new Answer.Symbol(Sign.IMPULSE, 4)), null)), List.of(), 0.0D, 0.0D, Optional.empty());
    }

    private static int chalk(ServerPlayer player) {
        return ChalkPurse.count(player, ModItems.CHALK.get());
    }

    /** At the middle of the top of this block. */
    private static void look(ServerPlayer player, BlockPos block) {
        Vec3 way = Vec3.atCenterOf(block).add(0.0D, 0.5D, 0.0D).subtract(player.getEyePosition());
        player.setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
        player.setXRot((float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())));
    }

    private static BlockPos floor(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos center = new BlockPos((origin.getX() & ~15) + 8, HEIGHT, (origin.getZ() & ~15) + 8);
        clear(helper.getLevel(), center);
        BlockPos.betweenClosed(center.offset(-RADIUS, -1, -RADIUS), center.offset(RADIUS, -1, RADIUS))
                .forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
        return center;
    }

    private static RuneAnchorBlockEntity anchor(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        return (RuneAnchorBlockEntity) level.getBlockEntity(pos);
    }

    private static ServerPlayer player(GameTestHelper helper, BlockPos at) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D);
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), STACK));
        return player;
    }

    private static void clear(ServerLevel level, BlockPos center) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RADIUS, -1, -RADIUS), center.offset(RADIUS, 2, RADIUS))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private static void finish(GameTestHelper helper, BlockPos center) {
        clear(helper.getLevel(), center);
        helper.succeed();
    }
}
