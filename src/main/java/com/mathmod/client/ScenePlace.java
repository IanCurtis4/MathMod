package com.mathmod.client;

import com.mathmod.block.RitualSheetBlock;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkPlan;
import com.mathmod.registry.ModBlocks;
import com.mathmod.scene.RitualScene;
import java.util.stream.Stream;
import java.util.stream.Collectors;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;

/** The blocks of a scene and nothing around them, in full light. */
final class ScenePlace implements BlockAndTintGetter {
    /** Layers above the floor when no structure says how many matter. */
    private static final int PLAIN_HEIGHT = 1;
    /** Blocks between the outermost chalk and the edge of the floor. */
    private static final int MARGIN = 1;

    private final ClientLevel level;
    private final BlockPos middle;
    /** What stands on a plain floor, or {@code null} for a piece of the world. */
    @Nullable
    private final Stage stage;
    private final int reach;
    private final int low;
    private final int high;
    private final boolean round;
    /** Blocks of the world that this place shows as if they were gone. */
    private Set<BlockPos> gone = Set.of();
    /** From this layer on, only the piece in the air and what it reads show, so that no tree hides them. */
    private int clear = Integer.MAX_VALUE;
    private Set<BlockPos> read = Set.of();

    /** Blocks that stand nowhere in the world. */
    record Stage(Map<BlockPos, BlockState> blocks, Map<BlockPos, BlockEntity> entities) {
    }

    private ScenePlace(ClientLevel level, BlockPos middle, @Nullable Stage stage, int reach, int low, int high, boolean round) {
        this.level = level;
        this.middle = middle;
        this.stage = stage;
        this.reach = reach;
        this.low = low;
        this.high = high;
        this.round = round;
    }

    /** What stands around a drawing. One that has no place of its own here lies on a plain floor. */
    static ScenePlace of(ClientLevel level, RitualScene scene) {
        BlockPos middle = scene.pos();
        boolean here = !scene.sheet() && level.isLoaded(middle) && level.getBlockState(middle).is(ModBlocks.RUNE_ANCHOR.get());
        Stage stage = here ? null : new Stage(Map.of(middle, scene.sheet() ? carrier(level, middle) : ModBlocks.RUNE_ANCHOR.get().defaultBlockState()), Map.of());
        int high = scene.radius() == 0 ? PLAIN_HEIGHT : scene.height();
        int all = Math.max(high, scene.above().stream().flatMap(above -> above.nodes().stream()).mapToInt(told -> told.at().getY() - middle.getY() + 1).max().orElse(high));
        ScenePlace place = new ScenePlace(level, middle, stage, reach(scene), -1, all, scene.great().isPresent());
        place.clear = high;
        place.read = scene.above().stream().flatMap(above -> above.nodes().stream()).flatMap(told -> told.reads().stream()).flatMap(pos -> Stream.of(pos, pos.below())).collect(Collectors.toSet());
        return place;
    }

    /**
     * A round piece of the world.
     *
     * @param low  the lowest layer, counted from the middle
     * @param high the first layer that is left out above
     */
    static ScenePlace of(ClientLevel level, BlockPos middle, int reach, int low, int high) {
        return new ScenePlace(level, middle, null, reach, low, high, true);
    }

    /** Blocks that only a lesson has. */
    static ScenePlace of(ClientLevel level, BlockPos middle, Stage stage, int reach, int high) {
        return new ScenePlace(level, middle, stage, reach + MARGIN, -1, high, false);
    }

    /** Blocks from the middle to the edge of a model that holds the whole drawing. */
    static int reach(RitualScene scene) {
        double drawn = Math.max(Math.max(1.0D, scene.drawing().extent()), Math.max(new ChalkDrawing(scene.plan().strokes(), scene.plan().marks()).extent(), scene.plan().circle().map(ChalkPlan.Resize::to).orElse(0.0D)));
        int over = scene.above().stream().flatMap(above -> above.nodes().stream()).flatMap(told -> Stream.concat(Stream.of(told.at()), told.reads().stream()))
                .mapToInt(pos -> Math.max(Math.abs(pos.getX() - scene.pos().getX()), Math.abs(pos.getZ() - scene.pos().getZ()))).max().orElse(0);
        return Math.max(over, Math.max(scene.radius(), (int) Math.ceil(drawn))) + MARGIN;
    }

