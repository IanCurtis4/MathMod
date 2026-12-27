package com.mathmod.client.screen;

import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.client.formula.FormulaBox;
import com.mathmod.client.formula.FormulaComposer;
import com.mathmod.client.formula.FormulaGlyph;
import com.mathmod.client.formula.FormulaLayout;
import com.mathmod.client.screen.ProgrammerLayout.Rect;
import com.mathmod.knowledge.KnowledgePolicy;
import com.mathmod.knowledge.KnowledgeRequirement;
import com.mathmod.knowledge.KnowledgeService;
import com.mathmod.network.InscribeFormulaPayload;
import com.mathmod.network.OpenProgrammerHelpPayload;
import com.mathmod.network.SpellEffectRequestPayload;
import com.mathmod.program.CastRemainder;
import com.mathmod.program.CostLedger;
import com.mathmod.program.CostLedgerLine;
import com.mathmod.program.CostLedgerModifier;
import com.mathmod.program.ItemSelectors;
import com.mathmod.program.PlayerProgramCosts;
import com.mathmod.program.ProgramCostLine;
import com.mathmod.program.ProgramCostPlan;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.program.ProgramNameComponents;
import com.mathmod.program.ProgramPresets;
import com.mathmod.program.ProgramResources;
import com.mathmod.program.ProgramStorage;
import com.mathmod.program.ProgramTiers;
import com.mathmod.program.ProofFormula;
import com.mathmod.program.TalismanPreset;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.runes.MathModRuneBootstrap;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramNode;
import com.mathmod.runes.ProgramQuantities;
import com.mathmod.runes.RuneTier;
import com.mathmod.scene.Effect;
import com.mathmod.screen.RuneProgrammerMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.CommonInputs;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import com.mathmod.tables.Prices;
import com.mathmod.tables.TurnedOffRunes;

/**
 * The Proof Desk: one screen where a spell is a horizontal formula made of icons and own glyphs,
 * with its costs on the pieces that cause them and the recipe that pays for it below.
 *
 * <p>Everything shown here is a prediction. The server rebuilds, checks and charges the proof.
 */
public final class ProofDeskScreen extends AbstractContainerScreen<RuneProgrammerMenu> {
    private static final String KEY = "screen.mathmod.proof_desk.";
    private static final int SLOT = 20;
    private static final int REFRESH_TICKS = 5;
    private static final int MAX_ORIGINS = 8;

    private ProofDeskLayout desk = ProofDeskLayout.forViewport(512, 400, false);
    private final List<Spell> spells = new ArrayList<>();
    private final Map<TalismanPreset, RuneTier> theoremTiers = new HashMap<>();
    private Spell spell;
    private int stripOffset;

    // The formula being written. The parts are kept while it is incomplete.
    private ProofFormula.Effect effect;
    private ProofFormula.Target target;
    private ProofFormula formula;
    private String selected = FormulaComposer.EFFECT;

    private ProgramGraph graph;
    private Snapshot snapshot = Snapshot.EMPTY;
    private FormulaLayout drawing;
    private int meterWidth;
    private List<FormattedCharSequence> reading = List.of();
    private int panX;
    private boolean panning;
    private boolean dirty;
    private String focusKey;
    private int ticks;
    private SpellEffectPane pane;
    private ProgramGraph foreseen;
    /** What was asked for the talisman on another screen, until the server has written it. */
    private ProgramGraph awaited;
    /** True while the model takes the place of the formula, where there is no room for both. */
    private boolean effectShows;

    /** One entry of the strip: the inscribed proof, a new formula, or a theorem. */
    private record Spell(Kind kind, TalismanPreset preset) {
        private enum Kind { INSCRIBED, NEW, THEOREM }
    }

    /** What the held talisman and the inventory say about the current formula. */
    private record Snapshot(ProgramGraph inscribed, boolean current, ProgramCostPlan plan, Map<String, Integer> held,
                            int remainder, boolean cisternNear, boolean prepareAgain, RuneTier here) {
        private static final Snapshot EMPTY = new Snapshot(null, false, null, Map.of(), 0, false, false, ProgramTiers.IN_HAND);

        private boolean prepared() {
            return current && plan != null && plan.success();
        }
    }

