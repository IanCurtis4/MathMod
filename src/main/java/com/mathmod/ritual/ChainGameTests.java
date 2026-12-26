package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.acquisition.MathModServerConfig;
import com.mathmod.block.ChalkGlyphBlock;
import com.mathmod.block.RuneAnchorBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.figure.ChalkTrigger;
import com.mathmod.figure.ChalkWave;
import com.mathmod.guide.Lessons;
import com.mathmod.item.ChalkItem;
import com.mathmod.item.LearnedShapes;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import com.mathmod.scene.RitualLink.Role;
import com.mathmod.scene.RitualScenes;
import com.mathmod.structure.StructureGameTests;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Clearable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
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
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

/** Anchors that wake one another along chalk, and whom magic that nobody started may act on. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ChainGameTests {
    private static final int HEIGHT = 200;
    /** South of the places of the other tests. */
    private static final int SOUTH = 160 * 90;
    private static final int PRESS_TICKS = 7;
    private static final int CHUNKS = 2;
    private static final int FUNDS = 64;
    private static final int SIDE = 20;
    /** Every Anchor of the longest wave has had its turn. */
    private static final int OVER = ChalkWave.STEP_TICKS * ChalkWave.MOST_ANCHORS + 10;

    private ChainGameTests() {
    }

    /** An empty floor of its own, with one player far enough above it to touch nothing. */
    private static final class Place {
        private final GameTestHelper helper;
        private final ServerLevel level;
        private final BlockPos center;
        private final GameTestSequence steps;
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
                        BlockPos.betweenClosed(center.offset(-SIDE, -1, -SIDE), center.offset(SIDE, -1, SIDE)).forEach(pos -> level.setBlock(pos, Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS));
                        player = RitualGameTests.player(helper, center);
                    });
        }

        private List<ChunkPos> chunks() {
            return ChunkPos.rangeClosed(new ChunkPos(center), CHUNKS).toList();
        }

        private void hold(boolean loaded) {
            chunks().forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, loaded));
        }

        private Place then(int ticks, Runnable next) {
            steps.thenExecuteAfter(ticks, next);
            return this;
        }

        private Place then(Runnable next) {
            return then(PRESS_TICKS, next);
        }

        private void check(boolean right, String why) {
            helper.assertTrue(right, why);
        }

        private RuneAnchorBlockEntity at(int x, int z) {
            return (RuneAnchorBlockEntity) level.getBlockEntity(center.offset(x, 0, z));
        }

        /** With amethyst of its own, so that what is left tells how often it acted. */
        private RuneAnchorBlockEntity anchor(int x, int z, ChalkDrawing drawing) {
            level.setBlockAndUpdate(center.offset(x, 0, z), ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            RuneAnchorBlockEntity anchor = at(x, z);
            anchor.setDrawing(drawing);
            check(anchor.isRoll() || anchor.circle().found(), "the drawing can be read: " + anchor.circle());
            fund(anchor);
            return anchor;
        }

        /** From one place to another, both with chalk, along an axis. */
        private void chalk(int x, int z, int toX, int toZ) {
            BlockPos.betweenClosed(center.offset(x, 0, z), center.offset(toX, 0, toZ)).forEach(pos -> level.setBlockAndUpdate(pos, ModBlocks.CHALK_GLYPH.get().defaultBlockState()));
        }

        private void trigger(int x, int z) {
            level.setBlockAndUpdate(center.offset(x, 0, z), level.getBlockState(center.offset(x, 0, z)).setValue(ChalkGlyphBlock.TRIGGER, true));
        }

        private void lever(int x, int z, boolean on) {
            level.setBlockAndUpdate(center.offset(x, 0, z), Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR).setValue(LeverBlock.POWERED, on));
        }

        private Mob mob(EntityType<? extends Mob> type, int x, int z) {
            Mob mob = type.create(level);
            mob.setPersistenceRequired();
            mob.setInvulnerable(true);
            mob.setNoAi(true);
            mob.moveTo(center.getX() + x + 0.5D, center.getY(), center.getZ() + z + 0.5D);
            level.addFreshEntity(mob);
            return mob;
        }

        private void click(BlockPos anchor, Item item, double x, double z) {
            ItemStack held = item == Items.AIR ? ItemStack.EMPTY : player.getMainHandItem().is(item) ? player.getMainHandItem() : new ItemStack(item, item == ModItems.CHALK.get() ? 32 : 1);
            player.setItemInHand(InteractionHand.MAIN_HAND, held);
            player.moveTo(anchor.getX() + 0.5D + x, anchor.getY(), anchor.getZ() + 1.5D + z);
            Vec3 point = new Vec3(anchor.getX() + 0.5D + x, anchor.getY(), anchor.getZ() + 0.5D + z);
            BlockPos clicked = x == 0.0D && z == 0.0D ? anchor : BlockPos.containing(point).below();
            player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(point, Direction.UP, clicked, false));
        }

        /** The compass in the air until it has the figure, and then the middle and the corner in the north. */
        private Place figure(BlockPos anchor, int shapes) {
            for (int i = 0; i < shapes; i++) {
                then(() -> player.gameMode.useItem(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND));
            }
            return then(() -> click(anchor, ModItems.DRAWING_COMPASS.get(), 0.0D, 0.0D)).then(() -> click(anchor, ModItems.DRAWING_COMPASS.get(), 0.1D, -1.9D));
        }

        /** Chalk on a spot opens the palette, and what is chosen there comes back like this. */
        private Place signs(BlockPos anchor, Mark mark) {
            return then(() -> {
                RuneAnchorBlockEntity block = (RuneAnchorBlockEntity) level.getBlockEntity(anchor);
                check(block.drawing().markSpots().stream().anyMatch(mark.spot()::same), "there is a spot for " + mark + ": " + block.drawing().markSpots());
                click(anchor, ModItems.CHALK.get(), mark.spot().x(), mark.spot().z());
                ChalkItem.drawSign(player, anchor, mark.spot(), mark.sign(), mark.dots(), "");
                check(block.drawing().marks().contains(mark), mark + " is drawn: " + block.drawing());
            });
        }

        private void finish() {
            then(() -> {
                clear();
                level.getEntitiesOfClass(Entity.class, new AABB(center).inflate(SIDE + 20.0D), entity -> !(entity instanceof ServerPlayer)).forEach(Entity::discard);
                level.removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
                hold(false);
            });
            steps.thenSucceed();
        }

        private void clear() {
            BlockPos.betweenClosed(center.offset(-SIDE, -1, -SIDE), center.offset(SIDE, 6, SIDE)).forEach(pos -> {
                if (!level.getBlockState(pos).isAir()) {
                    Clearable.tryClear(level.getBlockEntity(pos));
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            });
        }

        /** The chunks go through bytes, the place is emptied, and comes back out of them. */
        private void saveAndLoad() {
            try {
                Map<ChunkPos, byte[]> saved = new HashMap<>();
                for (ChunkPos pos : chunks()) {
                    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                    NbtIo.write(ChunkSerializer.write(level, level.getChunk(pos.x, pos.z)), new DataOutputStream(bytes));
                    saved.put(pos, bytes.toByteArray());
                }
                clear();
                // An Anchor that is taken away leaves its offerings on the floor.
                level.getEntitiesOfClass(ItemEntity.class, new AABB(center).inflate(SIDE)).forEach(Entity::discard);
                for (ChunkPos pos : chunks()) {
                    CompoundTag tag = NbtIo.read(new DataInputStream(new ByteArrayInputStream(saved.get(pos))));
                    ProtoChunk read = ChunkSerializer.read(level, level.getPoiManager(), new RegionStorageInfo("test", level.dimension(), "chunk"), pos, tag);
                    for (BlockPos place : BlockPos.betweenClosed(pos.getBlockAt(0, HEIGHT - 1, 0), pos.getBlockAt(15, HEIGHT + 6, 15))) {
                        if (!read.getBlockState(place).isAir()) {
                            level.setBlock(place, read.getBlockState(place), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                        }
                    }
                    for (Tag entity : tag.getList("block_entities", Tag.TAG_COMPOUND)) {
                        BlockPos place = BlockEntity.getPosFromTag((CompoundTag) entity);
                        if (Math.abs(place.getY() - HEIGHT) < 6) {
                            level.setBlockEntity(BlockEntity.loadStatic(place, level.getBlockState(place), (CompoundTag) entity, level.registryAccess()));
                        }
                    }
                }
            } catch (IOException exception) {
                throw new IllegalStateException(exception);
            }
        }
    }

    private static void fund(RuneAnchorBlockEntity anchor) {
        anchor.offerings().setStackInSlot(0, new ItemStack(Items.AMETHYST_SHARD, FUNDS));
    }

    private static int price(RuneAnchorBlockEntity anchor) {
        return CirclePayment.amethyst(CirclePayment.price(anchor.circle()));
    }

    /** How often it paid, which is how often it acted. */
    private static int acted(RuneAnchorBlockEntity anchor) {
        return (FUNDS - anchor.offerings().getStackInSlot(0).getCount()) / price(anchor);
    }

    private static String told(RuneAnchorBlockEntity anchor) {
        return anchor.told().map(line -> ((TranslatableContents) line.getContents()).getKey().replace("wave.mathmod.", "")).orElse("");
    }

    private static String refused(RuneAnchorBlockEntity anchor) {
        return anchor.refusal().map(ProgramExecutionResult::messageKey).orElse("");
    }

    private static boolean says(List<Component> lines, String key) {
        return lines.stream().anyMatch(line -> line.getContents() instanceof TranslatableContents words && words.getKey().equals(key));
    }

    /** A figure of radius 2 with a symbol on each corner, from the north on, and one in the middle. */
    private static ChalkDrawing figure(Sign middle, Mark... corners) {
        Spot north = new Spot(0.0D, -2.0D);
        ChalkDrawing drawing = ChalkDrawing.EMPTY.figure(new Shape(corners.length, 1), Spot.CENTER, north, false, ChalkColor.WHITE).drawing();
        for (int i = 0; i < corners.length; i++) {
            if (corners[i] != null) {
                drawing = drawing.mark(new Mark(Spot.CENTER.at(2.0D, Math.PI * 2.0D * i / corners.length), corners[i].sign(), corners[i].dots())).drawing();
            }
        }
        return middle == null ? drawing : drawing.mark(new Mark(Spot.CENTER, middle, 0)).drawing();
    }

    private static Mark sign(Sign sign, int dots) {
        return new Mark(Spot.CENTER, sign, dots);
    }

    /** Counts creatures, which are never players. */
    private static ChalkDrawing counts(Sign becomes) {
        return figure(becomes, sign(Sign.CREATURES, 0), sign(Sign.COUNT, 0), null, null, null);
    }

    private static ChalkDrawing jump(Sign middle) {
        return figure(middle, sign(Sign.SELF, 0), sign(Sign.UP, 0), sign(Sign.IMPULSE, 4));
    }

    /** What the lesson has drawn after a step. */
    private static ChalkDrawing taught(int step) {
        return Lessons.of("chain").steps().get(step - 1).after();
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void theWrittenStepsMakeAChainOfThree(GameTestHelper helper) {
        Place place = new Place(helper, 0);
        BlockPos first = place.center.west(8);
        BlockPos second = place.center.west(4);
        BlockPos third = place.center;
        Mob[] foe = new Mob[1];
        ItemEntity[] offerings = new ItemEntity[3];
        place.then(() -> {
            LearnedShapes.learn(place.player, new Shape(3, 1));
            LearnedShapes.learn(place.player, new Shape(5, 1));
            place.player.getInventory().setItem(9, new ItemStack(ModItems.CHALK.get(), 64));
            place.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DRAWING_COMPASS.get()));
            place.level.setBlockAndUpdate(first, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        }).figure(first, 2);
        taught(3).marks().forEach(mark -> place.signs(first, mark));
        place.then(() -> {
            place.check(place.at(-8, 0).notes(), "the first one has a note: " + place.at(-8, 0).circle());
            place.check(says(RuneAnchorBlock.describe(place.player, place.at(-8, 0)), "wave.mathmod.no_wire"), "and says that chalk is missing");
            place.level.setBlockAndUpdate(second, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            place.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DRAWING_COMPASS.get()));
        }).figure(second, 1);
        taught(6).marks().forEach(mark -> place.signs(second, mark));
        place.then(() -> {
            place.level.setBlockAndUpdate(third, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            place.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DRAWING_COMPASS.get()));
        }).figure(third, 2);
        taught(9).marks().forEach(mark -> place.signs(third, mark));
        place.then(() -> place.level.setBlockAndUpdate(third.east(), Blocks.REDSTONE_LAMP.defaultBlockState()));
        for (int i = 1; i <= 3; i++) {
            int block = i;
            // A held button draws without the palette.
            place.then(4, () -> place.click(first.east(block).below(), ModItems.CHALK.get(), 0.0D, 0.0D));
        }
        place.then(() -> { });
        for (int i = 1; i <= 3; i++) {
            int block = i;
            place.then(4, () -> place.click(second.east(block).below(), ModItems.CHALK.get(), 0.0D, 0.0D));
        }
        place.then(() -> {
            place.check(ChalkWave.reached(place.level, first).equals(List.of(second)) && Set.copyOf(ChalkWave.reached(place.level, second)).equals(Set.of(first, third)),
                    "the chalk joins them: " + ChalkWave.reached(place.level, first) + ChalkWave.reached(place.level, second));
            List<Role> roles = RitualScenes.read(place.player, second).orElseThrow().links().stream().map(link -> link.role()).toList();
            place.check(roles.contains(Role.WAKER) && roles.contains(Role.WAKES), "the screen shows both ways: " + roles);
            offerings[0] = RitualGameTests.drop(place.level, first, Items.AMETHYST_SHARD, 32);
            offerings[1] = RitualGameTests.drop(place.level, second, Items.AMETHYST_SHARD, 32);
            offerings[2] = RitualGameTests.drop(place.level, third, Items.AMETHYST_SHARD, 32);
            place.click(first, Items.AIR, 0.0D, 0.0D);
            place.check(refused(place.at(-8, 0)).endsWith("counts_nothing") && offerings[0].getItem().getCount() == 32, "nothing to count, nothing spent: " + refused(place.at(-8, 0)));
            foe[0] = place.mob(EntityType.ZOMBIE, -4, -4);
            foe[0].setNoAi(false);
        }).then(() -> {
            ChalkWave.rehearse(place.player, place.at(-8, 0));
        }).then(OVER, () -> {
            place.check(offerings[0].getItem().getCount() + offerings[1].getItem().getCount() + offerings[2].getItem().getCount() == 96 && place.at(0, 0).signalPower() == 0 && foe[0].getDeltaMovement().y <= 0.0D,
                    "the rehearsal spends nothing and moves nobody");
            foe[0].moveTo(place.center.getX() - 3.5D, place.center.getY(), place.center.getZ() - 3.5D);
            place.click(first, Items.AIR, 0.0D, 0.0D);
            place.check(refused(place.at(-8, 0)).isEmpty() && told(place.at(-8, 0)).equals("warned"), "it counts and tells: " + refused(place.at(-8, 0)) + told(place.at(-8, 0)));
            place.check(offerings[1].getItem().getCount() == 32 && foe[0].getDeltaMovement().y <= 0.0D, "the second one waits for its turn");
        }).then(ChalkWave.STEP_TICKS + 1, () -> {
            place.check(foe[0].getDeltaMovement().y > 0.3D && offerings[1].getItem().getCount() < 32, "the second one throws it: " + foe[0].getDeltaMovement() + refused(place.at(-4, 0)));
            place.check(place.at(0, 0).signalPower() == 0, "the third one waits too");
        }).then(ChalkWave.STEP_TICKS, () -> {
            place.check(place.at(0, 0).signalPower() > 0 && place.level.getBlockState(third.east()).getValue(RedstoneLampBlock.LIT), "the third one sounds the alarm: " + refused(place.at(0, 0)));
            place.check(offerings[0].getItem().getCount() < 32 && offerings[2].getItem().getCount() < 32, "each pays its own part");
        }).finish();
    }

    /** One line of chalk around, and a note in every one of them. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void aLoopOfChalkEndsByItself(GameTestHelper helper) {
        Place place = new Place(helper, 1);
        List<RuneAnchorBlockEntity> ring = new ArrayList<>();
        place.then(() -> {
            place.mob(EntityType.PIG, 0, 0);
            place.chalk(-4, -4, 4, -4);
            place.chalk(-4, 4, 4, 4);
            place.chalk(-4, -3, -4, 3);
            place.chalk(4, -3, 4, 3);
            for (int[] at : new int[][]{{0, -5}, {5, 0}, {0, 5}, {-5, 0}}) {
                ring.add(place.anchor(at[0], at[1], counts(Sign.NOTE)));
            }
            place.trigger(4, 4);
            ring.get(0).execute(place.level, place.player);
        }).then(OVER, () -> {
            place.check(ring.stream().allMatch(anchor -> acted(anchor) == 1), "each acts once: " + ring.stream().map(ChainGameTests::acted).toList());
            place.check(told(ring.get(0)).equals("warned") && told(ring.get(2)).equals("all_acted"), "and the last ones say that it is over: " + ring.stream().map(ChainGameTests::told).toList());
            place.lever(5, 4, true);
        }).then(OVER, () -> place.check(ring.stream().allMatch(anchor -> acted(anchor) == 2), "a trigger that starts all of them starts one wave: " + ring.stream().map(ChainGameTests::acted).toList()))
        .then(100, () -> place.check(ring.stream().allMatch(anchor -> acted(anchor) == 2), "and a lever that stays starts no other")).finish();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void aWaveWakesEightAnchorsAtMost(GameTestHelper helper) {
        Place place = new Place(helper, 2);
        List<RuneAnchorBlockEntity> row = new ArrayList<>();
        place.then(() -> {
            place.mob(EntityType.PIG, -8, 4);
            place.mob(EntityType.PIG, 0, 4);
            place.mob(EntityType.PIG, 8, 4);
            // Two rows, and each Anchor has a line of its own to the next one.
            for (int i = 0; i < 5; i++) {
                row.add(place.anchor(6 * i - 12, 0, counts(Sign.NOTE)));
            }
            for (int i = 4; i >= 0; i--) {
                row.add(place.anchor(6 * i - 12, 7, counts(Sign.NOTE)));
            }
            for (int i = 0; i < 4; i++) {
                place.chalk(6 * i - 11, 0, 6 * i - 7, 0);
                place.chalk(6 * i - 11, 7, 6 * i - 7, 7);
            }
            place.chalk(13, 0, 13, 7);
            row.get(0).execute(place.level, place.player);
        }).then(OVER, () -> {
            place.check(IntStream.range(0, row.size()).allMatch(i -> acted(row.get(i)) == (i < ChalkWave.MOST_ANCHORS ? 1 : 0)), "eight act: " + refused(row.get(0)) + told(row.get(0)) + row.stream().map(ChainGameTests::acted).toList());
            place.check(told(row.get(ChalkWave.MOST_ANCHORS - 1)).equals("full"), "the last one says why it stopped: " + row.stream().map(ChainGameTests::told).toList());
            place.check(says(RuneAnchorBlock.describe(place.player, row.get(ChalkWave.MOST_ANCHORS - 1)), "wave.mathmod.full"), "to whoever reads it");
        }).finish();
    }

    /** Both have a note, and then one of them wakes the other with its redstone instead. */
    @GameTest(template = "empty", timeoutTicks = 800)
    public static void twoAnchorsThatWakeEachOtherComeToRest(GameTestHelper helper) {
        Place place = new Place(helper, 3);
        RuneAnchorBlockEntity[] two = new RuneAnchorBlockEntity[2];
        int[] after = new int[2];
        place.then(() -> {
            place.mob(EntityType.PIG, 0, 6);
            two[0] = place.anchor(-3, 0, counts(Sign.NOTE));
            two[1] = place.anchor(3, 0, counts(Sign.NOTE));
            place.chalk(-2, 0, 2, 0);
            two[0].execute(place.level, place.player);
        }).then(OVER, () -> {
            place.check(acted(two[0]) == 1 && acted(two[1]) == 1, "one start, once each: " + acted(two[0]) + ", " + acted(two[1]));
            place.mob(EntityType.PIG, 0, 7);
            // Two of them, eight times, are enough for all of the dust.
            two[1].setDrawing(figure(Sign.SIGNAL, sign(Sign.CREATURES, 0), sign(Sign.COUNT, 0), null, null, sign(Sign.AMOUNT, 8)));
            fund(two[0]);
            fund(two[1]);
            // Another line from the first one, and dust from the second one to its end.
            place.chalk(-3, 1, -3, 4);
            place.trigger(-3, 4);
            BlockPos.betweenClosed(place.center.offset(3, 0, 1), place.center.offset(3, 0, 4)).forEach(pos -> place.level.setBlockAndUpdate(pos, Blocks.REDSTONE_WIRE.defaultBlockState()));
            BlockPos.betweenClosed(place.center.offset(-2, 0, 4), place.center.offset(2, 0, 4)).forEach(pos -> place.level.setBlockAndUpdate(pos, Blocks.REDSTONE_WIRE.defaultBlockState()));
            two[0].execute(place.level, place.player);
        }).then(150, () -> {
            place.check(acted(two[0]) == 2 && acted(two[1]) >= 1, "the redstone of the second one wakes the first one again: " + acted(two[0]) + ", " + acted(two[1]) + refused(two[0]) + refused(two[1]));
            after[0] = acted(two[0]);
            after[1] = acted(two[1]);
        }).then(150, () -> place.check(acted(two[0]) == after[0] && acted(two[1]) == after[1], "and there it ends: " + acted(two[0]) + ", " + acted(two[1])))
                .finish();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void aNoteWaitsAndARefusalGoesNoFurther(GameTestHelper helper) {
        Place place = new Place(helper, 4);
        RuneAnchorBlockEntity[] row = new RuneAnchorBlockEntity[3];
        place.then(() -> {
            place.mob(EntityType.PIG, 0, 6);
            Spot south = new Spot(0.0D, 1.0D);
            ChalkDrawing late = counts(Sign.NOTE).line(Spot.CENTER, south, false).drawing().mark(new Mark(south, Sign.TIME, 1)).drawing();
            row[0] = place.anchor(-6, 0, late);
            row[1] = place.anchor(0, 0, counts(Sign.NOTE));
            row[2] = place.anchor(6, 0, counts(Sign.NOTE));
            place.chalk(-5, 0, -1, 0);
            place.chalk(1, 0, 5, 0);
            place.check(row[0].circle().notice().filter(notice -> notice.delay() == 1).isPresent(), "one dot of time: " + row[0].circle() + late);
            row[0].execute(place.level, place.player);
        }).then(ChalkWave.WAIT_TICKS, () -> place.check(acted(row[0]) == 1 && acted(row[1]) == 0, "the note waits a second"))
        .then(OVER, () -> {
            place.check(acted(row[1]) == 1 && acted(row[2]) == 1, "and then goes on: " + acted(row[1]) + ", " + acted(row[2]));
            row[1].offerings().setStackInSlot(0, ItemStack.EMPTY);
            row[0].execute(place.level, place.player);
        }).then(OVER + ChalkWave.WAIT_TICKS, () -> {
            place.check(acted(row[0]) == 2 && acted(row[2]) == 1 && refused(row[1]).endsWith("payment"), "who cannot pay tells nobody: " + refused(row[1]));
            place.check(says(RuneAnchorBlock.describe(place.player, row[1]), "block.mathmod.rune_anchor.last_refused"), "and says why");
        }).finish();
    }

    /** Who started a wave is "I" to its end, and redstone is nobody. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void whoStartedAWaveIsStillThereAtItsEnd(GameTestHelper helper) {
        Place place = new Place(helper, 5);
        RuneAnchorBlockEntity[] two = new RuneAnchorBlockEntity[2];
        place.then(() -> {
            place.mob(EntityType.PIG, 0, 6);
            two[0] = place.anchor(-3, 0, counts(Sign.NOTE));
            two[1] = place.anchor(3, 0, jump(null));
            place.chalk(-2, 0, 2, 0);
            place.chalk(-3, 1, -3, 3);
            place.trigger(-3, 3);
            place.player.moveTo(place.center.getX() + 0.5D, place.center.getY(), place.center.getZ() + 3.5D);
            place.player.setDeltaMovement(Vec3.ZERO);
            two[0].execute(place.level, place.player);
        }).then(ChalkWave.STEP_TICKS + 1, () -> {
            place.check(acted(two[1]) == 1 && refused(two[1]).isEmpty(), "it acts on the player: " + refused(two[1]));
        }).then(OVER, () -> place.lever(-3, 4, true)).then(OVER, () -> place.check(acted(two[0]) == 2 && acted(two[1]) == 1 && refused(two[1]).endsWith("needs_player"), "but redstone is nobody: " + acted(two[0]) + ", " + acted(two[1]) + refused(two[1]))).finish();
    }

    /** As when the world is closed and opened again while a lever is on. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void aPoweredTriggerSleepsThroughALoadedWorld(GameTestHelper helper) {
        Place place = new Place(helper, 6);
        place.then(() -> {
            place.mob(EntityType.PIG, 0, 6);
            place.anchor(-3, 0, counts(Sign.NOTE));
            place.anchor(3, 0, counts(Sign.NOTE));
            place.chalk(-2, 0, 2, 0);
            place.trigger(0, 0);
            place.lever(0, 1, true);
        }).then(OVER, () -> {
            place.check(acted(place.at(-3, 0)) == 1 && acted(place.at(3, 0)) == 1, "the lever wakes both once: " + acted(place.at(-3, 0)) + ", " + acted(place.at(3, 0)));
            place.saveAndLoad();
            place.check(place.level.getBlockState(place.center).getValue(ChalkGlyphBlock.POWERED) && place.at(-3, 0).notes(), "the trigger is still on");
        }).then(OVER, () -> {
            place.check(acted(place.at(-3, 0)) == 1 && acted(place.at(3, 0)) == 1, "and wakes nobody by itself: " + acted(place.at(-3, 0)));
            place.lever(0, 1, false);
        }).then(() -> place.lever(0, 1, true))
        .then(OVER, () -> place.check(acted(place.at(-3, 0)) == 2 && acted(place.at(3, 0)) == 2, "the next start does: " + acted(place.at(-3, 0)) + ", " + acted(place.at(3, 0)) + refused(place.at(3, 0)) + refused(place.at(-3, 0)))).finish();
    }

    /** All in one tick, so that no other test meets another rule. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void theServerSaysWhomAutomaticMagicMayActOn(GameTestHelper helper) {
        Place place = new Place(helper, 7);
        ModConfigSpec.EnumValue<PeopleRule> option = MathModServerConfig.SPEC.getValues().get("automatic_magic.automaticMagicOnPeople");
        place.then(() -> {
            place.check(MathModServerConfig.automaticMagicOnPeople() == PeopleRule.ALTAR_OR_SIGNATURE, "the usual rule");
            RuneAnchorBlockEntity jump = place.anchor(-14, 14, jump(null));
            RuneAnchorBlockEntity roll = place.anchor(-14, 10, Lessons.of("roll").steps().getLast().after());
            place.player.moveTo(place.center.getX() - 11.5D, place.center.getY(), place.center.getZ() + 12.5D);
            place.check(!jump.trigger(place.level, null) && refused(jump).endsWith("needs_player"), "without a Roll nobody is there: " + refused(jump));
            place.chalk(-14, 11, -14, 13);
            roll.execute(place.level, place.player);
            place.check(roll.roll().has(place.player.getUUID()), "the player signs");
            for (PeopleRule rule : PeopleRule.values()) {
                option.set(rule);
                fund(jump);
                place.player.setDeltaMovement(Vec3.ZERO);
                boolean may = rule == PeopleRule.SIGNATURE || rule == PeopleRule.ALTAR_OR_SIGNATURE || rule == PeopleRule.ANYONE;
                ProgramExecutionResult automatic = jump.execute(place.level, null);
                place.check(automatic.success() == may && acted(jump) == (may ? 1 : 0) && place.player.getDeltaMovement().y > 0.1D == may, rule + " for a circle: " + automatic + place.player.getDeltaMovement());
                place.check(may || refused(jump).equals("automatic.mathmod.forbidden"), "it says that the server forbids it: " + refused(jump));
                place.check(jump.execute(place.level, place.player).success(), rule + " never stops a hand");
            }
            option.set(PeopleRule.SIGNATURE);
            place.player.moveTo(place.center.getX() - 13.5D, place.center.getY() + 60.0D, place.center.getZ() + 14.5D);
            place.check(!jump.execute(place.level, null).success() && refused(jump).equals("automatic.mathmod.nobody_near"), "who signed has to be near: " + refused(jump));

            // Without a Roll, and with nobody in reach at first.
            place.chalk(-14, 19, -14, 20);
            RuneAnchorBlockEntity loose = place.anchor(-14, 18, jump(null));
            fund(loose);
            option.set(PeopleRule.ANYONE);
            place.check(!loose.execute(place.level, null).success() && refused(loose).equals("automatic.mathmod.nobody_at_all"), "somebody has to be near: " + refused(loose));
            place.player.moveTo(place.center.getX() - 11.5D, place.center.getY(), place.center.getZ() + 16.5D);
            place.player.setDeltaMovement(Vec3.ZERO);
            option.set(PeopleRule.NOBODY);
            place.check(!loose.execute(place.level, null).success() && refused(loose).equals("automatic.mathmod.forbidden") && place.player.getDeltaMovement().y < 0.1D, "nobody means nobody: " + refused(loose));
            option.set(PeopleRule.ANYONE);
            place.check(loose.execute(place.level, null).success() && place.player.getDeltaMovement().y > 0.1D, "anyone needs no Roll: " + refused(loose));

            RuneAnchorBlockEntity altar = RitualGameTests.built(place.level, place.center, StructureGameTests.sample("rituals/correspondence_altar", "en_us", 0), Lessons.of("wake").steps().getLast().after());
            RitualGameTests.hold(place.level, place.center, Items.QUARTZ);
            for (boolean hand : new boolean[]{false, true}) {
                for (boolean signed : new boolean[]{false, true}) {
                    // Chalk from the Roll to the altar, or none.
                    BlockPos.betweenClosed(place.center.offset(-13, 0, 10), place.center.offset(0, 0, 10)).forEach(pos -> place.level.setBlockAndUpdate(pos, signed ? ModBlocks.CHALK_GLYPH.get().defaultBlockState() : Blocks.AIR.defaultBlockState()));
                    BlockPos.betweenClosed(place.center.offset(0, 0, 1), place.center.offset(0, 0, 9)).forEach(pos -> place.level.setBlockAndUpdate(pos, signed ? ModBlocks.CHALK_GLYPH.get().defaultBlockState() : Blocks.AIR.defaultBlockState()));
                    for (PeopleRule rule : PeopleRule.values()) {
                        option.set(rule);
                        fund(altar);
                        place.player.removeAllEffects();
                        place.player.moveTo(place.center.getX() + 2.5D, place.center.getY(), place.center.getZ() + 1.5D);
                        ProgramExecutionResult lit = altar.execute(place.level, hand ? place.player : null);
                        place.check(lit.success() && altar.ritual().lit(), "it lights: " + lit);
                        RitualGameTests.beats(place.level, altar, 2);
                        boolean may = hand || rule.allows(true, signed);
                        place.check(place.player.hasEffect(MobEffects.MOVEMENT_SPEED) == may, rule + ", signed " + signed + ", by hand " + hand + ": " + place.player.getActiveEffects());
                        List<Component> lines = RuneAnchorBlock.describe(place.player, altar);
                        boolean limits = !hand && !rule.allows(true, false);
                        place.check(says(lines, "automatic.mathmod.serves_you") == (limits && may) && says(lines, "automatic.mathmod.serves_not") == (limits && !may), rule + " is told to who reads it: " + lines);
                        place.check(!RitualGameTests.reloaded(place.level, altar).ritual().lit() == !altar.ritual().lit(), "and it is kept");
                        altar.execute(place.level, place.player);
                        place.check(!altar.ritual().lit(), "a hand puts it out");
                    }
                }
            }
            option.set(PeopleRule.USUAL);
        }).finish();
    }
}
