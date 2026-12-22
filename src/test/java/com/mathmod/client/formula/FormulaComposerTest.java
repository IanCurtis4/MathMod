package com.mathmod.client.formula;

import com.mathmod.program.CostAxis;
import com.mathmod.program.CostLedger;
import com.mathmod.program.ProgramPresets;
import com.mathmod.program.ProofFormula;
import com.mathmod.program.TalismanPreset;
import com.mathmod.runes.BuiltInRunes;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.RuneRegistry;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FormulaComposerTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/mathmod");
    private static final RuneRegistry REGISTRY = new RuneRegistry();

    @BeforeAll
    static void registerRunes() {
        BuiltInRunes.registerAll(REGISTRY);
    }

    @Test
    void everyTheoremShowsExactlyTheCostsOfItsLedger() {
        for (TalismanPreset preset : ProgramPresets.talismanPresets()) {
            ProgramGraph graph = preset.graph();
            Map<String, Integer> expected = new TreeMap<>();
            CostLedger.of(graph, REGISTRY).lines().stream().filter(line -> line.axis() != CostAxis.COMPLEXITY)
                    .forEach(line -> expected.merge(line.source(), line.amount(), Integer::sum));
            for (FormulaComposer.Density density : FormulaComposer.Density.values()) {
                Map<String, Integer> drawn = new TreeMap<>();
                layout(graph, density).terms().forEach(term -> ((FormulaBox.Term) term.box()).costs()
                        .forEach(cost -> drawn.merge(cost.source(), cost.amount(), Integer::sum)));
                assertEquals(expected, drawn, preset.id());
            }
        }
    }

    @Test
    void theIntegralKeepsItsEndAboveAndItsStartBelow() {
        FormulaLayout layout = layout(ProgramPresets.quadratureLeap(), FormulaComposer.Density.NORMAL);
        FormulaLayout.Placed big = glyph(layout, FormulaGlyph.ACCUMULATE);

        assertTrue(glyph(layout, FormulaGlyph.TURN_2).y() + 13 <= big.y());
        assertTrue(glyph(layout, FormulaGlyph.TURN_0).y() >= big.y() + big.height());
    }

    @Test
    void piecesStayInsideTheDrawingAndTermsNeverOverlap() {
        for (TalismanPreset preset : ProgramPresets.talismanPresets()) {
            FormulaLayout layout = layout(preset.graph(), FormulaComposer.Density.NORMAL);
            layout.pieces().forEach(piece -> assertTrue(piece.x() >= 0 && piece.y() >= 0
                    && piece.x() + piece.width() <= layout.width() && piece.y() + piece.height() <= layout.height(), preset.id()));
        }
    }

    @Test
    void everyGlyphAndIconHasATextureOfItsSizeAndABilingualName() throws Exception {
        String english = Files.readString(ASSETS.resolve("lang/en_us.json"));
        String portuguese = Files.readString(ASSETS.resolve("lang/pt_br.json"));
        for (FormulaGlyph glyph : FormulaGlyph.values()) {
            var image = ImageIO.read(ASSETS.resolve(glyph.texture()).toFile());
            assertEquals(glyph.width(), image.getWidth(), glyph.name());
            assertEquals(glyph.height(), image.getHeight(), glyph.name());
            assertTrue(english.contains('"' + glyph.translationKey() + '"'), glyph.name());
            assertTrue(portuguese.contains('"' + glyph.translationKey() + '"'), glyph.name());
        }
        Set<String> icons = Set.of("push", "blink", "mark", "self", "group", "gaze", "block", "ore", "wave").stream()
                .map(FormulaComposer::sprite).collect(Collectors.toSet());
        com.mathmod.runes.ProgramQuantities.canonicalIds().stream().map(FormulaComposer::quantity).forEach(icons::add);
        for (String icon : icons) {
            var image = ImageIO.read(ASSETS.resolve(icon).toFile());
            assertEquals(16, image.getWidth(), icon);
            assertEquals(16, image.getHeight(), icon);
        }
    }

    private static FormulaLayout layout(ProgramGraph graph, FormulaComposer.Density density) {
        FormulaBox box = FormulaComposer.compose(graph, REGISTRY, density, ProofFormula.recover(graph).orElse(null));
        return FormulaLayout.of(box, text -> text.length() * 6, key -> 60);
    }

    private static FormulaLayout.Placed glyph(FormulaLayout layout, FormulaGlyph glyph) {
        return layout.pieces().stream()
                .filter(piece -> piece.box() instanceof FormulaBox.Glyph drawn && drawn.glyph() == glyph)
                .findFirst().orElseThrow();
    }
}
