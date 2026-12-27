package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RitualSheetBlockEntity;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.errand.NetworkWords;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.ruin.ProofHouse;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Clearable;
import net.minecraft.world.Container;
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
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** One day in the {@link ProofHouse}. After somebody signed and lit both altars, nobody touches anything any more. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HouseGameTests {
    private static final int HEIGHT = 200;
    /** South of the places of the other tests. */
    private static final int SOUTH = 160 * 220;
    private static final int CHUNKS = 2;
    private static final int DAY = 24_000;
    /** Everything in the house that keeps something, or carries a sheet. Whatever else moves things would be a machine. */
    private static final Set<Block> KEEPS = Set.of(Blocks.CHEST, Blocks.FURNACE, Blocks.LIGHT_BLUE_BED);
    /** Units of Remainder at the start: a full Cistern. */
    private static final int SAVED = 64;

    private HouseGameTests() {
    }

    private static final class Home {
        private final GameTestHelper helper;
        private final ServerLevel level;
        private final BlockPos center;
        private final List<ServerPlayer> people = new ArrayList<>();
        private ServerPlayer owner;
        private long start;

        private Home(GameTestHelper helper) {
            this.helper = helper;
            level = helper.getLevel();
            BlockPos origin = helper.absolutePos(BlockPos.ZERO);
            center = new BlockPos((origin.getX() & ~15) + ProofHouse.IN_CHUNK, HEIGHT, ((origin.getZ() + SOUTH) & ~15) + ProofHouse.IN_CHUNK);
        }

        private void check(boolean right, String why) {
            helper.assertTrue(right, why);
        }

        private BlockPos at(BlockPos cell) {
            return center.offset(cell);
        }

        private RuneAnchorBlockEntity anchor(BlockPos cell) {
            return ProofHouse.anchor(level, at(cell));
        }

        private RemainderCisternBlockEntity cistern(BlockPos cell) {
            return ProofHouse.cistern(level, at(cell));
        }

        private ServerPlayer person() {
            ServerPlayer next = RitualGameTests.player(helper, center);
            next.setUUID(UUID.randomUUID());
            people.add(next);
            return next;
        }

        private void stands(Entity who, double x, double z) {
            who.moveTo(center.getX() + x + 0.5D, center.getY(), center.getZ() + z + 0.5D);
        }

        private void put(int slot, Item item, int count) {
            ((Container) level.getBlockEntity(at(ProofHouse.CHEST))).setItem(slot, new ItemStack(item, count));
        }

        private int stored(Item item) {
            return ((Container) level.getBlockEntity(at(ProofHouse.CHEST))).countItem(item) + ((Container) level.getBlockEntity(at(ProofHouse.SECOND_CHEST))).countItem(item);
        }

        private boolean open() {
            return level.getBlockState(at(ProofHouse.DOOR)).getValue(DoorBlock.OPEN);
        }

        private long lamps() {
            return ProofHouse.LAMPS.stream().filter(lamp -> level.getBlockState(at(lamp)).getValue(BlockStateProperties.LIT)).count();
        }

        private int remainder() {
            return cistern(ProofHouse.CISTERN).amount() + cistern(ProofHouse.ALTAR.below()).amount() + cistern(ProofHouse.GUARD.below()).amount();
        }

        private ItemEntity lies(Item item, int count, double x, double z, ServerPlayer thrower) {
            ItemEntity entity = thrower == null ? new ItemEntity(level, 0.0D, 0.0D, 0.0D, new ItemStack(item, count)) : thrower.drop(new ItemStack(item, count), false, true);
            stands(entity, x, z);
            entity.setDeltaMovement(Vec3.ZERO);
            if (thrower == null) {
                level.addFreshEntity(entity);
            }
            return entity;
        }

        private List<ChunkPos> chunks() {
            return ChunkPos.rangeClosed(new ChunkPos(center), CHUNKS).toList();
        }

        private boolean hour(int from, int to) {
            int hour = (int) Math.floorMod(level.getDayTime(), (long) DAY);
            return hour >= from && hour <= to;
        }

        /** What every sheet says that it is doing, for a test that fails. */
        private String all() {
            StringBuilder all = new StringBuilder();
            BlockPos.betweenClosedStream(at(ProofHouse.LOW), at(ProofHouse.HIGH)).forEach(pos -> {
                if (level.getBlockEntity(pos) instanceof RitualSheetBlockEntity sheet) {
                    all.append('\n').append(pos.subtract(center).toShortString()).append(' ')
                            .append(sheet.errand().map(errand -> errand.what().sign() + " " + errand.kind() + " " + (errand.stores() ? "store" : NetworkWords.report(level, pos, 0, errand).state())).orElse("says nothing"));
                }
            });
            return all.toString();
        }

        /** Not one block of redstone, and none that moves things by itself. */
        private void onlyMagic() {
            BlockPos.betweenClosedStream(at(ProofHouse.LOW), at(ProofHouse.HIGH)).forEach(pos -> {
                BlockState state = level.getBlockState(pos);
                boolean ours = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals(MathMod.MOD_ID);
                BlockEntity entity = level.getBlockEntity(pos);
                check(ours || !state.isSignalSource(), "no redstone: " + state);
                check(ours || entity == null || KEEPS.contains(state.getBlock()), "no machine: " + state);
                for (Direction side : Direction.values()) {
                    check(state.getSignal(level, pos, side) == 0, "nothing gives a signal: " + state);
                }
            });
            check(!level.hasNeighborSignal(at(ProofHouse.DOOR)), "the door obeys no redstone");
        }

        private void leave() {
            BlockPos.betweenClosed(at(ProofHouse.LOW), at(ProofHouse.HIGH)).forEach(pos -> {
                if (!level.getBlockState(pos).isAir()) {
                    Clearable.tryClear(level.getBlockEntity(pos));
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            });
            people.forEach(person -> level.removePlayerImmediately(person, Entity.RemovalReason.DISCARDED));
            level.getEntitiesOfClass(Entity.class, new AABB(center).inflate(40.0D), entity -> !(entity instanceof ServerPlayer)).forEach(Entity::discard);
            chunks().forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, false));
        }
    }

    @GameTest(template = "empty", timeoutTicks = DAY + 6_000)
    public static void aHouseLivesOneDayOfMagicAlone(GameTestHelper helper) {
        Home home = new Home(helper);
        home.chunks().forEach(chunk -> home.level.setChunkForced(chunk.x, chunk.z, true));
        ServerPlayer[] stranger = new ServerPlayer[1];
        Mob[] foe = new Mob[1];
        GameTestSequence day = helper.startSequence()
                .thenWaitUntil(() -> home.chunks().forEach(chunk -> helper.assertTrue(home.level.isPositionEntityTicking(chunk.getMiddleBlockPosition(HEIGHT)), "the chunks are still loading")))
                .thenExecute(() -> {
                    ProofHouse.plan().build(home.level, home.center);
                    home.cistern(ProofHouse.CISTERN).add(SAVED);
                    home.put(0, Items.RAW_IRON, 6);
                    home.put(1, Items.COAL, 32);
                    home.put(2, Items.OAK_LOG, 8);
                    home.owner = home.person();
                    ProgramExecutionResult lit = home.anchor(ProofHouse.CENTER).execute(home.level, home.owner);
                    home.check(lit.success(), "the Center must light: " + lit);
                    ProgramExecutionResult signed = home.anchor(ProofHouse.ROLL).execute(home.level, home.owner);
                    home.check(signed.success(), "the owner signs: " + signed);
                    home.stands(home.owner, -13, 9);
                })
                .thenExecuteAfter(100, () -> {
                    home.check(home.cistern(ProofHouse.ALTAR.below()).amount() == 8 && home.cistern(ProofHouse.GUARD.below()).amount() == 24,
                            "the network brings Remainder to the other Cisterns: " + home.all());
                    ProgramExecutionResult lit = home.anchor(ProofHouse.ALTAR).execute(home.level, home.owner);
                    home.check(lit.success() && home.anchor(ProofHouse.ALTAR).ritual().lit(), "the altar must light: " + lit);
                    home.start = home.level.getGameTime();
                    home.onlyMagic();
                })
                // From here on nobody touches anything.
                .thenExecuteAfter(60, () -> {
                    home.check(!home.open(), "nobody is near the door");
                    stranger[0] = home.person();
                    home.stands(stranger[0], -9, 9);
                })
                .thenExecuteAfter(60, () -> {
                    home.check(!home.open(), "it stays closed for a stranger");
                    home.stands(stranger[0], -13, 12);
                    home.stands(home.owner, -9, 9);
                })
                .thenExecuteAfter(60, () -> {
                    home.check(home.open(), "it opens for who signed: " + home.all());
                    home.onlyMagic();
                    home.stands(home.owner, 3, 7);
                })
                .thenExecuteAfter(60, () -> {
                    home.check(!home.open(), "and closes behind them");
                    home.check(home.owner.hasEffect(MobEffects.MOVEMENT_SPEED), "the altar serves who is at home");
                    home.lies(Items.WHEAT, 24, 9, 11, home.owner);
                    home.lies(Items.RAW_COPPER, 2, 11, 8, null);
                    home.lies(Items.DIAMOND, 1, 8, 9, stranger[0]);
                    foe[0] = EntityType.HUSK.create(home.level);
                    foe[0].removeFreeWill();
                    foe[0].setPersistenceRequired();
                    home.stands(foe[0], -10, 6);
                    home.level.addFreshEntity(foe[0]);
                })
                .thenWaitUntil(() -> home.check(foe[0].getY() > HEIGHT + 1.5D, "the guard throws a foe into the air: " + home.cistern(ProofHouse.GUARD.below()).amount() + " left, foe at " + foe[0].position() + " " + home.anchor(ProofHouse.GUARD).refusal() + home.all()))
                .thenExecute(() -> {
                    foe[0].discard();
                    home.check(home.cistern(ProofHouse.GUARD.below()).amount() < 24, "and it is paid");
                })
                .thenWaitUntil(() -> home.check(home.stored(Items.BREAD) == 8 && home.stored(Items.TORCH) >= 8 && home.stored(Items.OAK_PLANKS) >= 8 && home.stored(Items.STICK) >= 8,
                        "what fell to the floor became bread, and there are planks, sticks and torches: " + home.all()))
                .thenWaitUntil(() -> home.check(home.stored(Items.IRON_INGOT) == 6 && home.stored(Items.COPPER_INGOT) == 2, "all the ore is smelted: " + home.all()))
                .thenExecute(() -> {
                    home.check(home.stored(Items.WHEAT) == 0 && home.stored(Items.RAW_IRON) == 0 && home.stored(Items.RAW_COPPER) == 0, "nothing is left over");
                    home.check(home.stored(Items.DIAMOND) == 0 && home.level.getEntitiesOfClass(ItemEntity.class, new AABB(home.center).inflate(20.0D), item -> item.getItem().is(Items.DIAMOND)).size() == 1,
                            "what a stranger dropped stays theirs");
                })
                .thenWaitUntil(() -> home.check(home.hour(16_000, 20_000) && home.lamps() == ProofHouse.LAMPS.size(), "the lamps are lit in the night: " + home.lamps() + home.all()))
                .thenWaitUntil(() -> home.check(home.hour(2_000, 10_000) && home.lamps() == 0, "and out in the day: " + home.lamps()))
                .thenWaitUntil(() -> home.check(home.level.getGameTime() - home.start >= DAY, "the day is not over yet"))
                .thenExecute(() -> {
                    home.check(home.anchor(ProofHouse.CENTER).center().lit() && home.anchor(ProofHouse.ALTAR).ritual().shines(), "both altars still work");
                    home.check(home.owner.hasEffect(MobEffects.MOVEMENT_SPEED), "and serve");
                    home.check(home.cistern(ProofHouse.GUARD.below()).amount() == 24 && home.remainder() < SAVED && home.remainder() > SAVED / 2, "the network filled the Cistern of the guard again, and more than half is left: " + home.remainder());
                    home.onlyMagic();
                    home.stands(home.owner, -9, 9);
                })
                .thenExecuteAfter(60, () -> home.check(home.open(), "the door still knows who signed"))
                .thenExecute(home::leave);
        day.thenSucceed();
    }
}
