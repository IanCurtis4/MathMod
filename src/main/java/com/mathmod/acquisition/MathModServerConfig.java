package com.mathmod.acquisition;

import com.mathmod.MathMod;
import com.mathmod.ritual.ChamberRule;
import com.mathmod.ritual.PeopleRule;
import com.mathmod.ritual.SunRule;
import com.mathmod.manuscript.ManuscriptDefinitions;
import java.util.List;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class MathModServerConfig {
    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.BooleanValue MANUSCRIPT_LOOT_ENABLED;
    private static final ModConfigSpec.BooleanValue MATHEMAGICIAN_PROFESSION_ENABLED;
    private static final ModConfigSpec.BooleanValue MATHEMAGICIAN_TRADES_ENABLED;
    private static final ModConfigSpec.BooleanValue MATHEMAGICIAN_HOUSE_ENABLED;
    private static final ModConfigSpec.BooleanValue MATHEMAGICIAN_IN_VILLAGES;
    private static final ModConfigSpec.EnumValue<SurplusPolicy> SURPLUS_POLICY;
    private static final ModConfigSpec.IntValue VILLAGE_LOOT_CHANCE_NUMERATOR;
    private static final ModConfigSpec.IntValue VILLAGE_LOOT_CHANCE_DENOMINATOR;

    private static final ModConfigSpec.BooleanValue WARD_PUSHES_OUTSIDERS;
    private static final ModConfigSpec.EnumValue<ChamberRule> CHAMBER_OPENS_FOR;
    private static final ModConfigSpec.EnumValue<PeopleRule> AUTOMATIC_MAGIC_ON_PEOPLE;
    private static final ModConfigSpec.EnumValue<SunRule> HOUR_OF_DAY_NEEDS;
    private static final ModConfigSpec.BooleanValue WINDOW_LEARNS;
    private static final ModConfigSpec.EnumValue<HelperRule> HELPERS_WORK;
    private static final ModConfigSpec.BooleanValue SEAL_ACCEPTS_ONLY_ALLOWED;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> SEAL_REFUSED_MODS;
    /** Mods whose machines are parts of something bigger, or remember where they stand. */
    private static final List<String> USUALLY_REFUSED = List.of("ae2", "create", "immersiveengineering", "refinedstorage");

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("manuscript_acquisition");
        MANUSCRIPT_LOOT_ENABLED = builder.define("manuscriptLootEnabled", true);
        MATHEMAGICIAN_PROFESSION_ENABLED = builder.define("mathemagicianProfessionEnabled", true);
        MATHEMAGICIAN_TRADES_ENABLED = builder.define("mathemagicianTradesEnabled", true);
        MATHEMAGICIAN_HOUSE_ENABLED = builder.define("mathemagicianHouseEnabled", false);
        MATHEMAGICIAN_IN_VILLAGES = builder.comment("True to build a Mathemagician's house, with a sanctuary behind it, as one of the houses of new villages.",
                        "How often is up to the weights in data/mathmod/worldgen/template_pool/village. It takes effect when the world is opened again.")
                .define("mathemagicianInVillages", true);
        SURPLUS_POLICY = builder.defineEnum("surplusPolicy", SurplusPolicy.KEEP);
        VILLAGE_LOOT_CHANCE_NUMERATOR = builder.defineInRange("villageLootChanceNumerator", 1, 0, 1_000);
        VILLAGE_LOOT_CHANCE_DENOMINATOR = builder.defineInRange("villageLootChanceDenominator", 3, 1, 1_000);
        builder.pop();
        builder.push("great_rituals");
        WARD_PUSHES_OUTSIDERS = builder.comment("True when the shell of a Ward also pushes players who did not sign its Roll.")
                .define("wardPushesOutsiders", false);
        CHAMBER_OPENS_FOR = builder.comment(
                        "Who may open and close the Chamber of somebody, and take what is sealed in it to another one. It belongs to whoever opened it first with a hand.",
                        "ANYONE: everybody, as with a chest.",
                        "OWNER_OR_SIGNATURE: its owner, and those who signed a Roll of the owner that chalk joins to its Anchor.",
                        "OWNER: only its owner.",
                        "With the last two, redstone, networks and other magic that nobody started do not open it either, or a lever would be enough.",
                        "Operators always may. Nothing here stops a hopper at a Chamber that is open, or somebody who breaks its Anchor: that is up to a mod that protects land.")
                .defineEnum("chamberOpensFor", ChamberRule.USUAL);
        builder.pop();
        builder.push("automatic_magic");
        AUTOMATIC_MAGIC_ON_PEOPLE = builder.comment(
                        "What magic that nobody started (by redstone, a network, a creature on a trigger, or another magic that these woke) needs to act on a player.",
                        "ALTAR: only a lit Altar of Correspondence, on those in its area.",
                        "SIGNATURE: only on those who signed a Roll that chalk joins to the Anchor.",
                        "ALTAR_OR_SIGNATURE: one of the two is enough.",
                        "ALTAR_AND_SIGNATURE: only an altar, and only on those who signed.",
                        "ANYONE: nothing is asked. It acts on any player in reach, who may not have agreed to it.",
                        "NOBODY: it never acts on players.",
                        "Magic that a player starts by hand, or by stepping on a trigger, is not automatic.")
                .defineEnum("automaticMagicOnPeople", PeopleRule.USUAL);
        builder.pop();
        builder.push("hour_of_day");
        HOUR_OF_DAY_NEEDS = builder.comment(
                        "Who has to agree before the ritual of the sun takes it to another hour. Whoever touches the Anchor agrees, and so do those who signed a Roll that chalk joins to it.",
                        "Only players in dimensions where the sun moves are asked, and no spectators.",
                        "AS_SLEEPING: as many as the game rule playersSleepingPercentage asks to skip a night.",
                        "EVERYBODY: all of them.",
                        "ANYONE: the one who touches it is enough.",
                        "To turn the ritual off, use data/mathmod/mathmod/rituals/sun.json.")
                .defineEnum("hourOfDayNeeds", SunRule.USUAL);
        builder.pop();
        builder.push("chalk_window");
        WINDOW_LEARNS = builder.comment(
                        "True: the window of the chalk opens after the first circle that works, and has each symbol and figure once the player has used it.",
                        "Every symbol can be drawn by hand from the start all the same. Whoever played before this existed keeps the whole window.",
                        "False: the window has everything for everybody.")
                .define("windowLearns", true);
        builder.pop();
        builder.push("seal");
        SEAL_ACCEPTS_ONLY_ALLOWED = builder.comment(
                        "What the Seal takes with all that is in it. False: every block that keeps something, but those in the block tag mathmod:seal_refused",
                        "and those of the mods below. True: only blocks in the block tag mathmod:seal_allowed.")
                .define("sealAcceptsOnlyAllowed", false);
        SEAL_REFUSED_MODS = builder.comment(
                        "Mods whose blocks the Seal refuses, by the first part of their ids. A block in the tag mathmod:seal_allowed is taken all the same.")
                .defineListAllowEmpty("sealRefusedMods", USUALLY_REFUSED, () -> "", mod -> mod instanceof String);
        builder.pop();
        builder.push("helpers");
        HELPERS_WORK = builder.comment(
                        "For whom what saves work after somebody has done it by hand works. Today that is the Plotter, the pocket Tracer and the Builder's Hand.",
                        "EARNED: whoever has the epiphany that the helper asks for. The Plotter asks for Scale, one form that worked in two sizes.",
                        "The pocket Tracer asks for Motion, one machine of blocks that drew with one notch changed.",
                        "The Builder's Hand asks for one whole work that a Plotter put up.",
                        "NEVER: nobody. Plans and their guides stay, and hands put up the blocks. A Tracer of blocks still draws.",
                        "FREE: everybody, from the start.",
                        "What a player has learned stays, whatever is chosen here.")
                .defineEnum("helpersWork", HelperRule.USUAL);
        builder.pop();
        SPEC = builder.build();
    }

    private MathModServerConfig() {
    }

    public static boolean wardPushesOutsiders() {
        return SPEC.isLoaded() && WARD_PUSHES_OUTSIDERS.get();
    }

    public static ChamberRule chamberOpensFor() {
        return SPEC.isLoaded() ? CHAMBER_OPENS_FOR.get() : ChamberRule.USUAL;
    }

    /** Without the profession, nobody would live in the house. */
    public static boolean mathemagicianInVillages() {
        return !SPEC.isLoaded() || MATHEMAGICIAN_IN_VILLAGES.get() && MATHEMAGICIAN_PROFESSION_ENABLED.get();
    }

    public static PeopleRule automaticMagicOnPeople() {
        return SPEC.isLoaded() ? AUTOMATIC_MAGIC_ON_PEOPLE.get() : PeopleRule.USUAL;
    }

    public static SunRule hourOfDayNeeds() {
        return SPEC.isLoaded() ? HOUR_OF_DAY_NEEDS.get() : SunRule.USUAL;
    }

    public static HelperRule helpersWork() {
        return SPEC.isLoaded() ? HELPERS_WORK.get() : HelperRule.USUAL;
    }

    public static boolean windowLearns() {
        return SPEC.isLoaded() && WINDOW_LEARNS.get();
    }

    public static boolean sealAcceptsOnlyAllowed() {
        return SPEC.isLoaded() && SEAL_ACCEPTS_ONLY_ALLOWED.get();
    }

    public static List<? extends String> sealRefusedMods() {
        return SPEC.isLoaded() ? SEAL_REFUSED_MODS.get() : USUALLY_REFUSED;
    }

    public static ManuscriptAcquisitionConfig snapshot() {
        // GameTest/datapack bootstrap can request a snapshot before SERVER config loads.
        if (!SPEC.isLoaded()) {
            return ManuscriptAcquisitionConfig.defaults();
        }
        return new ManuscriptAcquisitionConfig(
                MANUSCRIPT_LOOT_ENABLED.get(),
                MATHEMAGICIAN_PROFESSION_ENABLED.get(),
                MATHEMAGICIAN_TRADES_ENABLED.get(),
                MATHEMAGICIAN_HOUSE_ENABLED.get(),
                SURPLUS_POLICY.get(),
                VILLAGE_LOOT_CHANCE_NUMERATOR.get(),
                VILLAGE_LOOT_CHANCE_DENOMINATOR.get()
        );
    }

    public static void onConfigLoading(ModConfigEvent.Loading event) {
        refreshPublishedConfig(event);
    }

    public static void onConfigReloading(ModConfigEvent.Reloading event) {
        refreshPublishedConfig(event);
    }

    private static void refreshPublishedConfig(ModConfigEvent event) {
        ModConfig config = event.getConfig();
        if (config.getType() != ModConfig.Type.SERVER || !MathMod.MOD_ID.equals(config.getModId())) {
            return;
        }
        long generation = ManuscriptDefinitions.refreshAcquisitionConfig(snapshot());
        MathMod.LOGGER.info("Refreshed manuscript acquisition configuration at generation {}", generation);
    }
}