    public ProofDeskScreen(RuneProgrammerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    // ---- setup

    @Override
    protected void init() {
        desk = ProofDeskLayout.forViewport(width, height, itemOverlayLoaded());
        imageWidth = desk.width();
        imageHeight = desk.height();
        super.init();
        if (pane == null) {
            pane = new SpellEffectPane(font, this::ask);
        }
        if (spell == null) {
            openFirstSpell();
        }
        snapshot = snapshot();
        syncInscribedEntry();
        layoutDrawing();
        placeModel();
        addHeader();
        addStrip();
        addTerms();
        addTray();
        addActions();
        restoreFocus();
    }

    private static boolean itemOverlayLoaded() {
        ModList modList = ModList.get();
        return modList.isLoaded("jei") || modList.isLoaded("emi") || modList.isLoaded("roughlyenoughitems");
    }

    private void openFirstSpell() {
        spells.clear();
        Optional<ProgramGraph> inscribed = ProgramStorage.get(heldStack());
        inscribed.ifPresent(ignored -> spells.add(new Spell(Spell.Kind.INSCRIBED, null)));
        spells.add(new Spell(Spell.Kind.NEW, null));
        ProgramPresets.talismanPresets().forEach(preset -> {
            spells.add(new Spell(Spell.Kind.THEOREM, preset));
            theoremTiers.put(preset, ProgramTiers.requiredTier(preset.graph()));
        });
        select(inscribed.isPresent() ? spells.get(0) : spells.get(1 + theoremIndex("mathmod:hop")));
    }

    /** Keeps the talisman's own entry in the strip only while something is inscribed. */
    private void syncInscribedEntry() {
        boolean listed = spells.get(0).kind() == Spell.Kind.INSCRIBED;
        if (listed == (snapshot.inscribed() != null)) {
            return;
        }
        if (listed) {
            spells.remove(0);
        } else {
            spells.add(0, new Spell(Spell.Kind.INSCRIBED, null));
        }
        revealInStrip();
    }

    private static int theoremIndex(String id) {
        List<TalismanPreset> presets = ProgramPresets.talismanPresets();
        for (int index = 0; index < presets.size(); index++) {
            if (presets.get(index).id().equals(id)) {
                return index;
            }
        }
        return 0;
    }

    /** Shows the proof of the talisman as soon as it is this one. */
    ProofDeskScreen awaiting(ProgramGraph next) {
        awaited = next;
        return this;
    }

    private void showAwaited() {
        if (awaited != null && ProgramStorage.get(heldStack()).filter(awaited::equals).isPresent()) {
            awaited = null;
            snapshot = snapshot();
            syncInscribedEntry();
            select(spells.get(0));
        }
    }

    /** Opens a theorem by id. Used by the visual check. */
    public void showTheorem(String id) {
        spells.stream().filter(candidate -> candidate.preset() != null && candidate.preset().id().equals(id))
                .findFirst().ifPresent(this::select);
    }

    /** Starts an empty formula. Used by the visual check. */
    public void showNewFormula() {
        spells.stream().filter(candidate -> candidate.kind() == Spell.Kind.NEW).findFirst().ifPresent(this::select);
    }

    private void select(Spell next) {
        // On the way back a click comes before what is awaited; the first choice of a new screen does not.
        awaited = spell == null ? awaited : null;
        spell = next;
        effect = null;
        target = null;
        formula = null;
        graph = switch (next.kind()) {
            case NEW -> null;
            case THEOREM -> next.preset().graph();
            case INSCRIBED -> ProgramStorage.get(heldStack()).orElse(null);
        };
        ProofFormula.recover(graph).ifPresent(recovered -> {
            formula = recovered;
            effect = recovered.effect();
            target = recovered.target();
        });
        selected = formula == null ? FormulaComposer.EFFECT : numberSlot(formula);
        panX = 0;
        revealInStrip();
        changed();
    }

    private static String numberSlot(ProofFormula formula) {
        return formula.argument() == ProofFormula.Argument.ORE_MEAN ? FormulaComposer.LIMIT : FormulaComposer.AMOUNT;
    }

    private void write(ProofFormula next) {
        formula = next;
        graph = next.toGraph();
        changed();
    }

    private void chooseEffect(ProofFormula.Effect next) {
        if (effect != next) {
            effect = next;
            if (!next.accepts(target)) {
                target = null;
            }
            if (next.targets().size() == 1) {
                target = next.targets().get(0);
            }
            formula = null;
        }
        advance(null);
    }

    private void chooseTarget(ProofFormula.Target next) {
        target = next;
        ProofFormula previous = formula;
        formula = null;
        if (previous != null) {
            write(new ProofFormula(effect, next, previous.argument(), previous.amount(), previous.limit(), previous.radius())
                    .withAmount(previous.amount()));
            return;
        }
        advance(null);
    }

    /** Goes to the next empty part, or completes the formula with safe starting numbers. */
    private void advance(ProofFormula.Argument argument) {
        if (formula != null && argument == null) {
            return;
        }
        ProofFormula.Argument only = effect.arguments().size() == 1 ? effect.arguments().get(0) : argument;
        if (target == null) {
            graph = null;
            selected = FormulaComposer.TARGET;
            changed();
        } else if (only == null) {
            graph = null;
            selected = FormulaComposer.ARGUMENT;
            changed();
        } else {
            ProofFormula next = ProofFormula.defaults(effect, target, only);
            selected = numberSlot(next);
            write(next);
        }
    }

    private void changed() {
        dirty = true;
    }

    // ---- what the spell would do now

    private void placeModel() {
        Rect area = desk.besideModel() ? desk.model() : desk.board();
        pane.place(leftPos + area.x(), topPos + area.y(), area.width(), area.height());
        if (modelShows() && (foreseen == null || !foreseen.equals(graph))) {
            foreseen = graph;
            pane.change(graph == null);
        }
    }

    private boolean modelShows() {
        return desk.besideModel() || effectShows;
    }

    private boolean formulaShows() {
        return desk.besideModel() || !effectShows;
    }

    private void ask(int number) {
        int theorem = formula == null && spell.preset() != null ? spell.preset().buttonId() : -1;
        PacketDistributor.sendToServer(new SpellEffectRequestPayload(number, theorem, Optional.ofNullable(formula)));
    }

    /** News from the server for the desk that is open. */
    public static void show(int number, Effect effect) {
        if (Minecraft.getInstance().screen instanceof ProofDeskScreen screen && screen.pane != null) {
            screen.pane.show(number, effect);
        }
    }

    /** Shows the effect at a share of its time, for pictures of the screen. */
    public void showEffect(double share) {
        if (!modelShows()) {
            turn();
        }
        pane.stopAt(share);
    }

    /** Pixels from the left side to the end of the desk itself, for pictures of the screen. */
    public int deskWidth() {
        return desk.strip().right() + desk.strip().x();
    }

    /** Where the model shows a creature or a place that the spell reaches, for pictures of the screen. */
    public double[] pointAtTarget() {
        return pane.pointAtTarget();
    }

    /** From the formula to the model in its place, or back. */
    private void turn() {
        effectShows = !effectShows;
        if (!modelShows()) {
            pane.close();
        }
        foreseen = null;
        changed();
    }

    @Override
    public void removed() {
        super.removed();
        if (pane != null) {
            pane.close();
        }
        foreseen = null;
    }

    // ---- state read from the player

    private ItemStack heldStack() {
        return minecraft == null || minecraft.player == null
                ? ItemStack.EMPTY : minecraft.player.getItemInHand(menu.hand());
    }

    private Snapshot snapshot() {
        if (minecraft == null || minecraft.player == null) {
            return Snapshot.EMPTY;
        }
        ItemStack stack = heldStack();
        ProgramGraph inscribed = ProgramStorage.get(stack).orElse(null);
        if (graph == null) {
            return new Snapshot(inscribed, false, null, Map.of(), 0, false, false, menu.inscriptionTier());
        }
        // The factored theorem is stored as its lowered graph, next to its own source.
        boolean factored = spell.preset() != null && ProgramPresets.isFactoredLeap(spell.preset())
                && stack.has(ModDataComponents.PROGRAM_SCOPED_SOURCE.get());
        boolean current = graph.equals(inscribed) || factored;
        ProgramCostPlan plan = PlayerProgramCosts.planFor(minecraft.player, graph,
                current ? ProgramResources.get(stack) : PlayerProgramCosts.recommendedFor(minecraft.player, graph));
        Map<String, Integer> held = new LinkedHashMap<>();
        neededItems(plan).keySet().forEach(selector -> held.put(selector, countHeld(selector) + onPedestals(plan, selector)));
        int remainder = CastRemainder.units(plan);
        boolean cisternNear = remainder > 0 && RemainderCisternBlockEntity.nearest(
                minecraft.level, minecraft.player.blockPosition(), null, cistern -> true).isPresent();
        boolean prepareAgain = current
                && PlayerProgramCosts.canPrepareAgain(minecraft.player, graph, ProgramResources.get(stack));
        return new Snapshot(inscribed, current, plan, held, remainder, cisternNear, prepareAgain, menu.inscriptionTier());
    }

    private static Map<String, Integer> neededItems(ProgramCostPlan plan) {
        Map<String, Integer> needed = new LinkedHashMap<>();
        for (ProgramCostLine line : plan.lines()) {
            needed.merge(line.selector(), line.quantity(), Integer::sum);
        }
        return needed;
    }

    /** Units of this catalyst that Witness Pedestals hold for this proof. */
    private static int onPedestals(ProgramCostPlan plan, String selector) {
        return plan.lines().stream().filter(line -> !line.consumed() && line.selector().equals(selector))
                .map(ProgramCostLine::id).distinct()
                .mapToInt(material -> plan.modifiers().pedestals().getOrDefault(material, 0)).sum();
    }

    private int countHeld(String selector) {
        int count = 0;
        Inventory inventory = minecraft.player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty() && ItemSelectors.matches(stack, selector)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    /** The first study this proof needs and the player lacks. */
    private Optional<KnowledgeRequirement> missingStudy() {
        if (graph == null || minecraft == null || minecraft.player == null) {
            return Optional.empty();
        }
        var knowledge = KnowledgeService.get(minecraft.player);
        Optional<TalismanPreset> theorem = ProgramPresets.presetForGraph(graph);
        if (theorem.isPresent()) {
            return KnowledgePolicy.requirementFor(theorem.get()).filter(requirement -> !requirement.isSatisfiedBy(knowledge));
        }
        return graph.nodes().stream().map(ProgramNode::runeId).distinct()
                .flatMap(rune -> KnowledgePolicy.requirementForRune(rune).stream())
                .filter(requirement -> !requirement.isSatisfiedBy(knowledge))
                .findFirst();
    }

    private Optional<Component> forbiddenHere() {
        return graph == null || snapshot.plan() == null ? Optional.empty()
                : TurnedOffRunes.warning(graph).or(() -> ProgramMessageComponents.dimensionWarning(graph, snapshot.plan().modifiers().constants()));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (modelShows()) {
            pane.tick();
        }
        showAwaited();
        if (++ticks % REFRESH_TICKS == 0 && !snapshot.equals(snapshot())) {
            changed();
        }
    }

    // ---- widgets

    private void addHeader() {
        Rect area = desk.title();
        int right = leftPos + area.right();
        Component laboratory = Component.translatable("screen.mathmod.rune_programmer.tab_custom");
        Component resources = Component.translatable(KEY + "resources");
        MathButton help = MathButton.iconAction(right - 16, topPos + area.y(), 16, 16,
                Component.translatable(KEY + "help"), Component.literal("?"),
                button -> PacketDistributor.sendToServer(OpenProgrammerHelpPayload.INSTANCE), MathButton.Tone.INSPECTION);
        help.active = ModList.get().isLoaded("patchouli");
        help.setTooltip(Tooltip.create(help.getMessage()));
        right -= 18;
        int resourcesWidth = Math.min(80, font.width(resources) + 14);
        MathButton details = MathButton.iconAction(right - resourcesWidth, topPos + area.y(), resourcesWidth, 16,
                resources, null, button -> press(RuneProgrammerMenu.OPEN_RESOURCES_BUTTON), MathButton.Tone.RESOURCE);
        details.setTooltip(Tooltip.create(Component.translatable(KEY + "resources_hint")));
        details.active = snapshot.inscribed() != null;
        right -= resourcesWidth + 2;
        int laboratoryWidth = Math.min(80, font.width(laboratory) + 14);
        MathButton workshop = MathButton.iconAction(right - laboratoryWidth, topPos + area.y(), laboratoryWidth, 16,
                laboratory, null, button -> openLaboratory(), MathButton.Tone.PRIMARY);
        workshop.setTooltip(Tooltip.create(Component.translatable(KEY + "laboratory_hint")));
        right -= laboratoryWidth + 2;
        Component ciphers = Component.translatable("screen.mathmod.ciphers.title");
        int ciphersWidth = Math.min(60, font.width(ciphers) + 14);
        MathButton known = MathButton.iconAction(right - ciphersWidth, topPos + area.y(), ciphersWidth, 16, ciphers, null, button -> CiphersScreen.open(menu), MathButton.Tone.PRIMARY);
        known.setTooltip(Tooltip.create(Component.translatable(KEY + "ciphers_hint")));
        addRenderableWidget(known);
        if (!desk.besideModel()) {
            right -= ciphersWidth + 2;
            Component name = Component.translatable("screen.mathmod.ritual_scene.effect");
            Part effectButton = new Part("effect", right - 16, topPos + area.y(), 16, 16, name, this::turn, (graphics, self) -> {
                paintFrame(graphics, self.getX(), self.getY(), 16, 16, effectShows, self.isHoveredOrFocused(), true);
                blit(graphics, FormulaComposer.sprite("gaze"), self.getX(), self.getY(), 16, 16);
            });
            effectButton.setTooltip(Tooltip.create(Component.translatable(KEY + (effectShows ? "effect_model.back" : "effect_model.hint"))));
            addRenderableWidget(effectButton);
        }
        addRenderableWidget(workshop);
        addRenderableWidget(details);
        addRenderableWidget(help);
    }

    private void openLaboratory() {
        if (minecraft != null && minecraft.player != null) {
            minecraft.setScreen(new RuneProgrammerScreen(menu, minecraft.player.getInventory(), title));
        }
    }

    private int visibleSpells() {
        return Math.max(1, (desk.strip().width() - 28) / (SLOT + 2));
    }

    private void revealInStrip() {
        int index = spells.indexOf(spell);
        int visible = visibleSpells();
        if (index < stripOffset) {
            stripOffset = index;
        } else if (index >= stripOffset + visible) {
            stripOffset = index - visible + 1;
        }
    }

    private void scrollStrip(int amount) {
        int next = Math.max(0, Math.min(Math.max(0, spells.size() - visibleSpells()), stripOffset + amount));
        if (next != stripOffset) {
            stripOffset = next;
            changed();
        }
    }

    private void addStrip() {
        Rect area = desk.strip();
        int visible = visibleSpells();
        stripOffset = Math.max(0, Math.min(Math.max(0, spells.size() - visible), stripOffset));
        int x = leftPos + area.x();
        int y = topPos + area.y() + 1;
        MathButton back = MathButton.iconAction(x, y, 12, SLOT, Component.translatable(KEY + "previous"),
                Component.literal("<"), button -> scrollStrip(-visible), MathButton.Tone.NEUTRAL);
        back.active = stripOffset > 0;
        addRenderableWidget(back);
        for (int index = stripOffset; index < Math.min(spells.size(), stripOffset + visible); index++) {
            Spell entry = spells.get(index);
            Part part = new Part("spell:" + index, x + 14 + (index - stripOffset) * (SLOT + 2), y, SLOT, SLOT,
                    spellName(entry), () -> select(entry), (graphics, self) -> paintSpell(graphics, self, entry));
            part.setTooltip(Tooltip.create(spellTooltip(entry)));
            addRenderableWidget(part);
        }
        MathButton next = MathButton.iconAction(leftPos + area.right() - 12, y, 12, SLOT, Component.translatable(KEY + "next"),
                Component.literal(">"), button -> scrollStrip(visible), MathButton.Tone.NEUTRAL);
        next.active = stripOffset + visible < spells.size();
        addRenderableWidget(next);
    }

    private Component spellName(Spell entry) {
        return switch (entry.kind()) {
            case NEW -> Component.translatable(KEY + "new");
            case THEOREM -> Component.translatable(entry.preset().nameKey());
            case INSCRIBED -> snapshot.inscribed() == null
                    ? Component.translatable("item.mathmod.programmed_talisman")
                    : ProgramNameComponents.displayName(heldStack(), snapshot.inscribed());
        };
    }

    private Component spellTooltip(Spell entry) {
        MutableComponent tooltip = Component.empty().append(spellName(entry));
        if (entry.kind() == Spell.Kind.INSCRIBED) {
            tooltip.append("\n").append(MathGuiTheme.tooltipSecondary(Component.translatable(KEY + "inscribed")));
        }
        if (entry.preset() != null) {
            tooltip.append("\n").append(MathGuiTheme.tooltipSecondary(Component.translatable(entry.preset().hintKey())));
            if (locked(entry.preset())) {
                tooltip.append("\n").append(MathGuiTheme.tooltip(Component.translatable(
                        "knowledge.mathmod.construction.locked", studyName(KnowledgePolicy.requirementFor(entry.preset()).orElseThrow())),
                        MathGuiTheme.CORAL));
            }
        }
        return tooltip;
    }

    private static Component studyName(KnowledgeRequirement requirement) {
        return Component.translatable(requirement.titleTranslationKey());
    }

    private boolean locked(TalismanPreset preset) {
        return minecraft != null && minecraft.player != null
                && !KnowledgePolicy.canConstruct(KnowledgeService.get(minecraft.player), preset);
    }

    private void addTerms() {
        if (!formulaShows()) {
            return;
        }
        Rect area = desk.formula();
        List<FormulaLayout.Placed> terms = drawing.terms();
        for (int index = 0; index < terms.size(); index++) {
            FormulaLayout.Placed term = terms.get(index);
            FormulaBox.Term box = (FormulaBox.Term) term.box();
            if (!editable(box.key())) {
                continue;
            }
            int left = Math.max(leftPos + area.x(), drawingX() + term.x());
            int right = Math.min(leftPos + area.right(), drawingX() + term.x() + term.width());
            if (right <= left) {
                continue;
            }
            addRenderableWidget(new Part("term:" + box.key(), left, drawingY() + term.y(), right - left, term.height(),
                    slotTitle(box.key()), () -> {
                selected = box.key();
                changed();
            }, (graphics, self) -> {
            }));
        }
    }

    /** Only the desk's own slots can be edited; other steps are read here and changed in the laboratory. */
    private boolean editable(String key) {
        return switch (key) {
            case FormulaComposer.EFFECT, FormulaComposer.TARGET -> formula != null || graph == null;
            case FormulaComposer.ARGUMENT, FormulaComposer.AMOUNT, FormulaComposer.LIMIT, FormulaComposer.RADIUS -> true;
            default -> false;
        };
    }

    private Component slotTitle(String key) {
        if (key.equals(FormulaComposer.AMOUNT) && formula != null) {
            return Component.translatable(KEY + "title.amount." + formula.argument().name().toLowerCase(java.util.Locale.ROOT));
        }
        return Component.translatable(KEY + "title." + key);
    }

    private void addTray() {
        if (graph != null && formula == null) {
            return;
        }
        switch (selected) {
            case FormulaComposer.EFFECT -> addOptions(List.of(ProofFormula.Effect.values()), effect,
                    FormulaComposer::effectKey, ProofDeskScreen::effectIcon, this::chooseEffect);
            case FormulaComposer.TARGET -> addOptions(effect == null ? List.of() : effect.targets(), target,
                    FormulaComposer::targetKey, ProofDeskScreen::targetIcon, this::chooseTarget);
            case FormulaComposer.ARGUMENT -> addOptions(effect == null ? List.of() : effect.arguments(),
                    formula == null ? null : formula.argument(), FormulaComposer::argumentKey, ProofDeskScreen::argumentIcon,
                    argument -> {
                        if (formula == null || formula.argument() != argument) {
                            formula = null;
                            advance(argument);
                        }
                    });
            default -> addStepper();
        }
    }

    private <T> void addOptions(
            List<T> options, T current, java.util.function.Function<T, String> name,
            java.util.function.Function<T, String> icon, java.util.function.Consumer<T> choose) {
        Rect area = desk.tray();
        int y = topPos + area.y() + 13;
        int total = options.stream().mapToInt(option -> 26 + font.width(Component.translatable(name.apply(option)))).sum()
                + Math.max(0, options.size() - 1) * 3;
        boolean labels = total <= area.width() - 10;
        int x = leftPos + area.x() + 5;
        for (T option : options) {
            Component label = Component.translatable(name.apply(option));
            int optionWidth = labels ? 26 + font.width(label) : 22;
            Part part = new Part("option:" + name.apply(option), x, y, optionWidth, 18, label, () -> choose.accept(option),
                    (graphics, self) -> {
                        paintFrame(graphics, self.getX(), self.getY(), self.getWidth(), self.getHeight(),
                                option.equals(current), self.isHoveredOrFocused(), true);
                        blit(graphics, icon.apply(option), self.getX() + 3, self.getY() + 1, 16, 16);
                        if (labels) {
                            graphics.drawString(font, label, self.getX() + 21, self.getY() + 5, MathGuiTheme.IVORY, false);
                        }
                    });
            if (!labels) {
                part.setTooltip(Tooltip.create(label));
            }
            addRenderableWidget(part);
            x += optionWidth + 3;
        }
    }

    private static String effectIcon(ProofFormula.Effect effect) {
        return switch (effect) {
            case PUSH -> FormulaComposer.sprite("push");
            case BLINK -> FormulaComposer.sprite("blink");
            case MARK -> FormulaComposer.sprite("mark");
            case HEAL -> FormulaComposer.quantity("vitality");
        };
    }

    private static String targetIcon(ProofFormula.Target target) {
        return FormulaComposer.sprite(switch (target) {
            case SELF -> "self";
            case NEARBY -> "group";
            case PLACE -> "mark";
        });
    }

    private static String argumentIcon(ProofFormula.Argument argument) {
        return switch (argument) {
            case UP -> FormulaComposer.sprite("push");
            case UP_AREA -> FormulaComposer.sprite("wave");
            case LOOK -> FormulaComposer.sprite("gaze");
            case SIGHT -> FormulaComposer.sprite("block");
            case ORE_MEAN -> FormulaComposer.sprite("ore");
            case HEALTH -> FormulaComposer.quantity("vitality");
        };
    }

    private ProofFormula.Range range() {
        return switch (selected) {
            case FormulaComposer.LIMIT -> new ProofFormula.Range(ProofFormula.MIN_LIMIT, ProofFormula.maxLimit(), ProofFormula.LIMIT_STEP);
            case FormulaComposer.RADIUS -> new ProofFormula.Range(ProofFormula.MIN_RADIUS, ProofFormula.maxRadius(), 1.0D);
            default -> ProofFormula.amountRange(formula.effect(), formula.target(), formula.argument());
        };
    }

    private double value() {
        return switch (selected) {
            case FormulaComposer.LIMIT -> formula.limit();
            case FormulaComposer.RADIUS -> formula.radius();
            default -> formula.amount();
        };
    }

    private boolean stepping() {
        return formula != null && (selected.equals(FormulaComposer.AMOUNT)
                || selected.equals(FormulaComposer.LIMIT) || selected.equals(FormulaComposer.RADIUS));
    }

    private void step(int direction) {
        if (!stepping()) {
            return;
        }
        ProofFormula.Range range = range();
        double next = range.clamp(value() + direction * range.step() * (hasShiftDown() ? 5 : 1));
        if (next != value()) {
            write(switch (selected) {
                case FormulaComposer.LIMIT -> formula.withLimit((int) next);
                case FormulaComposer.RADIUS -> formula.withRadius((int) next);
                default -> formula.withAmount(next);
            });
        }
    }

    private void addStepper() {
        if (!stepping()) {
            return;
        }
        Rect area = desk.tray();
        int x = leftPos + area.x() + 5;
        int y = topPos + area.y() + 13;
        MathButton less = MathButton.iconAction(x, y, 22, 18, Component.translatable(KEY + "less"),
                Component.literal("-"), button -> stepFrom("less", -1), MathButton.Tone.NEUTRAL);
        less.active = value() > range().min();
        MathButton more = MathButton.iconAction(x + 104, y, 22, 18, Component.translatable(KEY + "more"),
                Component.literal("+"), button -> stepFrom("more", 1), MathButton.Tone.NEUTRAL);
        more.active = value() < range().max();
        addRenderableWidget(less);
        addRenderableWidget(more);
    }

    private void stepFrom(String button, int direction) {
        focusKey = button;
        step(direction);
    }

    /** A number as the player reads it: turns for an angle, blocks, health points or plain speed. */
    private Component between() {
        return formula.argument() == ProofFormula.Argument.UP_AREA
                ? Component.translatable(KEY + "between_turns", turn(range().min()), turn(range().max()))
                : Component.translatable(KEY + "between", shown(range().min()), shown(range().max()));
    }

    private static String turn(double value) {
        return List.of("0", "1/8", "1/4", "3/8", "1/2").get((int) value);
    }

    private Component shown(double value) {
        if (formula.argument() == ProofFormula.Argument.UP_AREA) {
            return Component.translatable(KEY + "turn", turn(value));
        }
        return Component.literal(localized(FormulaComposer.number(value)));
    }

    private static String localized(String number) {
        return number.replace(".", Component.translatable(KEY + "decimal").getString());
    }

    private void addActions() {
        Rect area = desk.actions();
        int buttonWidth = (area.width() - 6) / 3;
        int y = topPos + area.y();
        int x = leftPos + area.x();
        Action inscribe = inscribeAction();
        Action prepare = prepareAction();
        Action cast = castAction();
        addAction(x, y, buttonWidth, inscribe, this::inscribe);
        addAction(x + buttonWidth + 3, y, buttonWidth, prepare, () -> press(RuneProgrammerMenu.PREPARE_BUTTON));
        addAction(x + (buttonWidth + 3) * 2, y, area.width() - (buttonWidth + 3) * 2, cast,
                () -> press(RuneProgrammerMenu.CAST_BUTTON));
    }

    private record Action(Component label, Component hint, boolean active, boolean done) {
    }

    private void addAction(int x, int y, int buttonWidth, Action action, Runnable run) {
        Component label = action.done() ? Component.literal("\u2713 ").append(action.label()) : action.label();
        MathButton button = MathButton.iconAction(x, y, buttonWidth, desk.actions().height(), label, null,
                pressed -> run.run(), action.done() ? MathButton.Tone.PRIMARY : MathButton.Tone.RESOURCE);
        button.active = action.active();
        button.setTooltip(Tooltip.create(action.hint()));
        addRenderableWidget(button);
    }

    private Action inscribeAction() {
        Component label = Component.translatable(KEY + "inscribe");
        if (graph == null) {
            return new Action(label, Component.translatable(KEY + "inscribe.incomplete"), false, false);
        }
        if (snapshot.current()) {
            return new Action(label, Component.translatable(KEY + "inscribe.done"), false, true);
        }
        Optional<KnowledgeRequirement> study = missingStudy();
        if (study.isPresent()) {
            return new Action(Component.translatable(KEY + "inscribe.locked"),
                    Component.translatable("knowledge.mathmod.construction.locked", studyName(study.get())), false, false);
        }
        if (!menu.canInscribe(graph)) {
            return new Action(Component.translatable(KEY + (menu.atTable() ? "inscribe.altar" : "inscribe.table")),
                    menu.refusal(graph), false, false);
        }
        if (snapshot.plan() != null && snapshot.plan().missingBudget()) {
            return new Action(Component.translatable(KEY + "inscribe.too_many"),
                    Component.translatable(KEY + "inscribe.too_many_hint"), false, false);
        }
        return new Action(label, Component.translatable(KEY + "inscribe.hint"), true, false);
    }

    private Action prepareAction() {
        Component label = Component.translatable(KEY + "prepare");
        if (!snapshot.current()) {
            return new Action(label, Component.translatable(KEY + "prepare.first"), false, false);
        }
        if (snapshot.prepareAgain()) {
            return new Action(label, Component.translatable(
                    KEY + (snapshot.plan().success() ? "prepare.again" : "prepare.hint")), true, false);
        }
        if (snapshot.plan().success()) {
            return new Action(label, Component.translatable(KEY + "prepare.done"), false, true);
        }
        if (!snapshot.plan().missingItems().isEmpty()) {
            return new Action(Component.translatable(KEY + "prepare.missing"),
                    ProgramMessageComponents.selectors(snapshot.plan().missingItems()), false, false);
        }
        return new Action(label, Component.translatable(KEY + "prepare.hint"), true, false);
    }

    private Action castAction() {
        Component label = Component.translatable(KEY + "cast");
        Optional<Component> forbidden = forbiddenHere();
        if (forbidden.isPresent()) {
            return new Action(label, forbidden.get(), false, false);
        }
        return snapshot.prepared()
                ? new Action(label, Component.translatable(KEY + "cast.hint"), true, false)
                : new Action(label, Component.translatable(KEY + "cast.first"), false, false);
    }

    private void inscribe() {
        Optional<TalismanPreset> theorem = ProgramPresets.presetForGraph(graph);
        if (theorem.isPresent()) {
            press(theorem.get().buttonId());
        } else if (formula != null) {
            PacketDistributor.sendToServer(new InscribeFormulaPayload(formula));
        } else if (spell.preset() != null) {
            // The server took it off its list while this was open, and says so.
            press(spell.preset().buttonId());
        }
    }

    private void press(int button) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
        }
    }

