package com.mathmod.item;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.CipherBook;
import com.mathmod.cipher.CipherFloor;
import com.mathmod.cipher.CipherLimits;
import com.mathmod.cipher.CipherLook;
import com.mathmod.cipher.CipherPixels;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Kind;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.guide.Lessons;
import com.mathmod.library.RitualLibrary;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.registry.ModAttachments;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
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

/** A circle that has worked is kept as a symbol, and the symbol does the same at another Anchor. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CipherGameTests {
    private static final String BATCH = "cipher_";
    private static final int HEIGHT = 285;
    private static final int RADIUS = 8;
    private static final int CHALK = 64;
    private static final CipherPixels ARROW = CipherPixels.parse(Lessons.ARROW).getOrThrow();

    private CipherGameTests() {
    }

    /** What the part has to do: the circle that lifts is kept, and both sizes of its symbol lift the same for the same price. */
    @GameTest(template = "empty", batch = BATCH + 1)
    public static void cipherLiftsLikeTheCircleItStandsFor(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ServerPlayer player = player(helper, center);
        anchor.setDrawing(lift().drawing());
        CipherScribe.keep(player, center, "", "Erguer", Optional.of(ARROW));
        helper.assertTrue(CipherScribe.book(player).ciphers().isEmpty() && !anchor.isProved(), "a circle that has not worked yet cannot be kept");

        ItemEntity offering = drop(level, center);
        int shards = CirclePayment.amethyst(CirclePayment.price(anchor.circle()));
        Vec3 lifted = enacted(helper, anchor, player, offering, shards);
        helper.assertTrue(anchor.isProved(), "it has worked");
        CipherScribe.keep(player, center, "", "Erguer", Optional.of(ARROW));
        Cipher cipher = CipherScribe.book(player).ciphers().getFirst();
        helper.assertTrue(chalk(player) == CHALK && cipher.name().equals("Erguer") && !cipher.author().isEmpty(), "keeping it is free: " + cipher);

        anchor.setDrawing(ChalkDrawing.EMPTY);
        helper.assertTrue(!anchor.isProved(), "another drawing has proved nothing");
        CipherScribe.write(player, center, cipher.id(), false);
        helper.assertTrue(anchor.written().filter(written -> !written.large()).isPresent() && chalk(player) == CHALK - 1, "a small one takes one chalk: " + chalk(player));
        helper.assertTrue(enacted(helper, anchor, player, offering, shards).distanceTo(lifted) < 0.0001D, "a small one lifts as much");

        use(player, center, true);
        helper.assertTrue(!anchor.hasCipher() && !anchor.speaks(), "sneaking with chalk erases it");
        CipherScribe.write(player, center, cipher.id(), true);
        helper.assertTrue(chalk(player) == CHALK - 1 - ARROW.blocks() && CipherFloor.missing(level, center, ARROW).isEmpty(), "a large one takes one chalk for each pixel: " + chalk(player));
        helper.assertTrue(enacted(helper, anchor, player, offering, shards).distanceTo(lifted) < 0.0001D, "a large one lifts as much");
        finish(helper, center, offering);
    }

    @GameTest(template = "empty", batch = BATCH + 2)
    public static void cipherLacksAPixelAndSaysWhich(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ServerPlayer player = player(helper, center);
        Cipher cipher = learned(player, ARROW);
        CipherScribe.write(player, center, cipher.id(), true);
        ItemEntity offering = drop(level, center);

        BlockPos rubbed = center.offset(0, 0, -3);
        level.removeBlock(rubbed, false);
        ProgramExecutionResult broken = anchor.execute(level, player);
        helper.assertTrue(!broken.success() && broken.messageKey().equals("cipher.mathmod.broken") && offering.getItem().getCount() == 64, "it must say what is missing, and take nothing: " + broken);
        helper.assertTrue(anchor.missingPixel().equals(Optional.of(new Spot(0.0D, -3.0D))) && anchor.hasCipher(), "and which: " + anchor.missingPixel());
        int left = chalk(player);
        use(player, rubbed.below(), false);
        helper.assertTrue(level.getBlockState(rubbed).is(ModBlocks.CIPHER_PIXEL.get()) && chalk(player) == left - 1 && anchor.execute(level, player).success(), "one chalk mends it");

        // The world is closed and opened again.
        CompoundTag saved = anchor.saveWithoutMetadata(level.registryAccess());
        RuneAnchorBlockEntity loaded = new RuneAnchorBlockEntity(center, anchor.getBlockState());
        loaded.setLevel(level);
        loaded.loadWithComponents(saved, level.registryAccess());
        helper.assertTrue(loaded.written().orElseThrow().cipher().equals(Optional.of(cipher)) && loaded.written().orElseThrow().large() && loaded.circle().equals(anchor.circle()) && loaded.circle().found(), "a saved one says the same: " + loaded.written());

        // Another drawing is refused as long as it stands.
        ChalkScribe.write(player, center, lift(), true);
        ChalkItem.drawSign(player, center, Spot.CENTER, Sign.SELF, 0, "");
        helper.assertTrue(anchor.drawing().isEmpty(), "nothing is drawn over a Cipher: " + anchor.drawing());
        level.removeBlock(center, false);
        helper.assertTrue(ARROW.pixels().stream().noneMatch(pixel -> level.getBlockState(CipherFloor.place(center, pixel)).is(ModBlocks.CIPHER_PIXEL.get())), "the pixels go with their Anchor");
        finish(helper, center, offering);
    }

    /** With plain chalk, block by block. Only for who knows the symbol are the lines more than lines. */
    @GameTest(template = "empty", batch = BATCH + 3)
    public static void cipherIsDrawnByHandWithTheBonusOfTheHand(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ServerPlayer stranger = player(helper, center);
        ServerPlayer player = player(helper, center);
        Cipher cipher = learned(player, ARROW);
        List<BlockPos> places = ARROW.pixels().stream().map(pixel -> CipherFloor.place(center, pixel)).filter(pos -> !pos.equals(center)).toList();
        places.forEach(pos -> use(stranger, pos.below(), false));
        helper.assertTrue(!anchor.hasCipher() && chalk(stranger) == CHALK - ARROW.blocks() && !anchor.execute(level, stranger).success(), "for a stranger it is only chalk");
        places.forEach(pos -> level.removeBlock(pos, false));

        places.forEach(pos -> use(player, pos.below(), false));
        helper.assertTrue(anchor.written().filter(written -> written.large() && written.byHand()).isPresent() && chalk(player) == CHALK - ARROW.blocks(), "the Anchor must read it: " + anchor.written());
        ItemEntity offering = drop(level, center);
        int shards = CirclePayment.amethyst(CirclePayment.price(cipher.reading(false)));
        Vec3 lifted = enacted(helper, anchor, player, offering, shards);
        helper.assertTrue(lifted.distanceTo(new Vec3(0.0D, 1.5D * 5.0D / 8.0D, 0.0D)) < 0.001D, "the hand gives one dot more for the same price: " + lifted);
        finish(helper, center, offering);
    }

    @GameTest(template = "empty", batch = BATCH + 4)
    public static void cipherKeepsItsSecretFromWhoDoesNotKnowIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ServerPlayer owner = player(helper, center);
        ServerPlayer stranger = player(helper, center);
        Cipher cipher = learned(owner, ARROW);
        CipherScribe.write(owner, center, cipher.id(), true);

        helper.assertTrue(anchor.hides(stranger) && !anchor.hides(owner), "only its owner knows it");
        String sent = anchor.getUpdateTag(level.registryAccess()).toString();
        helper.assertTrue(!sent.contains(cipher.name()) && !sent.contains(cipher.id()) && !sent.contains("function"), "no client is told more than its look: " + sent);
        helper.assertTrue(anchor.cipherLook().flatMap(CipherLook::pixels).equals(Optional.of(ARROW)), "the look is its pixels");
        var seen = RitualLibrary.at(stranger, center).orElseThrow();
        helper.assertTrue(!seen.toString().contains(cipher.name()) && seen.words().isEmpty() && !RitualLibrary.at(owner, center).orElseThrow().words().isEmpty(), "nor by the library: " + seen);
        CipherScribe.write(stranger, center, cipher.id(), true);
        helper.assertTrue(chalk(stranger) == CHALK, "and nobody writes what they do not know");
        // The copy on the floor is its own.
        CipherScribe.forget(owner, cipher.id());
        helper.assertTrue(CipherScribe.book(owner).ciphers().isEmpty() && anchor.circle().found() && anchor.hides(owner), "forgetting leaves the one on the floor");
        // One that looks like its circle has no secret.
        CipherScribe.write(stranger, center, learned(stranger, null).id(), false);
        helper.assertTrue(chalk(stranger) == CHALK, "the first one is still there");
        use(owner, center, true);
        CipherScribe.write(stranger, center, CipherScribe.book(stranger).ciphers().getFirst().id(), false);
        helper.assertTrue(anchor.hasCipher() && !anchor.hides(owner) && anchor.cipherLook().orElseThrow().pixels().isEmpty(), "a miniature is read by everybody");
        finish(helper, center);
    }

    @GameTest(template = "empty", batch = BATCH + 5)
    public static void cipherIsRefusedByTheServer(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ServerPlayer player = player(helper, center);
        Cipher cipher = learned(player, ARROW);
        CipherBook book = CipherScribe.book(player);
        CipherScribe.keep(player, center, cipher.id(), "", Optional.of(ARROW));
        CipherScribe.keep(player, center, cipher.id(), "Outra", Optional.of(CipherPixels.EMPTY));
        CipherScribe.keep(player, center, "nobody", "Outra", Optional.of(ARROW));
        CipherScribe.keep(player, center, "", "Outra", Optional.of(ARROW));
        helper.assertTrue(CipherScribe.book(player).equals(book), "none of these may be kept: " + CipherScribe.book(player));

        player.moveTo(center.getX() + 30.5D, center.getY(), center.getZ() + 0.5D);
        refused(helper, player, anchor, cipher, "from far away");
        player.moveTo(center.getX() + 0.5D, center.getY() + 1.0D, center.getZ() + 0.5D);
        level.setBlockAndUpdate(center.offset(0, 0, -3), Blocks.OAK_PLANKS.defaultBlockState());
        refused(helper, player, anchor, cipher, "with a block in the way");
        level.setBlockAndUpdate(center.offset(0, 0, -3), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(center.offset(0, -1, -3), Blocks.AIR.defaultBlockState());
        refused(helper, player, anchor, cipher, "with no floor under a pixel");
        level.setBlockAndUpdate(center.offset(0, -1, -3), Blocks.STONE.defaultBlockState());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), ARROW.blocks() - 1));
        refused(helper, player, anchor, cipher, "with too little chalk");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), CHALK));
        RuneAnchorBlockEntity other = anchor(level, center.offset(0, 0, -4));
        other.setDrawing(lift().drawing());
        refused(helper, player, anchor, cipher, "over the drawing of another Anchor");
        level.removeBlock(center.offset(0, 0, -4), false);
        anchor.setDrawing(ChalkDrawing.EMPTY.mark(new Mark(Spot.CENTER, Sign.SELF, 0)).drawing());
        refused(helper, player, anchor, cipher, "over its own drawing");
        anchor.setDrawing(ChalkDrawing.EMPTY);
        CipherScribe.write(player, center, cipher.id(), true);
        helper.assertTrue(anchor.hasCipher(), "and the same request works once all is right");
        finish(helper, center);
    }

    /** On the floor, one that looks like its circle is the circle, and an Anchor tells its name. */
    @GameTest(template = "empty", batch = BATCH + 6)
    public static void cipherThatIsItsCircleIsDrawnAsOne(GameTestHelper helper) {
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(helper.getLevel(), center);
        ServerPlayer player = player(helper, center);
        Cipher cipher = learned(player, null);
        CipherScribe.write(player, center, cipher.id(), true);
        helper.assertTrue(!anchor.hasCipher() && lift().isSaidBy(anchor.drawing()), "it must be drawn on the floor: " + anchor.drawing());
        helper.assertTrue(cipher.isLike(ChalkFunction.of(anchor.drawing()).orElseThrow()), "and be known by its shape");
        CompoundTag saved = new CompoundTag();
        saved.put("book", CipherBook.CODEC.encodeStart(NbtOps.INSTANCE, CipherScribe.book(player)).getOrThrow());
        helper.assertTrue(CipherBook.CODEC.parse(NbtOps.INSTANCE, saved.get("book")).getOrThrow().ciphers().equals(CipherScribe.book(player).ciphers()), "the book is saved whole");
        finish(helper, center);
    }

    private static void refused(GameTestHelper helper, ServerPlayer player, RuneAnchorBlockEntity anchor, Cipher cipher, String why) {
        int before = chalk(player);
        CipherScribe.write(player, anchor.getBlockPos(), cipher.id(), true);
        helper.assertTrue(!anchor.hasCipher() && chalk(player) == before && CipherFloor.lines(helper.getLevel(), anchor.getBlockPos()).count() <= 1, "nothing may be written " + why);
    }

    /** @return the push that it gave */
    private static Vec3 enacted(GameTestHelper helper, RuneAnchorBlockEntity anchor, ServerPlayer player, ItemEntity offering, int shards) {
        offering.setItem(new ItemStack(Items.AMETHYST_SHARD, 64));
        player.setDeltaMovement(Vec3.ZERO);
        ProgramExecutionResult result = anchor.execute(helper.getLevel(), player);
        helper.assertTrue(result.success() && offering.getItem().getCount() == 64 - shards && player.getDeltaMovement().y > 0.1D,
                "it must lift for " + shards + ": " + result + ", " + offering.getItem() + ", " + player.getDeltaMovement());
        return player.getDeltaMovement();
    }

    private static ChalkFunction lift() {
        return new ChalkFunction(List.of(new Phrase(Kind.PUSH, Spot.CENTER,
                List.of(new Answer.Symbol(Sign.SELF, 0), new Answer.Symbol(Sign.UP, 0), new Answer.Symbol(Sign.IMPULSE, 4)), null)), List.of(), 0.0D, 0.0D, Optional.empty());
    }

    /** @param pixels {@code null} for one that looks like its circle */
    private static Cipher learned(ServerPlayer player, CipherPixels pixels) {
        Cipher cipher = new Cipher("lift_" + player.getId(), "Erguer", player.getGameProfile().getName(), Optional.ofNullable(pixels), List.of(), lift());
        CipherBook book = CipherScribe.book(player);
        if (book.problem("", cipher.name(), cipher.drawn(), CipherLimits.current()).isPresent()) {
            throw new IllegalStateException("the Cipher of the test is refused");
        }
        player.setData(ModAttachments.CIPHERS, book.with(cipher));
        return cipher;
    }

    private static int chalk(ServerPlayer player) {
        return player.getInventory().countItem(ModItems.CHALK.get());
    }

    private static void use(ServerPlayer player, BlockPos pos, boolean sneaks) {
        player.setShiftKeyDown(sneaks);
        player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos).relative(Direction.UP, 0.5D), Direction.UP, pos, false));
        player.setShiftKeyDown(false);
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

    private static ServerPlayer player(GameTestHelper helper, BlockPos near) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(near.getX() + 0.5D, near.getY() + 1.0D, near.getZ() + 0.5D);
        player.setDeltaMovement(Vec3.ZERO);
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), CHALK));
        return player;
    }

    private static ItemEntity drop(ServerLevel level, BlockPos anchor) {
        ItemEntity entity = new ItemEntity(level, anchor.getX() + 0.5D, anchor.getY() + 1.0D, anchor.getZ() + 0.5D, new ItemStack(Items.AMETHYST_SHARD, 64), 0.0D, 0.0D, 0.0D);
        entity.setNeverPickUp();
        level.addFreshEntity(entity);
        return entity;
    }

    private static void clear(ServerLevel level, BlockPos center) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RADIUS, -1, -RADIUS), center.offset(RADIUS, 2, RADIUS))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private static void finish(GameTestHelper helper, BlockPos center, ItemEntity... items) {
        for (ItemEntity item : items) {
            item.discard();
        }
        clear(helper.getLevel(), center);
        helper.succeed();
    }
}
