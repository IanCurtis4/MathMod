package com.mathmod.ruin;

import com.google.gson.JsonParser;
import com.mathmod.MathMod;
import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.ChalkGlyphBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.program.AnchorProgramPreset;
import com.mathmod.registry.ModBlocks;
import com.mathmod.runes.ProgramGraph;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Every block of a giant ruin: its shape by {@link GreatRuinShape}, and in the middle a floor with chalk that has one mistake. */
public final class GreatRuinPlan {
    // Safety, not balance.
    /** How far a wall or the floor goes down where the ground is lower, so that nothing floats. */
    public static final int FOUNDATION = 16;

    /** Layers over the floor that are cleared. */
    private static final int CLEAR = 6;
    /** From the middle to each of the four lights, both ways. */
    private static final int LIGHT = 5;
    /** From the middle to the edge of the floor, squared. */
    private static final int ROUND = GreatRuinShape.COURT * GreatRuinShape.COURT + 4;
    public static final BlockPos CHEST = new BlockPos(0, 0, 6);
    /** From the Anchor in the middle of the Hourglass to the other one. */
    public static final BlockPos OTHER = new BlockPos(-6, 0, 0);
    /** The block of chalk that the line between them lacks. */
    public static final BlockPos GAP = new BlockPos(-3, 0, 0);
    /** The symbol too many under the Dome. */
    public static final Mark ODD = new Mark(new Spot(0.0D, 4.0D), Sign.UP, 0);
    /** The point that nobody finds under the Meridians. The name is the same in every language. */
    public static final String LOST = "Vega";
    /** Ore in the floor of the Dome, all of it inside the line. */
    private static final List<BlockPos> ORES = List.of(new BlockPos(3, -1, -2), new BlockPos(-3, -1, 2), new BlockPos(2, -1, 3));
    /** In the triangle, a stand for armor: somebody for the theorem to throw, who does not walk away. */
    public static final BlockPos STAND = new BlockPos(1, 0, -1);
    /** Shards that the other Anchor of the Hourglass still has, for its own part. */
    private static final int LEFT_OVER = 8;
    /** The corners of the triangle in the Sum. The last one is not marked. */
    public static final List<BlockPos> CORNERS = List.of(new BlockPos(0, 0, -5), new BlockPos(4, 0, 3), new BlockPos(-4, 0, 3));

    private final GreatRuin ruin;
    private final GreatRuinRule rule;
    private final GreatRuinShape shape;
    private final Map<BlockPos, RuinPlan.Put> puts = new LinkedHashMap<>();
    private final BlockState wall;
    private final BlockState worn;
    private final BlockState cracked;
    private final BlockState accent;
    private final BlockState floor;

    public GreatRuinPlan(GreatRuin ruin, GreatRuinRule rule) {
        this.ruin = ruin;
        this.rule = rule;
        shape = new GreatRuinShape(ruin, rule);
        wall = RuinPlan.state(rule.blocks().wall());
        worn = RuinPlan.state(rule.blocks().worn());
        cracked = RuinPlan.state(rule.blocks().cracked());
        accent = RuinPlan.state(rule.blocks().accent());
        floor = RuinPlan.state(rule.blocks().floor());
        court();
    }

    public GreatRuinRule rule() {
        return rule;
    }

    public GreatRuinShape shape() {
        return shape;
    }

    /** What a piece of the world remembers, so that a changed file does not cut it in half. */
    public String save() {
        return rule.json(ruin).toString();
    }

    /** With a block or a name that is gone by now, the ruin goes on as the mod ships it. */
    public static GreatRuinPlan load(GreatRuin ruin, String saved) {
        try {
            GreatRuinRule rule = GreatRuinRule.parse(ruin, JsonParser.parseString(saved));
            return new GreatRuinPlan(ruin, rule);
        } catch (RuntimeException exception) {
            MathMod.LOGGER.warn("A giant ruin {} goes on with the rule of the mod: {}", ruin.id(), exception.getMessage());
            return new GreatRuinPlan(ruin, ruin.shipped());
        }
    }

    // ---- the middle