    private void restoreFocus() {
        if (focusKey == null || minecraft == null || !minecraft.getLastInputType().isKeyboard()) {
            return;
        }
        for (GuiEventListener child : children()) {
            boolean match = child instanceof Part part ? part.key.equals(focusKey)
                    : child instanceof MathButton button && button.active
                    && button.getMessage().getString().equals(Component.translatable(KEY + focusKey).getString());
            if (match) {
                setFocused(child);
                return;
            }
        }
    }

    // ---- input

    private boolean over(Rect area, double mouseX, double mouseY) {
        double x = mouseX - leftPos;
        double y = mouseY - topPos;
        return x >= area.x() && x < area.right() && y >= area.y() && y < area.bottom();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int direction = (int) Math.signum(scrollY == 0.0D ? scrollX : scrollY);
        if (modelShows() && pane.contains(mouseX, mouseY)) {
            pane.zoom(direction);
            return true;
        }
        if (over(desk.strip(), mouseX, mouseY)) {
            scrollStrip(-direction * 3);
            return true;
        }
        if (over(desk.tray(), mouseX, mouseY) && stepping()) {
            step(direction);
            return true;
        }
        if (over(desk.board(), mouseX, mouseY) && pan(direction * 24)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (modelShows() && pane.mouseClicked(mouseX, mouseY, button)) {
            setFocused(null);
            return true;
        }
        panning = button == 0 && formulaShows() && over(desk.board(), mouseX, mouseY) && getChildAt(mouseX, mouseY).isEmpty();
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (modelShows() && pane.mouseDragged(mouseX, dragX, dragY)) {
            return true;
        }
        if (panning) {
            pan((int) Math.round(dragX));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        panning = false;
        pane.mouseReleased();
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private boolean pan(int amount) {
        int overflow = Math.max(0, drawing.width() - desk.formula().width());
        int next = Math.max(-overflow, Math.min(0, panX + amount));
        if (overflow == 0) {
            return false;
        }
        if (next != panX) {
            panX = next;
            changed();
        }
        return true;
    }

    // ---- drawing

    private void layoutDrawing() {
        Rect area = desk.formula();
        reading = font.split(reading(), desk.board().width() - 10);
        FormulaLayout fallback = null;
        for (FormulaComposer.Density density : FormulaComposer.Density.values()) {
            FormulaBox box = graph == null
                    ? FormulaComposer.draft(effect, target, density)
                    : FormulaComposer.compose(graph, MathModRuneBootstrap.registry(), density, formula);
            FormulaLayout candidate = FormulaLayout.of(box, text -> font.width(localized(text)),
                    key -> font.width(Component.translatable(key)));
            if (candidate.height() <= area.height() && candidate.width() <= area.width()) {
                drawing = candidate;
                return;
            }
            if (fallback == null || fallback.height() > area.height()) {
                fallback = candidate;
            }
        }
        drawing = fallback;
    }

    private int drawingX() {
        Rect area = desk.formula();
        return leftPos + area.x() + (drawing.width() <= area.width() ? (area.width() - drawing.width()) / 2 : panX);
    }

    private int drawingY() {
        Rect area = desk.formula();
        return topPos + area.y() + Math.max(0, (area.height() - (readingLines() - 1) * 10 - drawing.height()) / 2);
    }

    /** The reading takes a second line only where the formula leaves room for it. */
    private int readingLines() {
        return reading.size() > 1 && drawing.height() + 10 <= desk.formula().height() ? 2 : 1;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (dirty) {
            dirty = false;
            if (getFocused() instanceof Part part) {
                focusKey = part.key;
            }
            rebuildWidgets();
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        hoverDetails(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Every label is drawn with the part it belongs to.
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        MathGuiTheme.fillChamfered(graphics, leftPos, topPos, imageWidth, imageHeight, MathGuiTheme.INK);
        MathGuiTheme.outlineChamfered(graphics, leftPos, topPos, imageWidth, imageHeight, MathGuiTheme.GOLD);
        renderTitle(graphics);
        if (formulaShows()) {
            renderBoard(graphics, mouseX, mouseY);
        }
        if (modelShows()) {
            List<FormattedCharSequence> words = pane.render(graphics, mouseX, mouseY, partialTick);
            if (!words.isEmpty()) {
                setTooltipForNextRenderPass(words);
            }
        }
        renderTray(graphics);
        renderRecipe(graphics);
    }

    private void renderTitle(GuiGraphics graphics) {
        Rect area = desk.title();
        int x = leftPos + area.x();
        graphics.renderItem(menu.atTable() ? table() : heldStack(), x + 1, topPos + area.y());
        int limit = children().stream().filter(AbstractWidget.class::isInstance).map(AbstractWidget.class::cast)
                .filter(button -> button.getY() == topPos + area.y()).mapToInt(AbstractWidget::getX).min().orElse(x + area.width());
        MutableComponent name = Component.empty().append(spellName(spell));
        if (spell.preset() != null && graph != null && !graph.equals(spell.preset().graph())) {
            name = Component.translatable(KEY + "changed", name);
        }
        drawClipped(graphics, name, x + 21, topPos + area.y() + 5, limit - x - 25, MathGuiTheme.IVORY);
    }

    private static ItemStack table() {
        return new ItemStack(ModItems.DEMONSTRATION_TABLE.get());
    }

    private void renderBoard(GuiGraphics graphics, int mouseX, int mouseY) {
        Rect board = desk.board();
        int x = leftPos + board.x();
        int y = topPos + board.y();
        MathGuiTheme.panel(graphics, x, y, board.width(), board.height());
        MathGuiTheme.drawProofGrid(graphics, x, y, board.width(), board.height());

        Rect area = desk.formula();
        graphics.enableScissor(leftPos + area.x(), y + 1, leftPos + area.right(), topPos + area.bottom());
        int originX = drawingX();
        int originY = drawingY();
        for (FormulaLayout.Placed piece : drawing.pieces()) {
            paintPiece(graphics, piece, originX + piece.x(), originY + piece.y(), mouseX, mouseY);
        }
        graphics.disableScissor();
        int overflow = drawing.width() - area.width();
        if (overflow > 0) {
            int track = area.width();
            int thumb = Math.max(16, track * area.width() / drawing.width());
            int thumbX = leftPos + area.x() + (track - thumb) * -panX / overflow;
            int barY = topPos + area.bottom() - 3 - (readingLines() - 1) * 10;
            graphics.fill(leftPos + area.x(), barY, leftPos + area.right(), barY + 1, MathGuiTheme.SCROLL_TRACK);
            graphics.fill(thumbX, barY, thumbX + thumb, barY + 1, MathGuiTheme.TEAL);
        }
        int color = forbiddenHere().isPresent() ? MathGuiTheme.CORAL_SOFT : MathGuiTheme.IVORY;
        int lines = readingLines();
        if (reading.size() > lines) {
            drawClipped(graphics, reading(), x + 5, y + board.height() - 11, board.width() - 10, color);
            return;
        }
        for (int line = 0; line < lines; line++) {
            graphics.drawCenteredString(font, reading.get(line), x + board.width() / 2,
                    y + board.height() - 11 - (lines - 1 - line) * 10, color);
        }
    }

    /** Runes used out of what the talisman holds, ending at {@code right}. Returns the width used. */
    private int renderMeter(GuiGraphics graphics, int right, int y) {
        if (snapshot.plan() == null) {
            return 0;
        }
        int used = snapshot.plan().budgetUsed();
        int limit = snapshot.plan().effectiveBudgetLimit();
        boolean over = snapshot.plan().missingBudget();
        Component label = Component.translatable(KEY + "runes", used, limit);
        int meterWidth = font.width(label) + 53;
        int x = right - meterWidth;
        graphics.drawString(font, label, x, y, over ? MathGuiTheme.CORAL_SOFT : MathGuiTheme.MUTED, false);
        int barX = x + font.width(label) + 5;
        graphics.fill(barX, y + 2, barX + 48, y + 6, MathGuiTheme.SCROLL_TRACK);
        graphics.fill(barX, y + 2, barX + Math.min(48, limit == 0 ? 48 : 48 * used / limit), y + 6,
                over ? MathGuiTheme.CORAL : MathGuiTheme.GOLD);
        return meterWidth + 6;
    }

    private void paintPiece(GuiGraphics graphics, FormulaLayout.Placed piece, int x, int y, int mouseX, int mouseY) {
        switch (piece.box()) {
            case FormulaBox.Glyph glyph -> blit(graphics, glyph.glyph().texture(), x, y, piece.width(), piece.height());
            case FormulaBox.Icon icon -> blit(graphics, icon.texture(), x, y, 16, 16);
            case FormulaBox.Text text -> graphics.drawString(font, localized(text.text()), x, y + 1,
                    text.muted() ? MathGuiTheme.MUTED : MathGuiTheme.TEAL, false);
            case FormulaBox.Caption caption -> graphics.drawString(font, Component.translatable(caption.translationKey()),
                    x, y + 1, MathGuiTheme.MUTED, false);
            case FormulaBox.Beam beam -> {
                for (int dash = 0; dash < beam.width(); dash += 9) {
                    graphics.fill(x + dash, y, x + Math.min(beam.width(), dash + 6), y + 2, MathGuiTheme.TEAL);
                }
            }
            case FormulaBox.Pillars ignored -> {
                paintPillar(graphics, x, y, piece.height());
                paintPillar(graphics, x + piece.width() - 2, y, piece.height());
            }
            case FormulaBox.Term term -> {
                boolean editable = editable(term.key());
                boolean hovered = editable && mouseX >= x && mouseX < x + piece.width() && mouseY >= y && mouseY < y + piece.height();
                boolean focused = getFocused() instanceof Part part && part.key.equals("term:" + term.key());
                paintFrame(graphics, x, y, piece.width(), piece.height(),
                        editable && term.key().equals(selected), hovered || focused, editable);
                if (term.empty()) {
                    graphics.drawCenteredString(font, "?", x + piece.width() / 2, y + piece.height() / 2 - 4, MathGuiTheme.GOLD);
                }
                for (int index = 0; index < term.costs().size(); index++) {
                    int costX = x - piece.x() + FormulaLayout.costX(piece, index);
                    paintCost(graphics, term.costs().get(index), costX, y + (piece.height() - 16) / 2);
                }
            }
            case FormulaBox.Row ignored -> {
            }
            case FormulaBox.Column ignored -> {
            }
        }
    }

    private static void paintPillar(GuiGraphics graphics, int x, int y, int height) {
        int middle = y + height / 2;
        graphics.fill(x, y, x + 2, y + 2, MathGuiTheme.TEAL);
        graphics.fill(x, y + 4, x + 2, middle - 3, MathGuiTheme.IVORY);
        graphics.fill(x, middle - 1, x + 2, middle + 1, MathGuiTheme.TEAL);
        graphics.fill(x, middle + 3, x + 2, y + height - 4, MathGuiTheme.IVORY);
        graphics.fill(x, y + height - 2, x + 2, y + height, MathGuiTheme.TEAL);
    }

    private static void paintFrame(
            GuiGraphics graphics, int x, int y, int width, int height, boolean chosen, boolean hovered, boolean editable) {
        MathGuiTheme.fillChamfered(graphics, x, y, width, height,
                chosen || hovered ? MathGuiTheme.SURFACE_SELECTED : MathGuiTheme.SURFACE_ROW);
        MathGuiTheme.outlineChamfered(graphics, x, y, width, height, chosen ? MathGuiTheme.TEAL
                : hovered ? MathGuiTheme.IVORY : editable ? MathGuiTheme.ACCENT_DISABLED : MathGuiTheme.BORDER_SUBTLE);
    }

    private void paintCost(GuiGraphics graphics, FormulaBox.Cost cost, int x, int y) {
        if (cost.source().startsWith("item:")) {
            paintItem(graphics, cost.source().substring(5), cost.amount(), x, y);
        } else {
            paintQuantity(graphics, cost.source(), cost.amount(), x, y);
        }
    }

    private void paintQuantity(GuiGraphics graphics, String attribute, int amount, int x, int y) {
        String quantity = ProgramQuantities.canonical(attribute);
        if (ProgramQuantities.isCanonical(quantity)) {
            blit(graphics, FormulaComposer.quantity(quantity), x, y, 16, 16);
        } else {
            graphics.drawCenteredString(font, "?", x + 8, y + 2, MathGuiTheme.GOLD);
        }
        paintCount(graphics, amount, x, y);
    }

    private void paintItem(GuiGraphics graphics, String selector, int amount, int x, int y) {
        ItemStack stack = displayItem(selector);
        graphics.renderItem(stack, x, y);
        paintCount(graphics, amount, x, y);
    }

    private void paintCount(GuiGraphics graphics, int amount, int x, int y) {
        String text = Integer.toString(amount);
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, 200.0F);
        graphics.drawString(font, text, x + 17 - font.width(text), y + 9, MathGuiTheme.ITEM_COUNT, true);
        graphics.pose().popPose();
    }

    private static ItemStack displayItem(String selector) {
        for (String token : selector.split(",")) {
            String id = token.trim();
            if (id.startsWith("#")) {
                ResourceLocation tag = ResourceLocation.tryParse(id.substring(1));
                Optional<ItemStack> first = tag == null ? Optional.empty()
                        : BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, tag))
                        .flatMap(items -> items.stream().findFirst()).map(ItemStack::new);
                if (first.isPresent()) {
                    return first.get();
                }
                continue;
            }
            ResourceLocation item = ResourceLocation.tryParse(id);
            if (item != null && BuiltInRegistries.ITEM.containsKey(item)) {
                return new ItemStack(BuiltInRegistries.ITEM.get(item));
            }
        }
        return new ItemStack(Items.BARRIER);
    }

    private static void blit(GuiGraphics graphics, String texture, int x, int y, int width, int height) {
        // Texture size equals the drawn size, so the whole image is used at any whole scale.
        graphics.blit(ResourceLocation.fromNamespaceAndPath("mathmod", texture), x, y, 0.0F, 0.0F, width, height, width, height);
    }

    private void paintSpell(GuiGraphics graphics, Part part, Spell entry) {
        boolean chosen = entry.equals(spell);
        paintFrame(graphics, part.getX(), part.getY(), SLOT, SLOT, chosen, part.isHoveredOrFocused(), true);
        int x = part.getX() + 2;
        int y = part.getY() + 2;
        switch (entry.kind()) {
            case INSCRIBED -> graphics.renderItem(heldStack(), x, y);
            case NEW -> graphics.drawCenteredString(font, "+", x + 8, y + 4, MathGuiTheme.GOLD);
            case THEOREM -> {
                blit(graphics, theoremIcon(entry.preset()), x, y, 16, 16);
                if (locked(entry.preset())) {
                    graphics.fill(x - 1, y - 1, x + 17, y + 17, MathGuiTheme.LOCKED_VEIL);
                } else if (theoremTiers.get(entry.preset()).level() > menu.inscriptionTier().level()) {
                    paintMark(graphics, table(), x + 9, y + 9);
                }
            }
        }
    }

    /** The screen's own icons where they say more than the rune's. */
    private static String theoremIcon(TalismanPreset preset) {
        return switch (preset.id()) {
            case "mathmod:hop" -> FormulaComposer.sprite("push");
            case "mathmod:dash" -> FormulaComposer.sprite("gaze");
            case "mathmod:quadrature_leap" -> FormulaComposer.sprite("wave");
            case "mathmod:blink" -> FormulaComposer.sprite("blink");
            case "mathmod:ray_marker" -> FormulaComposer.sprite("mark");
            case "mathmod:ore_centroid" -> FormulaComposer.sprite("ore");
            case "mathmod:life_centroid" -> FormulaComposer.sprite("group");
            case "mathmod:restoration_equation" -> FormulaComposer.quantity("vitality");
            default -> "textures/gui/runes/" + preset.iconRuneId().substring(preset.iconRuneId().indexOf(':') + 1) + ".png";
        };
    }

    private void renderTray(GuiGraphics graphics) {
        Rect area = desk.tray();
        int x = leftPos + area.x();
        int y = topPos + area.y();
        MathGuiTheme.fillChamfered(graphics, x, y, area.width(), area.height(), MathGuiTheme.SURFACE_ROW);
        MathGuiTheme.outlineChamfered(graphics, x, y, area.width(), area.height(), MathGuiTheme.TEAL);
        meterWidth = renderMeter(graphics, x + area.width() - 6, y + 3);
        if (graph != null && formula == null) {
            List<FormattedCharSequence> lines = font.split(
                    Component.translatable(KEY + "read_only"), area.width() - 12 - meterWidth);
            for (int index = 0; index < Math.min(3, lines.size()); index++) {
                graphics.drawString(font, lines.get(index), x + 6, y + 3 + index * 10, MathGuiTheme.MUTED, false);
            }
            return;
        }
        drawClipped(graphics, slotTitle(selected), x + 6, y + 3, area.width() - 12 - meterWidth, MathGuiTheme.TEAL);
        if (stepping()) {
            graphics.drawCenteredString(font, shown(value()), x + 68, y + 18, MathGuiTheme.IVORY);
            drawClipped(graphics, between(),
                    x + 138, y + 18, area.width() - 144, MathGuiTheme.MUTED);
        }
    }

    private static final int RECIPE_ICON_Y = 4;

    private record RecipeSlot(String source, int amount, int x, boolean item) {
    }

    /** Quantities, then the items that pay for them, as columns from the left of the recipe. */
    private List<RecipeSlot> recipeSlots() {
        List<RecipeSlot> slots = new ArrayList<>();
        ProgramCostPlan plan = snapshot.plan();
        if (plan == null) {
            return slots;
        }
        int x = 6;
        List<String> attributes = new ArrayList<>(plan.attributeRequirements().keySet());
        attributes.sort(java.util.Comparator.comparingInt(attribute -> {
            int index = ProgramQuantities.canonicalIds().indexOf(ProgramQuantities.canonical(attribute));
            return index < 0 ? Integer.MAX_VALUE : index;
        }));
        for (String attribute : attributes) {
            slots.add(new RecipeSlot(attribute, plan.attributeRequirements().get(attribute), x, false));
            x += 21;
        }
        x += FormulaGlyph.PAYS.width() + 6;
        for (Map.Entry<String, Integer> item : neededItems(plan).entrySet()) {
            slots.add(new RecipeSlot(item.getKey(), item.getValue(), x, true));
            x += 28;
        }
        return slots;
    }

    /** Where the talisman stands in the recipe, after everything that pays for it. */
    private static int talismanX(List<RecipeSlot> slots) {
        return slots.isEmpty() ? 20 : slots.getLast().x() + (slots.getLast().item() ? 28 : 21) + 14;
    }

    /** Where the leftover stands, after the talisman. */
    private static int remainderX(List<RecipeSlot> slots) {
        return talismanX(slots) + 32;
    }

    private void renderRecipe(GuiGraphics graphics) {
        Rect area = desk.recipe();
        int x = leftPos + area.x();
        int y = topPos + area.y();
        MathGuiTheme.fillChamfered(graphics, x, y, area.width(), area.height(), MathGuiTheme.SURFACE_RAISED);
        MathGuiTheme.outlineChamfered(graphics, x, y, area.width(), area.height(), MathGuiTheme.GOLD);
        if (snapshot.plan() == null) {
            graphics.drawString(font, Component.translatable(KEY + "recipe.empty"), x + 6, y + 13, MathGuiTheme.MUTED, false);
            return;
        }
        int end = 6;
        int lastQuantity = 6;
        List<RecipeSlot> slots = recipeSlots();
        for (RecipeSlot slot : slots) {
            int slotX = x + slot.x();
            int slotY = y + RECIPE_ICON_Y;
            if (slot.item()) {
                boolean missing = snapshot.plan().missingItems().containsKey(slot.source());
                int held = snapshot.held().getOrDefault(slot.source(), 0);
                paintSlot(graphics, slotX, slotY, missing ? MathGuiTheme.CORAL : MathGuiTheme.GREEN);
                paintItem(graphics, slot.source(), slot.amount(), slotX + 1, slotY + 1);
                if (onPedestals(snapshot.plan(), slot.source()) > 0) {
                    paintPedestal(graphics, slotX + 1, slotY + 1);
                }
                String count = Math.min(held, 99) + "/" + slot.amount();
                graphics.drawString(font, count, slotX + 9 - font.width(count) / 2, y + 23,
                        missing ? MathGuiTheme.CORAL_SOFT : MathGuiTheme.GREEN, false);
                end = slot.x() + 28;
            } else {
                paintSlot(graphics, slotX, slotY, MathGuiTheme.GRID);
                paintQuantity(graphics, slot.source(), slot.amount(), slotX + 1, slotY + 1);
                lastQuantity = slot.x() + 21;
                end = lastQuantity;
            }
        }
        if (end > lastQuantity) {
            blit(graphics, FormulaGlyph.PAYS.texture(), x + lastQuantity + 1, y + 10, 9, 7);
        }
        blit(graphics, FormulaGlyph.ENTERS.texture(), x + end + 1, y + 10, 9, 7);
        int talismanX = x + talismanX(slots);
        paintSlot(graphics, talismanX, y + RECIPE_ICON_Y, snapshot.prepared() ? MathGuiTheme.GOLD
                : snapshot.current() ? MathGuiTheme.GREEN : MathGuiTheme.GRID);
        graphics.renderItem(heldStack(), talismanX + 1, y + RECIPE_ICON_Y + 1);
        if (snapshot.remainder() > 0) {
            int remainderX = x + remainderX(slots);
            blit(graphics, FormulaGlyph.ENTERS.texture(), remainderX - 13, y + 10, 9, 7);
            paintSlot(graphics, remainderX, y + RECIPE_ICON_Y, snapshot.cisternNear() ? MathGuiTheme.TEAL : MathGuiTheme.GRID);
            graphics.renderItem(new ItemStack(ModItems.REMAINDER_CISTERN.get()), remainderX + 1, y + RECIPE_ICON_Y + 1);
            String count = "+" + snapshot.remainder();
            graphics.drawString(font, count, remainderX + 9 - font.width(count) / 2, y + 23,
                    snapshot.cisternNear() ? MathGuiTheme.TEAL : MathGuiTheme.MUTED, false);
        }
    }

    /** A small item over a tile: where the tile stands apart from the others. */
    private static void paintMark(GuiGraphics graphics, ItemStack mark, int x, int y) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 100.0F);
        graphics.pose().scale(0.5F, 0.5F, 1.0F);
        graphics.renderItem(mark, 0, 0);
        graphics.pose().popPose();
    }

