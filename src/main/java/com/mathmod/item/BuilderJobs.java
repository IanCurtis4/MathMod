package com.mathmod.item;

import com.mathmod.MathMod;
import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.GreatArcs;
import com.mathmod.block.SolidPieces;
import com.mathmod.item.BuilderAim.Part;
import com.mathmod.item.BuilderAim.Place;
import com.mathmod.item.BuilderAim.Stretch;
import com.mathmod.item.BuilderAim.There;
import com.mathmod.knowledge.Helpers;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.registry.ModBlocks;
import com.mathmod.ritual.CavalieriLathe;
import com.mathmod.tables.Ranges;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * The stretches that Builder's hands are filling, one for each player. A block leaves the bag in the moment in which it stands, so
 * there is nothing to save: whoever goes away uses the hand again.
 */
@EventBusSubscriber(modid = MathMod.MOD_ID)
final class BuilderJobs {
    private static final int TICKS = 20;
    private static final Map<UUID, Job> JOBS = new HashMap<>();

    private BuilderJobs() {
    }

    static boolean works(ServerPlayer player) {
        return JOBS.containsKey(player.getUUID());
    }

    /** @return false when there is no block for an arc, which somebody has to choose */
    static boolean start(ServerPlayer player, InteractionHand hand, Stretch stretch) {
        ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        Part part = stretch.places().getFirst().part();
        Block chosen = other.getItem() instanceof BlockItem item && serves(player.serverLevel(), stretch.places().getFirst().pos(), part, item.getBlock()) ? item.getBlock() : null;
        if (part == Part.BLOCK && chosen == null && !player.hasInfiniteMaterials()) {
            return false;
        }
        JOBS.put(player.getUUID(), new Job(player, player.serverLevel(), hand, stretch, chosen));
        return true;
    }

    /** What a block in the other hand may be chosen for. */
    private static boolean serves(ServerLevel level, BlockPos pos, Part part, Block block) {
        BlockState state = block.defaultBlockState();
        return part == Part.BLOCK ? !state.is(ModBlocks.CHALK_BAR.get()) && !state.is(ModBlocks.CHALK_NODE.get()) && GreatArcs.fits(level, pos, state) : SolidPieces.isNode(state);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        beat();
    }

