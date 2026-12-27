package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.cipher.WorldCiphers;
import com.mathmod.item.CipherScribe;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.WitnessPedestalBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.item.ChalkItem;
import com.mathmod.knowledge.KnowledgeDefinitions;
import com.mathmod.knowledge.KnowledgeKind;
import com.mathmod.knowledge.KnowledgeService;
import com.mathmod.registry.ModBlockEntities;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import com.mathmod.ruin.Ruin;
import com.mathmod.ruin.RuinPlan;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Each small ruin as it is found, and its repair by hand, with nothing but what lies in its chest and around it. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RuinGameTests {
    private static final int HEIGHT = 200;
    /** South of the places of the other tests. */
    private static final int SOUTH = 160 * 130;
    private static final int PRESS_TICKS = 7;
    private static final int CHUNKS = 2;
    private static final double MORNING = 0.125D;
    private static final double NOON = 0.25D;

    private RuinGameTests() {
    }

    private static final class Place {
        private final GameTestHelper helper;
        private final ServerLevel level;
        private final Ruin ruin;
        private final BlockPos origin;
        private final GameTestSequence steps;
        private final List<ServerPlayer> people = new ArrayList<>();
        private ServerPlayer player;

        private Place(GameTestHelper helper, Ruin ruin) {
            this(helper, ruin, ruin.ordinal());
        }

        /** @param number each test stands at a place of its own */
        private Place(GameTestHelper helper, Ruin ruin, int number) {
            this.helper = helper;
            this.ruin = ruin;
            level = helper.getLevel();
            BlockPos corner = helper.absolutePos(BlockPos.ZERO);
            origin = new BlockPos((corner.getX() & ~15) + 8, HEIGHT, ((corner.getZ() + SOUTH + 160 * number) & ~15) + 8);
            hold(true);
            steps = helper.startSequence()
                    .thenWaitUntil(() -> chunks().forEach(chunk -> helper.assertTrue(level.isPositionEntityTicking(chunk.getMiddleBlockPosition(HEIGHT)), "the chunks are still loading")))
                    .thenExecute(() -> {
                        // One chunk after another, as the world makes them.
                        chunks().forEach(chunk -> RuinPlan.of(ruin).place(level, origin, new BoundingBox(chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ(),
                                chunk.getMaxBlockX(), level.getMaxBuildHeight(), chunk.getMaxBlockZ()), RandomSource.create(1L)));
                        player = person();
                    });
        }

        private ServerPlayer person() {
            ServerPlayer next = RitualGameTests.player(helper, origin);
            if (!people.isEmpty()) {
                next.setUUID(UUID.randomUUID());
            }
            next.moveTo(origin.getX() + 1.5D, origin.getY(), origin.getZ() + 1.5D);
            people.add(next);
            return next;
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

        private RuneAnchorBlockEntity anchor(BlockPos cell) {
            return (RuneAnchorBlockEntity) level.getBlockEntity(origin.offset(cell));
        }

        private RuneAnchorBlockEntity anchor() {
            return anchor(BlockPos.ZERO);
        }

        private List<String> said() {
            return RitualGameTests.said(level, anchor());
        }

        /** Everything in the chest, into the pockets. */
        private void takes() {
            RandomizableContainerBlockEntity chest = (RandomizableContainerBlockEntity) level.getBlockEntity(origin.offset(RuinPlan.chest(ruin)));
            check(chest.getLootTable() != null, "nobody opened the chest before");
            chest.unpackLootTable(player);
            for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                player.getInventory().add(chest.removeItemNoUpdate(slot));
            }
            check(has(ModItems.FIELD_MANUSCRIPT.get()) == 1, "there is a manuscript in the chest");
        }

        private int has(Item item) {
            return player.getInventory().countItem(item);
        }

        /** Something from the pockets, never out of thin air. */
        private void holds(Item item) {
            int slot = 0;
            while (slot < player.getInventory().items.size() && (item == null ? !player.getInventory().getItem(slot).isEmpty() : !player.getInventory().getItem(slot).is(item))) {
                slot++;
            }
            check(slot < player.getInventory().items.size(), "the player has " + item);
            ItemStack found = player.getInventory().getItem(slot);
            int hand = player.getInventory().selected;
            player.getInventory().setItem(slot, player.getInventory().getItem(hand));
            player.getInventory().setItem(hand, found);
        }

        private void clicks(ServerPlayer who, Vec3 point, BlockPos pos) {
            who.gameMode.useItemOn(who, level, who.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(point, Direction.UP, pos, false));
        }

        /** An empty hand on a block. */
        private void touches(ServerPlayer who, BlockPos cell) {
            BlockPos pos = origin.offset(cell);
            if (who == player) {
                holds(null);
            }
            clicks(who, Vec3.atBottomCenterOf(pos.above()), pos);
        }

        private void puts(Item item, BlockPos cell) {
            BlockPos pos = origin.offset(cell);
            holds(item);
            if (!level.getBlockState(pos.below()).isAir()) {
                clicks(player, Vec3.atBottomCenterOf(pos), pos.below());
                return;
            }
            // Nothing is under it, so it goes on the side of what stands beside it.
            Direction side = Direction.Plane.HORIZONTAL.stream().filter(way -> !level.getBlockState(pos.relative(way)).isAir()).findFirst().orElseThrow();
            Vec3 point = Vec3.atBottomCenterOf(pos).relative(side, 0.5D).add(0.0D, 0.2D, 0.0D);
            player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(point, side.getOpposite(), pos.relative(side), false));
        }

        /** A click with an instrument or chalk on the floor around an Anchor, never exact. */
        private void draws(Item item, BlockPos anchor, Spot spot) {
            holds(item);
            Vec3 point = Vec3.atBottomCenterOf(origin.offset(anchor)).add(spot.x() + 0.1D, 0.0D, spot.z() - 0.1D);
            player.moveTo(point.x, point.y, point.z + 1.0D);
            clicks(player, point, BlockPos.containing(point).below());
        }

        private void breaks(BlockPos cell) {
            player.gameMode.destroyBlock(origin.offset(cell));
            level.getEntitiesOfClass(ItemEntity.class, new AABB(origin.offset(cell)).inflate(2.0D)).forEach(item -> {
                player.getInventory().add(item.getItem().copy());
                item.discard();
            });
        }

        private void throwsAll(Item item) {
            holds(item);
            ItemEntity entity = player.drop(player.getMainHandItem().copy(), false, true);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            entity.setPos(origin.getX() + 1.5D, origin.getY(), origin.getZ() - 0.5D);
            entity.setDeltaMovement(Vec3.ZERO);
        }

        private int lies(Item item) {
            return level.getEntitiesOfClass(ItemEntity.class, new AABB(origin).inflate(6.0D), entity -> entity.getItem().is(item)).stream().mapToInt(entity -> entity.getItem().getCount()).sum();
        }

        private String around(BlockPos cell) {
            StringBuilder all = new StringBuilder(anchor(cell) == null ? "no Anchor" : anchor(cell).drawing().toString());
            BlockPos.betweenClosedStream(cell.offset(-4, 0, -4), cell.offset(4, 5, 4)).map(BlockPos::immutable).filter(pos -> !level.getBlockState(origin.offset(pos)).isAir())
                    .forEach(pos -> all.append(' ').append(pos.toShortString()).append('=').append(level.getBlockState(origin.offset(pos)).getBlock().asItem()));
            return all.toString();
        }

        private boolean learned(ServerPlayer who) {
            String place = ruin.ritual().name().toLowerCase(Locale.ROOT);
            boolean epiphany = RitualEpiphany.has(who, ruin.ritual());
            check(WorldCiphers.taughtBy(place).stream().allMatch(cipher -> CipherScribe.book(who).byId(cipher.id()).isPresent() == epiphany), "its Cipher comes with the epiphany, and not before");
            return epiphany;
        }

        private void finish() {
            then(() -> {
                BlockPos.betweenClosed(origin.offset(-12, -14, -12), origin.offset(12, 12, 12)).forEach(pos -> {
                    if (!level.getBlockState(pos).isAir()) {
                        Clearable.tryClear(level.getBlockEntity(pos));
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    }
                });
                people.forEach(person -> level.removePlayerImmediately(person, Entity.RemovalReason.DISCARDED));
                level.getEntitiesOfClass(Entity.class, new AABB(origin).inflate(30.0D), entity -> !(entity instanceof ServerPlayer)).forEach(Entity::discard);
                hold(false);
            });
            steps.thenSucceed();
        }
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void ruinOfTheAltar(GameTestHelper helper) {
        Place place = new Place(helper, Ruin.CORRESPONDENCE);
        BlockPos odd = new BlockPos(0, 0, 0);
        List<BlockPos> wrong = new ArrayList<>();
        place.then(() -> {
            place.check(place.said().size() == 2, "one thing is wrong: " + place.said());
            for (BlockPos pos : BlockPos.betweenClosed(place.origin.offset(-4, 0, -4), place.origin.offset(4, 0, 4))) {
                if (place.level.getBlockEntity(pos) instanceof WitnessPedestalBlockEntity pedestal && !pedestal.item().is(Items.QUARTZ)) {
                    wrong.add(pos.subtract(place.origin));
                }
            }
            place.check(wrong.size() == 1, "one witness is another thing: " + wrong);
            place.takes();
            place.throwsAll(Items.AMETHYST_SHARD);
            place.touches(place.player, odd);
            place.check(!place.learned(place.player) && place.lies(Items.AMETHYST_SHARD) == 4, "broken, it neither teaches nor takes anything");
        }).then(() -> place.touches(place.player, wrong.getFirst()))
                .then(() -> {
                    place.holds(Items.QUARTZ);
                    BlockPos pos = place.origin.offset(wrong.getFirst());
                    place.clicks(place.player, Vec3.atBottomCenterOf(pos.above()), pos);
                    place.check(place.anchor().altar(place.level).orElseThrow().complete(), "now the four agree: " + place.said());
                }).then(() -> {
                    place.touches(place.player, odd);
                    place.check(place.learned(place.player) && !KnowledgeService.get(place.player).knows(KnowledgeKind.DISCOVERY, KnowledgeDefinitions.BOUND_MEASURE),
                            "lighting it teaches, and does not read the manuscript for anybody");
                    place.check(place.lies(Items.AMETHYST_SHARD) > 0, "the chest had enough to pay");
                });
        second(place);
        place.finish();
    }

    /** Somebody else comes later, puts it out and lights it again. */
    private static void second(Place place) {
        ServerPlayer[] other = new ServerPlayer[1];
        place.then(() -> {
            other[0] = place.person();
            place.touches(other[0], BlockPos.ZERO);
        }).then(() -> {
            if (!place.learned(other[0])) {
                place.touches(other[0], BlockPos.ZERO);
            }
            place.check(place.learned(other[0]), "a second person has a turn too");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void ruinOfTheChoir(GameTestHelper helper) {
        Place place = new Place(helper, Ruin.CHOIR);
        BlockPos voice = new BlockPos(4, 2, 4);
        place.then(() -> {
            place.check(place.said().equals(List.of("needs", "tune")), "one voice is out of tune: " + place.said());
            place.takes();
            place.throwsAll(Items.AMETHYST_SHARD);
            place.touches(place.player, BlockPos.ZERO);
            place.check(!place.learned(place.player) && place.lies(Items.AMETHYST_SHARD) == 4, "broken, it takes nothing");
        }).then(() -> place.touches(place.player, voice)).then(() -> place.touches(place.player, voice)).then(() -> {
            place.check(place.anchor().altar(place.level).orElseThrow().complete(), "two touches are enough: " + place.said());
            place.player.moveTo(place.origin.getX() + 1.5D, place.origin.getY(), place.origin.getZ() + 1.5D);
            place.touches(place.player, BlockPos.ZERO);
            place.check(place.learned(place.player), "it sings");
            place.check(place.player.getDeltaMovement().y > 0.5D, "and lifts: " + place.player.getDeltaMovement());
            place.check(!place.player.causeFallDamage(40.0F, 1.0F, place.level.damageSources().fall()), "without a hurt on the way down");
            ServerPlayer other = place.person();
            place.touches(other, BlockPos.ZERO);
            place.check(place.learned(other), "there is enough for a second person: " + place.lies(Items.AMETHYST_SHARD));
        }).finish();
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void ruinOfTheGnomon(GameTestHelper helper) {
        Place place = new Place(helper, Ruin.GNOMON);
        place.then(() -> {
            place.check(place.said().equals(List.of("needs", "covered")), "only the roof is wrong: " + place.said());
            place.takes();
            place.check(!place.anchor().gnomon().beat(place.level, place.origin, place.anchor(), MORNING), "no shadow under a roof");
            place.breaks(new BlockPos(0, 5, -4));
            place.anchor().gnomon().forget();
            place.check(place.anchor().altar(place.level).orElseThrow().complete(), "one slab is enough: " + place.said());
            place.touches(place.player, BlockPos.ZERO);
            place.check(!place.learned(place.player), "the sun did not go by yet");
            place.check(place.anchor().gnomon().beat(place.level, place.origin, place.anchor(), MORNING)
                    && place.anchor().gnomon().beat(place.level, place.origin, place.anchor(), NOON), "two hours are marked");
        }).then(() -> {
            place.touches(place.player, BlockPos.ZERO);
            place.check(place.learned(place.player), "an angle was measured");
            ServerPlayer other = place.person();
            place.touches(other, BlockPos.ZERO);
            place.check(place.learned(other), "the shadows stay for whoever comes later");
        }).finish();
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void ruinOfTheLathe(GameTestHelper helper) {
        Place place = new Place(helper, Ruin.LATHE);
        place.then(() -> {
            place.touches(place.player, BlockPos.ZERO);
            place.check(place.anchor().execute(place.level, place.player).messageKey().endsWith("two_moulds"), "the two sides differ: " + place.said());
            
            place.breaks(RuinPlan.mistake());
        }).then(() -> {
            place.takes();
            // It was only a look: all of it goes back, but for what the player holds.
            int planks = place.has(Items.SPRUCE_PLANKS);
            place.throwsAll(Items.AMETHYST_SHARD);
            RandomizableContainerBlockEntity barrel = (RandomizableContainerBlockEntity) place.level.getBlockEntity(place.origin.offset(RuinPlan.chest(Ruin.LATHE)));
            barrel.setItem(0, new ItemStack(Items.SPRUCE_PLANKS, planks));
            place.player.getInventory().clearOrCountMatchingItems(item -> item.is(Items.SPRUCE_PLANKS), -1, place.player.inventoryMenu.getCraftSlots());
            place.touches(place.player, BlockPos.ZERO);
            place.check(place.anchor().lathe().turns(), "one mould, and it turns: " + place.said());
            RitualGameTests.beats(place.level, place.anchor(), 6);
            place.check(place.learned(place.player), "the ring is whole: " + barrel.countItem(Items.SPRUCE_PLANKS) + " planks are left");
            ServerPlayer other = place.person();
            place.touches(other, BlockPos.ZERO);
            place.check(place.learned(other), "a whole piece teaches whoever touches its Lathe");
        }).finish();
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void ruinOfTheCenter(GameTestHelper helper) {
        Place place = new Place(helper, Ruin.NETWORK);
        place.then(() -> {
            place.check(place.said().stream().noneMatch(line -> line.startsWith("pedestals")), "the witnesses are there: " + place.said());
            place.touches(place.player, BlockPos.ZERO);
            place.check(!place.learned(place.player), "three corners are no center");
            place.takes();
        });
        for (var part : RuinPlan.fallen().entrySet().stream().sorted(Comparator.comparingInt(part -> part.getKey().getY())).toList()) {
            place.then(() -> {
                place.puts(part.getValue().getBlock().asItem(), part.getKey());
                BlockState there = place.level.getBlockState(place.origin.offset(part.getKey()));
                place.check(there.is(part.getValue().getBlock()), "it can be put where it was: " + part + there);
            });
        }
        place.then(() -> {
            place.check(place.anchor().altar(place.level).orElseThrow().complete(), "four equal corners: " + place.said());
            place.touches(place.player, BlockPos.ZERO);
            place.check(place.learned(place.player), "the center is lit");
        });
        second(place);
        place.finish();
    }

    @GameTest(template = "empty", timeoutTicks = 2400)
    public static void ruinOfTheTriangulation(GameTestHelper helper) {
        Place place = new Place(helper, Ruin.TRIANGULATION);
        BlockPos west = new BlockPos(-5, 0, 0);
        BlockPos east = new BlockPos(5, 0, 0);
        BlockPos thin = new BlockPos(0, 0, 2);
        BlockPos wide = thin.south(4);
        List<Moved> gate = new ArrayList<>();
        place.then(() -> {
            for (BlockPos corner : List.of(west, east, thin)) {
                place.touches(place.player, corner);
                place.check(place.anchor(corner).altar(place.level).filter(RitualAltar::complete).isPresent(), "each corner stands: " + corner + place.around(corner));
            }
            place.check(!place.learned(place.player) && TriangulationNet.of(place.level).at(place.origin.offset(thin)).isPresent(), "three corners, and no triangle");
            place.takes();
            place.holds(Items.STONE_PICKAXE);
            for (int y = 6; y >= 0; y--) {
                for (int z = -3; z <= 3; z++) {
                    BlockPos cell = thin.offset(0, y, z);
                    BlockState state = place.level.getBlockState(place.origin.offset(cell));
                    if (!state.isAir()) {
                        gate.add(new Moved(cell.south(4), state.getBlock().asItem()));
                    }
                }
            }
        });
        place.then(() -> {
            for (Moved moved : gate) {
                place.holds(Items.STONE_PICKAXE);
                place.breaks(moved.cell().north(4));
            }
            place.check(place.has(Items.QUARTZ) == 2 && place.has(ModBlocks.RUNE_ANCHOR.get().asItem()) == 1, "all of it comes along: " + gate + place.player.getInventory().items);
            for (Moved moved : gate.reversed()) {
                place.puts(moved.item(), moved.cell());
                place.check(place.level.getBlockState(place.origin.offset(moved.cell())).is(Block.byItem(moved.item())), "it stands again: " + moved);
            }
        });
        for (int side : new int[]{-1, 1}) {
            place.then(() -> {
                BlockPos.betweenClosedStream(place.origin.offset(wide).offset(-4, 0, -4), place.origin.offset(wide).offset(4, 0, 4))
                        .filter(pos -> place.level.getBlockEntity(pos) instanceof WitnessPedestalBlockEntity pedestal && pedestal.item().isEmpty())
                        .findFirst().map(BlockPos::immutable).ifPresent(pos -> {
                            place.holds(Items.QUARTZ);
                            place.clicks(place.player, Vec3.atBottomCenterOf(pos.above()), pos);
                        });
            });
        }
        ChalkDrawing taught = RuinPlan.sightLine();
        place.then(() -> place.draws(ModItems.RULER.get(), wide, new Spot(-2.0D, 0.0D)))
                .then(() -> place.draws(ModItems.RULER.get(), wide, new Spot(2.0D, 0.0D)));
        for (Mark mark : taught.marks()) {
            place.then(() -> {
                place.draws(ModItems.CHALK.get(), wide, mark.spot());
                ChalkItem.drawSign(place.player, place.origin.offset(wide), mark.spot(), mark.sign(), mark.dots(), "");
            });
        }
        place.then(() -> {
            place.check(place.anchor(wide).drawing().marks().size() == 2 && place.anchor(wide).altar(place.level).filter(RitualAltar::complete).isPresent(),
                    "the third corner stands again: " + place.anchor(wide).drawing());
            for (Item item : List.of(Items.AMETHYST_SHARD, Items.ENDER_PEARL)) {
                place.throwsAll(item);
                place.level.getEntitiesOfClass(ItemEntity.class, new AABB(place.origin).inflate(6.0D), entity -> entity.getItem().is(item)).getFirst()
                        .setPos(Vec3.atBottomCenterOf(place.origin.offset(wide)).add(1.0D, 0.0D, 0.0D));
            }
        }).then(() -> place.touches(place.player, west)).then(() -> place.touches(place.player, east)).then(() -> {
            place.touches(place.player, wide);
            place.check(place.learned(place.player), "the triangle is closed");
            ServerPlayer other = place.person();
            place.touches(other, west);
            place.check(place.learned(other), "any corner of it teaches");
        }).then(() -> List.of(west, east, wide).forEach(corner -> TriangulationNet.of(place.level).remove(place.origin.offset(corner)))).finish();
    }

    private record Moved(BlockPos cell, Item item) {
    }

    @GameTest(template = "empty")
    public static void ruinOfEachKindIsSmall(GameTestHelper helper) {
        for (Ruin ruin : Ruin.values()) {
            RuinPlan plan = RuinPlan.of(ruin);
            BoundingBox box = plan.box(BlockPos.ZERO);
            helper.assertTrue(box.getXSpan() <= 17 && box.getZSpan() <= 17, ruin + " is no wider than 17 blocks: " + box);
            for (BlockPos pos : BlockPos.betweenClosed(-12, -2, -12, 12, 12, 12)) {
                helper.assertTrue(plan.at(pos) == null || box.isInside(pos) && plan.floor().contains(pos.atY(0)), ruin + " has a floor under everything: " + pos);
            }
            helper.assertTrue(plan.verge().isEmpty() == (ruin != Ruin.TRIANGULATION), ruin + " reads only its own floor: " + plan.verge());
            helper.assertTrue(plan.verge().stream().allMatch(pos -> Math.abs(pos.getX()) == 9), ruin + " bares one row on each side: " + plan.verge());
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void oldChalkStays(GameTestHelper helper) {
        Place place = new Place(helper, Ruin.CORRESPONDENCE, Ruin.values().length);
        place.then(() -> {
            RuneAnchorBlockEntity anchor = place.anchor();
            ChalkDrawing before = anchor.drawing();
            place.check(anchor.isAncient() && RitualGameTests.reloaded(place.level, anchor).isAncient(), "the chalk of a ruin is old, also after a restart");
            Mark mark = before.marks().getFirst();
            place.player.getInventory().add(new ItemStack(ModItems.CHALK.get(), 8));
            place.player.setShiftKeyDown(true);
            place.draws(ModItems.CHALK.get(), BlockPos.ZERO, mark.spot());
            place.player.setShiftKeyDown(false);
            place.check(anchor.drawing().equals(before), "chalk does not take it away: " + anchor.drawing());
            rains(place, anchor);
            place.check(anchor.drawing().equals(before), "nor does the rain: " + anchor.drawing());

            // The same chalk, but new.
            place.level.removeBlock(place.origin, false);
            place.level.setBlockAndUpdate(place.origin, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            RuneAnchorBlockEntity fresh = place.anchor();
            fresh.setDrawing(before);
            place.check(!fresh.isAncient(), "the old chalk does not come along");
            place.player.setShiftKeyDown(true);
            place.draws(ModItems.CHALK.get(), BlockPos.ZERO, mark.spot());
            place.player.setShiftKeyDown(false);
            place.check(!fresh.drawing().equals(before), "new chalk can be taken away");
            rains(place, fresh);
            place.check(fresh.drawing().isEmpty(), "and the rain washes it: " + fresh.drawing());
        }).finish();
    }

    private static void rains(Place place, RuneAnchorBlockEntity anchor) {
        var rule = place.level.getGameRules().getRule(GameRules.RULE_RANDOMTICKING);
        int ticks = rule.get();
        long now = place.level.getGameTime();
        float rain = place.level.getRainLevel(1.0F);
        try {
            biome(place, "plains");
            rule.set(4096, place.level.getServer());
            place.level.setRainLevel(1.0F);
            // The floor is only looked at every few ticks.
            for (int tick = 0; tick < 1200; tick++) {
                ((ServerLevelData) place.level.getLevelData()).setGameTime(now + tick);
                anchor.getBlockState().getTicker(place.level, ModBlockEntities.RUNE_ANCHOR.get()).tick(place.level, place.origin, anchor.getBlockState(), anchor);
            }
        } finally {
            ((ServerLevelData) place.level.getLevelData()).setGameTime(now);
            rule.set(ticks, place.level.getServer());
            place.level.setRainLevel(rain);
        }
    }

    /** The rain of the world is not the rain of a desert, and the Gnomon looks at the place where it stands. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void theGnomonLooksAtTheRainOfItsPlace(GameTestHelper helper) {
        Place place = new Place(helper, Ruin.GNOMON, Ruin.values().length + 1);
        place.then(() -> {
            place.level.setBlockAndUpdate(place.origin.offset(0, 5, -4), Blocks.AIR.defaultBlockState());
            float rain = place.level.getRainLevel(1.0F);
            try {
                place.level.setRainLevel(1.0F);
                biome(place, "plains");
                place.anchor().gnomon().forget();
                place.check(!place.anchor().gnomon().beat(place.level, place.origin, place.anchor(), MORNING), "no shadow in the rain of the plains");
                place.check(place.anchor().execute(place.level, place.player).messageKey().endsWith("gnomon.rain"), "and it says why");
                biome(place, "desert");
                place.check(place.anchor().gnomon().beat(place.level, place.origin, place.anchor(), MORNING), "it is dry in the desert, whatever falls elsewhere");
                place.check(place.anchor().execute(place.level, place.player).messageKey().endsWith("gnomon.waits"), "only the next hour is missing");
                place.level.setRainLevel(0.0F);
                biome(place, "plains");
                place.check(place.anchor().gnomon().beat(place.level, place.origin, place.anchor(), NOON), "on a dry day it goes on in the plains");
            } finally {
                place.level.setRainLevel(rain);
            }
        }).finish();
    }

    private static void biome(Place place, String biome) {
        BlockPos low = place.origin.offset(-8, -8, -8);
        BlockPos high = place.origin.offset(8, 8, 8);
        place.level.getServer().getCommands().performPrefixedCommand(place.level.getServer().createCommandSourceStack().withLevel(place.level).withSuppressedOutput(),
                "fillbiome " + low.getX() + " " + low.getY() + " " + low.getZ() + " " + high.getX() + " " + high.getY() + " " + high.getZ() + " minecraft:" + biome);
        place.check(place.level.getBiome(place.origin).unwrapKey().orElseThrow().location().getPath().equals(biome), "the biome is " + biome);
    }
}