    private void court() {
        switch (ruin) {
            case DOME -> {
                anchor(BlockPos.ZERO, counting().mark(ODD).drawing());
                puts.put(new BlockPos(1, 0, 0), new RuinPlan.Put(RuinPlan.state("minecraft:redstone_lamp"), "", null, ""));
                ORES.forEach(ore -> puts.put(ore, new RuinPlan.Put(RuinPlan.state("minecraft:coal_ore"), "", null, "")));
            }
            case MERIDIANS -> anchor(BlockPos.ZERO, toward(LOST));
            case SUM -> {
                anchor(BlockPos.ZERO, null);
                for (int i = 0; i < CORNERS.size(); i++) {
                    line(CORNERS.get(i), CORNERS.get((i + 1) % CORNERS.size()));
                }
                for (BlockPos corner : CORNERS.subList(0, CORNERS.size() - 1)) {
                    puts.put(corner, chalk(true));
                }
            }
            case TOWERS -> anchor(BlockPos.ZERO, null);
            case HOURGLASS -> {
                anchor(BlockPos.ZERO, giving(Sign.SWIFTNESS).mark(new Mark(Spot.CENTER, Sign.NOTE, 0)).drawing());
                anchor(OTHER, giving(Sign.NIGHT_SIGHT));
                for (int x = OTHER.getX() + 1; x < 0; x++) {
                    BlockPos cell = new BlockPos(x, 0, 0);
                    if (!cell.equals(GAP)) {
                        puts.put(cell, chalk(false));
                    }
                }
            }
        }
        for (int east : new int[]{-LIGHT, LIGHT}) {
            for (int south : new int[]{-LIGHT, LIGHT}) {
                puts.put(new BlockPos(east, 0, south), new RuinPlan.Put(RuinPlan.state(rule.blocks().light()), "", null, ""));
            }
        }
        // Whoever reads begins on the left.
        puts.put(CHEST.west(2), new RuinPlan.Put(sign(), "", null, "was"));
        puts.put(CHEST.east(2), new RuinPlan.Put(sign(), "", null, "next"));
        puts.put(CHEST, new RuinPlan.Put(RuinPlan.state("minecraft:chest[facing=south]"), "", null, ""));
    }

    private BlockState sign() {
        return RuinPlan.state(rule.blocks().sign() + "[rotation=0]");
    }

    private void anchor(BlockPos at, ChalkDrawing drawing) {
        puts.put(at, new RuinPlan.Put(RuinPlan.state("mathmod:rune_anchor"), "", drawing, ""));
    }

    private static RuinPlan.Put chalk(boolean corner) {
        return new RuinPlan.Put(ModBlocks.CHALK_GLYPH.get().defaultBlockState().setValue(ChalkGlyphBlock.CORNER, corner), "", null, "");
    }

    /** Blocks of chalk from one corner to the next, each touching the one before. */
    private void line(BlockPos from, BlockPos to) {
        int steps = Math.max(Math.abs(to.getX() - from.getX()), Math.abs(to.getZ() - from.getZ()));
        for (int i = 0; i <= steps; i++) {
            puts.put(new BlockPos(Math.round(Mth.lerp((float) i / steps, from.getX(), to.getX())), 0, Math.round(Mth.lerp((float) i / steps, from.getZ(), to.getZ()))), chalk(false));
        }
    }

