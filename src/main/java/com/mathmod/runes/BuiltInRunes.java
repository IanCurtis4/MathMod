package com.mathmod.runes;

import com.mathmod.program.ScalarOperations;

public final class BuiltInRunes {
    private BuiltInRunes() {
    }

    public static void registerAll(RuneRegistry registry) {
        registry.register(builtIn("mathmod:constant_number")
                .tier(RuneTier.FUNDAMENTAL)
                .output(RuneType.NUMBER)
                .budgetCost(1)
                .executorKey("constant_number")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:vector_from_numbers")
                .tier(RuneTier.FUNDAMENTAL)
                .input("x", RuneType.NUMBER)
                .input("y", RuneType.NUMBER)
                .input("z", RuneType.NUMBER)
                .output(RuneType.VEC3)
                .budgetCost(3)
                .executorKey("vector_from_numbers")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:self_player")
                .tier(RuneTier.FUNDAMENTAL)
                .output(RuneType.PLAYER)
                .budgetCost(1)
                .executorKey("self_player")
                .purity(RunePurity.OBSERVATION)
                .build());

        registry.register(builtIn("mathmod:player_position")
                .tier(RuneTier.FUNDAMENTAL)
                .input("player", RuneType.PLAYER)
                .output(RuneType.VEC3)
                .budgetCost(1)
                .executorKey("player_position")
                .purity(RunePurity.OBSERVATION)
                .build());

        registry.register(builtIn("mathmod:look_vector")
                .tier(RuneTier.FUNDAMENTAL)
                .input("player", RuneType.PLAYER)
                .output(RuneType.VEC3)
                .budgetCost(2)
                .executorKey("look_vector")
                .purity(RunePurity.OBSERVATION)
                .build());

        registry.register(builtIn("mathmod:player_frame")
                .tier(RuneTier.FUNDAMENTAL)
                .input("player", RuneType.PLAYER)
                .output(RuneType.FRAME)
                .budgetCost(2)
                .executorKey("player_frame")
                .purity(RunePurity.OBSERVATION)
                .build());

        registry.register(builtIn("mathmod:transform_local_vector")
                .tier(RuneTier.FUNDAMENTAL)
                .input("frame", RuneType.FRAME)
                .input("vector", RuneType.VEC3)
                .output(RuneType.VEC3)
                .budgetCost(2)
                .executorKey("transform_local_vector")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:scale_vector")
                .tier(RuneTier.FUNDAMENTAL)
                .input("vector", RuneType.VEC3)
                .input("factor", RuneType.NUMBER)
                .output(RuneType.VEC3)
                .budgetCost(2)
                .executorKey("scale_vector")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:number_add")
                .tier(RuneTier.FUNDAMENTAL)
                .input("a", RuneType.NUMBER)
                .input("b", RuneType.NUMBER)
                .output(RuneType.NUMBER)
                .budgetCost(1)
                .executorKey("number_add")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:number_subtract")
                .tier(RuneTier.FUNDAMENTAL)
                .input("a", RuneType.NUMBER)
                .input("b", RuneType.NUMBER)
                .output(RuneType.NUMBER)
                .budgetCost(1)
                .executorKey("number_subtract")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:number_multiply")
                .tier(RuneTier.FUNDAMENTAL)
                .input("a", RuneType.NUMBER)
                .input("b", RuneType.NUMBER)
                .output(RuneType.NUMBER)
                .budgetCost(1)
                .executorKey("number_multiply")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:number_divide")
                .tier(RuneTier.FUNDAMENTAL)
                .input("a", RuneType.NUMBER)
                .input("b", RuneType.NUMBER)
                .output(RuneType.NUMBER)
                .budgetCost(1)
                .executorKey("number_divide")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:number_clamp")
                .tier(RuneTier.FUNDAMENTAL)
                .input("value", RuneType.NUMBER)
                .input("min", RuneType.NUMBER)
                .input("max", RuneType.NUMBER)
                .output(RuneType.NUMBER)
                .budgetCost(1)
                .executorKey("number_clamp")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:number_round")
                .tier(RuneTier.FUNDAMENTAL)
                .input("value", RuneType.NUMBER)
                .output(RuneType.NUMBER)
                .budgetCost(1)
                .executorKey("number_round")
                .purity(RunePurity.PURE)
                .build());

        for (ScalarOperations.Descriptor descriptor : ScalarOperations.descriptors()) {
            RuneDefinition.Builder builder = builtIn(descriptor.runeId())
                    .tier(RuneTier.FUNDAMENTAL);
            for (String input : descriptor.inputNames()) {
                builder.input(
                        input,
                        descriptor.executorKey().equals("number_select") && input.equals("condition")
                                ? RuneType.BOOL
                                : RuneType.NUMBER
                );
            }
            descriptor.attributes().forEach(builder::attribute);
            registry.register(builder
                    .output(descriptor.output())
                    .budgetCost(descriptor.budgetCost())
                    .executorKey(descriptor.executorKey())
                    .purity(RunePurity.PURE)
                    .build());
        }

        registry.register(builtIn("mathmod:number_sin")
                .tier(RuneTier.REFINED)
                .input("angle", RuneType.NUMBER)
                .output(RuneType.NUMBER)
                .budgetCost(2)
                .attribute("resonance", 1)
                .executorKey("number_sin")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:number_cos")
                .tier(RuneTier.REFINED)
                .input("angle", RuneType.NUMBER)
                .output(RuneType.NUMBER)
                .budgetCost(2)
                .attribute("resonance", 1)
                .executorKey("number_cos")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:finite_difference")
                .tier(RuneTier.REFINED)
                .input("start", RuneType.NUMBER)
                .input("end", RuneType.NUMBER)
                .input("step", RuneType.NUMBER)
                .output(RuneType.NUMBER)
                .budgetCost(2)
                .attribute("continuity", 1)
                .attribute("precision", 1)
                .executorKey("finite_difference")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:simpson_integral")
                .tier(RuneTier.REFINED)
                .input("start", RuneType.NUMBER)
                .input("midpoint", RuneType.NUMBER)
                .input("end", RuneType.NUMBER)
                .input("width", RuneType.NUMBER)
                .output(RuneType.NUMBER)
                .budgetCost(3)
                .attribute("precision", 2)
                .executorKey("simpson_integral")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:living_density_field")
                .tier(RuneTier.REFINED)
                .output(RuneType.SCALAR_FIELD)
                .budgetCost(2)
                .attribute("information", 1)
                .attribute("spatial", 1)
                .executorKey("living_density_field")
                .purity(RunePurity.OBSERVATION)
                .build());

        registry.register(builtIn("mathmod:environmental_field")
                .tier(RuneTier.REFINED)
                .output(RuneType.ATTRIBUTE_FIELD)
                .budgetCost(2)
                .attribute("information", 1)
                .attribute("spatial", 1)
                .executorKey("environmental_field")
                .purity(RunePurity.OBSERVATION)
                .build());

        registry.register(builtIn("mathmod:project_environmental_channel")
                .tier(RuneTier.REFINED)
                .input("field", RuneType.ATTRIBUTE_FIELD)
                .output(RuneType.SCALAR_FIELD)
                .budgetCost(2)
                .attribute("information", 1)
                .attribute("precision", 1)
                .executorKey("project_environmental_channel")
                .purity(RunePurity.OBSERVATION)
                .build());

        registry.register(builtIn("mathmod:field_gradient")
                .tier(RuneTier.ARCANE)
                .input("field", RuneType.SCALAR_FIELD)
                .input("point", RuneType.VEC3)
                .input("step", RuneType.NUMBER)
                .output(RuneType.VEC3)
                .budgetCost(5)
                .attribute("information", 2)
                .attribute("spatial", 2)
                .attribute("precision", 1)
                .executorKey("field_gradient")
                .purity(RunePurity.OBSERVATION)
                .build());

        registry.register(builtIn("mathmod:dimensional_survey")
                .tier(RuneTier.METAMAGICAL)
                .output(RuneType.UNIT)
                .budgetCost(11)
                .attribute("information", 3)
                .attribute("spatial", 2)
                .attribute("precision", 1)
                .executorKey("dimensional_survey")
                .purity(RunePurity.EFFECT)
                .build());

        registry.register(builtIn("mathmod:vector_add")
                .tier(RuneTier.FUNDAMENTAL)
                .input("a", RuneType.VEC3)
                .input("b", RuneType.VEC3)
                .output(RuneType.VEC3)
                .budgetCost(1)
                .executorKey("vector_add")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:vector_subtract")
                .tier(RuneTier.FUNDAMENTAL)
                .input("a", RuneType.VEC3)
                .input("b", RuneType.VEC3)
                .output(RuneType.VEC3)
                .budgetCost(1)
                .executorKey("vector_subtract")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:vector_normalize")
                .tier(RuneTier.FUNDAMENTAL)
                .input("vector", RuneType.VEC3)
                .output(RuneType.VEC3)
                .budgetCost(1)
                .executorKey("vector_normalize")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:vector_length")
                .tier(RuneTier.FUNDAMENTAL)
                .input("vector", RuneType.VEC3)
                .output(RuneType.NUMBER)
                .budgetCost(1)
                .executorKey("vector_length")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:vector_dot")
                .tier(RuneTier.FUNDAMENTAL)
                .input("a", RuneType.VEC3)
                .input("b", RuneType.VEC3)
                .output(RuneType.NUMBER)
                .budgetCost(1)
                .executorKey("vector_dot")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:vector_cross")
                .tier(RuneTier.FUNDAMENTAL)
                .input("a", RuneType.VEC3)
                .input("b", RuneType.VEC3)
                .output(RuneType.VEC3)
                .budgetCost(2)
                .attribute("orientation", 1)
                .executorKey("vector_cross")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:vector_project")
                .tier(RuneTier.FUNDAMENTAL)
                .input("vector", RuneType.VEC3)
                .input("onto", RuneType.VEC3)
                .output(RuneType.VEC3)
                .budgetCost(2)
                .attribute("orientation", 1)
                .executorKey("vector_project")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:vector_reflect")
                .tier(RuneTier.FUNDAMENTAL)
                .input("vector", RuneType.VEC3)
                .input("normal", RuneType.VEC3)
                .output(RuneType.VEC3)
                .budgetCost(2)
                .attribute("orientation", 1)
                .executorKey("vector_reflect")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:vector_distance")
                .tier(RuneTier.FUNDAMENTAL)
                .input("a", RuneType.VEC3)
                .input("b", RuneType.VEC3)
                .output(RuneType.NUMBER)
                .budgetCost(1)
                .executorKey("vector_distance")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:cyclic_element")
                .tier(RuneTier.REFINED)
                .input("order", RuneType.NUMBER)
                .input("value", RuneType.NUMBER)
                .output(RuneType.CYCLIC_ELEMENT)
                .budgetCost(2)
                .attribute("symmetry", 1)
                .executorKey("cyclic_element")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:cyclic_compose")
                .tier(RuneTier.REFINED)
                .input("a", RuneType.CYCLIC_ELEMENT)
                .input("b", RuneType.CYCLIC_ELEMENT)
                .output(RuneType.CYCLIC_ELEMENT)
                .budgetCost(1)
                .attribute("symmetry", 1)
                .executorKey("cyclic_compose")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:cyclic_inverse")
                .tier(RuneTier.REFINED)
                .input("element", RuneType.CYCLIC_ELEMENT)
                .output(RuneType.CYCLIC_ELEMENT)
                .budgetCost(1)
                .attribute("symmetry", 1)
                .executorKey("cyclic_inverse")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:cyclic_rotate_y")
                .tier(RuneTier.REFINED)
                .input("element", RuneType.CYCLIC_ELEMENT)
                .input("vector", RuneType.VEC3)
                .output(RuneType.VEC3)
                .budgetCost(2)
                .attribute("symmetry", 1)
                .attribute("orientation", 1)
                .executorKey("cyclic_rotate_y")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:figure_turn")
                .tier(RuneTier.REFINED)
                .output(RuneType.CYCLIC_ELEMENT)
                .budgetCost(2)
                .attribute("symmetry", 1)
                .executorKey("figure_turn")
                .purity(RunePurity.OBSERVATION)
                .build());

        registry.register(builtIn("mathmod:figure_radius")
                .tier(RuneTier.REFINED)
                .output(RuneType.NUMBER)
                .budgetCost(2)
                .attribute("spatial", 1)
                .executorKey("figure_radius")
                .purity(RunePurity.OBSERVATION)
                .build());

        registry.register(builtIn("mathmod:sphere_region")
                .tier(RuneTier.FUNDAMENTAL)
                .input("center", RuneType.VEC3)
                .input("radius", RuneType.NUMBER)
                .output(RuneType.REGION)
                .budgetCost(2)
                .executorKey("sphere_region")
                .purity(RunePurity.PURE)
                .build());

        // The curve stands in the node, and the radius is the farthest that it may go.
        registry.register(builtIn("mathmod:curve_region")
                .tier(RuneTier.FUNDAMENTAL)
                .input("center", RuneType.VEC3)
                .input("radius", RuneType.NUMBER)
                .output(RuneType.REGION)
                .budgetCost(2)
                .executorKey("curve_region")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:box_region")
                .tier(RuneTier.FUNDAMENTAL)
                .input("min", RuneType.VEC3)
                .input("max", RuneType.VEC3)
                .output(RuneType.REGION)
                .budgetCost(2)
                .executorKey("box_region")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:region_union")
                .tier(RuneTier.FUNDAMENTAL)
                .input("first", RuneType.REGION)
                .input("second", RuneType.REGION)
                .output(RuneType.REGION)
                .budgetCost(1)
                .executorKey("region_union")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:region_intersection")
                .tier(RuneTier.FUNDAMENTAL)
                .input("first", RuneType.REGION)
                .input("second", RuneType.REGION)
                .output(RuneType.REGION)
                .budgetCost(1)
                .executorKey("region_intersection")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:region_difference")
                .tier(RuneTier.FUNDAMENTAL)
                .input("first", RuneType.REGION)
                .input("second", RuneType.REGION)
                .output(RuneType.REGION)
                .budgetCost(1)
                .executorKey("region_difference")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:solid_of_revolution")
                .tier(RuneTier.REFINED)
                .input("origin", RuneType.VEC3)
                .input("axis", RuneType.VEC3)
                .output(RuneType.REGION)
                .budgetCost(5)
                .attribute("spatial", 2)
                .attribute("precision", 1)
                .executorKey("solid_of_revolution")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:fill_region")
                .tier(RuneTier.ARCANE)
                .input("region", RuneType.REGION)
                .output(RuneType.UNIT)
                .budgetCost(6)
                .attribute("spatial", 3)
                .attribute("stability", 2)
                .executorKey("fill_region")
                .purity(RunePurity.EFFECT)
                .build());

        registry.register(builtIn("mathmod:disintegrate_region")
                .tier(RuneTier.ARCANE)
                .input("region", RuneType.REGION)
                .output(RuneType.UNIT)
                .budgetCost(8)
                .attribute("stability", 2)
                .executorKey("disintegrate_region")
                .purity(RunePurity.EFFECT)
                .build());

        registry.register(builtIn("mathmod:materialize_construct")
                .tier(RuneTier.REFINED)
                .input("region", RuneType.REGION).output(RuneType.CONSTRUCT_BODY).budgetCost(5)
                .attribute("spatial", 2).executorKey("materialize_construct").purity(RunePurity.EFFECT)
                .build());
        registry.register(builtIn("mathmod:compress_construct")
                .tier(RuneTier.REFINED)
                .input("body", RuneType.CONSTRUCT_BODY).input("scale", RuneType.NUMBER)
                .output(RuneType.CONSTRUCT_BODY).budgetCost(3).attribute("precision", 2)
                .executorKey("compress_construct").purity(RunePurity.EFFECT)
                .build());
        registry.register(builtIn("mathmod:spin_construct")
                .tier(RuneTier.REFINED)
                .input("body", RuneType.CONSTRUCT_BODY).input("axis", RuneType.VEC3).input("speed", RuneType.NUMBER)
                .output(RuneType.CONSTRUCT_BODY).budgetCost(3).attribute("orientation", 2)
                .executorKey("spin_construct").purity(RunePurity.EFFECT)
                .build());
        registry.register(builtIn("mathmod:launch_construct")
                .tier(RuneTier.REFINED)
                .input("body", RuneType.CONSTRUCT_BODY).input("origin", RuneType.VEC3).input("velocity", RuneType.VEC3)
                .output(RuneType.UNIT).budgetCost(7).attribute("motion", 2).attribute("spatial", 2)
                .aspect(RuneAspect.KINETIC)
                .executorKey("launch_construct").purity(RunePurity.EFFECT)
                .build());

        registry.register(builtIn("mathmod:region_contains")
                .tier(RuneTier.FUNDAMENTAL)
                .input("region", RuneType.REGION)
                .input("position", RuneType.VEC3)
                .output(RuneType.BOOL)
                .budgetCost(1)
                .executorKey("region_contains")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:sample_region")
                .tier(RuneTier.REFINED)
                .input("region", RuneType.REGION)
                .output(RuneType.VEC3_LIST)
                .budgetCost(4)
                .attribute("precision", 1)
                .executorKey("sample_region")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:raycast_block")
                .tier(RuneTier.FUNDAMENTAL)
                .input("player", RuneType.PLAYER)
                .input("range", RuneType.NUMBER)
                .output(RuneType.RAY_HIT)
                .budgetCost(4)
                .attribute("precision", 1)
                .executorKey("raycast_block")
                .purity(RunePurity.OBSERVATION)
                .build());

        registry.register(builtIn("mathmod:ray_hit_position")
                .tier(RuneTier.FUNDAMENTAL)
                .input("hit", RuneType.RAY_HIT)
                .output(RuneType.VEC3)
                .budgetCost(1)
                .executorKey("ray_hit_position")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:blink_self_to_hit")
                .tier(RuneTier.FUNDAMENTAL)
                .input("player", RuneType.PLAYER)
                .input("hit", RuneType.RAY_HIT)
                .output(RuneType.UNIT)
                .budgetCost(7)
                .material("minecraft:ender_pearl", 1)
                .attribute("spatial", 2)
                .aspect(RuneAspect.SPATIAL)
                .executorKey("blink_self_to_hit")
                .purity(RunePurity.EFFECT)
                .build());

        // The price of a blink, because the line is the same. What each block adds is not known before somebody looks around.
        registry.register(builtIn("mathmod:carry_sealed")
                .tier(RuneTier.FUNDAMENTAL)
                .input("player", RuneType.PLAYER)
                .input("hit", RuneType.RAY_HIT)
                .input("until", RuneType.NUMBER)
                .input("from", RuneType.NUMBER)
                .output(RuneType.UNIT)
                .budgetCost(7)
                .material("minecraft:ender_pearl", 1)
                .attribute("spatial", 2)
                .aspect(RuneAspect.SPATIAL)
                .executorKey("carry_sealed")
                .purity(RunePurity.EFFECT)
                .build());

        // Only a Gnomon does it, because it is the sun of everybody.
        registry.register(builtIn("mathmod:carry_sun")
                .tier(RuneTier.REFINED)
                .input("player", RuneType.PLAYER)
                .input("hour", RuneType.NUMBER)
                .output(RuneType.UNIT)
                .budgetCost(8)
                .executorKey("carry_sun")
                .purity(RunePurity.EFFECT)
                .build());

        registry.register(builtIn("mathmod:seal_block")
                .tier(RuneTier.REFINED)
                .input("hit", RuneType.RAY_HIT)
                .output(RuneType.UNIT)
                .budgetCost(6)
                .executorKey("seal_block")
                .purity(RunePurity.EFFECT)
                .build());

        // The price is that of one block. How many there are is not known before somebody looks around.
        registry.register(builtIn("mathmod:seal_blocks")
                .tier(RuneTier.REFINED)
                .input("player", RuneType.PLAYER)
                .input("center", RuneType.VEC3)
                .input("until", RuneType.NUMBER)
                .input("from", RuneType.NUMBER)
                .output(RuneType.UNIT)
                .budgetCost(8)
                .executorKey("seal_blocks")
                .purity(RunePurity.EFFECT)
                .build());

        registry.register(builtIn("mathmod:push_self")
                .tier(RuneTier.FUNDAMENTAL)
                .input("player", RuneType.PLAYER)
                .input("vector", RuneType.VEC3)
                .output(RuneType.UNIT)
                .budgetCost(5)
                .attribute("motion", 1)
                .aspect(RuneAspect.KINETIC)
                .executorKey("push_self")
                .purity(RunePurity.EFFECT)
                .build());

        registry.register(builtIn("mathmod:anchor_origin")
                .tier(RuneTier.FUNDAMENTAL)
                .output(RuneType.VEC3)
                .budgetCost(1)
                .executorKey("anchor_origin")
                .purity(RunePurity.OBSERVATION)
                .build());

        registry.register(builtIn("mathmod:consume_nearby_item")
                .tier(RuneTier.FUNDAMENTAL)
                .input("position", RuneType.VEC3)
                .output(RuneType.VEC3)
                .budgetCost(4)
                .executorKey("consume_nearby_item")
                .purity(RunePurity.EFFECT)
                .build());

        registry.register(builtIn("mathmod:spawn_item")
                .tier(RuneTier.FUNDAMENTAL)
                .input("position", RuneType.VEC3)
                .output(RuneType.UNIT)
                .budgetCost(5)
                .attribute("arcane", 1)
                .executorKey("spawn_item")
                .purity(RunePurity.EFFECT)
                .build());

        registry.register(builtIn("mathmod:pulse_nearby_entities")
                .tier(RuneTier.REFINED)
                .input("position", RuneType.VEC3)
                .output(RuneType.UNIT)
                .budgetCost(6)
                .attribute("force", 1)
                .aspect(RuneAspect.KINETIC)
                .executorKey("pulse_nearby_entities")
                .purity(RunePurity.EFFECT)
                .build());

        registry.register(builtIn("mathmod:nearby_entities")
                .tier(RuneTier.REFINED)
                .input("center", RuneType.VEC3)
                .output(RuneType.ENTITY_LIST)
                .budgetCost(5)
                .attribute("information", 1)
                .executorKey("nearby_entities")
                .purity(RunePurity.OBSERVATION)
                .build());

        registry.register(builtIn("mathmod:sense_nearby_entities")
                .tier(RuneTier.REFINED)
                .input("center", RuneType.VEC3)
                .output(RuneType.ENTITY_LIST)
                .budgetCost(5)
                .attribute("information", 1)
                .executorKey("sense_nearby_entities")
                .purity(RunePurity.OBSERVATION)
                .build());

        registry.register(builtIn("mathmod:filter_entities")
                .tier(RuneTier.REFINED)
                .input("entities", RuneType.ENTITY_LIST)
                .output(RuneType.ENTITY_LIST)
                .budgetCost(1)
                .executorKey("filter_entities")
                .purity(RunePurity.OBSERVATION)
                .build());

        registry.register(builtIn("mathmod:filter_entities_in_region")
                .tier(RuneTier.REFINED)
                .input("entities", RuneType.ENTITY_LIST)
                .input("region", RuneType.REGION)
                .output(RuneType.ENTITY_LIST)
                .budgetCost(2)
                .executorKey("filter_entities_in_region")
                .purity(RunePurity.OBSERVATION)
                .build());

        registry.register(builtIn("mathmod:nearest_entities")
                .tier(RuneTier.REFINED)
                .input("entities", RuneType.ENTITY_LIST)
                .input("origin", RuneType.VEC3)
                .output(RuneType.ENTITY_LIST)
                .budgetCost(2)
                .executorKey("nearest_entities")
                .purity(RunePurity.OBSERVATION)
                .build());

        registry.register(builtIn("mathmod:farthest_entities")
                .tier(RuneTier.REFINED)
                .input("entities", RuneType.ENTITY_LIST)
                .input("origin", RuneType.VEC3)
                .output(RuneType.ENTITY_LIST)
                .budgetCost(2)
                .executorKey("farthest_entities")
                .purity(RunePurity.OBSERVATION)
                .build());

        registry.register(builtIn("mathmod:entity_positions")
                .tier(RuneTier.REFINED)
                .input("entities", RuneType.ENTITY_LIST)
                .output(RuneType.VEC3_LIST)
                .budgetCost(1)
                .executorKey("entity_positions")
                .purity(RunePurity.OBSERVATION)
                .build());

        registry.register(builtIn("mathmod:entity_velocities")
                .tier(RuneTier.REFINED)
                .input("entities", RuneType.ENTITY_LIST)
                .output(RuneType.VEC3_LIST)
                .budgetCost(2)
                .attribute("information", 1)
                .executorKey("entity_velocities")
                .purity(RunePurity.OBSERVATION)
                .build());

        registry.register(builtIn("mathmod:vector_lengths")
                .tier(RuneTier.REFINED)
                .input("vectors", RuneType.VEC3_LIST)
                .output(RuneType.NUMBER_LIST)
                .budgetCost(2)
                .executorKey("vector_lengths")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:sum_numbers")
                .tier(RuneTier.REFINED)
                .input("values", RuneType.NUMBER_LIST)
                .output(RuneType.NUMBER)
                .budgetCost(1)
                .executorKey("sum_numbers")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:mean_number")
                .tier(RuneTier.REFINED)
                .input("values", RuneType.NUMBER_LIST)
                .output(RuneType.NUMBER)
                .budgetCost(2)
                .attribute("precision", 1)
                .executorKey("mean_number")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:max_number")
                .tier(RuneTier.REFINED)
                .input("values", RuneType.NUMBER_LIST)
                .output(RuneType.NUMBER)
                .budgetCost(1)
                .executorKey("max_number")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:count_entities")
                .tier(RuneTier.REFINED)
                .input("entities", RuneType.ENTITY_LIST)
                .output(RuneType.NUMBER)
                .budgetCost(1)
                .executorKey("count_entities")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:nearby_blocks")
                .tier(RuneTier.REFINED)
                .input("center", RuneType.VEC3)
                .output(RuneType.BLOCK_POS_LIST)
                .budgetCost(5)
                .attribute("information", 1)
                .executorKey("nearby_blocks")
                .purity(RunePurity.OBSERVATION)
                .build());

        registry.register(builtIn("mathmod:block_positions")
                .tier(RuneTier.REFINED)
                .input("blocks", RuneType.BLOCK_POS_LIST)
                .output(RuneType.VEC3_LIST)
                .budgetCost(1)
                .executorKey("block_positions")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:filter_blocks_in_region")
                .tier(RuneTier.REFINED)
                .input("blocks", RuneType.BLOCK_POS_LIST)
                .input("region", RuneType.REGION)
                .output(RuneType.BLOCK_POS_LIST)
                .budgetCost(2)
                .executorKey("filter_blocks_in_region")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:count_blocks")
                .tier(RuneTier.REFINED)
                .input("blocks", RuneType.BLOCK_POS_LIST)
                .output(RuneType.NUMBER)
                .budgetCost(1)
                .executorKey("count_blocks")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:average_position")
                .tier(RuneTier.REFINED)
                .input("positions", RuneType.VEC3_LIST)
                .output(RuneType.VEC3)
                .budgetCost(2)
                .executorKey("average_position")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:emit_anchor_redstone")
                .tier(RuneTier.FUNDAMENTAL)
                .input("power", RuneType.NUMBER)
                .input("duration", RuneType.NUMBER)
                .output(RuneType.UNIT)
                .budgetCost(3)
                .attribute("continuity", 1)
                .executorKey("emit_anchor_redstone")
                .purity(RunePurity.EFFECT)
                .build());

        registry.register(builtIn("mathmod:push_entities_plan")
                .tier(RuneTier.REFINED)
                .input("entities", RuneType.ENTITY_LIST)
                .input("vector", RuneType.VEC3)
                .output(RuneType.EFFECT_PLAN)
                .budgetCost(5)
                .material("minecraft:amethyst_shard", 1)
                .attribute("force", 2)
                .aspect(RuneAspect.KINETIC)
                .executorKey("push_entities_plan")
                .purity(RunePurity.PLAN)
                .build());

        registry.register(builtIn("mathmod:push_entities_from_plan")
                .tier(RuneTier.REFINED)
                .input("entities", RuneType.ENTITY_LIST)
                .input("center", RuneType.VEC3)
                .input("outward", RuneType.NUMBER)
                .input("turn", RuneType.NUMBER)
                .input("vector", RuneType.VEC3)
                .output(RuneType.EFFECT_PLAN)
                .budgetCost(5)
                .material("minecraft:amethyst_shard", 1)
                .attribute("force", 2)
                .aspect(RuneAspect.KINETIC)
                .executorKey("push_entities_from_plan")
                .purity(RunePurity.PLAN)
                .build());

        // Which path it is stands in the node, as a chord of it.
        registry.register(builtIn("mathmod:push_entities_along_plan")
                .tier(RuneTier.REFINED)
                .input("entities", RuneType.ENTITY_LIST)
                .input("center", RuneType.VEC3)
                .input("along", RuneType.NUMBER)
                .input("outward", RuneType.NUMBER)
                .input("turn", RuneType.NUMBER)
                .input("vector", RuneType.VEC3)
                .output(RuneType.EFFECT_PLAN)
                .budgetCost(5)
                .material("minecraft:amethyst_shard", 1)
                .attribute("force", 2)
                .aspect(RuneAspect.KINETIC)
                .executorKey("push_entities_along_plan")
                .purity(RunePurity.PLAN)
                .build());

        // Which property it is stands in the node, and the file of that says what it costs.
        registry.register(builtIn("mathmod:write_property_plan")
                .tier(RuneTier.REFINED)
                .input("entities", RuneType.ENTITY_LIST)
                .input("level", RuneType.NUMBER)
                .input("duration", RuneType.NUMBER)
                .output(RuneType.EFFECT_PLAN)
                .budgetCost(6)
                .executorKey("write_property_plan")
                .purity(RunePurity.PLAN)
                .build());

        registry.register(builtIn("mathmod:player_as_entity_list")
                .tier(RuneTier.FUNDAMENTAL)
                .input("player", RuneType.PLAYER)
                .output(RuneType.ENTITY_LIST)
                .budgetCost(1)
                .executorKey("player_as_entity_list")
                .purity(RunePurity.PURE)
                .build());

        registry.register(builtIn("mathmod:heal_entities_plan")
                .tier(RuneTier.REFINED)
                .input("entities", RuneType.ENTITY_LIST)
                .input("amount", RuneType.NUMBER)
                .output(RuneType.EFFECT_PLAN)
                .budgetCost(6)
                .attribute("restoration", 2)
                .aspect(RuneAspect.VITAL)
                .executorKey("heal_entities_plan")
                .purity(RunePurity.PLAN)
                .build());

        registry.register(builtIn("mathmod:cleanse_entities_plan")
                .tier(RuneTier.REFINED)
                .input("entities", RuneType.ENTITY_LIST)
                .output(RuneType.EFFECT_PLAN)
                .budgetCost(6)
                .material("mathmod:vital_salt", 1)
                .attribute("restoration", 2)
                .aspect(RuneAspect.VITAL)
                .executorKey("cleanse_entities_plan")
                .purity(RunePurity.PLAN)
                .build());

        registry.register(builtIn("mathmod:resistance_entities_plan")
                .tier(RuneTier.ARCANE)
                .input("entities", RuneType.ENTITY_LIST)
                .input("duration", RuneType.NUMBER)
                .input("level", RuneType.NUMBER)
                .output(RuneType.EFFECT_PLAN)
                .budgetCost(9)
                .material("mathmod:vital_salt", 1)
                .material("mathmod:homuncular_matrix", 1)
                .attribute("vitality", 3)
                .attribute("stability", 2)
                .aspect(RuneAspect.VITAL)
                .executorKey("resistance_entities_plan")
                .purity(RunePurity.PLAN)
                .build());

        registry.register(builtIn("mathmod:absorption_entities_plan")
                .tier(RuneTier.ARCANE)
                .input("entities", RuneType.ENTITY_LIST)
                .input("duration", RuneType.NUMBER)
                .input("level", RuneType.NUMBER)
                .output(RuneType.EFFECT_PLAN)
                .budgetCost(9)
                .material("mathmod:vital_salt", 1)
                .material("mathmod:homuncular_matrix", 1)
                .attribute("vitality", 4)
                .attribute("stability", 2)
                .aspect(RuneAspect.VITAL)
                .executorKey("absorption_entities_plan")
                .purity(RunePurity.PLAN)
                .build());

        registry.register(builtIn("mathmod:speed_entities_plan")
                .tier(RuneTier.REFINED)
                .input("entities", RuneType.ENTITY_LIST)
                .input("duration", RuneType.NUMBER)
                .input("level", RuneType.NUMBER)
                .output(RuneType.EFFECT_PLAN)
                .budgetCost(5)
                .attribute("haste", 2)
                .aspect(RuneAspect.KINETIC)
                .executorKey("speed_entities_plan")
                .purity(RunePurity.PLAN)
                .build());

        registry.register(builtIn("mathmod:invisibility_entities_plan")
                .tier(RuneTier.REFINED)
                .input("entities", RuneType.ENTITY_LIST)
                .input("duration", RuneType.NUMBER)
                .input("level", RuneType.NUMBER)
                .output(RuneType.EFFECT_PLAN)
                .budgetCost(7)
                .attribute("concealment", 2)
                .aspect(RuneAspect.UMBRAL)
                .executorKey("invisibility_entities_plan")
                .purity(RunePurity.PLAN)
                .build());

        registry.register(builtIn("mathmod:night_vision_entities_plan")
                .tier(RuneTier.REFINED)
                .input("entities", RuneType.ENTITY_LIST)
                .input("duration", RuneType.NUMBER)
                .input("level", RuneType.NUMBER)
                .output(RuneType.EFFECT_PLAN)
                .budgetCost(5)
                .attribute("sight", 2)
                .aspect(RuneAspect.SENSORY)
                .executorKey("night_vision_entities_plan")
                .purity(RunePurity.PLAN)
                .build());

        registry.register(builtIn("mathmod:wither_entities_plan")
                .tier(RuneTier.ARCANE)
                .input("entities", RuneType.ENTITY_LIST)
                .input("duration", RuneType.NUMBER)
                .input("level", RuneType.NUMBER)
                .output(RuneType.EFFECT_PLAN)
                .budgetCost(8)
                .attribute("decay", 2)
                .aspect(RuneAspect.UMBRAL)
                .executorKey("wither_entities_plan")
                .purity(RunePurity.PLAN)
                .build());

        registry.register(builtIn("mathmod:soul_bind_entities_plan")
                .tier(RuneTier.ARCANE)
                .input("entities", RuneType.ENTITY_LIST)
                .input("anchor", RuneType.VEC3)
                .input("duration", RuneType.NUMBER)
                .output(RuneType.EFFECT_PLAN)
                .budgetCost(9)
                .attribute("binding", 2)
                .attribute("soul", 1)
                .aspect(RuneAspect.UMBRAL)
                .executorKey("soul_bind_entities_plan")
                .purity(RunePurity.PLAN)
                .build());

        registry.register(builtIn("mathmod:vital_infusion_plan")
                .tier(RuneTier.ARCANE)
                .input("entities", RuneType.ENTITY_LIST)
                .input("duration", RuneType.NUMBER)
                .input("level", RuneType.NUMBER)
                .output(RuneType.EFFECT_PLAN)
                .budgetCost(9)
                .attribute("infusion", 2)
                .attribute("vitality", 2)
                .aspect(RuneAspect.VITAL)
                .executorKey("vital_infusion_plan")
                .purity(RunePurity.PLAN)
                .build());

        registry.register(builtIn("mathmod:parsimony_plan")
                .tier(RuneTier.METAMAGICAL)
                .input("entities", RuneType.ENTITY_LIST)
                .input("duration", RuneType.NUMBER)
                .input("level", RuneType.NUMBER)
                .output(RuneType.EFFECT_PLAN)
                .budgetCost(10)
                .attribute("metamagic", 4)
                .attribute("economy", 4)
                .aspect(RuneAspect.METAMAGIC)
                .executorKey("parsimony_plan")
                .purity(RunePurity.PLAN)
                .build());

        registry.register(builtIn("mathmod:conservation_plan")
                .tier(RuneTier.METAMAGICAL)
                .input("entities", RuneType.ENTITY_LIST)
                .input("duration", RuneType.NUMBER)
                .input("level", RuneType.NUMBER)
                .output(RuneType.EFFECT_PLAN)
                .budgetCost(10)
                .attribute("metamagic", 4)
                .attribute("conservation", 4)
                .aspect(RuneAspect.METAMAGIC)
                .executorKey("conservation_plan")
                .purity(RunePurity.PLAN)
                .build());

        registry.register(builtIn("mathmod:combine_effect_plans")
                .tier(RuneTier.ARCANE)
                .input("first", RuneType.EFFECT_PLAN)
                .input("second", RuneType.EFFECT_PLAN)
                .output(RuneType.EFFECT_PLAN)
                .budgetCost(2)
                .attribute("stability", 1)
                .executorKey("combine_effect_plans")
                .purity(RunePurity.PLAN)
                .build());

        registry.register(builtIn("mathmod:execute_effect_plan")
                .tier(RuneTier.FUNDAMENTAL)
                .input("plan", RuneType.EFFECT_PLAN)
                .output(RuneType.UNIT)
                .budgetCost(1)
                .executorKey("execute_effect_plan")
                .purity(RunePurity.EFFECT)
                .build());

        registry.register(builtIn("mathmod:debug_marker")
                .tier(RuneTier.FUNDAMENTAL)
                .input("position", RuneType.VEC3)
                .output(RuneType.UNIT)
                .budgetCost(2)
                .executorKey("debug_marker")
                .purity(RunePurity.EFFECT)
                .build());
    }

    private static RuneDefinition.Builder builtIn(String id) {
        return RuneDefinition.builder(id).requireDeclaredTier();
    }
}
