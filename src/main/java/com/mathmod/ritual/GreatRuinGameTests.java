package com.mathmod.ritual;

import com.mathmod.item.ChalkPurse;
import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.item.ChalkItem;
import com.mathmod.item.ChalkScribe;
import com.mathmod.item.LearnedShapes;
import com.mathmod.item.PlaceScribe;
import com.mathmod.knowledge.KnowledgeGrant;
import com.mathmod.knowledge.KnowledgeService;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import com.mathmod.ruin.GreatRuin;
import com.mathmod.ruin.GreatRuinPlan;
import com.mathmod.tables.Prices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Clearable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** The middle of each giant ruin as it is found, and its repair with one gesture of the chalk, paid with what is in its chest. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GreatRuinGameTests {
    private static final int HEIGHT = 200;
    /** South of the places of the small ruins and of the sanctuaries. */
    private static final int SOUTH = 160 * 180;
    private static final int PRESS_TICKS = 7;
    /** Enough for the floor and what is right around it. */
    private static final int CHUNKS = 2;

    private GreatRuinGameTests() {
    }

    private static final class Place {
        private final GameTestHelper helper;
        private final ServerLevel level;
        private final GreatRuin ruin;
        private final BlockPos origin;
        private final GameTestSequence steps;
        private ServerPlayer player;

        private Place(GameTestHelper helper, GreatRuin ruin) {
            this.helper = helper;
            this.ruin = ruin;
            level = helper.getLevel();
            BlockPos corner = helper.absolutePos(BlockPos.ZERO);
            origin = new BlockPos((corner.getX() & ~15) + 8, HEIGHT, ((corner.getZ() + SOUTH + 160 * ruin.ordinal()) & ~15) + 8);
            hold(true);
            steps = helper.startSequence()
                    .thenWaitUntil(() -> chunks().forEach(chunk -> helper.assertTrue(level.isPositionEntityTicking(chunk.getMiddleBlockPosition(HEIGHT)), "the chunks are still loading")))
                    .thenExecute(() -> {
                        GreatRuinPlan plan = new GreatRuinPlan(ruin, ruin.shipped());
                        chunks().forEach(chunk -> plan.place(level, origin, new BoundingBox(chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ(),
                                chunk.getMaxBlockX(), level.getMaxBuildHeight(), chunk.getMaxBlockZ()), RandomSource.create(1L), List.of()));
                        player = RitualGameTests.player(helper, origin);
                        stands(2.0D, 1.0D);
                    });
        }

        private List<ChunkPos> chunks() {
            return ChunkPos.rangeClosed(new ChunkPos(origin), CHUNKS).toList();
        }

        private void hold(boolean loaded) {
            chunks().forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, loaded));
        }

        private void check(boolean right, String why) {
            helper.assertTrue(right, ruin + ": " + why);
        }

        private Place then(Runnable next) {
            steps.thenExecuteAfter(PRESS_TICKS, next);
            return this;
        }

        private void stands(double x, double z) {
            player.moveTo(origin.getX() + 0.5D + x, origin.getY(), origin.getZ() + 0.5D + z);
            player.setDeltaMovement(Vec3.ZERO);
        }

        private RuneAnchorBlockEntity anchor() {
            return (RuneAnchorBlockEntity) level.getBlockEntity(origin);
        }

        private String said() {
            return String.valueOf(anchor().refusal());
        }

        /** Takes all that is in the chest, throws the amethyst beside the Anchor, and touches it: nothing happens and nothing is paid. */
        private Place found() {
            then(() -> {
                RandomizableContainerBlockEntity chest = (RandomizableContainerBlockEntity) level.getBlockEntity(origin.offset(GreatRuinPlan.CHEST));
                check(chest.getLootTable() != null, "nobody opened the chest before");
                chest.unpackLootTable(player);
                for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                    player.getInventory().add(chest.removeItemNoUpdate(slot));
                }
                check(player.getInventory().countItem(ModItems.FIELD_MANUSCRIPT.get()) == 1, "there is a manuscript in the chest");
                holds(Items.AMETHYST_SHARD);
                ItemEntity thrown = player.drop(player.getMainHandItem().copy(), false, true);
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                thrown.setPos(origin.getX() + 1.5D, origin.getY(), origin.getZ() - 0.5D);
                thrown.setDeltaMovement(Vec3.ZERO);
            });
            return this;
        }

        private Place refuses() {
            int[] before = new int[1];
            return then(() -> {
                before[0] = paid();
                touches();
            }).then(() -> check(!learned() && paid() == before[0], "with its mistake, it neither teaches nor takes anything"));
        }

        private int paid() {
            return level.getEntitiesOfClass(ItemEntity.class, new AABB(origin).inflate(8.0D), entity -> entity.getItem().is(Items.AMETHYST_SHARD)).stream().mapToInt(entity -> entity.getItem().getCount()).sum();
        }

        /** Something from the pockets, never out of thin air. */
        private void holds(Item item) {
            int slot = 0;
            while (slot < player.getInventory().items.size() && !player.getInventory().getItem(slot).is(item)) {
                slot++;
            }
            check(slot < player.getInventory().items.size(), "the player has " + item);
            ItemStack found = player.getInventory().getItem(slot);
            int hand = player.getInventory().selected;
            player.getInventory().setItem(slot, player.getInventory().getItem(hand));
            player.getInventory().setItem(hand, found);
        }

        /** A click on the floor, with what is in the hand. */
        private void clicks(double x, double z) {
            Vec3 point = Vec3.atBottomCenterOf(origin).add(x, 0.0D, z);
            player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(point, Direction.UP, BlockPos.containing(point).below(), false));
        }

        private void touches() {
            ItemStack held = player.getMainHandItem();
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atBottomCenterOf(origin.above()), Direction.UP, origin, false));
            player.setItemInHand(InteractionHand.MAIN_HAND, held);
        }

        private boolean learned() {
            return GreatRuinEpiphany.has(player, ruin);
        }

        /** The same touch now works, takes something and teaches all that the file says. */
        private Place works() {
            int[] before = new int[1];
            return then(() -> {
                before[0] = paid();
                touches();
                check(learned(), "mended, it teaches: " + said());
                for (KnowledgeGrant grant : ruin.shipped().grants()) {
                    check(KnowledgeService.get(player).knows(grant.kind(), grant.id()), "it teaches " + grant);
                }
                check(LearnedShapes.of(player).shapes().containsAll(ruin.shipped().figures()), "it teaches its figures");
                check(paid() < before[0], "and takes its price from " + before[0]);
            });
        }

        private void finish() {
            then(() -> {
                level.removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
                for (ChunkPos chunk : chunks()) {
                    BlockPos.betweenClosed(chunk.getMinBlockX(), HEIGHT - 1 - GreatRuinPlan.FOUNDATION, chunk.getMinBlockZ(), chunk.getMaxBlockX(), HEIGHT + 70, chunk.getMaxBlockZ()).forEach(pos -> {
                        if (!level.getBlockState(pos).isAir()) {
                            Clearable.tryClear(level.getBlockEntity(pos));
                            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                        }
                    });
                }
                level.getEntitiesOfClass(Entity.class, new AABB(origin).inflate(40.0D), entity -> !(entity instanceof ServerPlayer)).forEach(Entity::discard);
                hold(false);
            });
            steps.thenSucceed();
        }
    }

    /** Sneaking and chalk on the symbol too many. The ancient ones beside it stay. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void greatRuinOfTheDome(GameTestHelper helper) {
        Place place = new Place(helper, GreatRuin.DOME);
        place.found().refuses().then(() -> {
            place.holds(ModItems.CHALK.get());
            place.stands(1.0D, 3.0D);
            place.player.setShiftKeyDown(true);
            int marks = place.anchor().drawing().marks().size();
            place.clicks(0.0D, -3.0D);
            place.check(place.anchor().drawing().marks().size() == marks, "ancient chalk is not rubbed out");
            place.clicks(GreatRuinPlan.ODD.spot().x() + 0.1D, GreatRuinPlan.ODD.spot().z() - 0.1D);
            place.player.setShiftKeyDown(false);
            place.check(place.anchor().drawing().equals(GreatRuinPlan.counting()), "only the symbol too many is gone: " + place.anchor().drawing().marks());
            place.stands(2.0D, 1.0D);
        }).works().then(() -> place.check(place.level.getBlockState(place.origin.east()).getValue(RedstoneLampBlock.LIT), "the ore is inside, and the lamp says so")).finish();
    }

    /** White chalk in the air gives the name to a point. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void greatRuinOfTheMeridians(GameTestHelper helper) {
        Place place = new Place(helper, GreatRuin.MERIDIANS);
        place.found().refuses().then(() -> {
            place.holds(ModItems.CHALK.get());
            place.stands(7.0D, 0.0D);
            int chalk = ChalkPurse.count(place.player, ModItems.CHALK.get());
            PlaceScribe.write(place.player, false, GreatRuinPlan.LOST);
            place.check(ChalkPurse.count(place.player, ModItems.CHALK.get()) == chalk - Prices.BLOCKS_PER_SIGIL.count(), "the sigil is on the floor");
            place.stands(2.0D, 1.0D);
        }).works().then(() -> place.check(place.player.getDeltaMovement().x > 0.1D || place.player.getX() > place.origin.getX() + 2.6D, "it pushes to the east, where the point is: " + place.player.getDeltaMovement())).finish();
    }

    /** Chalk on the line asks, and the answer is a corner. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void greatRuinOfTheSum(GameTestHelper helper) {
        Place place = new Place(helper, GreatRuin.SUM);
        place.found().refuses().then(() -> {
            place.holds(ModItems.CHALK.get());
            BlockPos corner = GreatRuinPlan.CORNERS.getLast();
            place.stands(corner.getX() + 1.5D, corner.getZ() + 1.0D);
            ChalkItem.markLine(place.player, place.origin.offset(corner), true);
            place.stands(2.0D, 1.0D);
        }).works().then(() -> place.check(place.level.getEntitiesOfClass(ArmorStand.class, new AABB(place.origin.offset(GreatRuinPlan.STAND))).isEmpty(), "the stand is thrown")).finish();
    }

    /** The window writes the function that the signs tell, with the chalk of the chest. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void greatRuinOfTheTowers(GameTestHelper helper) {
        Place place = new Place(helper, GreatRuin.TOWERS);
        place.found().refuses().then(() -> {
            place.holds(ModItems.CHALK.get());
            ChalkScribe.write(place.player, place.origin, GreatRuinPlan.stepping(), true);
            place.check(!place.anchor().drawing().marks().isEmpty(), "there is enough chalk: " + ChalkPurse.count(place.player, ModItems.CHALK.get()));
        }).works().finish();
    }

    /** White chalk on the floor closes the line, and the other Anchor answers. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void greatRuinOfTheHourglass(GameTestHelper helper) {
        Place place = new Place(helper, GreatRuin.HOURGLASS);
        place.found().then(() -> {
            place.touches();
            place.check(!place.learned(), "the first one acts alone, and that is not the lesson: " + place.said());
        }).then(() -> {
            place.check(!place.player.hasEffect(MobEffects.NIGHT_VISION), "the note did not get there");
            place.holds(ModItems.CHALK.get());
            place.clicks(GreatRuinPlan.GAP.getX(), GreatRuinPlan.GAP.getZ());
            place.check(place.level.getBlockState(place.origin.offset(GreatRuinPlan.GAP)).is(ModBlocks.CHALK_GLYPH.get()), "the block that was missing");
            place.stands(-3.0D, 1.5D);
        }).works().then(() -> { }).then(() -> { }).then(() -> place.check(place.player.hasEffect(MobEffects.NIGHT_VISION), "the other one answers: " + ((RuneAnchorBlockEntity) place.level.getBlockEntity(place.origin.offset(GreatRuinPlan.OTHER))).refusal() + place.player.getActiveEffects())).finish();
    }
}
