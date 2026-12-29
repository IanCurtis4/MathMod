package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieces;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.pace.Paces;
import com.mathmod.registry.ModBlocks;
import com.mathmod.solid.Node;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/** A pyramid of chalk over an Anchor, and the clocks of what is in it. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ShoalGameTests {
    private static final int HEIGHT = 160;
    private static final int LONG = 60;
    /** At seven dots. */
    private static final double PACE = 0.484D;
    private static final Node TOP = new Node(0, 6, 0);
    private static final List<Node> BASE = List.of(new Node(-4, 2, -4), new Node(4, 2, -4), new Node(4, 2, 4), new Node(-4, 2, 4));

    private ShoalGameTests() {
    }

    private static void put(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private static Arrow arrow(ServerLevel level, Vec3 at) {
        Arrow arrow = new Arrow(EntityType.ARROW, level);
        arrow.setPos(at);
        arrow.setNoGravity(true);
        arrow.setDeltaMovement(0.05D, 0.0D, 0.0D);
        level.addFreshEntity(arrow);
        return arrow;
    }

    @GameTest(template = "empty", batch = "shoal", timeoutTicks = 300)
    public static void whatGoesAlongTheFourthAxisLivesMoreSlowly(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos middle = new BlockPos((origin.getX() & ~15) + 8, HEIGHT, (origin.getZ() & ~15) + 8);
        List<Node> bars = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            bars.addAll(Node.between(BASE.get(i), BASE.get((i + 1) % 4)));
            bars.addAll(Node.between(BASE.get(i), TOP));
        }
        put(level, middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        put(level, middle.west(), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
        RemainderCisternBlockEntity cistern = (RemainderCisternBlockEntity) level.getBlockEntity(middle.west());
        List<Node> nodes = new ArrayList<>(BASE);
        nodes.add(TOP);
        nodes.forEach(node -> put(level, SolidPieces.place(middle, node), Blocks.DIAMOND_BLOCK.defaultBlockState()));
        bars.forEach(node -> put(level, SolidPieces.place(middle, node), ModBlocks.CHALK_BAR.get().defaultBlockState()));
        ServerPlayer player = RitualGameTests.player(helper, middle);
        player.setNoGravity(true);
        SolidPieces.fuse(level, anchor, SolidPieces.find(level, middle).form(), player);
        anchor.writeNode(TOP, new Mark(Spot.CENTER, Sign.OUTSIDE, 0));
        anchor.writeNode(BASE.get(2), new Mark(Spot.CENTER, Sign.CREATURES, 0));
        anchor.writeNode(BASE.get(0), new Mark(Spot.CENTER, Sign.AMOUNT, 7));

        Arrow slow = arrow(level, middle.getCenter().add(-1.0D, 3.0D, 1.5D));
        Arrow quick = arrow(level, middle.getCenter().add(-1.0D, 14.0D, 1.5D));
        Pig pig = RitualGameTests.pig(level, middle.offset(1, 3, -1));
        pig.setNoGravity(true);
        ItemEntity item = new ItemEntity(level, middle.getX() + 0.5D, middle.getY() + 2.5D, middle.getZ() - 1.5D, new ItemStack(Items.STICK), 0.0D, 0.0D, 0.0D);
        item.setNoGravity(true);
        item.setNeverPickUp();
        level.addFreshEntity(item);
        List<Entity> all = List.of(slow, quick, pig, item);

        helper.runAfterDelay(2, () -> {
            helper.assertTrue(!anchor.execute(level, player).success(), "without Remainder nothing goes");
            cistern.add(5);
            helper.assertTrue(anchor.execute(level, player).success() && anchor.slow().on() && cistern.amount() == 4, "one Remainder starts it: " + cistern.amount());
        });
        double[] from = new double[2];
        int[] age = new int[1];
        helper.runAfterDelay(6, () -> {
            from[0] = slow.getX();
            from[1] = quick.getX();
            age[0] = item.getAge();
            pig.setRemainingFireTicks(200);
        });
        helper.runAfterDelay(6 + LONG, () -> {
            helper.assertTrue(Math.abs(Paces.of(slow) - PACE) < 0.01D && Paces.of(quick) == 1.0D && Paces.of(player) == 1.0D, "only what is inside, and nobody who plays");
            int lived = item.getAge() - age[0];
            helper.assertTrue(Math.abs(lived - LONG * PACE) <= 2.0D, "an item gets older at half the pace: " + lived);
            int burnt = 200 - pig.getRemainingFireTicks();
            helper.assertTrue(Math.abs(burnt - LONG * PACE) <= 2.0D, "and a pig burns so: " + burnt);
            double part = (slow.getX() - from[0]) / (quick.getX() - from[1]);
            // An arrow gets slower on its way, and this one has more of its way before it.
            helper.assertTrue(part > 0.45D && part < 0.62D, "an arrow comes about half as far: " + part);
            helper.assertTrue(cistern.amount() == 4, "one Remainder lasts for minutes");
            helper.assertTrue(RitualGameTests.reloaded(level, anchor).slow().on(), "it is saved");
            helper.assertTrue(anchor.execute(level, player).success() && !anchor.slow().on(), "a touch ends it");
        });
        helper.runAfterDelay(9 + LONG, () -> {
            helper.assertTrue(all.stream().allMatch(entity -> Paces.of(entity) == 1.0D), "then all clocks go together again");
            all.forEach(Entity::discard);
            anchor.undoSolid();
            nodes.forEach(node -> put(level, SolidPieces.place(middle, node), Blocks.AIR.defaultBlockState()));
            bars.forEach(node -> put(level, SolidPieces.place(middle, node), Blocks.AIR.defaultBlockState()));
            put(level, middle.west(), Blocks.AIR.defaultBlockState());
            level.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(middle).inflate(12.0D)).forEach(ItemEntity::discard);
            RitualGameTests.finish(level, middle, player);
            helper.succeed();
        });
    }
}
