package com.mathmod.scene;

import com.mathmod.dimension.DimensionConstants;
import com.mathmod.dimension.RangeEnvelope;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.program.PlayerCastModifiers;
import com.mathmod.program.ProgramExecutor;
import com.mathmod.program.ProgramExecutor.Foresight;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.program.ProgramStorage;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramNode;
import com.mathmod.runes.RuneDefinition;
import com.mathmod.scene.Effect.Act;
import com.mathmod.scene.Effect.Body;
import com.mathmod.scene.Effect.Site;
import com.mathmod.scene.Effect.Trip;
import com.mathmod.scene.Effect.Why;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Foresees what a talisman would do if its holder cast it now. The holder learns nothing here that a cast would have to tell:
 * creatures out of sight are left out, and so is the place of a mark that is worked out from what is around.
 */
public final class SpellEffects {
    private static final String RUNES = "mathmod:";
    /** One rune for every property, which its node names. */
    private static final String PROPERTY = RUNES + "write_property_plan";
    private static final Set<String> SEARCHES_CREATURES = Set.of("nearby_entities", "sense_nearby_entities");
    private static final String SEARCHES_BLOCKS = "nearby_blocks";
    /** The screen tells how many runes are too many, so this does not. */
    private static final int ANY_BUDGET = 10_000;

    private SpellEffects() {
    }

    public static Effect of(ServerPlayer caster, ProgramGraph graph) {
        if (!ProgramStorage.validateExecutable(graph, ANY_BUDGET).valid()) {
            return Effect.NONE;
        }
        Act act = act(graph);
        boolean finds = node(graph, Set.of(SEARCHES_BLOCKS)).isPresent();
        boolean tells = act == Act.MARK && (finds || node(graph, SEARCHES_CREATURES).isPresent());
        if (act == Act.NONE || finds && !tells) {
            return Effect.NONE;
        }
        DimensionConstants constants = PlayerCastModifiers.snapshot(caster).constants();
        double until = until(graph, constants);
        Body self = new Body(caster.getId(), Why.COUNTS, Vec3.ZERO, List.of());
        if (tells) {
            return new Effect(act, until, 0.0D, List.of(self), List.of(), List.of(), Optional.empty());
        }
        Foresight seen = ProgramExecutor.foresee(graph, caster);
        Optional<Component> note = seen.refusal().map(ProgramMessageComponents::executionResult);
        if (act == Act.PUSH || act == Act.GIVE) {
            return new Effect(act, until, 0.0D, bodies(caster, graph, seen, until), List.of(), List.of(), note);
        }
        if (act == Act.UNDO || act == Act.SEAL) {
            return new Effect(act, 0.0D, 0.0D, List.of(self), seen.undone().stream().map(pos -> new Site(pos, false)).toList(), List.of(), note);
        }
        BlockPos from = BlockPos.containing(seen.start().orElse(caster.position()));
        Optional<BlockPos> goal = seen.goal().map(BlockPos::containing);
        List<Trip> trips = act != Act.THROW ? List.of()
                : goal.map(to -> new Trip(from, to, new Mark(Spot.CENTER, Sign.MATTER, 0, seen.thrown()), false)).stream().toList();
        return new Effect(act, 0.0D, 0.0D, List.of(self), goal.map(to -> new Site(to, false)).stream().toList(), trips, note);
    }

    private static Act act(ProgramGraph graph) {
        return graph.nodes().stream().filter(node -> node.id().equals(graph.outputNodeId())).findFirst().map(output -> switch (rune(output)) {
            case "push_self" -> Act.PUSH;
            case "execute_effect_plan" -> node(graph, Set.of("push_entities_plan", "push_entities_from_plan", "push_entities_along_plan")).isPresent() ? Act.PUSH : Act.GIVE;
            case "blink_self_to_hit" -> Act.BLINK;
            case "debug_marker" -> Act.MARK;
            case "launch_construct" -> Act.THROW;
            case "disintegrate_region" -> Act.UNDO;
            case "seal_block" -> Act.SEAL;
            default -> Act.NONE;
        }).orElse(Act.NONE);
    }

    private static String rune(ProgramNode node) {
        return ProgramStorage.definition(node.runeId()).map(RuneDefinition::executorKey).orElse("");
    }

    private static Optional<ProgramNode> node(ProgramGraph graph, Set<String> runes) {
        return graph.nodes().stream().filter(node -> runes.contains(rune(node))).findFirst();
    }