    /** One tick of all of them. */
    static void beat() {
        if (!JOBS.isEmpty()) {
            List.copyOf(JOBS.entrySet()).stream().filter(job -> job.getValue().tick()).forEach(job -> JOBS.remove(job.getKey(), job.getValue()));
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        JOBS.clear();
    }

    private static final class Job {
        private final ServerPlayer player;
        private final ServerLevel level;
        private final InteractionHand hand;
        private final Stretch stretch;
        /** What the other hand held when it began, or {@code null}. Nothing else that is precious is ever taken. */
        @Nullable
        private final Block chosen;
        private final Map<Part, Integer> lacks = new EnumMap<>(Part.class);
        /** Parts of a block, as many as there are ticks in a second. */
        private int due;
        private int next;
        private int put;
        private int taken;
        private int people;
        private int far;

        Job(ServerPlayer player, ServerLevel level, InteractionHand hand, Stretch stretch, @Nullable Block chosen) {
            this.player = player;
            this.level = level;
            this.hand = hand;
            this.stretch = stretch;
            this.chosen = chosen;
        }

        /** @return true when it is over */
        boolean tick() {
            if (player.isRemoved() || player.hasDisconnected() || player.serverLevel() != level) {
                return true;
            }
            if (!player.isAlive() || !(player.getItemInHand(hand).getItem() instanceof BuilderHandItem)) {
                return stop("stopped");
            }
            ProgramExecutionResult refusal = Helpers.handRefusal(player).orElse(null);
            if (refusal != null) {
                player.sendSystemMessage(ProgramMessageComponents.executionResult(refusal));
                return true;
            }
            if (!stretch.guide().shown(player)) {
                return stop("guide_gone");
            }
            due += Ranges.BUILDER_PACE.count();
            BlockPos last = null;
            while (due >= TICKS && next < stretch.places().size()) {
                Place place = stretch.places().get(next++);
                There there = BuilderAim.there(level, place);
                if (there == There.RIGHT) {
                    continue;
                }
                if (there == There.UNKNOWN || player.getEyePosition().distanceTo(place.pos().getCenter()) > Ranges.BUILDER_REACH.now() + 1.0D) {
                    far++;
                    continue;
                }
                // A block on the line of a drawing would rub it out.
                if (there == There.TAKEN || AnchorDrawing.isDrawnOn(level, place.pos())) {
                    taken++;
                    continue;
                }
                Block block = kind(place.part());
                ItemStack from = player.hasInfiniteMaterials() ? ItemStack.EMPTY : find(block);
                if (!player.hasInfiniteMaterials() && from.isEmpty()) {
                    lacks.merge(place.part(), 1, Integer::sum);
                    continue;
                }
                BlockState state = block.defaultBlockState();
                BlockPos pos = place.pos();
                if (!player.getAbilities().mayBuild || !CavalieriLathe.mayPut(level, player, pos, state)) {
                    return stop("guarded");
                }
                if (!level.isUnobstructed(null, state.getCollisionShape(level, pos).move(pos.getX(), pos.getY(), pos.getZ()))) {
                    people++;
                    continue;
                }
                if (!CavalieriLathe.put(level, pos, state, player)) {
                    return stop("guarded");
                }
                from.shrink(1);
                due -= TICKS;
                put++;
                last = pos;
            }
            if (last != null) {
                player.getInventory().setChanged();
                level.playSound(null, last, level.getBlockState(last).getSoundType(level, last, null).getPlaceSound(), SoundSource.BLOCKS, 0.6F, 1.0F);
            }
            if (next < stretch.places().size()) {
                return false;
            }
            tell();
            return true;
        }

        private Block kind(Part part) {
            return switch (part) {
                case NODE -> chosen != null ? chosen : ModBlocks.CHALK_NODE.get();
                case BAR -> ModBlocks.CHALK_BAR.get();
                case BLOCK -> chosen != null ? chosen : Blocks.STONE;
            };
        }

        /** The hands go last, so that what was chosen stays in sight. */
        private ItemStack find(Block block) {
            Inventory inventory = player.getInventory();
            ItemStack held = ItemStack.EMPTY;
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                ItemStack stack = inventory.getItem(slot);
                if (stack.getItem() instanceof BlockItem item && item.getBlock() == block) {
                    if (slot != inventory.selected && slot != Inventory.SLOT_OFFHAND) {
                        return stack;
                    }
                    held = stack;
                }
            }
            return held;
        }

        private boolean stop(String why) {
            player.sendSystemMessage(BuilderHandItem.text(why, put));
            return true;
        }

        private void tell() {
            if (lacks.isEmpty() && taken + people + far == 0) {
                player.displayClientMessage(BuilderHandItem.text("done", put), true);
                return;
            }
            // The guide goes on telling its own news over the hotbar, so what is missing goes where it stays.
            MutableComponent line = Component.empty().append(BuilderHandItem.text("put", put));
            lacks.forEach((part, count) -> line.append(" ").append(BuilderHandItem.text("lacks", count, part == Part.BLOCK || part == Part.NODE && chosen != null ? kind(part).getName()
                    : BuilderHandItem.text("part." + part.name().toLowerCase(Locale.ROOT)))));
            append(line, "taken", taken);
            append(line, "people", people);
            append(line, "far", far);
            player.sendSystemMessage(line);
        }

        private static void append(MutableComponent line, String key, int count) {
            if (count > 0) {
                line.append(" ").append(BuilderHandItem.text(key, count));
            }
        }
    }
}
