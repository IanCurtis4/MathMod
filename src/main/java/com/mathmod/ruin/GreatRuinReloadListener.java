package com.mathmod.ruin;

import com.google.gson.JsonParser;
import com.mathmod.MathMod;
import com.mathmod.knowledge.KnowledgeGrant;
import com.mathmod.knowledge.KnowledgeKind;
import com.mathmod.runes.MathModRuneBootstrap;
import com.mathmod.tables.TheoremReloadListener;
import com.mathmod.util.NamespacedId;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceProvider;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.io.Reader;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Loads {@code data/mathmod/mathmod/great_ruins/<ruin>.json}. A refused file is logged. Then the last valid rule stays, or the
 * one of the mod when there was none, so no ruin goes missing.
 */
public final class GreatRuinReloadListener extends SimplePreparableReloadListener<Map<GreatRuin, GreatRuins.Read>> {
    public static void register(AddReloadListenerEvent event) {
        event.addListener(new GreatRuinReloadListener());
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        GreatRuins.forget();
    }

    public static ResourceLocation file(GreatRuin ruin) {
        return MathMod.id("mathmod/great_ruins/" + ruin.id() + ".json");
    }

    @Override
    protected Map<GreatRuin, GreatRuins.Read> prepare(ResourceManager resources, ProfilerFiller profiler) {
        strangers(resources).forEach(id -> MathMod.LOGGER.warn("There is no giant ruin with the name of the file {}, so it is left out", id));
        return read(resources);
    }

    /** Files with a name that is none of the five, which only a pack can have. */
    static List<ResourceLocation> strangers(ResourceManager resources) {
        List<ResourceLocation> known = Arrays.stream(GreatRuin.values()).map(GreatRuinReloadListener::file).toList();
        return resources.listResources("mathmod/great_ruins", id -> id.getPath().endsWith(".json") && !known.contains(id)).keySet().stream().toList();
    }

    @Override
    protected void apply(Map<GreatRuin, GreatRuins.Read> read, ResourceManager resources, ProfilerFiller profiler) {
        GreatRuins.publish(read, MathMod.LOGGER::error);
    }

    static Map<GreatRuin, GreatRuins.Read> read(ResourceProvider resources) {
        Map<GreatRuin, GreatRuins.Read> read = new EnumMap<>(GreatRuin.class);
        for (GreatRuin ruin : GreatRuin.values()) {
            read.put(ruin, resources.getResource(file(ruin)).map(resource -> read(resources, ruin, resource)).orElse(GreatRuins.Read.NOTHING));
        }
        return read;
    }

    private static GreatRuins.Read read(ResourceProvider resources, GreatRuin ruin, Resource resource) {
        try (Reader reader = resource.openAsReader()) {
            GreatRuinRule rule = GreatRuinRule.parse(ruin, JsonParser.parseReader(reader));
            check(rule, theorem -> TheoremReloadListener.knows(resources, theorem));
            return new GreatRuins.Read(rule, null);
        } catch (Exception exception) {
            return new GreatRuins.Read(null, resource.sourcePackId() + ": " + exception.getMessage());
        }
    }

    /** What only the game knows: that the blocks can hold it up, and that there is something to learn. */
    static void check(GreatRuinRule rule, Predicate<NamespacedId> theorems) {
        for (String block : rule.blocks().built()) {
            BlockState state = RuinPlan.state(block);
            if (state.hasBlockEntity() || state.getBlock() instanceof FallingBlock || !state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) {
                throw new IllegalArgumentException("a wall needs whole and firm blocks that keep nothing, not " + block);
            }
        }
        if (!(RuinPlan.state(rule.blocks().sign()).getBlock() instanceof StandingSignBlock)) {
            throw new IllegalArgumentException("this is no sign that stands on the floor: " + rule.blocks().sign());
        }
        BlockState light = RuinPlan.state(rule.blocks().light());
        if (light.getLightEmission(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) == 0 || light.hasBlockEntity() || light.getBlock() instanceof FallingBlock) {
            throw new IllegalArgumentException("this gives no light by itself: " + rule.blocks().light());
        }
        for (KnowledgeGrant grant : rule.grants()) {
            if (grant.kind() == KnowledgeKind.RUNE ? MathModRuneBootstrap.registry().find(grant.id().toString()).isEmpty() : !theorems.test(grant.id())) {
                throw new IllegalArgumentException("nothing to learn with the name " + grant.id());
            }
        }
    }
}
