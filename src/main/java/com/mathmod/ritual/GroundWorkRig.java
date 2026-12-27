package com.mathmod.ritual;

import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Clearable;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** For the tests of a {@link GroundWork}: an Anchor on a floor of its own, with a barrel under it and Remainder to pay. */
final class GroundWorkRig {
    static final int HEIGHT = 200;
    static final int FUNDS = 40;

    /** The start of the texts that it looks for. */
    private final String texts;
    private final GameTestHelper helper;
    final ServerLevel level;
    final BlockPos center;
    private final GameTestSequence steps;
    ServerPlayer player;
    RuneAnchorBlockEntity anchor;

    GroundWorkRig(GameTestHelper helper, String texts, int south, ChalkDrawing drawing) {
        this.texts = texts;
        this.helper = helper;
        level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        center = new BlockPos((origin.getX() & ~15) + 8, HEIGHT, ((origin.getZ() + south) & ~15) + 8);
        hold(true);
        steps = helper.startSequence()
                .thenWaitUntil(() -> chunks().forEach(chunk -> helper.assertTrue(level.isPositionEntityTicking(chunk.getMiddleBlockPosition(HEIGHT)), "the chunks are still loading")))
                .thenExecute(() -> {
                    BlockPos.betweenClosed(center.offset(-5, -1, -5), center.offset(5, -1, 5)).forEach(pos -> put(pos, Blocks.STONE_BRICKS));
                    put(center, ModBlocks.RUNE_ANCHOR.get());
                    put(center.below(), Blocks.BARREL);
                    put(center.below(2), ModBlocks.REMAINDER_CISTERN.get());
                    cistern().add(FUNDS);
                    anchor = (RuneAnchorBlockEntity) level.getBlockEntity(center);
                    anchor.setDrawing(drawing);
                    player = RitualGameTests.player(helper, center);
                    player.setNoGravity(true);
                });
    }

    private List<ChunkPos> chunks() {
        return ChunkPos.rangeClosed(new ChunkPos(center), 1).toList();
    }

    private void hold(boolean loaded) {
        chunks().forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, loaded));
    }

    GroundWorkRig then(int ticks, Runnable next) {
        steps.thenExecuteAfter(ticks, next);
        return this;
    }

    void done() {
        steps.thenExecute(() -> {
            BlockPos.betweenClosed(center.offset(-14, -4, -14), center.offset(14, 6, 14)).forEach(pos -> {
                Clearable.tryClear(level.getBlockEntity(pos));
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            });
            RitualGameTests.finish(level, center, player);
            level.getEntitiesOfClass(ItemEntity.class, new AABB(center).inflate(24.0D)).forEach(ItemEntity::discard);
            hold(false);
        }).thenSucceed();
    }

    void put(BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    /** Three ores in a row inside of stone. Only the first one can be seen. */
    List<BlockPos> vein() {
        BlockPos first = center.offset(6, 1, 0);
        BlockPos.betweenClosed(first.offset(0, -1, -1), first.offset(3, 1, 1)).forEach(pos -> put(pos, Blocks.STONE));
        List<BlockPos> vein = List.of(first, first.east(), first.east(2));
        vein.forEach(pos -> put(pos, Blocks.IRON_ORE));
        return vein;
    }

    int left(List<BlockPos> vein) {
        return count(Blocks.IRON_ORE, vein);
    }

    int count(Block block, List<BlockPos> places) {
        return (int) places.stream().filter(pos -> level.getBlockState(pos).is(block)).count();
    }

    Container barrel() {
        return (Container) level.getBlockEntity(center.below());
    }

    RemainderCisternBlockEntity cistern() {
        return (RemainderCisternBlockEntity) level.getBlockEntity(center.below(2));
    }

    /** @param item {@code null} for all */
    int stored(Item item) {
        int found = 0;
        for (int slot = 0; barrel() != null && slot < barrel().getContainerSize(); slot++) {
            ItemStack stack = barrel().getItem(slot);
            found += item == null || stack.is(item) ? stack.getCount() : 0;
        }
        return found;
    }

    int lying() {
        return level.getEntitiesOfClass(ItemEntity.class, new AABB(center).inflate(24.0D)).size();
    }

    ProgramExecutionResult touch() {
        return anchor.execute(level, player);
    }

    /** Without the time that a person needs to read. */
    void start() {
        says(anchor.ground().start(level, anchor, player), "started");
    }

    void beats(int beats) {
        for (int beat = 0; beat < beats; beat++) {
            anchor.beat(level);
        }
    }

    void untilDone() {
        for (int beat = 0; beat < 200 && anchor.ground().digs(); beat++) {
            beats(1);
        }
        check(!anchor.ground().digs(), "it comes to its end: " + anchor.ground().line());
    }

    String waits() {
        return anchor.ground().waits().map(why -> ((TranslatableContents) why.getContents()).getKey()).orElse("");
    }

    void says(ProgramExecutionResult result, String key) {
        check(result.messageKey().equals(texts + key), "it has to say " + key + ": " + result);
    }

    TranslatableContents key(List<Component> words, String key) {
        return words.stream().map(Component::getContents).filter(TranslatableContents.class::isInstance).map(TranslatableContents.class::cast)
                .filter(line -> line.getKey().equals(texts + key)).findFirst().orElse(null);
    }

    void check(boolean right, String why) {
        helper.assertTrue(right, why);
    }
}
