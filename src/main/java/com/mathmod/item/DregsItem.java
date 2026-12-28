package com.mathmod.item;

import com.mathmod.MathMod;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

import java.util.List;
import java.util.Optional;

/** Disorder that came out of matter. On a block it ages it by one step: copper oxidizes, and bricks crack, or grow moss when they are wet. */
@EventBusSubscriber(modid = MathMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class DregsItem extends Item {
    /**
     * What a block becomes. A pack may add others.
     *
     * @param dry where there is no water, or empty for a block that only moss changes
     * @param wet beside water or under rain. Without it, the same as dry
     */
    public record Aging(Optional<Block> dry, Optional<Block> wet) {
        static final Codec<Aging> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BuiltInRegistries.BLOCK.byNameCodec().optionalFieldOf("dry").forGetter(Aging::dry),
                BuiltInRegistries.BLOCK.byNameCodec().optionalFieldOf("wet").forGetter(Aging::wet)).apply(instance, Aging::new));
    }

    public static final DataMapType<Block, Aging> AGING = DataMapType.builder(ResourceLocation.fromNamespaceAndPath(MathMod.MOD_ID, "dregs_aging"), Registries.BLOCK, Aging.CODEC)
            .synced(Aging.CODEC, false).build();

    public DregsItem(Properties properties) {
        super(properties);
    }

    @SubscribeEvent
    static void register(RegisterDataMapTypesEvent event) {
        event.register(AGING);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Optional<BlockState> older = older(level, pos, level.getBlockState(pos));
        if (older.isEmpty() || context.getPlayer() != null && !context.getPlayer().mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand())) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            server.setBlockAndUpdate(pos, older.get());
            server.gameEvent(context.getPlayer(), GameEvent.BLOCK_CHANGE, pos);
            server.playSound(null, pos, SoundEvents.COMPOSTER_FILL, SoundSource.BLOCKS, 1.0F, 0.7F);
            server.sendParticles(ParticleTypes.ASH, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 24, 0.4D, 0.4D, 0.4D, 0.0D);
            context.getItemInHand().consume(1, context.getPlayer());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    static Optional<BlockState> older(Level level, BlockPos pos, BlockState state) {
        Aging aging = state.getBlockHolder().getData(AGING);
        if (aging != null) {
            return (aging.wet().isPresent() && wet(level, pos) ? aging.wet() : aging.dry()).map(block -> block.withPropertiesOf(state));
        }
        return state.getBlock() instanceof WeatheringCopper copper ? copper.getNext(state) : Optional.empty();
    }

    private static boolean wet(Level level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            if (level.getFluidState(pos.relative(side)).is(FluidTags.WATER) || level.isRainingAt(pos.relative(side))) {
                return true;
            }
        }
        return level.getFluidState(pos).is(FluidTags.WATER);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(ItemTooltipStyles.detail(Component.translatable("item.mathmod.dregs.tooltip")));
    }
}
