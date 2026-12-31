package com.mathmod.item;

import com.mathmod.fold.FoldedMagic;
import com.mathmod.fold.Folding;
import com.mathmod.screen.RuneProgrammerMenu;
import com.mathmod.program.ProgramStorage;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import com.mathmod.network.CipherLimitsPayload;
import com.mathmod.network.FillGapsPayload;
import com.mathmod.network.OpenGapsPayload;
import com.mathmod.network.WriteFunctionPayload;
import com.mathmod.cipher.Gap;
import com.mathmod.cipher.CipherText;
import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.CipherBook;
import com.mathmod.cipher.CipherFloor;
import com.mathmod.cipher.CipherLimits;
import com.mathmod.cipher.CipherLook;
import com.mathmod.cipher.CipherPixels;
import com.mathmod.cipher.SheetCipher;
import com.mathmod.cipher.WorldCiphers;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.Chord;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Kind;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.guide.Lessons;
import com.mathmod.knowledge.Experiments;
import com.mathmod.knowledge.KnowledgeKind;
import com.mathmod.knowledge.KnowledgeService;
import com.mathmod.knowledge.PlayerKnowledge;
import com.mathmod.library.RitualLibrary;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.registry.ModAttachments;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.ritual.Ritual;
import com.mathmod.ritual.RitualEpiphany;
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
    private static final int STACK = 64;
    /** The same in blocks of line. */
    private static final int CHALK = STACK * ChalkPurse.whole();
    private static final CipherPixels ARROW = CipherPixels.parse(Lessons.ARROW).getOrThrow();
    private static final CipherPixels FORK = CipherPixels.parse(List.of("#.....#", "#.....#", "#.....#", "#######", "...#...", "...#...", ".......")).getOrThrow();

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
        CipherScribe.keep(player, center, "", "Erguer", Optional.of(ARROW), List.of());
        helper.assertTrue(CipherScribe.book(player).ciphers().isEmpty() && !anchor.isProved(), "a circle that has not worked yet cannot be kept");

        ItemEntity offering = drop(level, center);
        int shards = CirclePayment.amethyst(CirclePayment.price(anchor.circle()));
        Vec3 lifted = enacted(helper, anchor, player, offering, shards);
        helper.assertTrue(anchor.isProved(), "it has worked");
        CipherScribe.keep(player, center, "", "Erguer", Optional.of(ARROW), List.of());
        Cipher cipher = CipherScribe.book(player).ciphers().getFirst();
        helper.assertTrue(chalk(player) == CHALK && cipher.name().equals("Erguer") && !cipher.author().isEmpty(), "keeping it is free: " + cipher);

        anchor.setDrawing(ChalkDrawing.EMPTY);
        helper.assertTrue(!anchor.isProved(), "another drawing has proved nothing");
        CipherScribe.write(player, center, cipher.id(), false);
        helper.assertTrue(anchor.written().filter(written -> !written.large()).isPresent() && chalk(player) == CHALK - CipherLimits.current().chalkSmall(), "a small one takes a symbol: " + chalk(player));
        helper.assertTrue(enacted(helper, anchor, player, offering, shards).distanceTo(lifted) < 0.0001D, "a small one lifts as much");

        use(player, center, true);
        helper.assertTrue(!anchor.hasCipher() && !anchor.speaks(), "sneaking with chalk erases it");
        CipherScribe.write(player, center, cipher.id(), true);
        helper.assertTrue(chalk(player) == CHALK - CipherLimits.current().chalkSmall() - ARROW.blocks() && CipherFloor.missing(level, center, ARROW).isEmpty(), "a large one takes one block for each pixel: " + chalk(player));
        helper.assertTrue(enacted(helper, anchor, player, offering, shards).distanceTo(lifted) < 0.0001D, "a large one lifts as much");
        finish(helper, center, offering);
    }

    /** The arrow turned to the east pushes east what it pushes north. */
    @GameTest(template = "empty", batch = BATCH + 18)
    public static void cipherTurnedOnTheFloorTurnsItsPush(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ServerPlayer player = player(helper, center);
        ChalkFunction north = new ChalkFunction(List.of(new Phrase(Kind.PUSH, Spot.CENTER,
                List.of(new Answer.Symbol(Sign.SELF, 0), new Answer.Along(Chord.toward(0.0D)), new Answer.Symbol(Sign.IMPULSE, 4)), null)), List.of(), 5.0D, 0.0D, Optional.empty());
        Cipher cipher = learned(player, "Vento", ARROW, north);
        ItemEntity offering = drop(level, center);
        for (int turn = 0; turn < 4; turn++) {
            player.setDeltaMovement(Vec3.ZERO);
            CipherScribe.write(player, center, cipher.id(), true, turn);
            helper.assertTrue(CipherFloor.missing(level, center, ARROW.turned(turn)).isEmpty(), "it is drawn turned " + turn);
            ProgramExecutionResult result = anchor.execute(level, player);
            Vec3 way = player.getDeltaMovement().multiply(1.0D, 0.0D, 1.0D).normalize();
            Vec3 wanted = new Vec3(Math.sin(Math.PI / 2.0D * turn), 0.0D, -Math.cos(Math.PI / 2.0D * turn));
            helper.assertTrue(result.success() && way.distanceTo(wanted) < 0.05D, "turned " + turn + " it must push to " + wanted + ": " + result + ", " + way);
            use(player, center, true);
        }
        // By hand too, and it is still the Cipher of whoever drew it.
        ARROW.turned(1).pixels().stream().map(pixel -> CipherFloor.place(center, pixel)).filter(pos -> !pos.equals(center)).toList().forEach(pos -> use(player, pos.below(), false));
        helper.assertTrue(anchor.written().filter(written -> written.byHand() && written.turn() == 1).isPresent(), "the Anchor must read it turned: " + anchor.written());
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
        helper.assertTrue(level.getBlockState(rubbed).is(ModBlocks.CIPHER_PIXEL.get()) && chalk(player) == left - 1 && anchor.execute(level, player).success(), "one block mends it");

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
        CipherScribe.keep(player, center, cipher.id(), "", Optional.of(ARROW), List.of());
        CipherScribe.keep(player, center, cipher.id(), "Outra", Optional.of(CipherPixels.EMPTY), List.of());
        CipherScribe.keep(player, center, "nobody", "Outra", Optional.of(ARROW), List.of());
        CipherScribe.keep(player, center, "", "Outra", Optional.of(ARROW), List.of());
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
        player.setItemInHand(InteractionHand.MAIN_HAND, ChalkPurse.with(ModItems.CHALK.get(), ARROW.blocks() - 1));
        refused(helper, player, anchor, cipher, "with too little chalk");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), STACK));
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

    /** What the part has to do: "strength by the creatures near" goes on the corner of another circle, and counts as they come and go. */
    @GameTest(template = "empty", batch = BATCH + 7)
    public static void cipherThatCountsSaysHowMuch(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ServerPlayer player = player(helper, center);
        ServerPlayer stranger = player(helper, center);
        Cipher count = learned(player, "Contar", FORK, count());
        ChalkFunction function = push(new Answer.Symbol(Sign.CIPHER, 0, CipherText.of(count)));
        ChalkScribe.write(stranger, center, function, true);
        helper.assertTrue(anchor.drawing().isEmpty() && chalk(stranger) == CHALK, "nobody writes a Cipher that they do not know");
        ChalkScribe.write(player, center, function, true);
        helper.assertTrue(function.isSaidBy(anchor.drawing()), "the window must write it: " + anchor.drawing());
        helper.assertTrue(anchor.hides(stranger) && !anchor.hides(player), "and it is still a secret");
        ItemEntity offering = drop(level, center);

        ProgramExecutionResult none = anchor.execute(level, player);
        helper.assertTrue(!none.success() && none.messageKey().equals("cipher.mathmod.counts_nothing") && offering.getItem().getCount() == 64, "with nobody near it does nothing and takes nothing: " + none);

        Pig[] pigs = {pig(level, center.offset(2, 0, 0)), pig(level, center.offset(-2, 0, 1)), pig(level, center.offset(1, 0, 2))};
        for (int many = 3; many > 0; many--) {
            RuneAnchorBlockEntity plain = anchor(level, center.offset(0, 0, -7));
            plain.setDrawing(push(new Answer.Symbol(Sign.IMPULSE, many)).drawing());
            Vec3 meant = enacted(helper, plain, player, moved(offering, plain), CirclePayment.amethyst(CirclePayment.price(plain.circle())));
            helper.assertTrue(anchor.price(level).equals(plain.price(level)), "it costs what the number costs: " + anchor.price(level));
            Vec3 lifted = enacted(helper, anchor, player, moved(offering, anchor), CirclePayment.amethyst(CirclePayment.price(plain.circle())));
            helper.assertTrue(lifted.distanceTo(meant) < 0.0001D, many + " near lift as " + many + " dots: " + lifted + ", " + meant);
            pigs[many - 1].discard();
        }
        helper.assertTrue(anchor.isProved(), "and it can be kept too");
        CipherScribe.keep(player, center, "", "Erguer", Optional.of(ARROW), List.of());
        helper.assertTrue(CipherScribe.book(player).ciphers().size() == 2 && CipherText.floors(CipherScribe.book(player).ciphers().getLast().function()) == 2, "one inside of the other");
        level.removeBlock(center.offset(0, 0, -7), false);
        finish(helper, center, offering);
    }

    /** One that acts in the middle of another circle, and after the world is closed and opened. */
    @GameTest(template = "empty", batch = BATCH + 8)
    public static void cipherInTheMiddleActsToo(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ServerPlayer player = player(helper, center);
        Cipher lift = learned(player, ARROW);
        ChalkFunction swift = new ChalkFunction(List.of(new Phrase(Kind.KEEP, Spot.CENTER, List.of(new Answer.Symbol(Sign.SELF, 0), new Answer.Symbol(Sign.SWIFTNESS, 0), new Answer.Usual(), new Answer.Usual()), null)),
                List.of(), 0.0D, 0.0D, Optional.empty(), CipherText.of(lift));
        ChalkScribe.write(player, center, swift, true);
        helper.assertTrue(swift.isSaidBy(anchor.drawing()), "the window must write it: " + anchor.drawing());
        ItemEntity offering = drop(level, center);
        int shards = CirclePayment.amethyst(anchor.price(level));
        int alone = CirclePayment.amethyst(CirclePayment.price(lift.reading(false)));
        helper.assertTrue(shards > alone, "both are paid: " + shards + ", " + alone);
        Vec3 lifted = enacted(helper, anchor, player, offering, shards);
        helper.assertTrue(player.hasEffect(MobEffects.MOVEMENT_SPEED) && lifted.y > 0.1D, "both act: " + lifted);

        CompoundTag saved = anchor.saveWithoutMetadata(level.registryAccess());
        RuneAnchorBlockEntity loaded = new RuneAnchorBlockEntity(center, anchor.getBlockState());
        loaded.setLevel(level);
        loaded.loadWithComponents(saved, level.registryAccess());
        helper.assertTrue(loaded.circle().equals(anchor.circle()) && loaded.circle().phrases().size() == 2, "a saved one says the same");
        // What its owner changes later changes nothing here.
        CipherScribe.forget(player, lift.id());
        helper.assertTrue(anchor.circle().phrases().size() == 2, "the copy is its own");
        finish(helper, center, offering);
    }

    @GameTest(template = "empty", batch = BATCH + 9)
    public static void cipherWithGapsIsFilledIn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ServerPlayer player = player(helper, center);
        ServerPlayer stranger = player(helper, center);
        List<Gap> open = Gap.of(lift()).stream().filter(gap -> gap.question() != Phrase.Question.WHO).toList();
        helper.assertTrue(open.size() == 2, "a direction and a strength: " + open);
        anchor.setDrawing(lift().drawing());
        ItemEntity offering = drop(level, center);
        Vec3 lifted = enacted(helper, anchor, player, offering, CirclePayment.amethyst(anchor.price(level)));
        CipherScribe.keep(player, center, "", "Erguer", Optional.of(ARROW), List.of(open.getFirst(), open.getFirst()));
        CipherScribe.keep(player, center, "", "Erguer", Optional.of(ARROW), List.of(new Gap(0, false, Phrase.Question.HOW_LONG, open.getLast().type())));
        helper.assertTrue(CipherScribe.book(player).ciphers().isEmpty(), "what the circle does not ask is no gap");
        CipherScribe.keep(player, center, "", "Erguer", Optional.of(ARROW), open);
        Cipher cipher = CipherScribe.book(player).ciphers().getFirst();
        anchor.setDrawing(ChalkDrawing.EMPTY);
        CipherScribe.write(player, center, cipher.id(), false);
        helper.assertTrue(enacted(helper, anchor, player, offering, CirclePayment.amethyst(anchor.price(level))).distanceTo(lifted) < 0.0001D, "until it is filled in, the circle counts");

        int left = chalk(player);
        Answer.Symbol up = new Answer.Symbol(Sign.UP, 0);
        Answer.Symbol eight = new Answer.Symbol(Sign.IMPULSE, 8);
        CipherScribe.fill(stranger, center, List.of(up, eight));
        CipherScribe.fill(player, center, List.of(eight, up));
        CipherScribe.fill(player, center, List.of(up));
        CipherScribe.fill(player, center, List.of(up, new Answer.Symbol(Sign.IMPULSE, 4)));
        helper.assertTrue(chalk(player) == left && chalk(stranger) == CHALK && anchor.written().orElseThrow().fills().isEmpty(), "none of these goes in");
        int price = CirclePayment.price(anchor.circle()).points();
        CipherScribe.fill(player, center, List.of(up, eight));
        helper.assertTrue(chalk(player) == left - CipherLimits.current().chalkFill() && anchor.cipherLook().orElseThrow().fills().equals(List.of(CipherLook.WAY, 8)), "one symbol, and everybody sees the dots: " + anchor.cipherLook());
        helper.assertTrue(CirclePayment.price(anchor.circle()).points() > price, "more strength costs more");
        Vec3 more = enacted(helper, anchor, player, offering, CirclePayment.amethyst(anchor.price(level)));
        helper.assertTrue(more.distanceTo(lifted.scale(2.0D)) < 0.001D, "twice the dots lift twice as much: " + more + ", " + lifted);
        CompoundTag saved = anchor.saveWithoutMetadata(level.registryAccess());
        RuneAnchorBlockEntity loaded = new RuneAnchorBlockEntity(center, anchor.getBlockState());
        loaded.setLevel(level);
        loaded.loadWithComponents(saved, level.registryAccess());
        helper.assertTrue(loaded.circle().equals(anchor.circle()), "what fills it is saved");
        helper.assertTrue(CipherScribe.book(player).ciphers().getFirst().equals(cipher), "the one in the book is as it was");
        finish(helper, center, offering);
    }

    /** The same Cipher with something else in its gap, and turned, teaches what each of the two does. */
    @GameTest(template = "empty", batch = BATCH + 19)
    public static void cipherTeachesWhoCompares(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ServerPlayer player = player(helper, center);
        KnowledgeService.replace(player, PlayerKnowledge.empty());
        ItemEntity offering = drop(level, center);
        ChalkFunction north = new ChalkFunction(List.of(new Phrase(Kind.PUSH, Spot.CENTER,
                List.of(new Answer.Symbol(Sign.SELF, 0), new Answer.Along(Chord.toward(0.0D)), new Answer.Symbol(Sign.IMPULSE, 4)), null)), List.of(), 5.0D, 0.0D, Optional.empty());
        List<Gap> open = Gap.of(north).stream().filter(gap -> gap.question() == Phrase.Question.HOW_MUCH).toList();
        Cipher cipher = new Cipher("vento_" + player.getId(), "Vento", player.getGameProfile().getName(), Optional.of(ARROW), open, north);
        player.setData(ModAttachments.CIPHERS, CipherScribe.book(player).with(cipher));

        CipherScribe.write(player, center, cipher.id(), true, 0);
        helper.assertTrue(anchor.execute(level, player).success() && anchor.execute(level, player).success() && !Experiments.has(player, "rule"), "nothing changed yet");
        CipherScribe.fill(player, center, List.of(new Answer.Symbol(Sign.IMPULSE, 8)));
        helper.assertTrue(anchor.execute(level, player).success() && Experiments.has(player, "rule") && !Experiments.has(player, "turn"), "only the gap changed: " + player.getData(ModAttachments.NOTEBOOK));
        use(player, center, true);
        CipherScribe.write(player, center, cipher.id(), true, 1);
        helper.assertTrue(anchor.execute(level, player).success() && !Experiments.has(player, "turn"), "the gap and the turn changed: " + player.getData(ModAttachments.NOTEBOOK));
        use(player, center, true);
        CipherScribe.write(player, center, cipher.id(), true, 2);
        helper.assertTrue(anchor.execute(level, player).success() && Experiments.has(player, "turn"), "only the turn changed: " + player.getData(ModAttachments.NOTEBOOK));
        helper.assertTrue(player.getData(ModAttachments.NOTEBOOK).notes().get("mathmod:turn").after().equals("180"), "it goes south: " + player.getData(ModAttachments.NOTEBOOK));
        finish(helper, center, offering);
    }

    /** What the window and the server tell each other. */
    @GameTest(template = "empty", batch = BATCH + 10)
    public static void cipherInsideReachesTheOtherSide(GameTestHelper helper) {
        BlockPos center = floor(helper);
        ServerPlayer player = player(helper, center);
        Cipher count = learned(player, "Contar", FORK, count());
        Cipher lift = learned(player, ARROW);
        ChalkFunction function = push(new Answer.Symbol(Sign.CIPHER, 0, CipherText.of(count)));
        ChalkFunction both = new ChalkFunction(function.phrases(), List.of(), 0.0D, 0.0D, Optional.empty(), CipherText.of(lift));
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
        WriteFunctionPayload.STREAM_CODEC.encode(buffer, new WriteFunctionPayload(center, both, true));
        helper.assertTrue(WriteFunctionPayload.STREAM_CODEC.decode(buffer).function().equals(both), "the function");
        Cipher open = lift.looking("Erguer", Optional.of(ARROW), Gap.of(lift()));
        OpenGapsPayload.STREAM_CODEC.encode(buffer, new OpenGapsPayload(center, open));
        helper.assertTrue(OpenGapsPayload.STREAM_CODEC.decode(buffer).cipher().equals(open), "the gaps");
        FillGapsPayload.STREAM_CODEC.encode(buffer, new FillGapsPayload(center, open.fills()));
        helper.assertTrue(FillGapsPayload.STREAM_CODEC.decode(buffer).fills().equals(open.fills()), "their answers");
        CipherLimitsPayload.STREAM_CODEC.encode(buffer, new CipherLimitsPayload(CipherLimits.current()));
        helper.assertTrue(CipherLimitsPayload.STREAM_CODEC.decode(buffer).limits().equals(CipherLimits.current()) && !buffer.isReadable(), "and the limits");
        // The palette cannot write one.
        RuneAnchorBlockEntity anchor = anchor(helper.getLevel(), center);
        anchor.setDrawing(lift().drawing());
        ChalkDrawing before = anchor.drawing();
        ChalkItem.drawSign(player, center, Spot.CENTER, Sign.CIPHER, 0, CipherText.of(lift));
        helper.assertTrue(anchor.drawing().equals(before), "only the window writes a Cipher");
        finish(helper, center);
    }

    /** Sneaking with a talisman copies the Cipher, and the talisman lifts its caster far from any Anchor. */
    @GameTest(template = "empty", batch = BATCH + 11)
    public static void cipherGoesAlongOnATalisman(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ServerPlayer player = player(helper, center);
        ServerPlayer stranger = player(helper, center);
        Cipher lift = learned(player, ARROW);
        CipherScribe.write(player, center, lift.id(), true);

        stranger.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PROGRAMMED_TALISMAN.get()));
        use(stranger, center, true);
        helper.assertTrue(ProgramStorage.get(stranger.getMainHandItem()).isEmpty(), "nobody copies what they do not know");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PROGRAMMED_TALISMAN.get()));
        level.removeBlock(center.offset(0, 0, -3), false);
        use(player, center, true);
        helper.assertTrue(ProgramStorage.get(player.getMainHandItem()).isEmpty(), "nor one that lacks a pixel");
        level.removeBlock(center, false);
        anchor(level, center);
        ItemStack blank = player.getMainHandItem();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), STACK));
        CipherScribe.write(player, center, lift.id(), false);
        player.setItemInHand(InteractionHand.MAIN_HAND, blank);
        use(player, center, true);
        ItemStack talisman = player.getMainHandItem();
        helper.assertTrue(CipherTalisman.refusal(player, lift).isEmpty() && ProgramStorage.get(talisman).equals(Optional.of(CipherTalisman.graph(lift))), "its owner copies it: " + CipherTalisman.refusal(player, lift));

        player.setDeltaMovement(Vec3.ZERO);
        player.getAbilities().instabuild = true;
        ProgramExecutionResult cast = ProgrammedTalismanItem.cast(talisman, player);
        helper.assertTrue(cast.success() && player.getDeltaMovement().y > 0.3D, "it lifts its caster: " + cast + player.getDeltaMovement());
        player.getAbilities().instabuild = false;
        finish(helper, center);
    }

    /** What needs a place stays there, and the desk asks the same as the server. */
    @GameTest(template = "empty", batch = BATCH + 12)
    public static void cipherThatNeedsAPlaceStaysOffTheTalisman(GameTestHelper helper) {
        BlockPos center = floor(helper);
        ServerPlayer player = player(helper, center);
        Cipher count = learned(player, "Contar", FORK, count());
        Cipher lift = learned(player, ARROW);
        Cipher counted = new Cipher("counted", "Medida", "Ada", Optional.empty(), List.of(), push(new Answer.Symbol(Sign.CIPHER, 0, CipherText.of(count))));
        Cipher toward = new Cipher("toward", "Rumo", "Ada", Optional.empty(), List.of(), new ChalkFunction(List.of(new Phrase(Kind.PUSH, Spot.CENTER,
                List.of(new Answer.Symbol(Sign.SELF, 0), new Answer.Symbol(Sign.TOWARD, 0, "casa"), new Answer.Symbol(Sign.IMPULSE, 4)), null)), List.of(), 0.0D, 0.0D, Optional.empty()));
        for (Cipher one : List.of(count, counted, toward)) {
            helper.assertTrue(CipherTalisman.refusal(player, one).isPresent(), one.name() + " needs a place");
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PROGRAMMED_TALISMAN.get()));
        RuneProgrammerMenu menu = new RuneProgrammerMenu(1, player.getInventory(), InteractionHand.MAIN_HAND);
        player.containerMenu = menu;
        helper.assertTrue(!menu.inscribeCipher(player, count.id()) && !menu.inscribeCipher(player, "nobody") && ProgramStorage.get(player.getMainHandItem()).isEmpty(), "the desk refuses it");
        helper.assertTrue(menu.inscribeCipher(player, lift.id()) && ProgramStorage.get(player.getMainHandItem()).equals(Optional.of(CipherTalisman.graph(lift))), "and takes one that needs none");
        finish(helper, center);
    }

    /** What the sheet is for: one player uses a Cipher that another one made. */
    @GameTest(template = "empty", batch = BATCH + 13)
    public static void cipherGoesFromOnePlayerToAnother(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ServerPlayer maker = player(helper, center);
        ServerPlayer reader = player(helper, center);
        Cipher lift = learned(maker, ARROW);
        CipherScribe.write(maker, center, lift.id(), true);
        ItemEntity offering = drop(level, center);
        int shards = CirclePayment.amethyst(CirclePayment.price(anchor.circle()));
        Vec3 lifted = enacted(helper, anchor, maker, offering, shards);

        // Seeing it teaches nothing, and nobody writes or copies what they do not know.
        reader.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RITUAL_SHEET.get(), 2));
        use(reader, center, false);
        CipherSheets.write(reader, InteractionHand.MAIN_HAND, lift.id());
        helper.assertTrue(CipherScribe.book(reader).ciphers().isEmpty() && sheets(reader).isEmpty() && reader.getMainHandItem().getCount() == 2, "a stranger copies nothing: " + reader.getInventory().items);

        maker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RITUAL_SHEET.get(), 3));
        CipherSheets.write(maker, InteractionHand.MAIN_HAND, "nobody");
        CipherSheets.write(maker, InteractionHand.OFF_HAND, lift.id());
        helper.assertTrue(sheets(maker).isEmpty() && maker.getMainHandItem().getCount() == 3, "only a blank sheet in that hand takes one that the player knows");
        CipherSheets.write(maker, InteractionHand.MAIN_HAND, lift.id());
        use(maker, center, false);
        helper.assertTrue(sheets(maker).size() == 1 && sheets(maker).getFirst().getCount() == 2,
                "the window and the Anchor give the same copy: " + maker.getInventory().items);
        helper.assertTrue(maker.getMainHandItem().getCount() == 1 && CipherScribe.book(maker).byId(lift.id()).isPresent(), "each takes one sheet, and its writer still knows it");

        ItemStack copy = sheets(maker).getFirst().copyWithCount(2);
        ItemStack saved = ItemStack.parse(level.registryAccess(), copy.save(level.registryAccess())).orElseThrow();
        helper.assertTrue(ItemStack.isSameItemSameComponents(copy, saved), "a sheet is saved with its Cipher");
        reader.setItemInHand(InteractionHand.MAIN_HAND, saved);
        // On a block that has no use for it, as in the air.
        use(reader, center.offset(3, -1, 3), false);
        helper.assertTrue(CipherScribe.book(reader).ciphers().isEmpty() && level.isEmptyBlock(center.offset(3, 0, 3)), "it does not stick to a block");
        reader.gameMode.useItem(reader, level, reader.getMainHandItem(), InteractionHand.MAIN_HAND);
        Cipher learned = CipherScribe.book(reader).byId(lift.id()).orElse(null);
        helper.assertTrue(lift.equals(learned) && learned.author().equals(maker.getGameProfile().getName()) && reader.getMainHandItem().getCount() == 1, "whoever reads it knows it, and who made it: " + learned);
        reader.gameMode.useItem(reader, level, reader.getMainHandItem(), InteractionHand.MAIN_HAND);
        helper.assertTrue(reader.getMainHandItem().getCount() == 1 && CipherScribe.book(reader).ciphers().size() == 1, "reading it again spends nothing");

        maker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), STACK));
        use(maker, center, true);
        reader.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), STACK));
        CipherScribe.write(reader, center, lift.id(), true);
        helper.assertTrue(anchor.hasCipher() && !anchor.hides(reader) && enacted(helper, anchor, reader, offering, shards).distanceTo(lifted) < 0.0001D, "it lifts the other player as much, for the same price");
        finish(helper, center, offering);
    }

    /** Whoever sneaks folds a Cipher instead of copying it. The sheet shows it, casts it and teaches nothing. */
    @GameTest(template = "empty", batch = BATCH + 17)
    public static void cipherIsFoldedByWhoeverSneaks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ServerPlayer maker = player(helper, center);
        Cipher lift = learned(maker, ARROW);
        CipherScribe.write(maker, center, lift.id(), true);
        ItemEntity offering = drop(level, center);
        maker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RITUAL_SHEET.get(), 2));
        use(maker, center, true);
        ItemStack folded = maker.getInventory().items.stream().filter(FoldedMagic::isOn).findFirst().orElse(ItemStack.EMPTY);
        Cipher kept = FoldedMagic.on(folded).flatMap(FoldedMagic::cipher).orElse(null);
        helper.assertTrue(kept != null && kept.name().equals(lift.name()) && kept.drawn().equals(lift.drawn()) && sheets(maker).isEmpty(), "it carries the Cipher: " + maker.getInventory().items);
        helper.assertTrue(offering.getItem().getCount() < 64 && maker.getMainHandItem().getCount() == 1, "it was paid there");

        ServerPlayer stranger = player(helper, center);
        stranger.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RITUAL_SHEET.get()));
        use(stranger, center, true);
        helper.assertTrue(stranger.getInventory().items.stream().noneMatch(FoldedMagic::isOn), "nobody folds what they do not know");
        stranger.setItemInHand(InteractionHand.MAIN_HAND, folded.copyWithCount(1));
        use(stranger, center, false);
        helper.assertTrue(FoldedMagic.isOn(stranger.getMainHandItem()), "at an Anchor it is not cast");
        stranger.gameMode.useItem(stranger, level, stranger.getMainHandItem(), InteractionHand.MAIN_HAND);
        helper.assertTrue(stranger.getDeltaMovement().y > 0.1D && stranger.getMainHandItem().isEmpty() && CipherScribe.book(stranger).ciphers().isEmpty(), "it lifts whoever casts it, who learns nothing");

        // A count speaks of its place, and an Anchor without a drawing of nothing.
        RuneAnchorBlockEntity other = anchor(level, center.above(2));
        for (String why : List.of("empty", "tells")) {
            ProgramExecutionResult no = Folding.fold(maker, maker.getMainHandItem(), other);
            helper.assertTrue(no.messageKey().equals("fold.mathmod." + why) && maker.getMainHandItem().getCount() == 1, why + ": " + no);
            other.setDrawing(count().drawing());
        }
        finish(helper, center, offering);
    }

    /** When it cannot be learned, the game says why and the sheet stays. */
    @GameTest(template = "empty", batch = BATCH + 14)
    public static void cipherOnASheetStaysWhenItClashes(GameTestHelper helper) {
        BlockPos center = floor(helper);
        ServerPlayer maker = player(helper, center);
        Cipher lift = learned(maker, ARROW);
        ItemStack sheet = CipherSheets.sheet(lift, false).orElseThrow();
        List<Cipher> others = List.of(new Cipher("name", "erguer", "", Optional.of(FORK), List.of(), count()), new Cipher("drawing", "Outra", "", Optional.of(ARROW.with(3, 3, true)), List.of(), count()));
        for (Cipher other : others) {
            ServerPlayer reader = player(helper, center);
            reader.setData(ModAttachments.CIPHERS, CipherBook.NONE.with(other));
            reads(reader, sheet);
            helper.assertTrue(reader.getMainHandItem().getCount() == 1 && CipherScribe.book(reader).ciphers().equals(List.of(other)), "it clashes with " + other.name());
        }
        ServerPlayer same = player(helper, center);
        Cipher own = new Cipher("own", "Minha", "", lift.drawn(), List.of(), lift.function());
        same.setData(ModAttachments.CIPHERS, CipherBook.NONE.with(own));
        reads(same, sheet);
        helper.assertTrue(same.getMainHandItem().getCount() == 1 && CipherScribe.book(same).ciphers().equals(List.of(own)), "the same drawing and the same magic is known already");

        CipherLimits before = CipherLimits.current();
        ServerPlayer full = player(helper, center);
        try {
            CipherLimits.publish(new CipherLimits(before.fewestPixels(), before.leastDifference(), 1, before.chalkPerPixel(), before.chalkSmall(), before.mostGaps(), before.chalkFill()));
            full.setData(ModAttachments.CIPHERS, CipherBook.NONE.with(new Cipher("one", "Uma", "", Optional.of(FORK), List.of(), count())));
            reads(full, sheet);
            helper.assertTrue(full.getMainHandItem().getCount() == 1 && CipherScribe.book(full).ciphers().size() == 1, "there is no room");
        } finally {
            CipherLimits.publish(before);
        }
        reads(full, sheet);
        helper.assertTrue(full.getMainHandItem().isEmpty() && CipherScribe.book(full).ciphers().size() == 2, "with room it is learned");

        SheetCipher written = CipherSheets.on(sheet).orElseThrow();
        ItemStack later = sheet.copy();
        later.set(ModDataComponents.SHEET_CIPHER.get(), new SheetCipher(written.text().replace("\"circle\"", "\"itself\""), false));
        ServerPlayer reader = player(helper, center);
        reads(reader, later);
        helper.assertTrue(reader.getMainHandItem().getCount() == 1 && CipherScribe.book(reader).ciphers().isEmpty(), "one of a later version stays as it is");
        finish(helper, center);
    }

    /** What is inside goes along, and a point is only its name. */
    @GameTest(template = "empty", batch = BATCH + 15)
    public static void cipherOnASheetBringsTheOneInsideOfIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ServerPlayer maker = player(helper, center);
        ServerPlayer reader = player(helper, center);
        Cipher count = learned(maker, "Contar", FORK, count());
        Cipher whole = learned(maker, "Conforme", null, push(new Answer.Symbol(Sign.CIPHER, 0, CipherText.of(count))));
        reads(reader, CipherSheets.sheet(whole, false).orElseThrow());
        helper.assertTrue(CipherScribe.book(reader).ciphers().equals(List.of(whole)), "it does not teach the one inside by itself: " + CipherScribe.book(reader).ciphers());
        reader.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), STACK));
        CipherScribe.write(reader, center, count.id(), false);
        helper.assertTrue(!anchor.hasCipher(), "so that one cannot be written");
        CipherScribe.write(reader, center, whole.id(), true);
        helper.assertTrue(anchor.circle().found() && !anchor.hides(reader), "and the whole circle can: " + anchor.drawing());
        ServerPlayer stranger = player(helper, center);
        helper.assertTrue(anchor.hides(stranger), "for a stranger it is still a secret");
        finish(helper, center);
    }

    /** A ritual that works teaches the Cipher of its ruin once, also to whoever had its epiphany before. */
    @GameTest(template = "empty", batch = BATCH + 16)
    public static void cipherOfARitualIsTaughtOnce(GameTestHelper helper) {
        BlockPos center = floor(helper);
        ServerPlayer player = player(helper, center);
        KnowledgeService.replace(player, KnowledgeService.get(player).grant(KnowledgeKind.EPIPHANY, RitualEpiphany.id(Ritual.LATHE)));
        RitualEpiphany.reach(player, center, Ritual.LATHE);
        List<Cipher> known = CipherScribe.book(player).ciphers();
        helper.assertTrue(known.size() == 1 && known.getFirst().id().equals("mathmod:rampart") && known.getFirst().name().equals("Rampart"), "it is in the book, in the language of the player: " + known);
        CipherScribe.forget(player, "mathmod:rampart");
        RitualEpiphany.reach(player, center, Ritual.LATHE);
        helper.assertTrue(CipherScribe.book(player).ciphers().isEmpty() && sheets(player).isEmpty(), "only once");

        Cipher taken = new Cipher("taken", "Rampart", "", Optional.of(FORK), List.of(), count());
        ServerPlayer other = player(helper, center);
        other.setData(ModAttachments.CIPHERS, CipherBook.NONE.with(taken));
        RitualEpiphany.reach(other, center, Ritual.LATHE);
        helper.assertTrue(CipherScribe.book(other).ciphers().equals(List.of(taken)) && sheets(other).size() == 1, "without room it comes on a sheet: " + other.getInventory().items);
        CipherScribe.forget(other, taken.id());
        reads(other, sheets(other).getFirst().split(1));
        helper.assertTrue(CipherScribe.book(other).byId("mathmod:rampart").isPresent() && other.getMainHandItem().isEmpty(), "and is read later");
        helper.assertTrue(WorldCiphers.byId("mathmod:rampart").orElseThrow().told(known.getFirst(), "pt_br").name().equals("Baluarte"), "each language has its name");
        finish(helper, center);
    }

    private static void reads(ServerPlayer player, ItemStack sheet) {
        player.setItemInHand(InteractionHand.MAIN_HAND, sheet.copy());
        player.gameMode.useItem(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
    }

    /** The sheets with a Cipher that a player has. */
    private static List<ItemStack> sheets(ServerPlayer player) {
        return player.getInventory().items.stream().filter(stack -> CipherSheets.on(stack).isPresent()).toList();
    }

    private static ItemEntity moved(ItemEntity offering, RuneAnchorBlockEntity to) {
        BlockPos pos = to.getBlockPos();
        offering.setPos(pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D);
        return offering;
    }

    private static Pig pig(ServerLevel level, BlockPos pos) {
        Pig pig = EntityType.PIG.create(level);
        pig.setNoAi(true);
        pig.setNoGravity(true);
        pig.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        level.addFreshEntity(pig);
        return pig;
    }

    private static ChalkFunction push(Answer much) {
        return new ChalkFunction(List.of(new Phrase(Kind.PUSH, Spot.CENTER, List.of(new Answer.Symbol(Sign.SELF, 0), new Answer.Symbol(Sign.UP, 0), much), null)), List.of(), 0.0D, 0.0D, Optional.empty());
    }

    private static ChalkFunction count() {
        return new ChalkFunction(List.of(new Phrase(Kind.MEASURE, Spot.CENTER, List.of(new Answer.Symbol(Sign.CREATURES, 0), new Answer.Symbol(Sign.COUNT, 0), new Answer.Usual(), new Answer.Usual(), new Answer.Usual()), Sign.SIGNAL)),
                List.of(), 6.0D, 0.0D, Optional.empty());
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
        return learned(player, "Erguer", pixels, lift());
    }

    private static Cipher learned(ServerPlayer player, String name, CipherPixels pixels, ChalkFunction function) {
        Cipher cipher = new Cipher(name + "_" + player.getId(), name, player.getGameProfile().getName(), Optional.ofNullable(pixels), List.of(), function);
        CipherBook book = CipherScribe.book(player);
        if (book.problem("", cipher.name(), cipher.drawn(), CipherLimits.current()).isPresent()) {
            throw new IllegalStateException("the Cipher of the test is refused");
        }
        player.setData(ModAttachments.CIPHERS, book.with(cipher));
        return cipher;
    }

    private static int chalk(ServerPlayer player) {
        return ChalkPurse.count(player, ModItems.CHALK.get());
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
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), STACK));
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
