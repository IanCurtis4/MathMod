package com.mathmod.ritual;

import java.util.Optional;
import java.util.ArrayList;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.EntityType;
import com.mathmod.registry.ModAttachments;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.cipher.Gap;
import com.mathmod.cipher.CipherText;
import com.mathmod.cipher.CipherPixels;
import com.mathmod.cipher.CipherBook;
import com.mathmod.cipher.Cipher;
import com.google.gson.JsonObject;
import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.NetworkReading;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.errand.NetworkWords;
import com.mathmod.great.RollWords;
import com.mathmod.guide.Lessons;
import com.mathmod.item.ChalkItem;
import com.mathmod.item.Matters;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import com.mathmod.structure.StructureGameTests;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Clearable;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import com.mathmod.program.EachCast;
import com.mathmod.great.Roll;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** The two lists as the guide and the manual tell them, made on empty floor with one click after another. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ListStepsGameTests {
    private static final int HEIGHT = 200;
    /** South of the places of the other tests of the network. */
    private static final int SOUTH = 160 * 60;
    /** Longer than the pause that tells two presses of the button apart. */
    private static final int PRESS_TICKS = 7;
    /** Long enough for the network to count by itself. */
    private static final int COUNTED = 45;
    private static final int DUST = 15;
    private static final int CHUNKS = 3;

    private ListStepsGameTests() {
    }

    /** One player beside a lit Center without an outer circle, which reaches 32 blocks. */
    private static final class Place {
        private final ServerLevel level;
        private final BlockPos center;
        private final GameTestSequence steps;
        private ServerPlayer player;

        private Place(GameTestHelper helper, int number) {
            level = helper.getLevel();
            BlockPos origin = helper.absolutePos(BlockPos.ZERO).south(SOUTH + 160 * number);
            center = new BlockPos((origin.getX() & ~15) + 8, HEIGHT, (origin.getZ() & ~15) + 8);
            hold(true);
            steps = helper.startSequence()
                    .thenWaitUntil(() -> chunks().forEach(chunk -> helper.assertTrue(level.isPositionEntityTicking(chunk.getMiddleBlockPosition(HEIGHT)), "the chunks are still loading")))
                    .thenExecute(() -> {
                        BlockPos.betweenClosed(center.offset(10, -1, -32), center.offset(34, -1, 18)).forEach(pos -> level.setBlock(pos, Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS));
                        JsonObject manual = StructureGameTests.sample("rituals/network_center", "en_us", 0);
                        ChalkDrawing taught = Lessons.of("center").steps().getLast().after();
                        ChalkDrawing open = new ChalkDrawing(taught.strokes().stream().filter(Stroke.Line.class::isInstance).toList(), taught.marks());
                        RuneAnchorBlockEntity anchor = RitualGameTests.built(level, center, manual, open);
                        RitualGameTests.hold(level, center, Items.QUARTZ);
                        level.setBlockAndUpdate(center.below(), Blocks.BARREL.defaultBlockState());
                        ProgramExecutionResult lit = anchor.execute(level);
                        helper.assertTrue(lit.success(), "the Center must light: " + lit);
                        player = RitualGameTests.player(helper, center);
                        player.getInventory().setItem(9, new ItemStack(ModItems.CHALK.get(), 64));
                    });
        }

        private List<ChunkPos> chunks() {
            ChunkPos middle = new ChunkPos(center);
            return ChunkPos.rangeClosed(middle, CHUNKS).toList();
        }

        private void hold(boolean loaded) {
            chunks().forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, loaded));
        }

        private RuneAnchorBlockEntity anchor(BlockPos pos) {
            return (RuneAnchorBlockEntity) level.getBlockEntity(pos);
        }

        private Place then(Runnable next) {
            steps.thenExecuteAfter(PRESS_TICKS, next);
            return this;
        }

        private Place wait(Runnable next) {
            steps.thenExecuteAfter(COUNTED, next);
            return this;
        }

        private Place places(BlockPos pos) {
            return then(() -> level.setBlockAndUpdate(pos, ModBlocks.RUNE_ANCHOR.get().defaultBlockState()));
        }

        private void click(BlockPos anchor, Item item, double x, double z) {
            ItemStack held = item == Items.AIR ? ItemStack.EMPTY : player.getMainHandItem().is(item) ? player.getMainHandItem() : new ItemStack(item, item == ModItems.CHALK.get() ? 16 : 1);
            player.setItemInHand(InteractionHand.MAIN_HAND, held);
            // Beside the place, as somebody who walks there.
            player.moveTo(anchor.getX() + 0.5D + x, anchor.getY(), anchor.getZ() + 1.5D + z);
            Vec3 point = new Vec3(anchor.getX() + 0.5D + x, anchor.getY(), anchor.getZ() + 0.5D + z);
            BlockPos clicked = x == 0.0D && z == 0.0D ? anchor : BlockPos.containing(point).below();
            player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(point, Direction.UP, clicked, false));
        }

        /** Clicks a little beside each spot, because a hand is never exact. */
        private Place uses(BlockPos anchor, Item item, double... spots) {
            for (int i = 0; i < spots.length; i += 2) {
                double x = spots[i];
                double z = spots[i + 1];
                then(() -> click(anchor, item, x == 0.0D && z == 0.0D ? x : x + 0.1D, x == 0.0D && z == 0.0D ? z : z - 0.1D));
            }
            return this;
        }

        private Place lifts() {
            return then(() -> player.gameMode.useItem(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND));
        }

        /** Chalk on a spot opens the palette, and what is chosen there comes back like this. */
        private Place signs(BlockPos anchor, double x, double z, Sign sign, int dots, Supplier<String> matter) {
            return then(() -> {
                int before = anchor(anchor).drawing().marks().size();
                click(anchor, ModItems.CHALK.get(), x, z);
                Spot spot = new Spot(x, z);
                if (anchor(anchor).drawing().markSpots().stream().noneMatch(spot::same)) {
                    throw new IllegalStateException("there is no spot for " + sign + " at " + spot + ": " + anchor(anchor).drawing().markSpots());
                }
                ChalkItem.drawSign(player, anchor, spot, sign, dots, matter.get());
                if (anchor(anchor).drawing().marks().size() != before + 1) {
                    throw new IllegalStateException(sign + " was not drawn at " + spot);
                }
            });
        }

        private Place signs(BlockPos anchor, double x, double z, Sign sign, int dots) {
            return signs(anchor, x, z, sign, dots, () -> "");
        }

        private Place dust(BlockPos anchor) {
            return then(() -> IntStream.rangeClosed(1, DUST).forEach(i -> level.setBlockAndUpdate(anchor.south(i), Blocks.REDSTONE_WIRE.defaultBlockState())));
        }

        private int bright(BlockPos anchor) {
            return (int) IntStream.rangeClosed(1, DUST).mapToObj(i -> level.getBlockState(anchor.south(i)))
                    .filter(state -> state.is(Blocks.REDSTONE_WIRE) && state.getValue(RedStoneWireBlock.POWER) > 0).count();
        }

        private void finish() {
            then(() -> {
                BlockPos.betweenClosed(center.offset(-7, -4, -32), center.offset(34, 6, 18)).forEach(pos -> {
                    BlockState state = level.getBlockState(pos);
                    if (!state.isAir()) {
                        Clearable.tryClear(level.getBlockEntity(pos));
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    }
                });
                level.removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
                hold(false);
            });
            steps.thenSucceed();
        }
    }

    /** What the hand made is what the lesson shows, whatever the order. */
    private static boolean same(ChalkDrawing made, String lesson) {
        ChalkDrawing taught = Lessons.of(lesson).steps().getLast().after();
        ChalkDrawing left = made.withoutGuides();
        return left.strokes().size() == taught.strokes().size() && left.strokes().stream().allMatch(stroke -> taught.strokes().stream().anyMatch(other -> alike(stroke, other)))
                && left.marks().size() == taught.marks().size() && left.marks().stream().allMatch(mark -> taught.marks().stream().anyMatch(other -> alike(mark, other)));
    }

    private static boolean alike(Mark mark, Mark other) {
        return mark.spot().same(other.spot()) && mark.sign() == other.sign() && mark.dots() == other.dots() && mark.matter().equals(other.matter());
    }

    private static boolean alike(Stroke stroke, Stroke other) {
        return stroke instanceof Stroke.Line line && other instanceof Stroke.Line another ? line.from().same(another.from()) && line.to().same(another.to())
                : stroke instanceof Stroke.Circle circle && other instanceof Stroke.Circle round && circle.center().same(round.center()) && Math.abs(circle.radius() - round.radius()) < Spot.SAME;
    }

    private static boolean says(List<Component> lines, String key) {
        return lines.stream().anyMatch(line -> line.getContents() instanceof TranslatableContents words && words.getKey().equals(key));
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void theWrittenStepsMakeAListOfPeople(GameTestHelper helper) {
        Place place = new Place(helper, 0);
        BlockPos roll = place.center.east(26);
        BlockPos list = place.center.east(16);
        Item compass = ModItems.DRAWING_COMPASS.get();
        Item square = ModItems.SET_SQUARE.get();
        place.places(roll).uses(roll, compass, 0, 0, 3, 0).signs(roll, 0, 0, Sign.ROLL, 0)
                .then(() -> helper.assertTrue(place.anchor(roll).isRoll(), "it must be a Roll: " + place.anchor(roll).drawing()))
                .places(list).uses(list, ModItems.RULER.get(), 0, 0, 0, -6).lifts()
                .signs(list, 0, -6, Sign.ROLL, 0)
                .then(() -> helper.assertTrue(problem(place, list) == NetworkReading.Problem.NO_LIST_RESULT, "it asks for the symbol on the Anchor: " + place.anchor(list).network()))
                .signs(list, 0, 0, Sign.SIGNAL, 0)
                .then(() -> helper.assertTrue(problem(place, list) == NetworkReading.Problem.NOT_ROLLED, "it asks for the circle: " + place.anchor(list).network()))
                .uses(list, square, 0, -4, 0, -3, 1, -3, 2, 0)
                .uses(list, compass, 2, -3, 0, -3)
                .signs(list, 2, -3, Sign.LEAST, 0).signs(list, 2, -5, Sign.COIL, 0).signs(list, 4, -3, Sign.GAP, 0)
                .then(() -> helper.assertTrue(same(place.anchor(list).drawing(), "people"), "the steps make the drawing of the lesson: " + place.anchor(list).drawing()))
                .dust(list)
                .wait(() -> helper.assertTrue(place.bright(list) == DUST && says(words(place, list), "errand.mathmod.list.nobody"), "nobody signed yet: " + place.bright(list) + words(place, list)))
                .uses(roll, Items.AIR, 0, 0)
                .then(() -> {
                    helper.assertTrue(place.anchor(roll).roll().has(place.player.getUUID()), "an empty hand signs");
                    helper.assertTrue(says(RollWords.describe(place.anchor(roll).roll(), place.player), RollWords.KEY + "use_hint"), "the Roll tells what it is for");
                })
                .wait(() -> helper.assertTrue(place.bright(list) == DUST && !says(words(place, list), "errand.mathmod.list.nobody"), "at full health all of it lights: " + place.bright(list)))
                .signs(list, 0, -2, Sign.MAYBE, 0)
                .then(() -> helper.assertTrue(problem(place, list) == null, "it still reads: " + place.anchor(list).network()))
                .then(() -> place.player.setHealth(10.0F))
                .wait(() -> helper.assertTrue(place.bright(list) == 8, "half of the health lights 8: " + place.bright(list)))
                .then(() -> place.player.moveTo(place.center.getX() + 90.5D, HEIGHT, place.center.getZ()))
                .wait(() -> helper.assertTrue(place.bright(list) == 0 && says(words(place, list), "errand.mathmod.list.maybe") && says(words(place, list), "errand.mathmod.state.nothing"),
                        "nobody is home, so it answers nothing: " + place.bright(list) + words(place, list)))
                .then(() -> {
                    place.player.moveTo(list.getX() + 0.5D, HEIGHT, list.getZ() + 1.5D);
                    ChalkItem.drawSign(place.player, list, new Spot(0.0D, -2.0D), Sign.MAYBE, 2, "");
                    place.player.moveTo(place.center.getX() + 90.5D, HEIGHT, place.center.getZ());
                })
                .then(() -> helper.assertTrue(same(place.anchor(list).drawing(), "maybe"), "this is the lesson of the empty house: " + place.anchor(list).drawing()))
                .wait(() -> helper.assertTrue(place.bright(list) == 4, "or as many as its dots: " + place.bright(list)))
                .finish();
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void theWrittenStepsFindTheOreThatIsMissingMost(GameTestHelper helper) {
        Place place = new Place(helper, 1);
        BlockPos list = place.center.offset(16, 0, -22);
        Item compass = ModItems.DRAWING_COMPASS.get();
        Item square = ModItems.SET_SQUARE.get();
        place.places(list).uses(list, ModItems.RULER.get(), 0, 0, 0, -7).lifts()
                .then(() -> place.player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.RAW_IRON)))
                .signs(list, 0, -7, Sign.MATTER, 0, () -> {
                    List<String> offered = Matters.of(place.player.getOffhandItem());
                    helper.assertTrue(offered.get(0).equals("minecraft:raw_iron") && offered.get(1).equals("#c:raw_materials"), "the group is the second icon: " + offered);
                    return offered.get(1);
                })
                .signs(list, 0, 0, Sign.SIGNAL, 0)
                .uses(list, square, 0, -4, 0, -5, 1, -5, 2, 0)
                .uses(list, compass, 2, -5, 0, -5)
                .signs(list, 2, -5, Sign.MISSING, 0).signs(list, 2, -7, Sign.AMOUNT, 8).signs(list, 4, -5, Sign.GAP, 0)
                .uses(list, square, 0, -4, 0, -3, -1, -3, -2, 0)
                .uses(list, compass, -2, -3, 0, -3)
                .signs(list, -2, -3, Sign.GREATEST, 0).signs(list, -2, -1, Sign.COIL, 0).signs(list, -4, -3, Sign.GAP, 0)
                .then(() -> helper.assertTrue(same(place.anchor(list).drawing(), "list"), "the steps make the drawing of the lesson: " + place.anchor(list).drawing()))
                .dust(list)
                .then(() -> store(place, 0, Items.RAW_IRON, 64))
                .then(() -> store(place, 1, Items.RAW_COPPER, 40))
                .wait(() -> helper.assertTrue(place.bright(list) == DUST, "there is no gold: " + place.bright(list)))
                .then(() -> store(place, 2, Items.RAW_GOLD, 48))
                .wait(() -> helper.assertTrue(place.bright(list) == 6, "copper lacks 3 of 8: " + place.bright(list)))
                .then(() -> store(place, 1, Items.RAW_COPPER, 64))
                .then(() -> store(place, 2, Items.RAW_GOLD, 64))
                .wait(() -> helper.assertTrue(place.bright(list) == 0, "a stack of each lacks nothing: " + place.bright(list)))
                .finish();
    }

    /** Each value of the list says how many times the Cipher counts who is near. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void aCipherCountsForEachOnAList(GameTestHelper helper) {
        Place place = new Place(helper, 2);
        BlockPos list = place.center.offset(16, 0, -10);
        Item compass = ModItems.DRAWING_COMPASS.get();
        Item square = ModItems.SET_SQUARE.get();
        ChalkFunction count = new ChalkFunction(List.of(new Phrase(Phrase.Kind.MEASURE, Spot.CENTER, List.of(new Phrase.Answer.Symbol(Sign.CREATURES, 0), new Phrase.Answer.Symbol(Sign.COUNT, 0),
                new Phrase.Answer.Usual(), new Phrase.Answer.Usual(), new Phrase.Answer.Usual()), Sign.SIGNAL)), List.of(), 6.0D, 0.0D, Optional.empty());
        List<Gap> times = Gap.of(count).stream().filter(gap -> gap.question() == Phrase.Question.TIMES).toList();
        Cipher open = new Cipher("open", "Contar", "Ada", CipherPixels.parse(Lessons.FORK).result(), times, count);
        Cipher closed = new Cipher("closed", "Outra", "Ada", CipherPixels.parse(Lessons.ARROW).result(), List.of(), count);
        List<Pig> pigs = new ArrayList<>();
        Spot middle = new Spot(2.0D, -5.0D);
        place.places(list).then(() -> place.player.setData(ModAttachments.CIPHERS, CipherBook.NONE.with(open).with(closed)))
                .uses(list, ModItems.RULER.get(), 0, 0, 0, -7).lifts()
                .signs(list, 0, -7, Sign.MATTER, 0, () -> "minecraft:raw_copper").signs(list, 0, 0, Sign.SIGNAL, 0)
                .uses(list, square, 0, -4, 0, -5, 1, -5, 2, 0).uses(list, compass, 2, -5, 0, -5)
                .then(() -> {
                    click(place, list, middle);
                    ChalkItem.drawCipher(place.player, list, middle, closed.id());
                    ChalkItem.drawCipher(place.player, list, middle, "nobody");
                    ChalkItem.drawSign(place.player, list, middle, Sign.CIPHER, 0, CipherText.open(open));
                    ChalkItem.drawCipher(place.player, list, Spot.CENTER, open.id());
                    helper.assertTrue(place.anchor(list).drawing().marks().size() == 2, "only a Cipher with one open number goes there, and only its owner puts it there");
                    ChalkItem.drawCipher(place.player, list, middle, open.id());
                    helper.assertTrue(place.anchor(list).drawing().marks().size() == 3, "it goes in the middle of the circle");
                    helper.assertTrue(problem(place, list) == NetworkReading.Problem.ONLY_GAP, "and asks for the gap: " + place.anchor(list).network());
                })
                .signs(list, 4, -5, Sign.GAP, 0)
                .uses(list, square, 0, -4, 0, -3, -1, -3, -2, 0).uses(list, compass, -2, -3, 0, -3)
                .signs(list, -2, -3, Sign.GREATEST, 0).signs(list, -2, -1, Sign.COIL, 0).signs(list, -4, -3, Sign.GAP, 0)
                .dust(list)
                .then(() -> {
                    helper.assertTrue(problem(place, list) == null && !place.anchor(list).hides(place.player), "the list can be read: " + place.anchor(list).network());
                    ServerPlayer stranger = RitualGameTests.player(helper, list);
                    helper.assertTrue(place.anchor(list).hides(stranger), "it stays a secret");
                    stranger.discard();
                    store(place, 0, Items.RAW_COPPER, 8);
                })
                .wait(() -> helper.assertTrue(place.bright(list) == 0, "nobody is near: " + place.bright(list)))
                .then(() -> {
                    pigs.add(pig(place.level, list.offset(3, 0, 2)));
                    pigs.add(pig(place.level, list.offset(-3, 0, 2)));
                })
                .wait(() -> helper.assertTrue(place.bright(list) == 4, "1 of 8, two times: " + place.bright(list)))
                .then(() -> store(place, 0, Items.RAW_COPPER, 16))
                .wait(() -> helper.assertTrue(place.bright(list) == 8, "2 of 8, two times: " + place.bright(list)))
                .then(() -> pigs.forEach(Pig::discard))
                .wait(() -> helper.assertTrue(place.bright(list) == 0, "they are gone: " + place.bright(list)))
                .finish();
    }

    /** Whoever lacks more gets more, whoever is well is left out, and one payment is for all or for none. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void aCipherHealsEachOnARoll(GameTestHelper helper) {
        Place place = new Place(helper, 3);
        BlockPos roll = place.center.east(26);
        BlockPos list = place.center.offset(16, 0, -10);
        Item compass = ModItems.DRAWING_COMPASS.get();
        Item square = ModItems.SET_SQUARE.get();
        Spot middle = new Spot(-2.0D, -3.0D);
        Cipher heals = CipherText.any(Lessons.of("act").steps().getLast().after().markAt(middle, Spot.SAME).orElseThrow().matter()).orElseThrow();
        List<ServerPlayer> others = new ArrayList<>();
        place.places(roll).uses(roll, compass, 0, 0, 3, 0).signs(roll, 0, 0, Sign.ROLL, 0)
                .places(list).then(() -> place.player.setData(ModAttachments.CIPHERS, CipherBook.NONE.with(heals)))
                .uses(list, ModItems.RULER.get(), 0, 0, 0, -7).lifts().signs(list, 0, -7, Sign.ROLL, 0).signs(list, 0, 0, Sign.SIGNAL, 0)
                .uses(list, square, 0, -4, 0, -5, 1, -5, 2, 0).uses(list, compass, 2, -5, 0, -5)
                .signs(list, 2, -5, Sign.MISSING, 0).signs(list, 2, -7, Sign.AMOUNT, 8).signs(list, 4, -5, Sign.GAP, 0)
                .uses(list, square, 0, -2, 0, -3, -1, -3, -2, 0).uses(list, compass, -2, -3, 0, -3)
                .then(() -> {
                    click(place, list, middle);
                    ChalkItem.drawCipher(place.player, list, middle, heals.id());
                    helper.assertTrue(problem(place, list) == NetworkReading.Problem.ONLY_GAP, "it asks for the gap: " + place.anchor(list).network());
                })
                .signs(list, -4, -3, Sign.GAP, 0).dust(list)
                .then(() -> {
                    helper.assertTrue(same(place.anchor(list).drawing(), "act"), "the steps make the drawing of the lesson: " + place.anchor(list).drawing());
                    for (int i = 0; i < 2; i++) {
                        ServerPlayer other = RitualGameTests.player(helper, list.offset(4 * i - 2, -1, 3));
                        others.add(other);
                    }
                })
                .wait(() -> {
                    ProgramExecutionResult nobody = place.anchor(list).execute(place.level, place.player);
                    helper.assertTrue(nobody.messageKey().equals("errand.mathmod.act.nobody"), "nobody signed yet: " + nobody);
                    place.anchor(roll).setRoll(new Roll(Stream.concat(Stream.of(place.player), others.stream())
                            .map(person -> new Roll.Signature(person.getUUID(), person.getScoreboardName())).toList()));
                    place.player.setHealth(5.0F);
                    others.getFirst().setHealth(15.0F);
                })
                .then(() -> {
                    ProgramExecutionResult poor = place.anchor(list).execute(place.level, place.player);
                    helper.assertTrue(!poor.success() && poor.messageKey().endsWith("missing_payment") && place.player.getHealth() == 5.0F, "nobody pays, so nobody is healed: " + poor);
                    helper.assertTrue(says(described(place, list), "errand.mathmod.act.price"), "it tells who and the price: " + described(place, list));
                    shards(place, list);
                })
                .then(() -> {
                    int before = lying(place, list);
                    ProgramExecutionResult done = place.anchor(list).execute(place.level, place.player);
                    helper.assertTrue(done.success() && place.anchor(list).changed() == 2, "two of three are hurt: " + done);
                    float much = place.player.getHealth() - 5.0F;
                    float little = others.getFirst().getHealth() - 15.0F;
                    helper.assertTrue(little > 0.0F && Math.abs(much - 3.0F * little) < 0.01F, "6 of 8 is three times 2 of 8: " + much + " " + little);
                    helper.assertTrue(lying(place, list) < before, "the place paid");
                })
                .wait(() -> {
                    helper.assertTrue(place.bright(list) == 4, "the list tells that it changed 2: " + place.bright(list));
                    place.player.setHealth(20.0F);
                    others.getFirst().setHealth(20.0F);
                    int before = lying(place, list);
                    ProgramExecutionResult well = place.anchor(list).execute(place.level, place.player);
                    helper.assertTrue(!well.success() && well.messageKey().equals("errand.mathmod.act.nobody_left") && lying(place, list) == before, "all are well: " + well);
                    place.player.setHealth(5.0F);
                })
                .then(() -> {
                    helper.assertTrue(place.anchor(list).rehearse(place.level, null).success() && place.player.getHealth() == 5.0F, "a rehearsal changes nothing");
                    boolean alone = place.anchor(list).trigger(place.level, null);
                    helper.assertTrue(alone && place.player.getHealth() > 5.0F, "they signed, so a trigger may do it: " + alone);
                    others.forEach(other -> place.level.removePlayerImmediately(other, Entity.RemovalReason.DISCARDED));
                    others.clear();
                })
                .finish();
    }

    /** Each one its own way, no more than 8 of them, and nobody who is no monster. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void aCipherPushesEachMonsterAway(GameTestHelper helper) {
        Place place = new Place(helper, 4);
        BlockPos list = place.center.offset(16, 0, -10);
        Spot middle = new Spot(-2.0D, -3.0D);
        ChalkFunction away = new ChalkFunction(List.of(new Phrase(Phrase.Kind.PUSH, Spot.CENTER, List.of(new Phrase.Answer.Symbol(Sign.SELF, 0), new Phrase.Answer.Symbol(Sign.AWAY, 0),
                new Phrase.Answer.Symbol(Sign.IMPULSE, 4)), null)), List.of(), 0.0D, 0.0D, Optional.empty());
        Cipher pushes = new Cipher("away", "Afastar", "Ada", CipherPixels.parse(Lessons.FORK).result(), List.of(), away);
        List<Zombie> zombies = new ArrayList<>();
        List<Pig> pigs = new ArrayList<>();
        place.places(list).then(() -> place.player.setData(ModAttachments.CIPHERS, CipherBook.NONE.with(pushes)))
                .uses(list, ModItems.RULER.get(), 0, 0, 0, -7).lifts().signs(list, 0, -7, Sign.FOES, 0).signs(list, 0, 0, Sign.SIGNAL, 0)
                .uses(list, ModItems.SET_SQUARE.get(), 0, -2, 0, -3, -1, -3, -2, 0).uses(list, ModItems.DRAWING_COMPASS.get(), -2, -3, 0, -3)
                .then(() -> {
                    click(place, list, middle);
                    ChalkItem.drawCipher(place.player, list, middle, pushes.id());
                    helper.assertTrue(problem(place, list) == null, "without a gap it is ready: " + place.anchor(list).network());
                    for (int i = 0; i < 10; i++) {
                        Zombie zombie = EntityType.ZOMBIE.create(place.level);
                        zombie.setNoAi(true);
                        zombie.setNoGravity(true);
                        double turn = Math.PI * 2.0D * i / 10.0D;
                        double far = 3.0D + i * 0.2D;
                        zombie.moveTo(list.getX() + 0.5D + Math.cos(turn) * far, list.getY(), list.getZ() + 0.5D + Math.sin(turn) * far);
                        place.level.addFreshEntity(zombie);
                        zombies.add(zombie);
                    }
                    // Not where it would lean on a zombie.
                    pigs.add(pig(place.level, list.offset(7, 0, 1)));
                    shards(place, list);
                })
                .wait(() -> {
                    boolean done = place.anchor(list).trigger(place.level, null);
                    helper.assertTrue(done && place.anchor(list).changed() == 8, "8 of 10: " + done);
                    for (int i = 0; i < 10; i++) {
                        Vec3 way = zombies.get(i).position().subtract(list.getBottomCenter()).multiply(1.0D, 0.0D, 1.0D).normalize();
                        Vec3 moves = zombies.get(i).getDeltaMovement().multiply(1.0D, 0.0D, 1.0D);
                        helper.assertTrue(i < 8 ? moves.length() > 0.1D && moves.normalize().dot(way) > 0.99D : moves.length() < 0.01D, "zombie " + i + " goes " + moves + " and out is " + way);
                    }
                    helper.assertTrue(pigs.getFirst().getDeltaMovement().horizontalDistance() < 0.01D, "a pig is no monster");
                    zombies.forEach(Zombie::discard);
                    pigs.forEach(Pig::discard);
                })
                .finish();
    }

    /** The symbol of a property stands on the line, and what comes after it sees only that. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void aListReadsAPropertyOfEach(GameTestHelper helper) {
        Place place = new Place(helper, 5);
        BlockPos list = place.center.offset(16, 0, -10);
        List<Zombie> zombies = new ArrayList<>();
        place.places(list).uses(list, ModItems.RULER.get(), 0, 0, 0, -7).lifts().signs(list, 0, -7, Sign.FOES, 0).signs(list, 0, 0, Sign.SIGNAL, 0)
                .uses(list, ModItems.SET_SQUARE.get(), 0, -2, 0, -3, -1, -3, -2, 0).uses(list, ModItems.DRAWING_COMPASS.get(), -2, -3, 0, -3)
                .signs(list, -2, -3, Sign.GREATEST, 0).signs(list, -2, -1, Sign.COIL, 0).signs(list, -4, -3, Sign.GAP, 0)
                .then(() -> {
                    ChalkItem.drawSign(place.player, list, new Spot(0.0D, -5.0D), Sign.PROPERTY, 0, "mathmod:nothing_like_it");
                    helper.assertTrue(place.anchor(list).drawing().markAt(new Spot(0.0D, -5.0D), Spot.SAME).isEmpty(), "what no file tells about is not drawn");
                })
                .signs(list, 0, -5, Sign.PROPERTY, 0, () -> "mathmod:fire").dust(list)
                .then(() -> {
                    helper.assertTrue(problem(place, list) == null, "it can be read: " + place.anchor(list).network());
                    for (int i = 0; i < 3; i++) {
                        // The sun does not burn this one.
                        Zombie zombie = EntityType.HUSK.create(place.level);
                        zombie.setNoAi(true);
                        zombie.setNoGravity(true);
                        zombie.moveTo(list.getX() + 3.5D + i, list.getY(), list.getZ() + 3.5D);
                        place.level.addFreshEntity(zombie);
                        zombies.add(zombie);
                    }
                })
                .wait(() -> {
                    helper.assertTrue(place.bright(list) == 0, "no one burns: " + place.bright(list));
                    helper.assertTrue(says(words(place, list), "errand.mathmod.list.reads"), "it says what it reads: " + words(place, list));
                    // Longer than the most, so it still reads as all of it when the network looks.
                    zombies.get(1).setRemainingFireTicks(2000);
                })
                .wait(() -> {
                    helper.assertTrue(place.bright(list) == 15, "one of them burns as long as fire gets: " + place.bright(list));
                    zombies.forEach(Zombie::discard);
                })
                .finish();
    }

    private static List<Component> described(Place place, BlockPos pos) {
        return EachCast.of(place.level, pos, place.anchor(pos).acting().orElseThrow(), NetworkCenters.of(place.level, pos).orElseThrow().lists().orElseThrow(), place.player).describe();
    }

    private static void shards(Place place, BlockPos list) {
        ItemEntity shards = new ItemEntity(place.level, list.getX() + 1.5D, list.getY(), list.getZ() + 0.5D, new ItemStack(Items.AMETHYST_SHARD, 64), 0.0D, 0.0D, 0.0D);
        shards.setNeverPickUp();
        place.level.addFreshEntity(shards);
    }

    private static int lying(Place place, BlockPos list) {
        return place.level.getEntitiesOfClass(ItemEntity.class, new AABB(list).inflate(6.0D)).stream().mapToInt(item -> item.getItem().getCount()).sum();
    }

    private static void click(Place place, BlockPos anchor, Spot spot) {
        place.click(anchor, ModItems.CHALK.get(), spot.x(), spot.z());
    }

    private static Pig pig(ServerLevel level, BlockPos pos) {
        Pig pig = EntityType.PIG.create(level);
        pig.setNoAi(true);
        pig.setNoGravity(true);
        pig.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        level.addFreshEntity(pig);
        return pig;
    }

    private static NetworkReading.Problem problem(Place place, BlockPos pos) {
        NetworkReading.Trouble trouble = place.anchor(pos).network().trouble();
        return trouble == null ? null : trouble.problem();
    }

    private static List<Component> words(Place place, BlockPos pos) {
        return NetworkWords.describe(place.level, pos, place.anchor(pos).network());
    }

    private static void store(Place place, int slot, Item item, int count) {
        ((Container) place.level.getBlockEntity(place.center.below())).setItem(slot, new ItemStack(item, count));
    }
}
