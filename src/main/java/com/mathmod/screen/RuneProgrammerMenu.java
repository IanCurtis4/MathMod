package com.mathmod.screen;

import com.mathmod.item.CipherTalisman;
import com.mathmod.item.CipherScribe;
import com.mathmod.cipher.Cipher;
import com.mathmod.block.DemonstrationTableBlock;
import com.mathmod.item.ProgrammedTalismanItem;
import com.mathmod.knowledge.KnowledgePolicy;
import com.mathmod.knowledge.KnowledgeService;
import com.mathmod.program.CustomSpellAction;
import com.mathmod.program.CustomSpellInvocation;
import com.mathmod.program.CustomSpellWorkspace;
import com.mathmod.program.PlayerProgramCosts;
import com.mathmod.program.ProgramNames;
import com.mathmod.program.ProgramPresets;
import com.mathmod.program.ProgramResources;
import com.mathmod.program.ProgramStorage;
import com.mathmod.program.ProgramTiers;
import com.mathmod.program.ProofFormula;
import com.mathmod.program.ScopedFunctionalProjection;
import com.mathmod.program.ScopedFunctionalProjectionWireCodec;
import com.mathmod.program.ScopedFunctionalInscriptionEntryPoint;
import com.mathmod.registry.ModItems;
import com.mathmod.registry.ModMenus;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.RuneTier;
import com.mathmod.runes.ValidationResult;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class RuneProgrammerMenu extends AbstractContainerMenu {
    public static final int SAVE_HOP_BUTTON = ProgramPresets.HOP_PRESET_ID;
    public static final int SAVE_DASH_BUTTON = ProgramPresets.DASH_PRESET_ID;
    public static final int SAVE_RAY_MARKER_BUTTON = ProgramPresets.RAY_MARKER_PRESET_ID;
    public static final int SAVE_BLINK_BUTTON = ProgramPresets.BLINK_PRESET_ID;
    public static final int SAVE_LIFT_BUTTON = ProgramPresets.LIFT_PRESET_ID;
    public static final int CLEAR_BUTTON = 5;
    public static final int SAVE_CUSTOM_BUTTON = 6;
    public static final int RESET_CUSTOM_BUTTON = 7;
    public static final int OPEN_RESOURCES_BUTTON = 8;
    public static final int UNDO_CUSTOM_BUTTON = 50;
    public static final int PREPARE_BUTTON = 51;
    public static final int CAST_BUTTON = 52;
    public static final int CUSTOM_ACTION_BUTTON_BASE = 100;

    /** How often an open desk looks at the blocks around its table. */
    private static final int ALTAR_READ_TICKS = 20;
    /** The least time between two looks at what a spell would do. */
    private static final int FORESEE_TICKS = 2;

    private final InteractionHand hand;
    /** The Demonstration Table this menu was opened at, or null when the talisman was used in hand. */
    @Nullable
    private final BlockPos table;
    private final Player menuPlayer;
    private final ScopedFunctionalProjection functionalProjection;
    private final ItemStack capturedProjectionTarget;
    /** The talisman this menu may change: the captured one, then each version this menu itself saved. */
    private ItemStack mutationTarget;
    private boolean projectionValid = true;
    /** The highest tier that can be inscribed here. At a table the server reads it from the altar and sends it. */
    private RuneTier inscriptionTier;
    private long altarReadAt;
    private long foreseenAt;
    private final CustomSpellWorkspace customWorkspace = new CustomSpellWorkspace();
    private String customSpellName = "";

    public RuneProgrammerMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(containerId, inventory, data.readEnum(InteractionHand.class),
                data.readNullable(BlockPos.STREAM_CODEC), ScopedFunctionalProjectionWireCodec.read(data));
    }

    public RuneProgrammerMenu(int containerId, Inventory inventory, InteractionHand hand) {
        this(containerId, inventory, hand, ScopedFunctionalProjection.unavailable());
    }

    public RuneProgrammerMenu(int containerId, Inventory inventory, InteractionHand hand, ScopedFunctionalProjection functionalProjection) {
        this(containerId, inventory, hand, null, functionalProjection);
    }

    public RuneProgrammerMenu(int containerId, Inventory inventory, InteractionHand hand, @Nullable BlockPos table,
            ScopedFunctionalProjection functionalProjection) {
        super(ModMenus.RUNE_PROGRAMMER.get(), containerId);
        this.hand = hand;
        this.table = table;
        this.menuPlayer = inventory.player;
        this.functionalProjection = functionalProjection;
        this.capturedProjectionTarget = inventory.player.level().isClientSide ? ItemStack.EMPTY : inventory.player.getItemInHand(hand).copy();
        this.mutationTarget = capturedProjectionTarget;
        this.inscriptionTier = table == null ? ProgramTiers.IN_HAND : DemonstrationTableBlock.BARE;
        readAltar();
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override public int get() { return projectionStillBound(inventory.player) ? 1 : 0; }
            @Override public void set(int value) { projectionValid = value != 0; }
        });
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override public int get() {
                if (menuPlayer.level().getGameTime() - altarReadAt >= ALTAR_READ_TICKS) {
                    readAltar();
                }
                return inscriptionTier.level();
            }
            @Override public void set(int value) { inscriptionTier = RuneTier.byLevel(value); }
        });
        loadStoredCustomWorkspace(inventory.player);
    }

    public InteractionHand hand() {
        return hand;
    }

    public boolean atTable() {
        return table != null;
    }

    /** The highest tier that can be inscribed from where this menu was opened. */
    public RuneTier inscriptionTier() {
        return inscriptionTier;
    }

    /** False when the screen asks more often than it has to. */
    public boolean mayForesee() {
        long now = menuPlayer.level().getGameTime();
        if (now - foreseenAt < FORESEE_TICKS) {
            return false;
        }
        foreseenAt = now;
        return true;
    }

    private void readAltar() {
        if (table != null && menuPlayer.level() instanceof ServerLevel level) {
            altarReadAt = level.getGameTime();
            inscriptionTier = DemonstrationTableBlock.supportedTier(level, table);
        }
    }

    public boolean canInscribe(ProgramGraph graph) {
        return ProgramTiers.requiredTier(graph).level() <= inscriptionTier().level();
    }

    /** Where a proof that cannot be inscribed here can be, or how to raise the altar of this table. */
    public Component refusal(ProgramGraph graph) {
        if (atTable()) {
            return Component.translatable("block.mathmod.demonstration_table.altar_low",
                    Component.translatable(inscriptionTier.translationKey()));
        }
        RuneTier required = ProgramTiers.requiredTier(graph);
        return Component.translatable(required.level() > DemonstrationTableBlock.BARE.level()
                ? "block.mathmod.demonstration_table.required_altar"
                : "block.mathmod.demonstration_table.required", Component.translatable(required.translationKey()));
    }

    private boolean refusedHere(Player player, ProgramGraph graph) {
        readAltar();
        if (canInscribe(graph)) {
            return false;
        }
        player.displayClientMessage(refusal(graph), true);
        return true;
    }

    public ScopedFunctionalProjection functionalProjection() { return projectionStillBound(menuPlayer) ? functionalProjection : ScopedFunctionalProjection.unavailable(functionalProjection.graphState()); }

    public boolean setCustomSpellName(Player player, String customSpellName) {
        if (!canMutateWorkspace(player)) {
            return false;
        }
        this.customSpellName = ProgramNames.sanitizeOptional(customSpellName);
        return true;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!canMutateWorkspace(player)) {
            return false;
        }
        ItemStack stack = player.getItemInHand(hand);

        if (ProgramPresets.isGone(id)) {
            player.displayClientMessage(Component.translatable("theorem_table.mathmod.gone"), true);
            return true;
        }
        var selectedPreset = ProgramPresets.presetForButton(id);
        if (selectedPreset.isPresent()) {
            var requirement = KnowledgePolicy.requirementFor(selectedPreset.orElseThrow());
            if (!KnowledgePolicy.canConstruct(KnowledgeService.get(player), selectedPreset.orElseThrow())) {
                player.displayClientMessage(Component.translatable(
                        "knowledge.mathmod.construction.locked",
                        Component.translatable(requirement.orElseThrow().titleTranslationKey())
                ), true);
                return true;
            }
            if (refusedHere(player, selectedPreset.get().graph())) {
                return true;
            }
            if (ProgramPresets.isFactoredLeap(selectedPreset.get())) {
                if (!(player instanceof ServerPlayer serverPlayer)) return false;
                boolean success = ScopedFunctionalInscriptionEntryPoint.tryInscribeFactoredLeap(
                        serverPlayer, hand, () -> serverPlayer.containerMenu == this && stillValid(serverPlayer));
                if (success) {
                    invalidateProjection();
                    syncHeldStack(player, stack);
                    player.displayClientMessage(Component.translatable(
                            "item.mathmod.programmed_talisman.saved", 21, 24), true);
                }
                return true;
            }
            ProgramGraph graph = selectedPreset.get().graph();
            ValidationResult result = ProgramStorage.saveValidated(stack, graph);
            reportInscription(player, stack, graph, result);
            return true;
        }

        if (id == CLEAR_BUTTON) {
            ProgramStorage.clear(stack);
            invalidateProjection();
            syncHeldStack(player, stack);
            player.displayClientMessage(Component.translatable("item.mathmod.programmed_talisman.cleared"), true);
            return true;
        }

        if (id == SAVE_CUSTOM_BUTTON) {
            if (!KnowledgePolicy.canEdit(KnowledgeService.get(player), customWorkspace.actions())) {
                player.displayClientMessage(
                        Component.translatable("knowledge.mathmod.construction.custom_locked"),
                        true
                );
                return true;
            }
            ProgramGraph graph = customWorkspace.toGraph();
            if (refusedHere(player, graph)) {
                return true;
            }
            ValidationResult result = ProgramStorage.saveValidatedCustom(
                    stack,
                    graph,
                    customSpellName,
                    customWorkspace.invocations()
            );
            reportInscription(player, stack, graph, result);
            return true;
        }

        if (id == RESET_CUSTOM_BUTTON) {
            customWorkspace.clear();
            customSpellName = "";
            player.displayClientMessage(Component.translatable("item.mathmod.programmed_talisman.custom_reset"), true);
            return true;
        }

        if (id == UNDO_CUSTOM_BUTTON) {
            boolean changed = customWorkspace.undoLast();
            player.displayClientMessage(Component.translatable(changed
                    ? "item.mathmod.programmed_talisman.custom_undo"
                    : "item.mathmod.programmed_talisman.custom_undo_empty"), true);
            return true;
        }

        if (id == OPEN_RESOURCES_BUTTON && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            ProgrammedTalismanItem.openResources(serverPlayer, hand, table);
            return true;
        }

        if (id == PREPARE_BUTTON) {
            var inscribed = ProgramStorage.get(stack);
            if (inscribed.isEmpty()) {
                return false;
            }
            ProgramResources.set(stack, PlayerProgramCosts.recommendedFor(player, inscribed.get()));
            invalidateProjection();
            syncHeldStack(player, stack);
            return true;
        }

        if (id == CAST_BUTTON && player instanceof ServerPlayer serverPlayer) {
            if (ProgramStorage.get(stack).isEmpty()) {
                return false;
            }
            serverPlayer.closeContainer();
            ProgrammedTalismanItem.castAndReport(stack, serverPlayer);
            return true;
        }

        if (id >= CUSTOM_ACTION_BUTTON_BASE) {
            return CustomSpellAction.byOrdinal(id - CUSTOM_ACTION_BUTTON_BASE)
                    .map(action -> {
                        if (!KnowledgePolicy.canUse(KnowledgeService.get(player), action)) {
                            KnowledgePolicy.requirementFor(action).ifPresent(requirement ->
                                    player.displayClientMessage(Component.translatable(
                                            "knowledge.mathmod.construction.locked",
                                            Component.translatable(requirement.titleTranslationKey())
                                    ), true));
                            return true;
                        }
                        customWorkspace.apply(action);
                        return true;
                    })
                    .orElse(false);
        }

        return false;
    }

    /** Inscribes a Proof Desk formula. The graph is built here, never read from the client. */
    public boolean inscribeFormula(Player player, ProofFormula formula) {
        if (!canMutateWorkspace(player) || !formula.valid()) {
            return false;
        }
        ProgramGraph graph = formula.toGraph();
        var knowledge = KnowledgeService.get(player);
        var theorem = ProgramPresets.presetForGraph(graph);
        var missing = theorem.isPresent()
                ? KnowledgePolicy.requirementFor(theorem.get()).filter(requirement -> !requirement.isSatisfiedBy(knowledge))
                : graph.nodes().stream()
                        .flatMap(node -> KnowledgePolicy.requirementForRune(node.runeId()).stream())
                        .filter(requirement -> !requirement.isSatisfiedBy(knowledge))
                        .findFirst();
        if (missing.isPresent()) {
            player.displayClientMessage(Component.translatable(
                    "knowledge.mathmod.construction.locked",
                    Component.translatable(missing.get().titleTranslationKey())
            ), true);
            return false;
        }
        if (refusedHere(player, graph)) {
            return false;
        }
        ItemStack stack = player.getItemInHand(hand);
        ValidationResult result = ProgramStorage.saveValidated(stack, graph);
        reportInscription(player, stack, graph, result);
        return result.valid();
    }

    /** Inscribes a Cipher that the player knows, by the same rules as any proof written here. */
    public boolean inscribeCipher(Player player, String id) {
        Cipher cipher = CipherScribe.book(player).byId(id).orElse(null);
        if (!canMutateWorkspace(player) || cipher == null) {
            return false;
        }
        var refusal = CipherTalisman.refusal(player, cipher);
        if (refusal.isPresent()) {
            player.displayClientMessage(refusal.get(), true);
            return false;
        }
        if (refusedHere(player, CipherTalisman.graph(cipher))) {
            return false;
        }
        ItemStack stack = player.getItemInHand(hand);
        ValidationResult result = CipherTalisman.inscribe(player, stack, cipher);
        reportInscription(player, stack, CipherTalisman.graph(cipher), result);
        return result.valid();
    }

    private void reportInscription(Player player, ItemStack stack, ProgramGraph graph, ValidationResult result) {
        if (result.valid()) {
            // A preparation chosen by hand for this same proof stays as it was.
            if (ProgramResources.get(stack).equals(ProgramResources.recommendedFor(graph))) {
                ProgramResources.set(stack, PlayerProgramCosts.recommendedFor(player, graph));
            }
            invalidateProjection();
            syncHeldStack(player, stack);
            player.displayClientMessage(Component.translatable(
                    "item.mathmod.programmed_talisman.saved",
                    result.budgetUsed(),
                    graph.budgetLimit()
            ), true);
        } else {
            player.displayClientMessage(Component.translatable(
                    "item.mathmod.programmed_talisman.invalid",
                    result.issues().stream()
                            .filter(issue -> issue.severity() == com.mathmod.runes.ValidationIssue.Severity.ERROR)
                            .count()
            ), true);
        }
    }

    public boolean applyCustomInvocation(Player player, CustomSpellInvocation invocation) {
        if (!canMutateWorkspace(player)) {
            return false;
        }
        if (!KnowledgePolicy.canUse(KnowledgeService.get(player), invocation.action())) {
            KnowledgePolicy.requirementFor(invocation.action()).ifPresent(requirement ->
                    player.displayClientMessage(Component.translatable(
                            "knowledge.mathmod.construction.locked",
                            Component.translatable(requirement.titleTranslationKey())
                    ), true));
            return false;
        }
        customWorkspace.apply(invocation);
        return true;
    }

    private void loadStoredCustomWorkspace(Player player) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(ModItems.PROGRAMMED_TALISMAN.get())) {
            return;
        }
        customWorkspace.loadInvocations(ProgramStorage.getCustomInvocations(stack));
        ProgramStorage.getName(stack).ifPresent(name -> customSpellName = ProgramNames.sanitizeOptional(name));
    }

    private boolean canMutateWorkspace(Player player) {
        return player.containerMenu == this
                && stillValid(player)
                && ItemStack.isSameItemSameComponents(player.getItemInHand(hand), mutationTarget);
    }

    private boolean projectionStillBound(Player player) {
        if (!projectionValid || player.level().isClientSide) return projectionValid;
        if (!ItemStack.isSameItemSameComponents(player.getItemInHand(hand), capturedProjectionTarget)) projectionValid = false;
        return projectionValid;
    }

    private void invalidateProjection() { projectionValid = false; }

    private void syncHeldStack(Player player, ItemStack stack) {
        mutationTarget = player.getItemInHand(hand).copy();
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        if (player instanceof ServerPlayer serverPlayer) {
            int slot = hand == InteractionHand.MAIN_HAND
                    ? serverPlayer.getInventory().selected
                    : Inventory.SLOT_OFFHAND;
            serverPlayer.connection.send(new ClientboundContainerSetSlotPacket(
                    ClientboundContainerSetSlotPacket.PLAYER_INVENTORY,
                    0,
                    slot,
                    stack
            ));
        }
    }

    public static ProgramGraph graphForButton(int id) {
        return ProgramPresets.presetForButton(id)
                .map(com.mathmod.program.TalismanPreset::graph)
                .orElseThrow(() -> new IllegalArgumentException("Unknown preset button id " + id));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.getItemInHand(hand).is(ModItems.PROGRAMMED_TALISMAN.get())
                && (table == null || DemonstrationTableBlock.inReach(player, table));
    }
}