    /** The Dome counts the ore inside its line. There is always some in its floor, so nobody has to bring anything. */
    public static ChalkDrawing counting() {
        Spot[] corners = new Spot[5];
        for (int i = 0; i < corners.length; i++) {
            corners[i] = Spot.CENTER.at(3.0D, Math.PI * 2.0D * i / corners.length);
        }
        return ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(0.0D, -5.0D), false, ChalkColor.WHITE).drawing()
                .figure(new Shape(5, 1), Spot.CENTER, corners[0], false, ChalkColor.WHITE).drawing()
                .mark(new Mark(corners[0], Sign.ORE, 0)).drawing().mark(new Mark(corners[1], Sign.COUNT, 0)).drawing()
                .mark(new Mark(Spot.CENTER, Sign.SIGNAL, 0)).drawing();
    }

    public static ChalkDrawing toward(String name) {
        return new ChalkFunction(List.of(new Phrase(Phrase.Kind.PUSH, Spot.CENTER, List.of(new Answer.Symbol(Sign.SELF, 0), new Answer.Symbol(Sign.TOWARD, 0, name),
                new Answer.Symbol(Sign.IMPULSE, ChalkFunction.USUAL_DOTS)), null)), List.of(), 0.0D, 0.0D, Optional.empty()).drawing();
    }

    /** What the signs of the Towers ask for: the first function of the window, with a step for the way. */
    public static ChalkFunction stepping() {
        ChalkFunction first = ChalkFunction.FIRST;
        ChalkFunction.Slot where = first.slots().stream().filter(slot -> slot.question() == Phrase.Question.WHERE).findFirst().orElseThrow();
        return first.choices(where).stream().filter(choice -> choice.sign() == Sign.STEP).findFirst().orElseThrow().then();
    }

    /** A state for "I", in a square that leaves the four sides of its Anchor free for a line. */
    private static ChalkDrawing giving(Sign state) {
        Spot[] corners = new Spot[4];
        for (int i = 0; i < corners.length; i++) {
            corners[i] = Spot.CENTER.at(2.0D, Math.PI / 4.0D + Math.PI / 2.0D * i);
        }
        return ChalkDrawing.EMPTY.figure(new Shape(4, 1), Spot.CENTER, corners[0], false, ChalkColor.WHITE).drawing()
                .mark(new Mark(corners[0], Sign.SELF, 0)).drawing().mark(new Mark(corners[1], state, 0)).drawing()
                .mark(new Mark(corners[2], Sign.AMOUNT, 1)).drawing().mark(new Mark(corners[3], Sign.TIME, 2)).drawing();
    }

    // ---- the world

    /** From the lowest foundation to the top. */
    public BoundingBox box(BlockPos origin) {
        int reach = shape.reach();
        return new BoundingBox(origin.getX() - reach, origin.getY() - 1 - FOUNDATION, origin.getZ() - reach,
                origin.getX() + reach, origin.getY() + shape.height() - 1, origin.getZ() + reach);
    }

    /**
     * Puts up the part of the ruin that is inside these bounds, one column after another.
     *
     * @param taken what other structures have here. The walls leave it alone
     */
    public void place(WorldGenLevel level, BlockPos origin, BoundingBox bounds, RandomSource random, List<BoundingBox> taken) {
        BoundingBox box = box(origin);
        GreatRuinShape.Part[] column = new GreatRuinShape.Part[shape.height()];
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int left = GreatRuinShape.MOST_IN_CHUNK;
        for (int x = Math.max(box.minX(), bounds.minX()); x <= Math.min(box.maxX(), bounds.maxX()); x++) {
            for (int z = Math.max(box.minZ(), bounds.minZ()); z <= Math.min(box.maxZ(), bounds.maxZ()); z++) {
                int east = x - origin.getX();
                int south = z - origin.getZ();
                boolean some = shape.column(east, south, column);
                if (east * east + south * south <= ROUND) {
                    pave(level, origin, pos.set(x, origin.getY() - 1, z), column);
                }
                for (int y = 0; some && y < shape.height(); y++) {
                    pos.set(x, origin.getY() + y, z);
                    if (column[y] == GreatRuinShape.Part.NONE || !bounds.isInside(pos) || taken(taken, pos)) {
                        continue;
                    }
                    if (left-- == 0) {
                        MathMod.LOGGER.warn("A giant ruin {} at {} has more than {} blocks in one chunk, so a part of it is left out", ruin.id(), origin, GreatRuinShape.MOST_IN_CHUNK);
                        return;
                    }
                    level.setBlock(pos, column[y] == GreatRuinShape.Part.ACCENT ? accent : wall(pos), Block.UPDATE_CLIENTS);
                    if (y == 0) {
                        found(level, pos, taken);
                    }
                }
            }
        }
        furnish(level, origin, bounds, random);
    }

    private void pave(WorldGenLevel level, BlockPos origin, BlockPos.MutableBlockPos pos, GreatRuinShape.Part[] column) {
        level.setBlock(pos, floor, Block.UPDATE_CLIENTS);
        found(level, pos, List.of());
        for (int y = 0; y < CLEAR; y++) {
            pos.setY(origin.getY() + y);
            if (column[y] == GreatRuinShape.Part.NONE && !level.getBlockState(pos).isAir()) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    /** Goes down from a block to firm ground. */
    private void found(WorldGenLevel level, BlockPos.MutableBlockPos pos, List<BoundingBox> taken) {
        int top = pos.getY();
        for (int down = 1; down <= FOUNDATION; down++) {
            pos.setY(top - down);
            if (level.isOutsideBuildHeight(pos) || taken(taken, pos) || level.getBlockState(pos).isSolidRender(level, pos)) {
                break;
            }
            level.setBlock(pos, wall(pos), Block.UPDATE_CLIENTS);
        }
        pos.setY(top);
    }

    private static boolean taken(List<BoundingBox> taken, BlockPos pos) {
        for (BoundingBox box : taken) {
            if (box.isInside(pos)) {
                return true;
            }
        }
        return false;
    }

    private BlockState wall(BlockPos pos) {
        int pick = Math.floorMod((int) (Mth.getSeed(pos) >> 8), 10);
        return pick < 6 ? wall : pick < 9 ? worn : cracked;
    }

    private void furnish(WorldGenLevel level, BlockPos origin, BoundingBox bounds, RandomSource random) {
        List<BlockPos> lines = new ArrayList<>();
        puts.forEach((cell, put) -> {
            BlockPos pos = origin.offset(cell);
            if (!bounds.isInside(pos)) {
                return;
            }
            level.setBlock(pos, put.state(), Block.UPDATE_CLIENTS);
            if (put.state().is(ModBlocks.CHALK_GLYPH.get())) {
                lines.add(pos);
            }
            BlockEntity entity = level.getBlockEntity(pos);
            CompoundTag tag = RuinPlan.tag(put, ruin.key(), level.registryAccess());
            if (cell.equals(BlockPos.ZERO) && ruin == GreatRuin.DOME) {
                // The symbol too many is fresh chalk, or nobody could rub it out.
                tag.put(RuneAnchorBlockEntity.ANCIENT_TAG, AnchorDrawing.save(counting()));
            } else if (cell.equals(BlockPos.ZERO) && ruin == GreatRuin.SUM) {
                AnchorProgramPreset theorem = AnchorProgramPreset.FIGURE_SWEEP;
                tag.put(RuneAnchorBlockEntity.PROGRAM_TAG, ProgramGraph.CODEC.encodeStart(NbtOps.INSTANCE, theorem.graph()).getOrThrow());
                tag.putString(RuneAnchorBlockEntity.PROGRAM_PRESET_TAG, theorem.id());
            }
            if (cell.equals(OTHER) && ruin == GreatRuin.HOURGLASS) {
                ItemStackHandler shards = new ItemStackHandler(RuneAnchorBlockEntity.OFFERINGS);
                shards.setStackInSlot(0, new ItemStack(Items.AMETHYST_SHARD, LEFT_OVER));
                tag.put(RuneAnchorBlockEntity.OFFERINGS_TAG, shards.serializeNBT(level.registryAccess()));
            }
            if (entity != null && !tag.isEmpty()) {
                entity.loadWithComponents(tag, level.registryAccess());
            }
            if (cell.equals(CHEST) && entity instanceof RandomizableContainerBlockEntity container) {
                container.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(rule.chest())), random.nextLong());
            }
        });
        RuinPlan.join(level, lines);
        BlockPos stand = origin.offset(STAND);
        if (ruin == GreatRuin.SUM && bounds.isInside(stand)) {
            ArmorStand armor = new ArmorStand(level.getLevel(), stand.getX() + 0.5D, stand.getY(), stand.getZ() + 0.5D);
            armor.setYRot(30.0F);
            level.addFreshEntity(armor);
        }
    }
}
