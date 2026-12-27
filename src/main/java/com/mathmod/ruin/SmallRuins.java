package com.mathmod.ruin;

import com.google.gson.JsonParser;
import com.mathmod.MathMod;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.io.Reader;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * The rules of the small ruins in force, from {@code data/mathmod/mathmod/small_ruins/<ruin>.json}. A refused file is logged, and
 * the last valid rule stays, or the one of the mod when there was none.
 */
public final class SmallRuins extends SimplePreparableReloadListener<Map<Ruin, SmallRuinRule>> {
    private static final String FOLDER = "mathmod/small_ruins";
    private static final String END = ".json";
    /** Read by the threads that make the world. */
    private static volatile Map<Ruin, SmallRuinRule> rules = Map.of();

    public static SmallRuinRule rule(Ruin ruin) {
        return rules.getOrDefault(ruin, ruin.shipped());
    }

    /** False for a ruin that new land does not get. One about a ritual that is turned off would teach what does not work. */
    public static boolean generates(Ruin ruin) {
        return rule(ruin).enabled() && ruin.ritual().switched().on();
    }

    public static void register(AddReloadListenerEvent event) {
        event.addListener(new SmallRuins());
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        publish(Map.of());
    }

    static void publish(Map<Ruin, SmallRuinRule> next) {
        rules = Map.copyOf(next);
        RuinPlan.forget();
    }

    @Override
    protected Map<Ruin, SmallRuinRule> prepare(ResourceManager resources, ProfilerFiller profiler) {
        return read(resources.listResources(FOLDER, file -> file.getPath().endsWith(END)));
    }

    static Map<Ruin, SmallRuinRule> read(Map<ResourceLocation, Resource> files) {
        Map<Ruin, SmallRuinRule> read = new EnumMap<>(Ruin.class);
        files.forEach((file, resource) -> {
            String name = file.getPath().substring(FOLDER.length() + 1, file.getPath().length() - END.length());
            Optional<Ruin> ruin = Arrays.stream(Ruin.values()).filter(one -> file.getNamespace().equals(MathMod.MOD_ID) && one.getSerializedName().equals(name)).findFirst();
            ruin.ifPresentOrElse(known -> read.put(known, read(known, file, resource)),
                    () -> MathMod.LOGGER.warn("There is no small ruin with the name of the file {}, so it is left out", file));
        });
        return read;
    }

    private static SmallRuinRule read(Ruin ruin, ResourceLocation file, Resource resource) {
        try (Reader reader = resource.openAsReader()) {
            SmallRuinRule rule = SmallRuinRule.parse(ruin, JsonParser.parseReader(reader));
            check(rule);
            return rule;
        } catch (Exception exception) {
            MathMod.LOGGER.error("Rejected {} from {}: {}. {}", file, resource.sourcePackId(), exception.getMessage(),
                    rules.containsKey(ruin) ? "Its last valid rule stays" : "The rule of the mod counts");
            return rule(ruin);
        }
    }

    /** What only the game knows: that the blocks can hold it up, and are what their field says. */
    static void check(SmallRuinRule rule) {
        for (String block : rule.blocks().built()) {
            BlockState state = RuinPlan.state(block);
            if (state.hasBlockEntity() || state.getBlock() instanceof FallingBlock || !state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) {
                throw new IllegalArgumentException("a ruin needs whole and firm blocks that keep nothing, not " + block);
            }
        }
        expect(rule.blocks().wall(), WallBlock.class, "wall");
        expect(rule.blocks().slab(), SlabBlock.class, "slab");
        expect(rule.blocks().sign(), StandingSignBlock.class, "sign that stands on the floor");
    }

    private static void expect(String block, Class<?> kind, String what) {
        if (!kind.isInstance(RuinPlan.state(block).getBlock())) {
            throw new IllegalArgumentException("this is no " + what + ": " + block);
        }
    }

    @Override
    protected void apply(Map<Ruin, SmallRuinRule> read, ResourceManager resources, ProfilerFiller profiler) {
        publish(read);
    }
}
