package com.mathmod.ritual;

import java.util.stream.Stream;
import com.mathmod.block.RuneAnchorBlock;
import com.mathmod.block.ChalkGlyphBlock;
import com.mathmod.path.PathKind;
import com.google.gson.JsonObject;
import com.mathmod.MathMod;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.NetworkReading;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.errand.ErrandReport.State;
import com.mathmod.errand.LooseItems;
import com.mathmod.errand.NetworkWords;
import com.mathmod.figure.ChalkWave;
import com.mathmod.guide.Lessons;
import com.mathmod.item.ChalkItem;
import com.mathmod.item.LearnedShapes;
import com.mathmod.item.RitualSheetItem;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.registry.ModAttachments;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import com.mathmod.structure.StructureGameTests;
import com.mathmod.tables.Ranges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Clearable;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** What a network feels, and what it picks up from the floor. The lessons are made with one click after another, as they are written. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SenseGameTests {
    private static final int HEIGHT = 200;
    /** South of the places of the other tests. */
    private static final int SOUTH = 160 * 110;
    private static final int PRESS_TICKS = 7;
    private static final int CHUNKS = 2;
    private static final int SIDE = 24;
    private static final int RESTED = LooseItems.REST_TICKS + 5;
    private static final long NOON = 6000L;
    private static final long MIDNIGHT = 18000L;

    private SenseGameTests() {
    }

    /** A lit Center with a barrel under it and Remainder to pay, on a floor of its own. */
    private static final class Place {
        private final GameTestHelper helper;
        private final ServerLevel level;
        private final BlockPos center;
        private final GameTestSequence steps;
        private final List<ServerPlayer> people = new ArrayList<>();
        private ServerPlayer player;

        private Place(GameTestHelper helper, int number) {
            this.helper = helper;
            level = helper.getLevel();
            BlockPos origin = helper.absolutePos(BlockPos.ZERO);
            center = new BlockPos((origin.getX() & ~15) + 8, HEIGHT, ((origin.getZ() + SOUTH + 160 * number) & ~15) + 8);
            hold(true);
            steps = helper.startSequence()
                    .thenWaitUntil(() -> chunks().forEach(chunk -> helper.assertTrue(level.isPositionEntityTicking(chunk.getMiddleBlockPosition(HEIGHT)), "the chunks are still loading")))
                    .thenExecute(() -> {
                        BlockPos.betweenClosed(center.offset(6, -1, -SIDE), center.offset(SIDE, -1, SIDE)).forEach(pos -> level.setBlock(pos, Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS));
                        JsonObject manual = StructureGameTests.sample("rituals/network_center", "en_us", 0);
                        ChalkDrawing taught = Lessons.of("center").steps().getLast().after();
                        ChalkDrawing open = new ChalkDrawing(taught.strokes().stream().filter(Stroke.Line.class::isInstance).toList(), taught.marks());
                        RuneAnchorBlockEntity anchor = RitualGameTests.built(level, center, manual, open);
                        RitualGameTests.hold(level, center, Items.QUARTZ);
                        level.setBlockAndUpdate(center.below(), Blocks.BARREL.defaultBlockState());
                        level.setBlockAndUpdate(center.below(2), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
                        cistern().add(1);
                        ProgramExecutionResult lit = anchor.execute(level);
                        check(lit.success(), "the Center must light: " + lit);
                        player = person();
                        player.getInventory().setItem(9, new ItemStack(ModItems.CHALK.get(), 64));
                        LearnedShapes.learn(player, new Shape(3, 1));
                        LearnedShapes.learn(player, new Shape(5, 1));
                    });
        }

        private ServerPlayer person() {
            ServerPlayer next = RitualGameTests.player(helper, center);
            next.setUUID(UUID.randomUUID());
            people.add(next);
            return next;
        }

        private RemainderCisternBlockEntity cistern() {
            return (RemainderCisternBlockEntity) level.getBlockEntity(center.below(2));
        }

        private List<ChunkPos> chunks() {
            return ChunkPos.rangeClosed(new ChunkPos(center), CHUNKS).toList();
        }

        private void hold(boolean loaded) {
            chunks().forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, loaded));
        }

        private void check(boolean right, String why) {
            helper.assertTrue(right, why);
        }

        private Place then(int ticks, Runnable next) {
            steps.thenExecuteAfter(ticks, next);
            return this;
        }

        private Place then(Runnable next) {
            return then(PRESS_TICKS, next);
        }

        private RuneAnchorBlockEntity anchor(BlockPos pos) {
            return (RuneAnchorBlockEntity) level.getBlockEntity(pos);
        }

        private RuneAnchorBlockEntity drawn(BlockPos pos, ChalkDrawing drawing) {
            level.setBlockAndUpdate(pos, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            anchor(pos).setDrawing(drawing);
            return anchor(pos);
        }

        /** Beats of the Center at once, with a look around first. */
        private void beat() {
            NetworkCenters.changed(level, center);
            RuneAnchorBlockEntity middle = anchor(center);
            for (int i = 0; i < 2; i++) {
                middle.center().beat(level, center, middle.network());
            }
        }

        private State state(BlockPos pos) {
            return NetworkWords.report(level, pos, 0, anchor(pos).network().errands().getFirst()).state();
        }

        private void click(BlockPos anchor, Item item, double x, double z) {
            ItemStack held = item == Items.AIR ? ItemStack.EMPTY : player.getMainHandItem().is(item) ? player.getMainHandItem() : new ItemStack(item, item == ModItems.CHALK.get() ? 32 : 1);
            player.setItemInHand(InteractionHand.MAIN_HAND, held);
            player.moveTo(anchor.getX() + 0.5D + x, anchor.getY(), anchor.getZ() + 1.5D + z);
            Vec3 point = new Vec3(anchor.getX() + 0.5D + x, anchor.getY(), anchor.getZ() + 0.5D + z);
            BlockPos clicked = x == 0.0D && z == 0.0D ? anchor : BlockPos.containing(point).below();
            player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(point, Direction.UP, clicked, false));
        }

        private Place puts(BlockPos anchor) {
            return then(() -> level.setBlockAndUpdate(anchor, ModBlocks.RUNE_ANCHOR.get().defaultBlockState()));
        }

        /** A new compass, turned in the air until it has the figure, and then two clicks, never exact. */
        private Place compass(BlockPos anchor, int turns, double x, double z, double toX, double toZ) {
            then(() -> player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DRAWING_COMPASS.get())));
            for (int i = 0; i < turns; i++) {
                then(() -> player.gameMode.useItem(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND));
            }
            boolean middle = x == 0.0D && z == 0.0D;
            return then(() -> click(anchor, ModItems.DRAWING_COMPASS.get(), middle ? x : x + 0.1D, middle ? z : z - 0.1D))
                    .then(() -> click(anchor, ModItems.DRAWING_COMPASS.get(), toX + 0.1D, toZ + 0.1D));
        }

        /** Chalk on a spot opens the palette, and what is chosen there comes back like this. */
        private Place signs(BlockPos anchor, Spot spot, Sign sign) {
            return then(() -> {
                check(anchor(anchor).drawing().markSpots().stream().anyMatch(spot::same), "there is a spot for " + sign + ": " + anchor(anchor).drawing().markSpots());
                click(anchor, ModItems.CHALK.get(), spot.x(), spot.z());
                ChalkItem.drawSign(player, anchor, spot, sign, 0, "");
                check(anchor(anchor).drawing().marks().contains(new Mark(spot, sign, 0)), sign + " is drawn: " + anchor(anchor).drawing());
            });
        }

        /** As somebody drops it, but lying still on the place. */
        private ItemEntity throwsAt(ServerPlayer who, BlockPos anchor, Item item, int count, double x, double z) {
            ItemEntity entity = who == null ? new ItemEntity(level, 0.0D, 0.0D, 0.0D, new ItemStack(item, count)) : who.drop(new ItemStack(item, count), false, true);
            entity.setPos(anchor.getX() + 0.5D + x, anchor.getY(), anchor.getZ() + 0.5D + z);
            entity.setDeltaMovement(Vec3.ZERO);
            if (who == null) {
                level.addFreshEntity(entity);
            }
            return entity;
        }

        private int stored(Item item) {
            return ((Container) level.getBlockEntity(center.below())).countItem(item);
        }

        private int lies(Item item) {
            return level.getEntitiesOfClass(ItemEntity.class, new AABB(center).inflate(SIDE + 8.0D), entity -> entity.getItem().is(item)).stream().mapToInt(entity -> entity.getItem().getCount()).sum();
        }

        private void at(long time, Runnable next) {
            long before = level.getDayTime();
            level.setDayTime(time);
            level.updateSkyBrightness();
            try {
                next.run();
            } finally {
                level.setDayTime(before);
                level.updateSkyBrightness();
            }
        }

        private void finish() {
            then(() -> {
                BlockPos.betweenClosed(center.offset(-7, -4, -SIDE), center.offset(SIDE, 6, SIDE)).forEach(pos -> {
                    if (!level.getBlockState(pos).isAir()) {
                        Clearable.tryClear(level.getBlockEntity(pos));
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    }
                });
                people.forEach(person -> level.removePlayerImmediately(person, Entity.RemovalReason.DISCARDED));
                level.getEntitiesOfClass(Entity.class, new AABB(center).inflate(SIDE + 20.0D), entity -> !(entity instanceof ServerPlayer)).forEach(Entity::discard);
                hold(false);
            });
            steps.thenSucceed();
        }
    }

    private static void door(ServerLevel level, BlockPos pos) {
        BlockState door = Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.WEST);
        level.setBlock(pos, door, Block.UPDATE_CLIENTS);
        level.setBlock(pos.above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS);
    }

    private static boolean open(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getValue(DoorBlock.OPEN);
    }

    private static void stands(Entity who, BlockPos anchor, double x, double z) {
        who.moveTo(anchor.getX() + 0.5D + x, anchor.getY(), anchor.getZ() + 0.5D + z);
    }

    /** What the hand made is what the lesson shows, whatever the order. */
    private static boolean same(ChalkDrawing made, String lesson) {
        ChalkDrawing taught = Lessons.of(lesson).steps().getLast().after();
        return made.strokes().size() == taught.strokes().size() && made.marks().size() == taught.marks().size()
                && made.marks().stream().allMatch(mark -> taught.marks().stream().anyMatch(other -> mark.sign() == other.sign() && mark.spot().same(other.spot()) && mark.dots() == other.dots()));
    }

    private static Spot right() {
        return Spot.CENTER.at(4.0D, Math.PI * 2.0D / 3);
    }

    private static Spot left() {
        return Spot.CENTER.at(4.0D, Math.PI * 4.0D / 3);
    }

    private static final Spot INNER = new Spot(0.0D, -2.0D);

    private static Spot where() {
        return new Spot(0.0D, -4.0D).at(2.0D, Math.PI + Math.PI * 4.0D / 5);
    }

    private static ChalkDrawing pentagon(Sign who, Sign where, Sign becomes) {
        ChalkDrawing drawing = ChalkDrawing.EMPTY.figure(new Shape(5, 1), Spot.CENTER, INNER, false, ChalkColor.WHITE).drawing()
                .mark(new Mark(INNER, who, 0)).drawing().mark(new Mark(Spot.CENTER, becomes, 0)).drawing();
        return drawing.mark(new Mark(Spot.CENTER.at(2.0D, Math.PI * 4.0D / 5), where, 0)).drawing();
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void theWrittenStepsLightALampAtNight(GameTestHelper helper) {
        Place place = new Place(helper, 0);
        BlockPos lamp = place.center.east(15);
        place.puts(lamp).then(() -> place.level.setBlockAndUpdate(lamp.east(), Blocks.COPPER_BULB.defaultBlockState()))
                .compass(lamp, 1, 0.0D, 0.0D, 0.0D, -4.0D)
                .compass(lamp, 2, 0.0D, -4.0D, 0.0D, -2.0D)
                .signs(lamp, right(), Sign.WORKING).signs(lamp, left(), Sign.HERE).signs(lamp, INNER, Sign.NIGHT)
                .then(() -> {
                    place.check(same(place.anchor(lamp).drawing(), "night"), "the steps make the drawing of the lesson: " + place.anchor(lamp).drawing());
                    place.at(NOON, () -> {
                        place.beat();
                        place.check(!lit(place, lamp) && place.state(lamp) == State.VALUE, "at noon it is out: " + place.state(lamp));
                    });
                    place.at(MIDNIGHT, () -> {
                        place.beat();
                        place.check(lit(place, lamp), "at midnight it is lit: " + place.state(lamp));
                    });
                    place.at(NOON, () -> {
                        place.beat();
                        place.check(!lit(place, lamp), "and out again in the day");
                    });
                    place.check(place.cistern().amount() == 1 && place.anchor(place.center).center().credit() == 0, "to feel is free");
                    // Daylight, on a signal of its own.
                    place.drawn(lamp, pentagon(Sign.LIGHT, Sign.HERE, Sign.SIGNAL));
                    place.at(NOON, () -> {
                        place.beat();
                        place.check(place.anchor(lamp).signalPower() == 15, "an open noon is 8: " + place.anchor(lamp).signalPower());
                    });
                    place.at(MIDNIGHT, () -> {
                        place.level.setBlockAndUpdate(lamp.above(2), Blocks.TORCH.defaultBlockState());
                        place.beat();
                        place.check(place.anchor(lamp).signalPower() == 0, "midnight is 0, and a torch is no sky: " + place.anchor(lamp).signalPower());
                    });
                }).finish();
    }

    private static boolean lit(Place place, BlockPos anchor) {
        return place.level.getBlockState(anchor.east()).getValue(BlockStateProperties.LIT);
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void theWrittenStepsMakeADoorForWhoSigned(GameTestHelper helper) {
        Place place = new Place(helper, 1);
        BlockPos roll = place.center.offset(18, 0, 12);
        BlockPos anchor = place.center.offset(15, 0, -6);
        BlockPos door = anchor.east();
        ServerPlayer[] stranger = new ServerPlayer[1];
        place.puts(roll).compass(roll, 0, 0.0D, 0.0D, 3.0D, 0.0D).signs(roll, Spot.CENTER, Sign.ROLL)
                .then(() -> place.click(roll, Items.AIR, 0.0D, 0.0D))
                .then(() -> place.check(place.anchor(roll).roll().has(place.player.getUUID()), "an empty hand signs"))
                .puts(anchor).then(() -> door(place.level, door))
                .compass(anchor, 1, 0.0D, 0.0D, 0.0D, -4.0D)
                .compass(anchor, 2, 0.0D, -4.0D, 0.0D, -2.0D)
                .signs(anchor, right(), Sign.WORKING).signs(anchor, left(), Sign.HERE).signs(anchor, INNER, Sign.ROLL).signs(anchor, where(), Sign.HERE)
                .then(() -> {
                    place.check(same(place.anchor(anchor).drawing(), "door"), "the steps make the drawing of the lesson: " + place.anchor(anchor).drawing());
                    stands(place.player, anchor, -2.0D, 1.0D);
                })
                // The network does it by itself.
                .then(45, () -> place.check(open(place.level, door), "it opens for the one who signed: " + place.state(anchor)))
                .then(() -> stands(place.player, anchor, -6.0D, 0.0D))
                .then(45, () -> place.check(!open(place.level, door), "and closes behind them"))
                .then(() -> {
                    stranger[0] = place.person();
                    stands(stranger[0], anchor, -2.0D, 0.0D);
                    Mob pig = RitualGameTests.pig(place.level, anchor.offset(-2, 0, 1));
                    place.beat();
                    place.check(!open(place.level, door), "a stranger and a pig are not on the Roll");
                    place.drawn(place.center.offset(15, 0, 4), pentagon(Sign.CREATURES, Sign.NETWORK, Sign.SIGNAL));
                    place.beat();
                    place.check(place.anchor(place.center.offset(15, 0, 4)).signalPower() == 15, "the pig is a creature of the area");
                    pig.discard();
                    place.beat();
                    place.check(place.anchor(place.center.offset(15, 0, 4)).signalPower() == 0, "and two people are none");
                    stands(place.player, anchor, -2.0D, 1.0D);
                    place.player.setInvisible(true);
                    place.beat();
                    place.check(!open(place.level, door), "nobody sees the invisible");
                    place.player.setInvisible(false);
                    place.beat();
                    place.check(open(place.level, door), "now they are there");
                    place.check(NetworkWords.describe(place.level, anchor, place.anchor(anchor).network()).stream().noneMatch(line -> line.getString().contains(place.player.getScoreboardName())), "no word says who it is");

                    // A sheet takes the drawing to another door.
                    BlockPos other = anchor.offset(6, 0, 0);
                    door(place.level, other);
                    place.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RITUAL_SHEET.get()));
                    place.click(anchor, ModItems.RITUAL_SHEET.get(), 0.0D, 0.0D);
                    ItemStack copy = place.player.getMainHandItem();
                    place.check(RitualSheetItem.errand(copy).isPresent(), "the drawing can be copied");
                    place.level.setBlockAndUpdate(other.above(2), Blocks.STONE.defaultBlockState());
                    stands(place.player, other, -2.0D, 0.0D);
                    place.player.gameMode.useItemOn(place.player, place.level, copy, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(other).relative(Direction.WEST, 0.5D), Direction.WEST, other, false));
                    place.beat();
                    place.check(place.level.getBlockState(other.west()).is(ModBlocks.RITUAL_SHEET.get()) && open(place.level, other), "and opens the other one: " + place.level.getBlockState(other.west()));
                    stands(place.player, anchor, -2.0D, 1.0D);

                    // The whole area, with a number of its own.
                    place.drawn(place.center.offset(15, 0, 4), pentagon(Sign.ROLL, Sign.NETWORK, Sign.SIGNAL).mark(new Mark(Spot.CENTER.at(2.0D, Math.PI * 6.0D / 5), Sign.AMOUNT, 2)).drawing());
                    place.beat();
                    place.check(place.anchor(place.center.offset(15, 0, 4)).signalPower() == 8, "one of two is half: " + place.anchor(place.center.offset(15, 0, 4)).signalPower());
                    place.check(open(place.level, door), "it is open");
                    place.level.setBlockAndUpdate(place.center, Blocks.AIR.defaultBlockState());
                    stands(place.player, anchor, -8.0D, 0.0D);
                }).then(45, () -> place.check(open(place.level, door), "without a Center nobody moves it")).finish();
    }

    @GameTest(template = "empty", timeoutTicks = 2000)
    public static void theBellTellsThoseWhoSigned(GameTestHelper helper) {
        Place place = new Place(helper, 5);
        BlockPos anchor = place.center.offset(15, 0, 0);
        BlockPos roll = place.center.offset(15, 0, 10);
        ServerPlayer[] others = new ServerPlayer[2];
        place.then(() -> {
                    place.drawn(roll, Lessons.of("call").steps().get(1).after());
                    others[0] = place.person();
                    others[1] = place.person();
                    place.anchor(roll).execute(place.level, place.player);
                    place.anchor(roll).execute(place.level, others[0]);
                    stands(place.player, anchor, 0.0D, -20.0D);
                    stands(others[0], anchor, 0.0D, -20.0D);
                    stands(others[1], anchor, 1.0D, 2.0D);
                    place.drawn(anchor, Lessons.of("call").steps().getLast().after());
                    place.beat();
                    place.check(NetworkCalls.waiting(place.player.getUUID()) == 0, "a stranger is not felt");
                    stands(others[0], anchor, 2.0D, 0.0D);
                    place.beat();
                    place.check(NetworkCalls.waiting(place.player.getUUID()) == 1 && NetworkCalls.waiting(others[0].getUUID()) == 1, "both who signed read it");
                    place.check(NetworkCalls.waiting(others[1].getUUID()) == 0, "whoever did not sign reads nothing");
                    String told = NetworkCalls.next(place.player.getUUID());
                    place.check(told.contains(Integer.toString(anchor.getX())) && !told.contains(others[0].getScoreboardName()), "it says where and never who: " + told);
                    place.beat();
                    place.check(NetworkCalls.waiting(place.player.getUUID()) == 1, "one call for one arrival");
                    stands(others[0], anchor, 0.0D, -20.0D);
                    place.beat();
                    stands(others[0], anchor, 2.0D, 0.0D);
                    place.beat();
                    place.check(NetworkCalls.waiting(place.player.getUUID()) == 1, "the bell rests");
                    stands(others[0], anchor, 0.0D, -20.0D);
                    place.beat();
                })
                .then(Ranges.CALL_PAUSE.ticks() + 5, () -> {
                    place.check(NetworkCalls.waiting(place.player.getUUID()) == 0, "it was read");
                    place.player.setData(ModAttachments.CALLS_OFF, true);
                    stands(others[0], anchor, 2.0D, 0.0D);
                    place.beat();
                    place.check(NetworkCalls.waiting(others[0].getUUID()) == 1 && NetworkCalls.waiting(place.player.getUUID()) == 0, "whoever turned them off reads none");
                }).finish();
    }

    @GameTest(template = "empty", timeoutTicks = 2000)
    public static void theWrittenStepsPickUpFromTheFloor(GameTestHelper helper) {
        Place place = new Place(helper, 2);
        BlockPos anchor = place.center.east(15);
        ServerPlayer[] stranger = new ServerPlayer[1];
        ItemEntity[] near = new ItemEntity[1];
        place.puts(anchor)
                .compass(anchor, 0, 0.0D, 0.0D, 5.0D, 0.0D)
                .compass(anchor, 1, 0.0D, 0.0D, 0.0D, -3.0D)
                .signs(anchor, new Spot(0.0D, -3.0D), Sign.ANYTHING)
                .signs(anchor, Spot.CENTER, Sign.HERE)
                .then(() -> {
                    place.check(same(place.anchor(anchor).drawing(), "gather"), "the steps make the drawing of the lesson: " + place.anchor(anchor).drawing());
                    ItemStack sheet = new ItemStack(ModItems.RITUAL_SHEET.get());
                    place.player.setItemInHand(InteractionHand.MAIN_HAND, sheet);
                    place.click(anchor, ModItems.RITUAL_SHEET.get(), 0.0D, 0.0D);
                    place.check(RitualSheetItem.errand(place.player.getMainHandItem()).isEmpty() && place.player.getInventory().items.stream().allMatch(stack -> RitualSheetItem.errand(stack).isEmpty()), "its circle is no part of a sheet");
                    stranger[0] = place.person();
                    stands(place.player, anchor, 12.0D, 12.0D);
                    stands(stranger[0], anchor, 12.0D, 12.0D);
                    place.throwsAt(null, anchor, Items.WHEAT, 20, 2.0D, 2.0D);
                    place.throwsAt(null, anchor, Items.BONE, 3, 5.6D, 0.0D);
                    place.throwsAt(stranger[0], anchor, Items.DIAMOND, 2, -2.0D, 2.0D);
                    place.throwsAt(place.player, anchor, Items.EMERALD, 2, 2.0D, -2.0D);
                })
                .then(LooseItems.REST_TICKS - 30, () -> place.check(place.stored(Items.WHEAT) == 0 && place.state(anchor) == State.NOTHING_LOOSE, "nothing goes in the first five seconds: " + place.state(anchor)))
                .then(60, () -> {
                    place.beat();
                    place.check(place.stored(Items.WHEAT) == 20 && place.lies(Items.WHEAT) == 0, "then what no hand threw goes: " + place.stored(Items.WHEAT));
                    place.check(place.lies(Items.BONE) == 3, "outside of the circle it stays");
                    place.check(place.lies(Items.DIAMOND) == 2 && place.lies(Items.EMERALD) == 2 && place.state(anchor) == State.NOT_SIGNED, "nobody signed: " + place.state(anchor));
                    place.check(place.anchor(place.center).center().credit() == 512 - 20, "each costs one: " + place.anchor(place.center).center().credit());
                    BlockPos roll = place.center.offset(18, 0, 18);
                    place.drawn(roll, ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(3.0D, 0.0D), false).drawing().mark(new Mark(Spot.CENTER, Sign.ROLL, 0)).drawing());
                    place.anchor(roll).execute(place.level, place.player);
                    place.beat();
                    place.check(place.stored(Items.EMERALD) == 2 && place.lies(Items.EMERALD) == 0, "the one who signed agreed: " + place.stored(Items.EMERALD));
                    place.check(place.stored(Items.DIAMOND) == 0 && place.lies(Items.DIAMOND) == 2, "the other one did not");
                    // Their owner takes them back, wherever they are now.
                    place.people.remove(stranger[0]);
                    place.level.removePlayerImmediately(stranger[0], Entity.RemovalReason.DISCARDED);
                    place.beat();
                    place.check(place.lies(Items.DIAMOND) == 2, "nor while they are away");

                    // Another Anchor in the circle, which may take what lies beside it as its payment.
                    place.drawn(anchor.offset(-4, 0, 1), pentagon(Sign.CREATURES, Sign.COUNT, Sign.SIGNAL));
                    near[0] = place.throwsAt(null, anchor, Items.AMETHYST_SHARD, 8, -3.0D, 1.0D);
                    place.throwsAt(null, anchor, Items.AMETHYST_SHARD, 8, 3.0D, 1.0D);
                    // Somebody who signed dies in the circle.
                    stands(place.player, anchor, 2.0D, 3.0D);
                    place.player.getInventory().clearContent();
                    place.player.getInventory().setItem(3, new ItemStack(Items.GOLD_INGOT, 5));
                    place.player.die(place.level.damageSources().generic());
                    place.check(place.lies(Items.GOLD_INGOT) == 5, "it falls with them: " + place.lies(Items.GOLD_INGOT));
                    place.level.getEntitiesOfClass(ItemEntity.class, new AABB(anchor).inflate(16.0D), entity -> entity.getItem().is(Items.GOLD_INGOT)).forEach(entity -> {
                        stands(entity, anchor, 2.0D, 3.0D);
                        entity.setDeltaMovement(Vec3.ZERO);
                    });
                })
                .then(RESTED, () -> {
                    place.beat();
                    place.check(place.lies(Items.GOLD_INGOT) == 5 && place.stored(Items.GOLD_INGOT) == 0, "what a dead player lost stays: " + place.lies(Items.GOLD_INGOT));
                    place.check(near[0].isAlive() && near[0].getItem().getCount() == 8 && place.stored(Items.AMETHYST_SHARD) == 8, "an offering stays: " + place.stored(Items.AMETHYST_SHARD));
                    near[0].discard();
                    // Many stacks of somebody who did not sign, nearer than one that may go.
                    ServerPlayer another = place.person();
                    stands(another, anchor, 12.0D, 12.0D);
                    for (int i = 0; i < 70; i++) {
                        place.throwsAt(another, anchor, Items.COBBLESTONE, 64, 1.0D, 1.5D);
                    }
                    place.throwsAt(null, anchor, Items.STICK, 4, 3.0D, 3.0D);
                })
                .then(RESTED, () -> {
                    place.beat();
                    place.check(place.stored(Items.STICK) == 4 && place.stored(Items.COBBLESTONE) == 0, "they are not in its way: " + place.stored(Items.STICK));
                }).finish();
    }

    /** Whatever is full or missing, all of it is in one place or in the other. */
    @GameTest(template = "empty", timeoutTicks = 1000)
    public static void nothingIsLostFromTheFloor(GameTestHelper helper) {
        Place place = new Place(helper, 3);
        BlockPos anchor = place.center.east(15);
        int[] credit = new int[1];
        place.then(() -> {
            place.drawn(anchor, Lessons.of("gather").steps().getLast().after());
            place.player.moveTo(place.center.getX(), HEIGHT + 20.0D, place.center.getZ());
            Container barrel = (Container) place.level.getBlockEntity(place.center.below());
            for (int slot = 0; slot < barrel.getContainerSize(); slot++) {
                barrel.setItem(slot, new ItemStack(slot == 0 ? Items.WHEAT : Items.DIRT, slot == 0 ? 54 : 64));
            }
            place.throwsAt(null, anchor, Items.WHEAT, 30, 2.0D, 2.0D);
            place.throwsAt(null, anchor, Items.STONE, 7, -2.0D, 2.0D);
        }).then(RESTED, () -> {
            for (int i = 0; i < 5; i++) {
                place.beat();
            }
            place.check(place.stored(Items.WHEAT) == 64 && place.lies(Items.WHEAT) == 20, "ten more fit: " + place.stored(Items.WHEAT) + " and " + place.lies(Items.WHEAT));
            place.check(place.stored(Items.STONE) == 0 && place.lies(Items.STONE) == 7 && place.state(anchor) == State.NO_ROOM, "and the others wait on the floor: " + place.state(anchor));
            place.check(place.anchor(place.center).center().credit() == 512 - 10, "what stays costs nothing");
            Container barrel = (Container) place.level.getBlockEntity(place.center.below());
            barrel.setItem(1, ItemStack.EMPTY);
            place.beat();
            place.check(place.stored(Items.WHEAT) + place.lies(Items.WHEAT) == 84 && place.stored(Items.STONE) + place.lies(Items.STONE) == 7, "not one more, and not one less");
            // More than the credit pays, and no Remainder to go on with.
            place.level.getEntitiesOfClass(ItemEntity.class, new AABB(anchor).inflate(8.0D)).forEach(Entity::discard);
            for (int slot = 0; slot < 8; slot++) {
                barrel.setItem(slot, ItemStack.EMPTY);
                place.throwsAt(null, anchor, Items.COAL, 64, slot % 4 - 1.5D, slot / 4 + 1.0D);
            }
            place.level.setBlockAndUpdate(place.center.below(2), Blocks.STONE.defaultBlockState());
            credit[0] = place.anchor(place.center).center().credit();
            place.check(credit[0] > 0 && credit[0] < 512, "there is still some credit: " + credit[0]);
        }).then(RESTED, () -> {
            for (int i = 0; i < 10; i++) {
                place.beat();
            }
            place.check(place.stored(Items.COAL) == credit[0] && place.lies(Items.COAL) == 512 - credit[0] && place.state(anchor) == State.UNPAID,
                    "what nobody pays for stays: " + place.stored(Items.COAL) + ", " + place.lies(Items.COAL) + ", " + place.state(anchor));
        }).finish();
    }

    /** The network feels a foe, and starts an Anchor whose note wakes the next one along the chalk. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void aNetworkStartsAChain(GameTestHelper helper) {
        Place place = new Place(helper, 4);
        BlockPos feels = place.center.offset(12, 0, 6);
        BlockPos first = feels.east();
        BlockPos second = first.east(4);
        place.then(() -> {
            place.player.moveTo(place.center.getX(), HEIGHT + 20.0D, place.center.getZ());
            ChalkDrawing ruled = Lessons.of("night").steps().getLast().after();
            ChalkDrawing foes = new ChalkDrawing(ruled.strokes(), ruled.marks().stream().filter(mark -> mark.sign() != Sign.NIGHT).toList())
                    .mark(new Mark(INNER, Sign.FOES, 0)).drawing().mark(new Mark(where(), Sign.HERE, 0)).drawing();
            place.check(NetworkReading.of(foes).found(), "it reads: " + NetworkReading.of(foes));
            place.drawn(feels, foes);
            place.drawn(first, counts(Sign.NOTE));
            place.drawn(second, counts(Sign.SIGNAL));
            for (RuneAnchorBlockEntity anchor : List.of(place.anchor(first), place.anchor(second))) {
                anchor.offerings().setStackInSlot(0, new ItemStack(Items.AMETHYST_SHARD, 64));
            }
            BlockPos.betweenClosed(first.east(), second.west()).forEach(pos -> place.level.setBlockAndUpdate(pos, ModBlocks.CHALK_GLYPH.get().defaultBlockState()));
            place.beat();
            place.check(ChalkWave.reached(place.level, first).equals(List.of(second)), "the chalk joins them: " + ChalkWave.reached(place.level, first));
        }).then(60, () -> {
            place.check(paid(place, first) == 0 && paid(place, second) == 0, "nobody came yet");
            Mob foe = EntityType.ZOMBIE.create(place.level);
            foe.setNoAi(true);
            foe.setInvulnerable(true);
            foe.setPersistenceRequired();
            stands(foe, feels, -2.0D, 1.0D);
            place.level.addFreshEntity(foe);
        }).then(60, () -> {
            place.check(paid(place, first) > 0, "the network starts the first one: " + place.anchor(first).refusal() + place.state(feels));
            place.check(paid(place, second) > 0 && place.anchor(second).signalPower() >= 0, "and its note wakes the second one: " + place.anchor(second).refusal());
            place.check(paid(place, first) == paid(place, second), "once each, because a foe that stays is no new start: " + paid(place, first) + ", " + paid(place, second));
        }).then(80, () -> place.check(paid(place, first) == paid(place, second) && paid(place, first) < 32, "and it does not go on")).finish();
    }

    private static int paid(Place place, BlockPos anchor) {
        return 64 - place.anchor(anchor).offerings().getStackInSlot(0).getCount();
    }

    private static ChalkDrawing counts(Sign becomes) {
        Spot north = new Spot(0.0D, -2.0D);
        return ChalkDrawing.EMPTY.figure(new Shape(5, 1), Spot.CENTER, north, false, ChalkColor.WHITE).drawing().mark(new Mark(north, Sign.CREATURES, 0)).drawing()
                .mark(new Mark(Spot.CENTER.at(2.0D, Math.PI * 2.0D / 5), Sign.COUNT, 0)).drawing().mark(new Mark(Spot.CENTER, becomes, 0)).drawing();
    }

    /** The part of the plan: with a line out of its circle, <em>here</em> is all of that line. */
    @GameTest(template = "empty", timeoutTicks = 800)
    public static void aNetworkCountsWhoPassesOnARoad(GameTestHelper helper) {
        Place place = new Place(helper, 5);
        BlockPos counts = place.center.offset(10, 0, 10);
        BlockPos gathers = place.center.east(15);
        List<Mob> pigs = new ArrayList<>();
        place.then(() -> {
            place.player.moveTo(place.center.getX(), HEIGHT + 20.0D, place.center.getZ());
            place.drawn(counts, pentagon(Sign.CREATURES, Sign.HERE, Sign.SIGNAL).circle(Spot.CENTER, new Spot(3.0D, 0.0D), false).drawing());
            place.drawn(gathers, Lessons.of("gather").steps().getLast().after());
            for (int i = 0; i < 3; i++) {
                Mob pig = EntityType.PIG.create(place.level);
                pig.setNoAi(true);
                pig.setPersistenceRequired();
                stands(pig, counts, i == 2 ? 3.9D : 0.5D, -8.0D - 4.0D * i);
                place.level.addFreshEntity(pig);
                pigs.add(pig);
            }
            place.throwsAt(null, gathers, Items.WHEAT, 20, 2.0D, -14.0D);
            place.throwsAt(null, gathers, Items.BONE, 3, -5.8D, -14.0D);
            place.throwsAt(null, gathers, Items.STICK, 2, 2.0D, 2.0D);
        }).then(RESTED, () -> {
            place.beat();
            place.check(place.anchor(counts).signalPower() == 0 && place.stored(Items.WHEAT) == 0 && place.stored(Items.STICK) == 2, "without a line only its circle is here: " + place.anchor(counts).signalPower() + ", " + place.stored(Items.WHEAT) + ", " + place.stored(Items.STICK) + ", " + place.state(gathers));
            for (BlockPos anchor : List.of(counts, gathers)) {
                int start = anchor.equals(counts) ? 3 : 5;
                BlockPos.betweenClosed(anchor.north(start), anchor.north(18)).forEach(pos -> place.level.setBlockAndUpdate(pos, ModBlocks.CHALK_GLYPH.get().defaultBlockState()));
                ChalkDrawing drawing = place.anchor(anchor).drawing();
                for (Sign sign : List.of(Sign.HERE, Sign.REFINE)) {
                    int away = start + (sign == Sign.HERE ? 1 : 3);
                    place.level.setBlockAndUpdate(anchor.north(away), place.level.getBlockState(anchor.north(away)).setValue(ChalkGlyphBlock.CORNER, true));
                    drawing = new ChalkDrawing(drawing.strokes(), Stream.concat(drawing.marks().stream(), Stream.of(new Mark(new Spot(0.0D, -away), sign, 0))).toList());
                }
                place.anchor(anchor).setDrawing(drawing);
            }
        }).then(20, () -> {
            place.check(place.anchor(counts).network().found() && place.anchor(counts).pathKind(place.level).filter(PathKind.PLACE::equals).isPresent(), "it is still a count: " + place.anchor(counts).network());
            place.beat();
            String told = RuneAnchorBlock.describe(place.player, place.anchor(counts)).toString();
            place.check(told.contains("path.mathmod.here_line"), "the Anchor says so: " + told);
            int two = place.anchor(counts).signalPower();
            place.check(NetworkWords.report(place.level, counts, 0, place.anchor(counts).network().errands().getFirst()).number() == 8, "one is enough for a full yes: " + two);
            place.check(PathBook.here(place.level, counts).orElseThrow().beside(place.level, Mob.class, mob -> true).size() == 2, "two are on the road, and one is beside it");
            place.check(place.stored(Items.WHEAT) == 20 && place.lies(Items.BONE) == 3, "what lies beside the line goes to the network: " + place.stored(Items.WHEAT));
            pigs.forEach(Entity::discard);
            place.beat();
            place.check(place.anchor(counts).signalPower() == 0, "nobody is there now");
        }).finish();
    }
}