    /** The same place without some of its blocks. */
    ScenePlace without(Set<BlockPos> blocks) {
        ScenePlace place = new ScenePlace(level, middle, stage, reach, low, high, round);
        place.gone = Set.copyOf(blocks);
        place.clear = clear;
        place.read = read;
        return place;
    }

    int reach() {
        return reach;
    }

    /** Blocks from one edge to the other, whichever way the model is turned. */
    float across() {
        return (reach * 2 + 1) * (round ? 1.0F : Mth.SQRT_OF_TWO);
    }

    int low() {
        return low;
    }

    int high() {
        return high;
    }

    /** What a sheet hangs on stands in the middle of its drawing, as an Anchor would. */
    private static BlockState carrier(ClientLevel level, BlockPos sheet) {
        BlockState state = level.getBlockState(sheet);
        return state.getBlock() instanceof RitualSheetBlock
                ? level.getBlockState(sheet.relative(state.getValue(RitualSheetBlock.FACING).getOpposite())) : Blocks.AIR.defaultBlockState();
    }

    boolean holds(BlockPos pos) {
        int y = pos.getY() - middle.getY();
        return y >= low && y < high && Math.abs(pos.getX() - middle.getX()) <= reach && Math.abs(pos.getZ() - middle.getZ()) <= reach
                && (!round || Math.hypot(pos.getX() - middle.getX(), pos.getZ() - middle.getZ()) < reach + 0.5D);
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        if (!holds(pos) || gone.contains(pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        if (stage == null && pos.getY() - middle.getY() >= clear && !read.contains(pos) && !level.getBlockState(pos).is(ModBlocks.SOLID_PIECE.get())) {
            return Blocks.AIR.defaultBlockState();
        }
        return stage == null ? round ? seen(pos) : level.getBlockState(pos)
                : stage.blocks().getOrDefault(pos, (pos.getY() < middle.getY() ? Blocks.DEEPSLATE_TILES : Blocks.AIR).defaultBlockState());
    }

    /** A model that cuts through the ground must not tell where ores and buried chests are. */
    private BlockState seen(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || !secret(state)) {
            return state;
        }
        BlockState plain = Blocks.STONE.defaultBlockState();
        for (Direction side : Direction.values()) {
            BlockState beside = level.getBlockState(pos.relative(side));
            if (!beside.canOcclude()) {
                return state;
            }
            plain = secret(beside) ? plain : beside;
        }
        return plain;
    }

    private static boolean secret(BlockState state) {
        return state.is(Tags.Blocks.ORES) || state.hasBlockEntity();
    }

    ModelData data(BlockPos pos) {
        return stage == null ? level.getModelData(pos) : ModelData.EMPTY;
    }

    @Nullable
    @Override
    public BlockEntity getBlockEntity(BlockPos pos) {
        return !holds(pos) ? null : stage == null ? seen(pos).hasBlockEntity() ? level.getBlockEntity(pos) : null : stage.entities().get(pos);
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return getBlockState(pos).getFluidState();
    }

    @Override
    public float getShade(Direction direction, boolean shade) {
        return level.getShade(direction, shade);
    }

    @Override
    public LevelLightEngine getLightEngine() {
        return level.getLightEngine();
    }

    @Override
    public int getBrightness(LightLayer layer, BlockPos pos) {
        return level.getMaxLightLevel();
    }

    @Override
    public int getRawBrightness(BlockPos pos, int darkening) {
        return level.getMaxLightLevel();
    }

    @Override
    public int getBlockTint(BlockPos pos, ColorResolver resolver) {
        return level.getBlockTint(pos, resolver);
    }

    @Override
    public int getHeight() {
        return level.getHeight();
    }

    @Override
    public int getMinBuildHeight() {
        return level.getMinBuildHeight();
    }
}