    /** From the caster to each side of the box that is searched. 0 for a search around another place, or none at all. */
    private static double until(ProgramGraph graph, DimensionConstants constants) {
        Optional<ProgramNode> blocks = node(graph, Set.of(SEARCHES_BLOCKS));
        return blocks.or(() -> node(graph, SEARCHES_CREATURES)).filter(search -> aroundCaster(graph, search)).map(search -> {
            RangeEnvelope senses = blocks.isPresent() ? RangeEnvelope.BLOCK_QUERY : RangeEnvelope.TARGET_QUERY;
            try {
                double written = Double.parseDouble(search.constants().getOrDefault("radius", blocks.isPresent() ? "3" : "4"));
                return Math.min(constants.asked(senses, written), constants.limit(senses));
            } catch (NumberFormatException exception) {
                return 0.0D;
            }
        }).orElse(0.0D);
    }

    private static boolean aroundCaster(ProgramGraph graph, ProgramNode search) {
        return graph.edges().stream().filter(edge -> edge.toNodeId().equals(search.id()) && edge.inputName().equals("center"))
                .flatMap(edge -> graph.nodes().stream().filter(node -> node.id().equals(edge.fromNodeId())))
                .anyMatch(center -> rune(center).equals("player_position"));
    }

    private static List<Body> bodies(ServerPlayer caster, ProgramGraph graph, Foresight seen, double until) {
        List<LivingEntity> near = new ArrayList<>(List.of(caster));
        if (until > 0.0D) {
            near.addAll(caster.serverLevel().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(caster.position(), 2.0D * until, 2.0D * until, 2.0D * until),
                    creature -> creature != caster && creature.isAlive() && !creature.isSpectator()));
        }
        seen.reached().stream().filter(LivingEntity.class::isInstance).map(LivingEntity.class::cast).filter(creature -> !near.contains(creature)).forEach(near::add);
        boolean foes = graph.nodes().stream().anyMatch(node -> "hostile".equals(node.constants().get("predicate")));
        boolean self = node(graph, Set.of("player_as_entity_list", "push_self")).isPresent();
        return near.stream().filter(creature -> creature == caster || !creature.isInvisibleTo(caster) && caster.hasLineOfSight(creature))
                .sorted(Comparator.comparingDouble(creature -> creature.distanceToSqr(caster))).map(creature -> {
                    boolean counts = seen.reached().contains(creature);
                    List<Mark> states = Arrays.stream(Sign.values()).filter(sign -> sign.group() == Sign.Group.STATE && sign != Sign.PROPERTY
                            && seen.given().getOrDefault(rune(sign), Set.of()).contains(creature)).map(sign -> new Mark(Spot.CENTER, sign, 0)).collect(Collectors.toCollection(ArrayList::new));
                    if (seen.given().getOrDefault(PROPERTY, Set.of()).contains(creature)) {
                        graph.nodes().stream().filter(node -> node.runeId().equals(PROPERTY)).map(node -> new Mark(Spot.CENTER, Sign.PROPERTY, 0, node.constants().getOrDefault("property", ""))).forEach(states::add);
                    }
                    Vec3 push = seen.pushes().get(creature);
                    Why why = counts ? Why.COUNTS : creature == caster && self ? Why.NOT_NOW : creature instanceof ServerPlayer ? Why.NO_PLAYERS : foes && !(creature instanceof Monster) ? Why.ONLY_FOES : Why.TOO_MANY;
                    return new Body(creature.getId(), why, push == null ? Vec3.ZERO : creature.getDeltaMovement().add(push), states);
                }).toList();
    }

    /** The rune that gives a state. */
    private static String rune(Sign state) {
        return RUNES + switch (state) {
            case HEAL -> "heal_entities_plan";
            case CLEANSE -> "cleanse_entities_plan";
            case RESISTANCE -> "resistance_entities_plan";
            case ABSORPTION -> "absorption_entities_plan";
            case SWIFTNESS -> "speed_entities_plan";
            case INVISIBILITY -> "invisibility_entities_plan";
            case NIGHT_SIGHT -> "night_vision_entities_plan";
            case WITHERING -> "wither_entities_plan";
            case SOUL_BIND -> "soul_bind_entities_plan";
            case INFUSION -> "vital_infusion_plan";
            case PARSIMONY -> "parsimony_plan";
            case CONSERVATION -> "conservation_plan";
            default -> "";
        };
    }
}
