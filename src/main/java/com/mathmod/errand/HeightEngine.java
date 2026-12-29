package com.mathmod.errand;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.Mark;
import com.mathmod.errand.ErrandReport.State;
import com.mathmod.item.Matters;
import com.mathmod.physics.PhysicalProfiles;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.registries.datamaps.DataMapType;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Makes energy out of blocks that fall from an Anchor to the next one below it: weight times height. Height carries no disorder, so
 * nothing of it is lost. But each fall wears the block, or an elevator would turn one block into energy without an end.
 */
public final class HeightEngine {
    /** What a block is after it fell. One without an entry is lost. */
    public static final DataMapType<Block, Block> WEAR = DataMapType.builder(ResourceLocation.fromNamespaceAndPath(MathMod.MOD_ID, "fall_wear"), Registries.BLOCK, BuiltInRegistries.BLOCK.byNameCodec())
            .synced(BuiltInRegistries.BLOCK.byNameCodec(), false).build();
    /** More steps than this are a ring in somebody's file. */
    private static final int MOST_WEAR = 16;

    /** @param blocks how far it is down to the next Anchor, or 0 */
    private record Shaft(int blocks, State trouble) {
    }

    private HeightEngine() {
    }

    private static Shaft shaft(Level level, BlockPos pos) {
        for (int down = 1; down <= Ranges.ENGINE_FALL.count(); down++) {
            BlockPos below = pos.below(down);
            if (!level.isLoaded(below)) {
                break;
            }
            if (level.getBlockEntity(below) instanceof RuneAnchorBlockEntity) {
                return new Shaft(down, null);
            }
            BlockState state = level.getBlockState(below);
            if (!state.getCollisionShape(level, below).isEmpty() || !state.getFluidState().isEmpty()) {
                return new Shaft(0, State.IN_THE_WAY);
            }
        }
        return new Shaft(0, State.NO_LANDING);
    }

    /** The energy of one block that falls so far. */
    public static int energy(Block block, int blocks) {
        return (int) (PhysicalProfiles.resolve(block.defaultBlockState()).physicalMass() * blocks * Prices.ENGINE_HEIGHT.count());
    }

    /** What a block is after it fell, or empty when nothing is left. Blocks that wear into each other in a ring would never end. */
    public static Optional<Block> worn(Block block) {
        Block next = next(block);
        Block last = next;
        for (int step = 0; last != null; step++) {
            if (last == block || step == MOST_WEAR) {
                return Optional.empty();
            }
            last = next(last);
        }
        return Optional.ofNullable(next);
    }

    private static Block next(Block block) {
        return block.builtInRegistryHolder().getData(WEAR);
    }

    /** Lets one block fall. @return why not, or {@code null} */
    static ErrandReport drop(Level level, BlockPos pos, ItemStore store, Mark from, int dear, Purse purse, Consumer<ItemStack> lost) {
        Shaft shaft = shaft(level, pos);
        if (shaft.trouble != null) {
            return ErrandReport.of(shaft.trouble);
        }
        List<IItemHandler> inventories = store.open(level);
        // What has a name or something inside is kept, as in the other engine.
        ItemStack falls = ItemStock.of(inventories).kinds().keySet().stream().filter(kind -> kind.getComponentsPatch().isEmpty()
                && kind.getItem() instanceof BlockItem item && Matters.block(from).test(item.getBlock().defaultBlockState())).findFirst().orElse(null);
        if (falls == null) {
            return ErrandReport.missing(from.matter());
        }
        Block block = ((BlockItem) falls.getItem()).getBlock();
        int gives = energy(block, shaft.blocks) / dear;
        if (gives <= 0) {
            return ErrandReport.of(State.NO_WEIGHT);
        }
        if (Carrier.take(inventories, falls, 1).isEmpty()) {
            return ErrandReport.missing(from.matter());
        }
        worn(block).map(ItemStack::new).filter(left -> !left.isEmpty()).ifPresent(left -> {
            ItemStack over = Carrier.put(inventories, left);
            if (!over.isEmpty()) {
                lost.accept(over);
            }
        });
        purse.embers((int) Math.min(Integer.MAX_VALUE, (long) purse.embers() + gives));
        return null;
    }

    /** The blocks of the last second, on their way and where they land. */
    public static void show(ServerLevel level, BlockPos pos, Errand errand) {
        int blocks = shaft(level, pos).blocks;
        Block block = named(errand);
        if (blocks == 0 || block == null) {
            return;
        }
        BlockState state = block.defaultBlockState();
        BlockPos lands = pos.below(blocks - 1);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5D, pos.getY() - 0.2D, pos.getZ() + 0.5D, 6, 0.15D, 0.05D, 0.15D, 0.0D);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), lands.getX() + 0.5D, lands.getY() + 0.1D, lands.getZ() + 0.5D, 12, 0.25D, 0.05D, 0.25D, 0.1D);
        level.playSound(null, lands, state.getSoundType(level, lands, null).getFallSound(), SoundSource.BLOCKS, 0.6F, 0.7F);
    }

    /** What one block gives here, for somebody who looks at the drawing. */
    public static Component describe(ServerLevel level, BlockPos pos, Errand errand) {
        Shaft shaft = shaft(level, pos);
        Block block = named(errand);
        if (shaft.trouble != null || block == null) {
            return Component.translatable("errand.mathmod.shaft." + (shaft.trouble == null ? "group" : shaft.trouble == State.IN_THE_WAY ? "in_the_way" : "none"), shaft.trouble == null ? shaft.blocks : Ranges.ENGINE_FALL.count());
        }
        return Component.translatable("errand.mathmod.shaft", shaft.blocks, block.getName(), energy(block, shaft.blocks), worn(block).map(Block::getName).orElse(Component.translatable("errand.mathmod.shaft.nothing")));
    }

    /** The one block that a drawing names, or {@code null} for a group. */
    private static Block named(Errand errand) {
        Mark from = errand.from().orElseThrow();
        ResourceLocation id = from.group() ? null : ResourceLocation.tryParse(from.matter());
        return id == null ? null : BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
    }
}
