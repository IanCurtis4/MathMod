package com.mathmod.structure;

import com.google.gson.JsonParser;
import com.mathmod.structure.Built.Part;
import com.mathmod.structure.StructureRule.Kind;
import com.mathmod.structure.StructureRule.Lack;
import com.mathmod.structure.StructureRules.Fallback;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StructureRuleTest {
    private static final Part STONE = new Part("minecraft:stone_bricks", 1.0D);

    @Test
    void theShippedAltarsAskMoreOfTheHigherLevel() throws IOException {
        StructureRule three = shipped("altar");
        StructureRule four = shipped("altar_archive");

        assertEquals(3, three.level());
        assertEquals(Symmetry.QUARTER_TURNS, three.symmetry());
        assertEquals(Map.of(), three.blocks());
        assertEquals(4, four.level());
        assertEquals(Symmetry.QUARTER_TURNS_AND_MIRRORS, four.symmetry());
        assertEquals(Map.of("#mathmod:altar_archive", 16), four.blocks());
        assertEquals(Map.of("mathmod:recursive_seal", 1), four.pedestals());
        assertEquals(three.core(), four.core());
        assertEquals(three.radius(), four.radius(), "blocks beyond the reach of one level must not be the reason to miss it");
    }

    @Test
    void everythingMissingIsSaidAtOnce() {
        StructureRule rule = parse("""
                {"schema_version": 1, "core": "a:b", "level": 4, "radius": 4, "height": 5, "symmetry": "half_turn",
                 "mass": 3.5, "blocks": {"#a:books": 2}, "pedestals": {"a:seal": 1}}""");
        Built odd = new Built(Map.of(new Cell(1, 0, 0), STONE));

        List<Lack> lacks = rule.lacks(odd, selector -> 1, selector -> 0);
        assertEquals(List.of(Kind.SYMMETRY, Kind.MASS, Kind.BLOCKS, Kind.PEDESTALS), lacks.stream().map(Lack::kind).toList());
        assertEquals(new Lack(Kind.MASS, null, 1.0D, 3.5D, List.of()), lacks.get(1));
        assertEquals(new Lack(Kind.BLOCKS, "#a:books", 1.0D, 2.0D, List.of()), lacks.get(2));

        Built whole = new Built(Map.of(new Cell(1, 0, 0), new Part("a:c", 2.0D), new Cell(-1, 0, 0), new Part("a:c", 2.0D)));
        assertEquals(List.of(), rule.lacks(whole, selector -> 2, selector -> 1));
    }

    @Test
    void onlyTheAreaFollowsTheReachOfMagic() throws IOException {
        StructureRule rule = shipped("altar_archive");

        assertEquals(rule, rule.scaled(1.0D));
        assertEquals(8, rule.scaled(2.0D).radius());
        assertEquals(2, rule.scaled(0.5D).radius());
        assertEquals(StructureRule.MAX_RADIUS, rule.scaled(4.0D).radius());
        assertEquals(1, rule.scaled(0.1D).radius());
        assertEquals(new StructureRule(rule.id(), rule.core(), 4, 2, rule.height(), rule.symmetry(), rule.mass(),
                rule.blocks(), rule.pedestals()), rule.scaled(0.5D));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "[]",
            "{\"schema_version\": 1}",
            "{\"schema_version\": 2, \"core\": \"a:b\", \"level\": 3, \"radius\": 3, \"height\": 5}",
            "{\"schema_version\": 1, \"core\": \"a:b\", \"level\": 1, \"radius\": 3, \"height\": 5}",
            "{\"schema_version\": 1, \"core\": \"a:b\", \"level\": 3, \"radius\": 9, \"height\": 5}",
            "{\"schema_version\": 1, \"core\": \"a:b\", \"level\": 3, \"radius\": 3, \"height\": 0}",
            "{\"schema_version\": 1, \"core\": \"#a:b\", \"level\": 3, \"radius\": 3, \"height\": 5}",
            "{\"schema_version\": 1, \"core\": \"a:b\", \"level\": 3, \"radius\": 3, \"height\": 5, \"symmetry\": \"sixth\"}",
            "{\"schema_version\": 1, \"core\": \"a:b\", \"level\": 3, \"radius\": 3, \"height\": 5, \"mass\": -1}",
            "{\"schema_version\": 1, \"core\": \"a:b\", \"level\": 3, \"radius\": 3, \"height\": 5, \"blocks\": {\"a:c\": 0}}",
            "{\"schema_version\": 1, \"core\": \"a:b\", \"level\": 3, \"radius\": 3, \"height\": 5, \"pedestals\": {\"no id\": 1}}",
            "{\"schema_version\": 1, \"core\": \"a:b\", \"level\": 3, \"radius\": 3, \"height\": 5, \"shape\": 1}"
    })
    void aBadFileIsRefused(String json) {
        assertThrows(IllegalArgumentException.class, () -> parse(json));
    }

    @Test
    void aRefusedFileKeepsItsLastRule() {
        StructureRule kept = parse("{\"schema_version\": 1, \"core\": \"a:kept\", \"level\": 3, \"radius\": 3, \"height\": 5}");
        StructureRule higher = new StructureRule("a:higher", "a:kept", 4, 3, 5, Symmetry.NONE, 0.0D, Map.of(), Map.of());
        StructureRules.publish(Map.of("a:gone", kept, "a:kept", kept));
        try {
            Map<String, Fallback> fallbacks = StructureRules.publish(Map.of("a:higher", higher), Set.of("a:kept", "a:never"), Map.of("a:kept", higher));

            assertEquals(Map.of("a:kept", Fallback.LAST_VALID, "a:never", Fallback.LEFT_OUT), fallbacks);
            assertEquals(Set.of("a:kept", "a:higher"), StructureRules.ids());
            assertEquals(List.of(kept, higher), StructureRules.of("a:kept"));
            assertEquals(List.of(), StructureRules.of("a:other"));
        } finally {
            StructureRules.publish(Map.of());
        }
    }

    @Test
    void aFileRefusedAtTheStartGoesBackToTheRuleOfTheMod() throws IOException {
        StructureRule lathe = shipped("lathe");
        StructureRules.publish(Map.of());
        try {
            Map<String, Fallback> fallbacks = StructureRules.publish(Map.of(), Set.of("mathmod:lathe"), Map.of("mathmod:lathe", lathe));

            assertEquals(Map.of("mathmod:lathe", Fallback.OF_THE_MOD), fallbacks);
            assertEquals(List.of(lathe), StructureRules.of(lathe.core()));
        } finally {
            StructureRules.publish(Map.of());
        }
    }

    @Test
    void aFileRefusedAtTheStartIsLeftOutWhenTheModHasNoSuchRule() {
        StructureRules.publish(Map.of());

        assertEquals(Map.of("a:tower", Fallback.LEFT_OUT), StructureRules.publish(Map.of(), Set.of("a:tower"), Map.of()));
        assertEquals(Set.of(), StructureRules.ids());
    }

    private static StructureRule parse(String json) {
        return StructureRule.parse("a:test", JsonParser.parseString(json));
    }

    private static StructureRule shipped(String name) throws IOException {
        return StructureRule.parse("mathmod:" + name, JsonParser.parseString(Files.readString(
                Path.of("src/main/resources/data/mathmod/mathmod/structures/" + name + ".json"))));
    }
}