    /** A tiny pedestal in the corner of a tile: a Witness Pedestal holds this catalyst. */
    private static void paintPedestal(GuiGraphics graphics, int x, int y) {
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, 200.0F);
        graphics.fill(x, y, x + 8, y + 7, MathGuiTheme.SURFACE_ROW);
        graphics.fill(x, y, x + 7, y + 2, MathGuiTheme.TEAL);
        graphics.fill(x + 2, y + 2, x + 5, y + 4, MathGuiTheme.TEAL);
        graphics.fill(x + 1, y + 4, x + 6, y + 6, MathGuiTheme.TEAL);
        graphics.pose().popPose();
    }

    private static void paintSlot(GuiGraphics graphics, int x, int y, int color) {
        graphics.fill(x, y, x + 18, y + 18, MathGuiTheme.SURFACE_ROW);
        graphics.renderOutline(x, y, 18, 18, color);
    }

    private void drawClipped(GuiGraphics graphics, Component text, int x, int y, int available, int color) {
        String value = text.getString();
        if (font.width(value) > available) {
            value = font.plainSubstrByWidth(value, Math.max(0, available - font.width("..."))) + "...";
        }
        graphics.drawString(font, value, x, y, color, false);
    }

    /** The formula in one sentence, for whoever does not read the glyphs yet. */
    private Component reading() {
        Optional<Component> forbidden = forbiddenHere();
        if (forbidden.isPresent()) {
            return forbidden.get();
        }
        if (graph == null) {
            return Component.translatable(KEY + (effect == null ? "reading.start" : "reading.incomplete"));
        }
        if (formula == null) {
            return ProgramPresets.presetForGraph(graph)
                    .<Component>map(preset -> Component.translatable(preset.hintKey()))
                    .orElseGet(() -> spellName(spell));
        }
        Component who = Component.translatable(KEY + "who." + formula.target().name().toLowerCase(java.util.Locale.ROOT));
        String amount = localized(FormulaComposer.number(formula.amount()));
        return switch (formula.argument()) {
            case UP -> Component.translatable(KEY + "reading.up", who, amount);
            case LOOK -> Component.translatable(KEY + "reading.look", who, amount);
            case UP_AREA -> Component.translatable(KEY + "reading.up_area", who,
                    localized(FormulaComposer.number(formula.height())), shown(formula.amount()));
            case SIGHT -> Component.translatable(KEY + (formula.effect() == ProofFormula.Effect.BLINK
                    ? "reading.blink" : "reading.mark"), amount);
            case ORE_MEAN -> Component.translatable(KEY + "reading.ore_mean", formula.limit(), formula.radius());
            case HEALTH -> Component.translatable(KEY + "reading.health", who, amount);
        };
    }

    private void hoverDetails(GuiGraphics graphics, int mouseX, int mouseY) {
        List<Component> lines = new ArrayList<>();
        if (!formulaShows() && over(desk.board(), mouseX, mouseY)) {
            return;
        }
        if (over(desk.formula(), mouseX, mouseY)) {
            drawing.at(mouseX - drawingX(), mouseY - drawingY()).ifPresent(piece -> {
                if (piece.box() instanceof FormulaBox.Glyph glyph) {
                    lines.add(Component.translatable(glyph.glyph().translationKey()));
                }
            });
            drawing.terms().stream()
                    .filter(term -> term.contains(mouseX - drawingX(), mouseY - drawingY()))
                    .reduce((outer, inner) -> inner)
                    .ifPresent(term -> ((FormulaBox.Term) term.box()).costs().forEach(cost -> lines.add(
                            MathGuiTheme.tooltipSecondary(Component.translatable(KEY + "costs", costName(cost.source()), cost.amount())))));
        } else if (over(desk.board(), mouseX, mouseY) && mouseY > topPos + desk.formula().bottom()
                && reading.size() > readingLines()) {
            graphics.renderTooltip(font, font.split(reading(), 200), mouseX, mouseY);
            return;
        } else if (over(desk.recipe(), mouseX, mouseY)) {
            int x = mouseX - leftPos - desk.recipe().x();
            int y = mouseY - topPos - desk.recipe().y();
            List<RecipeSlot> slots = recipeSlots();
            int remainderX = remainderX(slots);
            if (snapshot.remainder() > 0 && x >= remainderX && x < remainderX + 18 && y >= RECIPE_ICON_Y && y < RECIPE_ICON_Y + 18) {
                lines.add(Component.translatable(KEY + "remainder", snapshot.remainder()));
                lines.add(MathGuiTheme.tooltipSecondary(Component.translatable(KEY + "remainder.why")));
                lines.add(MathGuiTheme.tooltipSecondary(snapshot.cisternNear()
                        ? Component.translatable(KEY + "remainder.stored")
                        : Component.translatable(KEY + "remainder.lost", RemainderCisternBlockEntity.reach(minecraft.level))));
            }
            slots.stream().filter(slot -> x >= slot.x() && x < slot.x() + 18 && y >= RECIPE_ICON_Y && y < RECIPE_ICON_Y + 18)
                    .findFirst().ifPresent(slot -> {
                        lines.add(Component.translatable(KEY + "costs",
                                costName(slot.item() ? "item:" + slot.source() : slot.source()), slot.amount()));
                        if (slot.item()) {
                            int served = onPedestals(snapshot.plan(), slot.source());
                            if (served < slot.amount()) {
                                lines.add(MathGuiTheme.tooltipSecondary(consumed(slot.source()) ? Component.translatable(KEY + "spent") : Component.translatable(KEY + "kept", Prices.CATALYST_USES.count())));
                            }
                            if (served > 0) {
                                lines.add(MathGuiTheme.tooltipSecondary(Component.translatable(KEY + "pedestal", served, 2 * Prices.CATALYST_USES.count())));
                            }
                        }
                        String source = slot.item() ? "item:" + slot.source() : slot.source();
                        lines.addAll(origins(line -> line.source().equals(source)));
                    });
        } else if (over(desk.tray(), mouseX, mouseY) && mouseY < topPos + desk.tray().y() + 13
                && mouseX >= leftPos + desk.tray().right() - meterWidth) {
            if (menu.atTable() && snapshot.plan() != null) {
                lines.add(Component.translatable(KEY + "runes",
                        snapshot.plan().budgetUsed(), snapshot.plan().effectiveBudgetLimit()));
            }
            lines.addAll(origins(line -> line.origin().equals(CostLedgerLine.RUNE_BUDGET)));
        } else if (menu.atTable() && over(desk.title(), mouseX, mouseY) && mouseX < leftPos + desk.title().x() + 18) {
            graphics.renderTooltip(font, font.split(Component.translatable(KEY + "table_hint",
                    Component.translatable(menu.inscriptionTier().translationKey())), 200), mouseX, mouseY);
            return;
        }
        if (!lines.isEmpty()) {
            graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
    }

    private boolean consumed(String selector) {
        return snapshot.plan().lines().stream().anyMatch(line -> line.selector().equals(selector) && line.consumed());
    }

    /** At a Demonstration Table: the Cost Ledger lines behind one demand, the largest first. */
    private List<Component> origins(Predicate<CostLedgerLine> wanted) {
        if (!menu.atTable() || snapshot.plan() == null) {
            return List.of();
        }
        CostLedger ledger = CostLedger.of(graph, MathModRuneBootstrap.registry(), snapshot.plan().modifiers());
        Map<Component, Integer> amounts = new LinkedHashMap<>();
        ledger.lines().stream().filter(wanted).forEach(line -> amounts.merge(Component.translatable(KEY + "origin",
                ProgramMessageComponents.rune(line.runeId()),
                Component.translatable("screen.mathmod.talisman_resources.ledger.origin." + line.origin())), line.amount(), Integer::sum));
        List<Component> lines = new ArrayList<>();
        amounts.entrySet().stream().sorted(Map.Entry.<Component, Integer>comparingByValue().reversed()).limit(MAX_ORIGINS)
                .forEach(entry -> lines.add(MathGuiTheme.tooltipSecondary(
                        Component.literal("+" + entry.getValue() + " ").append(entry.getKey()))));
        if (amounts.size() > MAX_ORIGINS) {
            lines.add(MathGuiTheme.tooltipSecondary(Component.translatable(KEY + "origin_more", amounts.size() - MAX_ORIGINS)));
        }
        boolean attributes = ledger.lines().stream().anyMatch(line -> wanted.test(line) && !line.isItem()
                && !line.origin().equals(CostLedgerLine.RUNE_BUDGET));
        ledger.modifiers().stream().filter(modifier -> attributes && modifier.source().equals(CostLedgerModifier.PARSIMONY))
                .forEach(modifier -> lines.add(MathGuiTheme.tooltipSecondary(Component.translatable(
                        "screen.mathmod.talisman_resources.ledger.modifier.parsimony", Math.round(modifier.value() * 100.0D), Prices.PARSIMONY_FROM.count()))));
        return lines;
    }

    private static Component costName(String source) {
        return source.startsWith("item:")
                ? ProgramMessageComponents.selector(source.substring(5))
                : ProgramMessageComponents.attribute(source);
    }

    @FunctionalInterface
    private interface Painter {
        void paint(GuiGraphics graphics, Part part);
    }

    /** A pressable area with its own drawing, a narrated name and keyboard focus. */
    private final class Part extends AbstractWidget {
        private final String key;
        private final Runnable action;
        private final Painter painter;

        private Part(String key, int x, int y, int width, int height, Component message, Runnable action, Painter painter) {
            super(x, y, width, height, message);
            this.key = key;
            this.action = action;
            this.painter = painter;
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            painter.paint(graphics, this);
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            action.run();
        }

        @Override
        public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
            if (active && visible && CommonInputs.selected(keyCode)) {
                playDownSound(minecraft.getSoundManager());
                action.run();
                return true;
            }
            return false;
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
