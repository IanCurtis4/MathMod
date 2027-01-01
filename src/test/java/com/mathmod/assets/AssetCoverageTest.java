package com.mathmod.assets;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mathmod.block.AnchorState;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.DrawnFigures;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.NetworkReading;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Writing;
import com.mathmod.errand.ErrandReport;
import com.mathmod.figure.ChalkFigure;
import com.mathmod.kubejs.KubeJsRuneRegistrationApi;
import com.mathmod.program.AnchorProgramPreset;
import com.mathmod.program.CustomInputSlot;
import com.mathmod.program.CustomSpellAction;
import com.mathmod.program.PreparedWitnesses;
import com.mathmod.program.ProgramAttributes;
import com.mathmod.program.ProgramPresets;
import com.mathmod.ritual.Ritual;
import com.mathmod.runes.BuiltInRunes;
import com.mathmod.runes.ProgramQuantities;
import com.mathmod.runes.RuneDefinition;
import com.mathmod.runes.RuneRegistry;
import com.mathmod.runes.RuneType;
import com.mathmod.structure.Symmetry;
import com.mathmod.guide.Lesson;
import com.mathmod.guide.Step;
import com.mathmod.great.GreatVerb;
import com.mathmod.library.Does;
import com.mathmod.library.Gives;
import com.mathmod.scene.Effect;
import com.mathmod.scene.Gauge;
import com.mathmod.solid.SolidReading;
import com.mathmod.tables.Property;
import com.mathmod.tables.PropertyTable;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import javax.imageio.ImageIO;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AssetCoverageTest {
    /** What a talisman does and no drawing. */
    private static final Set<Effect.Act> ONLY_CAST = Set.of(Effect.Act.BLINK, Effect.Act.MARK, Effect.Act.THROW, Effect.Act.UNDO);
    private static final Path ASSET_ROOT = Path.of("src/main/resources/assets/mathmod");

    @Test
    void itemAndBlockTexturesAreCustomMathModAssets() {
        assertTexture16("textures/item/programmed_talisman.png");
        assertTexture16("textures/item/chalk.png");
        assertTexture16("textures/item/sealed_chamber.png");
        assertTexture16("textures/block/chalk_stroke.png");
        assertTexture16("textures/block/rune_anchor.png");
        assertTexture16("textures/block/rune_anchor_lit.png");

        assertModelDoesNotUseMinecraftTexture("models/item/programmed_talisman.json");
        assertModelDoesNotUseMinecraftTexture("models/item/chalk.json");
        assertModelDoesNotUseMinecraftTexture("models/block/rune_anchor.json");
        assertModelDoesNotUseMinecraftTexture("models/block/rune_anchor_lit.json");

        for (String reagent : Set.of(
                "vital_salt",
                "mercurial_draught",
                "umbral_powder",
                "noctilucent_lens",
                "grave_salt",
                "binding_resin",
                "homuncular_matrix",
                "axiomatic_ink",
                "recursive_seal"
        )) {
            assertTexture16("textures/item/" + reagent + ".png");
            assertModelDoesNotUseMinecraftTexture("models/item/" + reagent + ".json");
        }
        for (String quantity : ProgramQuantities.canonicalIds()) {
            assertTexture16("textures/item/" + PreparedWitnesses.id(quantity) + ".png");
            assertModelDoesNotUseMinecraftTexture("models/item/" + PreparedWitnesses.id(quantity) + ".json");
        }
    }

    @Test
    void everyRuneHasANameInBothLanguages() {
        JsonObject english = language("en_us");
        JsonObject portuguese = language("pt_br");
        RuneRegistry registry = new RuneRegistry();
        BuiltInRunes.registerAll(registry);
        for (RuneDefinition definition : registry.definitions()) {
            assertBilingualKey(english, portuguese, "rune.mathmod." + definition.id().substring("mathmod:".length()));
        }
    }

    @Test
    void everythingAGreatFigureSaysIsBilingual() {
        JsonObject english = language("en_us");
        JsonObject portuguese = language("pt_br");
        for (GreatVerb verb : GreatVerb.values()) {
            String id = "great." + verb.name().toLowerCase(Locale.ROOT);
            assertBilingualKey(english, portuguese, "great.mathmod." + verb.name().toLowerCase(Locale.ROOT));
            assertBilingualKey(english, portuguese, "screen.mathmod.ritual_scene.figure." + id);
            assertBilingualKey(english, portuguese, "screen.mathmod.ritual_scene.code." + id);
            verb.questions().forEach(question -> assertBilingualKey(english, portuguese, "great.mathmod.asks." + question.name().toLowerCase(Locale.ROOT)));
        }
        for (String part : Set.of("sphere", "column", "disc", "thousands", "millions", "aim", "guide", "opened", "closed", "no_profile", "no_arc", "arc_chalk", "no_payment",
                "holds_more", "too_small", "needs_chamber", "needs_arc", "nothing_sealed", "not_empty", "unsealed", "shape", "items", "kinds", "price", "free", "paid", "number",
                "state.closed", "state.open", "state.unpaid", "state.broken", "state.small")) {
            assertBilingualKey(english, portuguese, "great.mathmod.chamber." + part);
        }
        for (String part : Set.of("tool", "digs.wood", "digs.stone", "digs.iron", "digs.diamond", "fireproof", "catalyst", "thing")) {
            assertBilingualKey(english, portuguese, "alloy.mathmod." + part);
        }
        for (String part : Set.of("lit", "stopped", "stopped_cold", "needs_store", "needs_chest", "needs_disc", "needs_number", "too_small", "makes", "no_cistern", "until", "price", "cools",
                "state.melts", "state.pours", "state.rests", "state.enough", "state.no_material", "state.no_heat", "state.no_heat.cools", "state.no_order", "state.no_order.cools", "state.no_room", "state.sleeps")) {
            assertBilingualKey(english, portuguese, "great.mathmod.melting." + part);
        }
        for (String part : Set.of("lit", "put_out", "ready", "broken", "burns", "chambers", "chambers_crowded", "needs_chamber", "needs_goals", "needs_sieve")) {
            assertBilingualKey(english, portuguese, "great.mathmod.nexus." + part);
        }
        for (String part : Set.of("look", "started", "stopped", "broken", "in_person", "may_not_build", "needs_store", "needs_chest", "needs_number", "needs_sieve", "way", "blocks",
                "blocks_sieve", "price", "to_chest", "to_chamber", "warning", "warning_sieve", "goes_on", "hands", "progress", "state.digs", "state.rests", "state.waits", "state.sleeps", "rehearsal")) {
            assertBilingualKey(english, portuguese, "great.mathmod.drill." + part);
        }
        for (String part : Set.of("look", "started", "no_depth", "no_sheets", "needs_number", "not_yours", "deeper", "offer_short", "give_up", "given_up", "paused", "goes_on", "lost", "lost.given_up", "lost.figure", "lost.unpaid", "broken", "unpaid", "offer", "back", "way", "takes", "takes_sieve", "price", "risk", "warning", "hands", "progress", "harvest", "state.sinks", "state.unpaid", "state.unloaded", "state.decide", "state.rises", "state.paused", "rehearsal")) {
            assertBilingualKey(english, portuguese, "great.mathmod.descent." + part);
        }
        for (String key : Set.of("great.mathmod.pole.guide", "great.mathmod.pole.stands", "item.mathmod.instrument.great_pole", "item.mathmod.instrument.great_pole_aim",
                "screen.mathmod.ritual_scene.rehearse_descent", "great.mathmod.tip.none", "great.mathmod.tip.guide", "great.mathmod.tip.stands", "great.mathmod.trouble.no_tip", "great.mathmod.trouble.tip_blocks",
                "great.mathmod.trouble.tip_chalk", "item.mathmod.instrument.great_tip", "item.mathmod.instrument.great_tip_aim", "ritual.mathmod.dig.done_left",
                "screen.mathmod.ritual_scene.rehearse_drill", "screen.mathmod.ritual_scene.rehearse_no_tip")) {
            assertBilingualKey(english, portuguese, key);
        }
        for (String key : Set.of("item.mathmod.sealed_chamber", "item.mathmod.sealed_chamber.tooltip", "item.mathmod.sealed_chamber.tooltip.use",
                "item.mathmod.instrument.laid_chamber", "item.mathmod.instrument.laid_chamber_ruler", "item.mathmod.chalk.chamber_reads")) {
            assertBilingualKey(english, portuguese, key);
        }
    }

    @Test
    void chalkLinesShowEveryLinkAndCorner() throws IOException {
        assertTexture16("textures/block/chalk_glyph_line.png");
        assertTexture16("textures/block/chalk_glyph_mark.png");
        assertTexture16("textures/block/chalk_glyph_node.png");
        assertTexture16("textures/block/chalk_glyph_trigger.png");
        JsonObject blockstate = JsonParser.parseString(
                Files.readString(ASSET_ROOT.resolve("blockstates/chalk_glyph.json"))).getAsJsonObject();
        Set<String> shown = new LinkedHashSet<>();
        blockstate.getAsJsonArray("multipart").forEach(part -> {
            JsonObject when = part.getAsJsonObject().getAsJsonObject("when");
            if (when.size() == 1 && !when.has("OR")) {
                shown.addAll(when.keySet());
            }
            String model = part.getAsJsonObject().getAsJsonObject("apply").get("model").getAsString();
            assertTrue(Files.exists(ASSET_ROOT.resolve("models/" + model.substring("mathmod:".length()) + ".json")), "Missing " + model);
        });
        assertEquals(Set.of("north", "north_east", "east", "south_east", "south", "south_west", "west", "north_west", "corner", "trigger"), shown);
    }

    @Test
    void everyFigureAnswerIsBilingual() {
        JsonObject english = language("en_us");
        JsonObject portuguese = language("pt_br");
        String key = "block.mathmod.rune_anchor.figure.";
        for (ChalkFigure.Problem problem : ChalkFigure.Problem.values()) {
            assertBilingualKey(english, portuguese, key + problem.name().toLowerCase(Locale.ROOT));
        }
        for (String part : Set.of("polygon", "star", "north", "south", "east", "west", "middle")) {
            assertBilingualKey(english, portuguese, key + part);
        }
        for (String line : Set.of("chalk_glyph.trigger_joined", "chalk_glyph.trigger_powered", "chalk_glyph.trigger_loose", "rune_anchor.last_refused", "rune_anchor.comparator")) {
            assertBilingualKey(english, portuguese, "block.mathmod." + line);
        }
        for (AnchorState state : AnchorState.values()) {
            assertBilingualKey(english, portuguese, state.translationKey());
        }
        for (AnchorProgramPreset theorem : AnchorProgramPreset.values()) {
            assertBilingualKey(english, portuguese, theorem.displayNameKey());
            assertBilingualKey(english, portuguese, theorem.saveMessageKey());
        }
    }

    @Test
    void everySymbolIsDrawnAndEveryAnswerIsBilingual() {
        JsonObject english = language("en_us");
        JsonObject portuguese = language("pt_br");
        for (Sign sign : Sign.values()) {
            sign.texture().ifPresent(texture -> assertTextureSize(texture, sign.width(), sign.height()));
            assertBilingualKey(english, portuguese, sign.translationKey());
            assertBilingualKey(english, portuguese, sign.hintKey());
            assertBilingualKey(english, portuguese, sign.group().translationKey());
        }
        for (String answer : Set.of("tooltip.action.sign", "sign_lost", "sign_too_close", "sign_too_many", "sign_too_far", "sign_no_floor")) {
            assertBilingualKey(english, portuguese, "item.mathmod.chalk." + answer);
        }
        for (String part : Set.of("marks", "dots", "in_the_middle")) {
            assertBilingualKey(english, portuguese, "block.mathmod.rune_anchor.drawing." + part);
        }
        for (String text : Set.of("title", "title_middle", "theorems", "signs", "theorem_alone", "theorem_silences", "choose", "how_many", "no_dots", "dots")) {
            assertBilingualKey(english, portuguese, "screen.mathmod.sign_palette." + text);
        }
        for (String text : Set.of("title", "corner", "corner.does", "plain", "plain.does")) {
            assertBilingualKey(english, portuguese, "screen.mathmod.chalk_line." + text);
        }
        for (AnchorProgramPreset theorem : AnchorProgramPreset.values()) {
            assertBilingualKey(english, portuguese, theorem.displayNameKey());
            assertBilingualKey(english, portuguese, theorem.summaryKey());
            assertBilingualKey(english, portuguese, theorem.saveMessageKey());
        }
    }

    @Test
    void everythingAPlotterSaysIsBilingual() {
        for (String part : Set.of(
                "title", "rows", "no_plan", "first_there", "busy", "gone", "stands", "changed", "short", "near",
                "way.north", "way.south", "way.east", "way.west", "way.up", "nothing", "no_store", "lacks", "part.node",
                "part.bar", "part.block", "taken", "by_hand", "price", "ready", "drawing", "starts", "stopped", "fell",
                "guarded", "waits_far", "waits_taken", "waits_way", "waits_blocks", "done", "done_arc", "done_figure")) {
            assertBilingualKey(language("en_us"), language("pt_br"), "ritual.mathmod.plotter." + part);
        }
        for (String key : Set.of("helper.mathmod.never.scale", "helper.mathmod.never.motion", "experience.mathmod.place.notch", "experience.mathmod.seen.length", "helper.mathmod.lacking", "experience.mathmod.place.size", "experience.mathmod.seen.blocks")) {
            assertBilingualKey(language("en_us"), language("pt_br"), key);
        }
    }

    @Test
    void everythingWheelsOnWheelsSayIsBilingual() {
        JsonObject english = language("en_us");
        JsonObject portuguese = language("pt_br");
        for (String part : Set.of("lies", "most", "on_anchor", "open", "two_rooms", "too_small", "broken", "drawn", "wheels", "error")) {
            assertBilingualKey(english, portuguese, "item.mathmod.instrument.contour_" + part);
        }
        assertBilingualKey(english, portuguese, "ritual.mathmod.contour.title");
        assertBilingualKey(english, portuguese, "item.mathmod.toothed_wheel.tooltip.contour");
    }

    @Test
    void everythingATracerSaysIsBilingual() {
        JsonObject english = language("en_us");
        JsonObject portuguese = language("pt_br");
        for (String part : Set.of("title", "both", "ahead", "row", "row.north", "row.east", "row.south", "row.west", "row.up", "pushed_by", "wheel", "side.north", "side.east", "side.south", "side.west", "plate", "plate_tied", "cam", "would", "empty", "outside", "bends", "stands", "no_anchor", "in_the_way", "drew_line", "drew_circle", "drew_reach", "drew_path", "cut_first", "no_function", "cut", "made_by")) {
            assertBilingualKey(english, portuguese, "ritual.mathmod.tracer." + part);
        }
        for (String part : Set.of("", ".tooltip", ".tooltip.keep", ".tooltip.use", ".tooltip.open", ".tooltip.turn", ".kept", ".nothing_there", ".no_anchor", ".no_curve", ".empty", ".turned")) {
            assertBilingualKey(english, portuguese, "item.mathmod.pocket_tracer" + part);
        }
        for (String block : Set.of("tracer_crank", "hole_wheel", "roller_plate")) {
            assertBilingualKey(english, portuguese, "block.mathmod." + block);
            assertBilingualKey(english, portuguese, "block.mathmod." + block + ".tooltip");
        }
        assertTexture16("textures/item/pocket_tracer.png");
        for (String texture : Set.of("tracer_crank_top", "tracer_side", "tracer_metal", "hole_wheel_top", "roller_plate_top", "roller_plate_cut", "roller_plate_side")) {
            assertTexture16("textures/block/" + texture + ".png");
        }
    }

    @Test
    void everythingABuildersHandSaysIsBilingual() {
        JsonObject english = language("en_us");
        JsonObject portuguese = language("pt_br");
        for (String part : Set.of("", ".tooltip", ".tooltip.use", ".tooltip.other", ".nothing", ".only_crossings", ".symbol", ".choose", ".busy", ".stopped", ".guide_gone", ".guarded", ".done", ".put", ".lacks",
                ".part.node", ".part.bar", ".taken", ".people", ".far")) {
            assertBilingualKey(english, portuguese, "item.mathmod.builders_hand" + part);
        }
        for (String key : Set.of("helper.mathmod.hand_earned", "helper.mathmod.lacking_work", "helper.mathmod.never.hand", "epiphany.mathmod.place.plotter.title")) {
            assertBilingualKey(english, portuguese, key);
        }
        assertTexture16("textures/item/builders_hand.png");
    }

    @Test
    void everythingAReboundSaysIsBilingual() {
        for (String part : Set.of("title", "says", "says_many", "price", "left", "waits", "ready", "by_itself")) {
            assertBilingualKey(language("en_us"), language("pt_br"), "ritual.mathmod.rebound." + part);
        }
    }

    @Test
    void everythingACircleSaysIsBilingual() {
        JsonObject english = language("en_us");
        JsonObject portuguese = language("pt_br");
        String key = "block.mathmod.rune_anchor.circle.";
        for (CircleReading.Problem problem : CircleReading.Problem.values()) {
            assertBilingualKey(english, portuguese, key + problem.name().toLowerCase(Locale.ROOT));
        }
        for (Phrase.Question question : Phrase.Question.values()) {
            assertBilingualKey(english, portuguese, key + "asks." + question.name().toLowerCase(Locale.ROOT));
        }
        for (Sign sign : Sign.values()) {
            if (sign.group() == Sign.Group.WHERE) {
                assertBilingualKey(english, portuguese, key + "where." + sign.id());
            }
        }
        for (String part : Set.of("says", "says_until", "says_between", "price", "materials", "silent", "status_signal", "executed",
                "executed_amethyst", "executed_remainder", "missing_payment", "missing_material", "too_long", "needs_player",
                "quantities", "dyed", "not_asked_quantity", "executed_dyed", "executed_dyed_amethyst", "executed_dyed_remainder",
                "carry", "carry_sealed", "carried", "carried_amethyst", "carried_remainder", "carried_dyed", "carried_dyed_amethyst", "carried_dyed_remainder", "sealed_in_person",
                "seal", "seals", "seals_here", "seals_in_person", "nothing_to_seal", "sealed", "sealed_amethyst", "sealed_remainder", "sealed_dyed", "sealed_dyed_amethyst", "sealed_dyed_remainder",
                "carry_hours", "hour.1", "hour.2", "hour.3", "point", "push", "keep", "keep_plain", "write", "heal", "cleanse", "flag", "signal", "turned", "strength", "strength_of", "wave",
                "who.self", "who.creatures", "who.foes", "to.self", "to.creatures", "to.foes", "of.creatures", "of.foes", "of.ore",
                "measure.place", "measure.distance", "measure.speed", "measure.speeds", "measure.count", "measure.at_most", "measure.times")) {
            assertBilingualKey(english, portuguese, key + part);
        }
        assertBilingualKey(english, portuguese, "item.mathmod.chalk.circle_reads");
    }

    @Test
    void everythingAPropertySaysIsBilingual() {
        JsonObject english = language("en_us");
        JsonObject portuguese = language("pt_br");
        for (Property property : PropertyTable.all()) {
            assertBilingualKey(english, portuguese, property.name());
        }
        for (Property.Way way : Property.Way.values()) {
            assertBilingualKey(english, portuguese, "property.mathmod.way." + way.id());
            if (way != Property.Way.BLOCK_STATE) {
                assertBilingualKey(english, portuguese, "property.mathmod.way." + way.id() + ".read");
            }
        }
        for (String part : Set.of("property.mathmod.gone", "property.mathmod.nothing_to_change", "property.mathmod.harms", "property.mathmod.way.wound.amount",
                "property.mathmod.way.air.amount", "property.mathmod.way.growth.amount", "screen.mathmod.sign_palette.properties",
                "screen.mathmod.sign_palette.properties.gives", "screen.mathmod.sign_palette.properties.reads", "errand.mathmod.list.reads")) {
            assertBilingualKey(english, portuguese, part);
        }
    }

    @Test
    void everythingARitualSaysIsBilingual() {
        JsonObject english = language("en_us");
        JsonObject portuguese = language("pt_br");
        for (String part : Set.of("lit", "lit_again", "put_out", "put_out_paid", "incomplete", "needs", "needs_there", "witnesses",
                "ready", "not_ready", "burns", "burns_free", "unpaid", "broken", "still_paid")) {
            assertBilingualKey(english, portuguese, "ritual.mathmod.correspondence." + part);
        }
        for (String part : Set.of("marked", "marked_again", "traveled", "incomplete", "needs", "needs_there", "witnesses", "ready", "not_ready",
                "left", "waits", "closed", "look", "alone", "too_far", "too_thin", "broken_there", "no_room", "way.north", "way.northeast",
                "way.east", "way.southeast", "way.south", "way.southwest", "way.west", "way.northwest")) {
            assertBilingualKey(english, portuguese, "ritual.mathmod.triangulation." + part);
        }
        for (String part : Set.of("incomplete", "needs", "needs_there", "tune", "muffled", "ready", "not_ready", "way.north", "way.northeast",
                "way.east", "way.southeast", "way.south", "way.southwest", "way.west", "way.northwest")) {
            assertBilingualKey(english, portuguese, "ritual.mathmod.choir." + part);
        }
        for (String part : Set.of("incomplete", "needs", "needs_there", "covered", "not_ready", "no_sun", "waits", "rain", "measures", "measured",
                "measured_both", "reach", "ready", "leaves", "stayed", "lost", "no_room", "border", "traveled")) {
            assertBilingualKey(english, portuguese, "ritual.mathmod.gnomon." + part);
        }
        for (String part : Set.of("incomplete", "needs", "needs_there", "not_ready", "crowded", "no_mould", "two_moulds", "unfit", "too_large",
                "inside", "nothing", "starts", "stopped", "fell", "guarded", "done", "waits_far", "waits_way", "waits_blocks", "size",
                "needs_blocks", "price", "ready", "turning")) {
            assertBilingualKey(english, portuguese, "ritual.mathmod.lathe." + part);
        }
        assertBilingualKey(english, portuguese, "epiphany.mathmod.solar_angle.title");
        assertBilingualKey(english, portuguese, "block.mathmod.rune_anchor.circle.sung");
        for (String payment : Set.of("amethyst", "remainder", "dyed", "dyed_amethyst", "dyed_remainder")) {
            for (String done : Set.of("lit_", "marked_", "traveled_", "sung_", "departed_")) {
                assertBilingualKey(english, portuguese, "block.mathmod.rune_anchor.circle." + done + payment);
            }
        }
    }

    @Test
    void everythingTheGuideSaysIsBilingual() {
        JsonObject english = language("en_us");
        JsonObject portuguese = language("pt_br");
        for (String part : Set.of("model", "steps", "topics", "play", "pause", "back", "next", "step", "step_chalk", "open", "item")) {
            assertBilingualKey(english, portuguese, "guide.mathmod.screen." + part);
        }
        for (Step.Tool tool : Step.Tool.values()) {
            assertBilingualKey(english, portuguese, "guide.mathmod.screen.tool." + tool.name().toLowerCase(Locale.ROOT));
        }
        for (Lesson.Group group : Lesson.Group.values()) {
            assertBilingualKey(english, portuguese, "guide.mathmod.group." + group.name().toLowerCase(Locale.ROOT));
        }
        assertBilingualKey(english, portuguese, "key.mathmod.guide");
        assertBilingualKey(english, portuguese, "key.categories.mathmod");
    }

    @Test
    void everythingTheScreenOfADrawingSaysIsBilingual() {
        JsonObject english = language("en_us");
        JsonObject portuguese = language("pt_br");
        for (Writing.Tool tool : Writing.Tool.values()) {
            assertBilingualKey(english, portuguese, "screen.mathmod.ritual_scene.tool." + tool.name().toLowerCase(Locale.ROOT));
        }
        for (String part : Set.of("network", "circle", "drawing", "model", "words", "write", "pause", "back", "next", "nearer", "farther",
                "line", "piece", "done", "dots", "formula", "as_function", "choose", "corner", "planned", "blocks", "usual", "inner", "wire",
                "no_dots", "some_dots", "only_dots", "asks.reach", "asks.middle", "asks.condition", "asks.outcome", "dots_hint", "guide_hint",
                "both_hint", "fixed_hint", "sheet_hint", "no_floor", "figure.whole", "code.becomes", "code.pace", "figure.network.judge",
                "code.network.judge", "figure.network.reads", "code.network.reads", "code.circle.push_within", "code.circle.keep_within", "code.circle.measure_within", "gauge",
                "effect", "writing", "watch", "effect_hint", "writing_hint", "effect_none", "effect.not_now", "effect.cut", "effect.unlit",
                "effect.site.store", "effect.site.target", "effect.flight", "effect.rise", "effect.gets", "library", "too_far",
                "link.missing", "link.same_column", "link.enter", "link.far", "link.pick", "back_to")) {
            assertBilingualKey(english, portuguese, "screen.mathmod.ritual_scene." + part);
        }
        for (String part : Set.of("search", "group.none", "group.does", "group.target", "group.mood", "group.tag", "order", "order.near", "order.name",
                "order.problems", "filters", "filters_on", "clear", "asks.does", "asks.target", "asks.mood", "asks.tag", "count", "away", "blocks", "empty",
                "nothing_near", "no_match", "no_tag", "new_tag", "tag_name", "put", "tag_hint", "put_on", "take_off", "state.signal", "state.touch", "state.unlit",
                "state.lit_works", "state.lit_waits", "state.lit_stopped", "state.store", "fits", "no_fit", "as_corner")) {
            assertBilingualKey(english, portuguese, "screen.mathmod.library." + part);
        }
        for (Gives gives : Gives.values()) {
            if (gives != Gives.NOTHING) {
                assertBilingualKey(english, portuguese, "screen.mathmod.library.gives." + gives.name().toLowerCase(Locale.ROOT));
            }
        }
        for (String role : Set.of("empty", "corner", "network", "source", "reader", "phrase")) {
            assertBilingualKey(english, portuguese, "screen.mathmod.ritual_scene.link." + role);
        }
        for (Does does : Does.values()) {
            assertBilingualKey(english, portuguese, "screen.mathmod.library.does." + does.name().toLowerCase(Locale.ROOT));
        }
        for (String part : Set.of("figure.", "code.")) {
            for (Phrase.Kind kind : Phrase.Kind.values()) {
                assertBilingualKey(english, portuguese, "screen.mathmod.ritual_scene." + part + "circle." + kind.name().toLowerCase(Locale.ROOT));
            }
            for (Errand.Kind kind : Errand.Kind.values()) {
                assertBilingualKey(english, portuguese, "screen.mathmod.ritual_scene." + part + "network." + kind.name().toLowerCase(Locale.ROOT));
            }
        }
        for (ErrandReport.Mood mood : ErrandReport.Mood.values()) {
            assertBilingualKey(english, portuguese, "screen.mathmod.ritual_scene.mood." + mood.name().toLowerCase(Locale.ROOT));
        }
        for (Gauge.Kind kind : EnumSet.complementOf(EnumSet.of(Gauge.Kind.STATE))) {
            assertBilingualKey(english, portuguese, "screen.mathmod.ritual_scene.gauge." + kind.name().toLowerCase(Locale.ROOT));
        }
        for (Effect.Act act : EnumSet.complementOf(EnumSet.of(Effect.Act.NONE))) {
            for (int phase = 1; phase <= act.phases().size(); phase++) {
                String name = act.name().toLowerCase(Locale.ROOT) + "." + phase;
                if (!ONLY_CAST.contains(act)) {
                    assertBilingualKey(english, portuguese, "screen.mathmod.ritual_scene.effect." + name);
                }
                if (ONLY_CAST.contains(act) || act == Effect.Act.PUSH || act == Effect.Act.GIVE || act == Effect.Act.SEAL) {
                    assertBilingualKey(english, portuguese, "screen.mathmod.ritual_scene.effect.cast." + name);
                }
            }
        }
        for (Effect.Why why : EnumSet.complementOf(EnumSet.of(Effect.Why.COUNTS))) {
            assertBilingualKey(english, portuguese, "screen.mathmod.ritual_scene.effect.why." + why.name().toLowerCase(Locale.ROOT));
        }
        for (String part : Set.of("traced", "done", "no_floor", "no_chalk")) {
            assertBilingualKey(english, portuguese, "item.mathmod.chalk.guide_" + part);
        }
        for (Ritual ritual : Ritual.values()) {
            assertBilingualKey(english, portuguese, "ritual.mathmod." + ritual.name().toLowerCase(Locale.ROOT) + ".title");
        }
    }

    @Test
    void everythingANetworkSaysIsBilingual() throws IOException {
        JsonObject english = language("en_us");
        JsonObject portuguese = language("pt_br");
        String key = "errand.mathmod.";
        for (ErrandReport.State state : ErrandReport.State.values()) {
            assertBilingualKey(english, portuguese, key + "state." + state.name().toLowerCase(Locale.ROOT));
        }
        for (NetworkReading.Problem problem : NetworkReading.Problem.values()) {
            assertBilingualKey(english, portuguese, key + "trouble." + problem.name().toLowerCase(Locale.ROOT));
        }
        for (Errand.Question question : Errand.Question.values()) {
            assertBilingualKey(english, portuguese, key + "asks." + question.name().toLowerCase(Locale.ROOT));
        }
        for (String part : Set.of("asks.other", "store", "carry_here", "carry_there", "move_here", "move_there", "stock", "judgement", "by_itself", "group",
                "signal", "block", "count.signal", "brief.signal", "brief.block", "brief.count_signal", "pace.named", "pace.times", "pace.period",
                "amount.liquid", "amount.energy", "of_eight", "sight")) {
            assertBilingualKey(english, portuguese, key + part);
        }
        for (String part : Set.of("lit", "put_out", "no_altar", "incomplete", "needs", "needs_there", "witnesses", "ready", "not_ready",
                "broken", "burns", "holds", "credit", "free", "joined", "alone", "too_far", "too_thin")) {
            assertBilingualKey(english, portuguese, "ritual.mathmod.network." + part);
        }
        for (String part : Set.of("one_only", "nothing", "named", "copied", "tooltip.stick", "tooltip.blank", "tooltip.copy", "tooltip.choose", "tooltip.cipher", "tooltip.author", "tooltip.read")) {
            assertBilingualKey(english, portuguese, "item.mathmod.ritual_sheet." + part);
        }
        for (String text : Set.of("block.mathmod.ritual_sheet", "item.mathmod.chalk.sign_no_item",
                "screen.mathmod.sign_palette.hold_item", "screen.mathmod.sign_palette.group")) {
            assertBilingualKey(english, portuguese, text);
        }
        assertTexture16("textures/item/ritual_sheet.png");
        assertTexture16("textures/block/ritual_sheet.png");
        assertModelDoesNotUseMinecraftTexture("models/item/ritual_sheet.json");
        assertModelDoesNotUseMinecraftTexture("models/block/ritual_sheet.json");
    }

    @Test
    void everythingAnAltarNeedsIsBilingual() {
        JsonObject english = language("en_us");
        JsonObject portuguese = language("pt_br");
        for (Symmetry symmetry : Symmetry.values()) {
            if (symmetry != Symmetry.NONE) {
                assertBilingualKey(english, portuguese, "structure.mathmod.symmetry." + symmetry.id());
            }
        }
        for (String part : Set.of("reached", "next", "next_there", "mass", "blocks", "pedestals", "missing", "surplus", "swap",
                "east", "west", "north", "south", "up")) {
            assertBilingualKey(english, portuguese, "structure.mathmod." + part);
        }
        for (String key : Set.of("tag.block.mathmod.altar_archive", "block.mathmod.demonstration_table.required_altar",
                "block.mathmod.demonstration_table.altar_low", "screen.mathmod.proof_desk.inscribe.altar")) {
            assertBilingualKey(english, portuguese, key);
        }
    }

    @Test
    void everyQuantityHasAChalk() throws IOException {
        JsonObject english = language("en_us");
        JsonObject portuguese = language("pt_br");
        assertEquals(ProgramQuantities.canonicalIds(), ChalkColor.DYED.stream().map(ChalkColor::id).toList());
        Set<String> dyes = new LinkedHashSet<>();
        for (ChalkColor color : ChalkColor.DYED) {
            String chalk = color.id() + "_chalk";
            assertTexture16("textures/item/" + chalk + ".png");
            assertModelDoesNotUseMinecraftTexture("models/item/" + chalk + ".json");
            assertBilingualKey(english, portuguese, "item.mathmod." + chalk);
            JsonObject recipe = JsonParser.parseString(
                    Files.readString(Path.of("src/main/resources/data/mathmod/recipe/" + chalk + ".json"))).getAsJsonObject();
            assertEquals(9, recipe.getAsJsonArray("ingredients").size());
            assertEquals("mathmod:" + chalk, recipe.getAsJsonObject("result").get("id").getAsString());
            assertEquals(8, recipe.getAsJsonObject("result").get("count").getAsInt());
            dyes.add(recipe.getAsJsonArray("ingredients").get(8).getAsJsonObject().get("tag").getAsString());
        }
        assertEquals(8, dyes.size(), "each colour needs a dye of its own");
        for (String text : Set.of("tooltip.quantity", "tooltip.dyed", "tooltip.action.instrument", "tooltip.action.erase_drawn", "only_white", "dyed_by_hand")) {
            assertBilingualKey(english, portuguese, "item.mathmod.chalk." + text);
        }
    }

    @Test
    void thePocketInstrumentsAreDrawnAndBilingual() {
        JsonObject english = language("en_us");
        JsonObject portuguese = language("pt_br");
        for (String key : Set.of("chalk.tooltip.left", "chalk.tooltip.in_use", "chalk_case.tooltip.in_use")) {
            assertBilingualKey(english, portuguese, "item.mathmod." + key);
        }
        for (String id : Set.of("cord", "field_lens", "chalk_case", "pocket_mould")) {
            assertTexture16("textures/item/" + id + ".png");
            for (String line : Set.of("", ".tooltip", ".tooltip.use", ".tooltip.other")) {
                assertBilingualKey(english, portuguese, "item.mathmod." + id + line);
            }
        }
    }

    @Test
    void everythingThePlumbLineSaysIsBilingual() {
        JsonObject english = language("en_us");
        JsonObject portuguese = language("pt_br");
        assertTexture16("textures/item/plumb.png");
        assertTexture16("textures/block/chalk_bar.png");
        assertTexture16("textures/block/chalk_node.png");
        for (SolidReading.Fault fault : SolidReading.Fault.values()) {
            assertBilingualKey(english, portuguese, "item.mathmod.plumb.fault." + fault.name().toLowerCase(Locale.ROOT));
        }
        for (String line : Set.of("", ".tooltip", ".tooltip.use", ".tooltip.undo", ".no_anchor", ".nothing_stands", ".undone", ".guarded", ".search.nothing", ".search.not_loaded",
                ".search.too_large", ".parts", ".closed", ".closed_with_hole", ".flat", ".open")) {
            assertBilingualKey(english, portuguese, "item.mathmod.plumb" + line);
        }
        for (String block : Set.of("chalk_bar", "chalk_bar.tooltip", "chalk_node", "chalk_node.tooltip", "solid_piece")) {
            assertBilingualKey(english, portuguese, "block.mathmod." + block);
        }
    }

    @Test
    void theInstrumentsAreDrawnAndEveryAnswerIsBilingual() {
        JsonObject english = language("en_us");
        JsonObject portuguese = language("pt_br");
        for (String instrument : Set.of("ruler", "drawing_compass", "set_square", "marking_string", "toothed_wheel")) {
            assertTexture16("textures/item/" + instrument + ".png");
            assertModelDoesNotUseMinecraftTexture("models/item/" + instrument + ".json");
            for (String line : Set.of("", ".tooltip", ".tooltip.use")) {
                assertBilingualKey(english, portuguese, "item.mathmod." + instrument + line);
            }
        }
        for (String answer : Set.of("tooltip.guide", "tooltip.clear", "tooltip.lift", "tooltip.change", "tooltip.color",
                "traces", "laid_shape", "learned", "nothing_learned", "no_anchor", "no_spot", "no_line", "no_floor", "no_chalk",
                "laid_ruler", "laid_compass", "laid_set_square", "laid_string", "laid_string_second", "string_tight", "laid_string_line", "laid_string_ruler", "string_on_line", "string_even", "laid_gear", "gear_inside", "gear_outside", "gear_no_ring", "gear_off_line", "gear_no_teeth", "gear_hole", "gear_line", "gear_circle", "gear_ellipse", "lifted", "drawn", "drawn_guide", "guides_cleared", "no_guides")) {
            assertBilingualKey(english, portuguese, "item.mathmod.instrument." + answer);
        }
        for (ChalkDrawing.Problem problem : ChalkDrawing.Problem.values()) {
            if (problem != ChalkDrawing.Problem.TOO_CLOSE) {
                assertBilingualKey(english, portuguese, "item.mathmod.instrument." + problem.name().toLowerCase(Locale.ROOT));
            }
        }
        for (String part : Set.of("", ".loose", ".part", ".circle", ".star", ".ellipse", ".parabola", ".hyperbola", ".wheels", ".rims", ".traced", ".only_path")) {
            assertBilingualKey(english, portuguese, "block.mathmod.rune_anchor.drawing" + part);
        }
        for (int corners : DrawnFigures.CORNERS) {
            assertBilingualKey(english, portuguese, "block.mathmod.rune_anchor.drawing.corners_" + corners);
        }
    }

    @Test
    void everyBuiltInRuneHasAnIconTexture() {
        RuneRegistry registry = new RuneRegistry();
        BuiltInRunes.registerAll(registry);

        for (RuneDefinition definition : registry.definitions()) {
            String runeName = definition.id().substring(definition.id().indexOf(':') + 1);
            assertTexture16("textures/gui/runes/" + runeName + ".png");
        }
    }

    @Test
    void everyProgrammerCatalogEntryHasAnIconTexture() {
        for (CustomSpellAction action : CustomSpellAction.values()) {
            assertRuneIcon(action.iconRuneId());
        }
        ProgramPresets.talismanPresets().forEach(preset -> assertRuneIcon(preset.iconRuneId()));
    }

    @Test
    void everyProgrammerCatalogEntryHasBilingualPresentation() {
        JsonObject english = language("en_us");
        JsonObject portuguese = language("pt_br");

        for (CustomSpellAction action : CustomSpellAction.values()) {
            assertBilingualKey(english, portuguese, action.translationKey());
        }
        for (CustomSpellAction.Category category : CustomSpellAction.Category.values()) {
            assertBilingualKey(english, portuguese, category.translationKey());
        }
        for (var category : com.mathmod.program.TalismanPreset.Category.values()) {
            assertBilingualKey(english, portuguese, category.translationKey());
        }
        ProgramPresets.talismanPresets().forEach(preset -> {
            assertBilingualKey(english, portuguese, preset.nameKey());
            assertBilingualKey(english, portuguese, preset.hintKey());
        });
    }

    @Test
    void customMobEffectsHaveBilingualNamesAndVanillaSizedIcons() {
        JsonObject english = language("en_us");
        JsonObject portuguese = language("pt_br");

        for (String effect : Set.of("soul_bound", "vital_infusion", "parsimony", "conservation")) {
            assertBilingualKey(english, portuguese, "effect.mathmod." + effect);
            assertTextureSize("textures/mob_effect/" + effect + ".png", 18, 18);
        }
    }

    @Test
    void everyTheoremProvenanceHasBilingualPresentation() {
        JsonObject english = language("en_us");
        JsonObject portuguese = language("pt_br");

        assertTrue(english.has("screen.mathmod.rune_programmer.theorem_provenance"));
        assertTrue(portuguese.has("screen.mathmod.rune_programmer.theorem_provenance"));
        ProgramPresets.talismanPresets().forEach(preset -> {
            String key = preset.provenance().translationKey();
            assertTrue(english.has(key), "Missing English " + key);
            assertTrue(portuguese.has(key), "Missing PT-BR " + key);
        });
    }

    @Test
    void everyRuneFormInputHasBilingualPresentation() {
        JsonObject english = language("en_us");
        JsonObject portuguese = language("pt_br");

        assertTrue(english.has("screen.mathmod.rune_programmer.forms"));
        assertTrue(portuguese.has("screen.mathmod.rune_programmer.forms"));
        for (CustomInputSlot input : CustomInputSlot.values()) {
            assertTrue(english.has(input.translationKey()), "Missing English " + input.translationKey());
            assertTrue(portuguese.has(input.translationKey()), "Missing PT-BR " + input.translationKey());
        }
    }

    @Test
    void everyBuiltInMaterialTranslationIsBilingual() {
        JsonObject english = language("en_us");
        JsonObject portuguese = language("pt_br");
        KubeJsRuneRegistrationApi api = new KubeJsRuneRegistrationApi(new RuneRegistry());

        api.materials().stream()
                .map(material -> material.displayTranslationKey())
                .filter(key -> key != null)
                .forEach(key -> {
                    assertTrue(english.has(key), "Missing English " + key);
                    assertTrue(portuguese.has(key), "Missing PT-BR " + key);
                });
    }

    @Test
    void everyRuneTypeHasBilingualPresentation() {
        JsonObject english = language("en_us");
        JsonObject portuguese = language("pt_br");

        for (RuneType type : RuneType.values()) {
            String key = type.translationKey();
            assertTrue(english.has(key), "Missing English " + key);
            assertTrue(portuguese.has(key), "Missing PT-BR " + key);
            assertFalse(english.get(key).getAsString().isBlank(), "Blank English " + key);
            assertFalse(portuguese.get(key).getAsString().isBlank(), "Blank PT-BR " + key);
        }
    }

    @Test
    void everyQuantityAndAspectHasBilingualPresentation() {
        JsonObject english = language("en_us");
        JsonObject portuguese = language("pt_br");
        RuneRegistry registry = new RuneRegistry();
        BuiltInRunes.registerAll(registry);
        KubeJsRuneRegistrationApi api = new KubeJsRuneRegistrationApi(registry);
        Set<String> attributes = new LinkedHashSet<>(com.mathmod.runes.ProgramQuantities.canonicalIds());

        registry.definitions().forEach(definition -> definition.attributeRequirements()
                .forEach(requirement -> attributes.add(requirement.attribute())));
        api.materials().forEach(material -> attributes.addAll(material.attributes().keySet()));

        Set<String> keys = new LinkedHashSet<>();
        attributes.forEach(attribute -> keys.add(ProgramAttributes.translationKey(attribute)));
        for (com.mathmod.runes.RuneAspect aspect : com.mathmod.runes.RuneAspect.values()) {
            keys.add(aspect.translationKey());
        }
        for (String key : keys) {
            assertTrue(english.has(key), "Missing English " + key);
            assertTrue(portuguese.has(key), "Missing PT-BR " + key);
            assertFalse(english.get(key).getAsString().isBlank(), "Blank English " + key);
            assertFalse(portuguese.get(key).getAsString().isBlank(), "Blank PT-BR " + key);
        }
    }

    private static void assertRuneIcon(String iconId) {
        String path = iconId.substring(iconId.indexOf(':') + 1);
        assertTexture16("textures/gui/runes/" + path + ".png");
    }

    private static JsonObject language(String language) {
        Path path = ASSET_ROOT.resolve("lang/" + language + ".json");
        try {
            return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        } catch (Exception exception) {
            throw new AssertionError("Could not read " + path, exception);
        }
    }

    private static void assertBilingualKey(JsonObject english, JsonObject portuguese, String key) {
        assertTrue(english.has(key), "Missing English " + key);
        assertTrue(portuguese.has(key), "Missing PT-BR " + key);
        assertFalse(english.get(key).getAsString().isBlank(), "Blank English " + key);
        assertFalse(portuguese.get(key).getAsString().isBlank(), "Blank PT-BR " + key);
    }

    private static void assertTexture16(String texturePath) {
        assertTextureSize(texturePath, 16, 16);
    }

    private static void assertTextureSize(String texturePath, int width, int height) {
        Path path = ASSET_ROOT.resolve(texturePath);
        assertTrue(Files.exists(path), "Missing texture " + texturePath);
        try {
            BufferedImage image = ImageIO.read(path.toFile());
            assertTrue(image != null, "Unreadable texture " + texturePath);
            assertTrue(image.getWidth() == width && image.getHeight() == height,
                    texturePath + " must be " + width + "x" + height
                            + " but was " + image.getWidth() + "x" + image.getHeight());
        } catch (IOException exception) {
            throw new AssertionError("Could not read texture " + texturePath, exception);
        }
    }

    private static void assertModelDoesNotUseMinecraftTexture(String modelPath) {
        String json;
        try {
            json = Files.readString(ASSET_ROOT.resolve(modelPath));
        } catch (Exception exception) {
            throw new AssertionError("Could not read " + modelPath, exception);
        }
        assertFalse(json.contains("\"layer0\": \"minecraft:"), modelPath + " still uses a vanilla item texture");
        assertFalse(json.contains("\"all\": \"minecraft:"), modelPath + " still uses a vanilla block texture");
    }
}
