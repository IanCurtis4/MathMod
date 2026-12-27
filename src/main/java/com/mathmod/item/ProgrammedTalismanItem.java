package com.mathmod.item;

import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.InteractionResult;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.program.CastCooldown;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramExecutor;
import com.mathmod.program.ProgramCosts;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.program.ProgramNameComponents;
import com.mathmod.program.ProgramStorage;
import com.mathmod.program.ScopedFunctionalProjection;
import com.mathmod.program.ScopedFunctionalProjectionService;
import com.mathmod.program.ScopedFunctionalProjectionWireCodec;
import com.mathmod.screen.RuneProgrammerMenu;
import com.mathmod.screen.TalismanResourcesMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

public class ProgrammedTalismanItem extends Item {
    public ProgrammedTalismanItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand) {
        ItemStack stack = player.getItemInHand(usedHand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            TalismanUseRoute route = TalismanUseRoute.resolve(
                    ProgramStorage.get(stack).isPresent(),
                    player.isSecondaryUseActive()
            );
            switch (route) {
                case PROGRAMMER -> openProgrammer(serverPlayer, usedHand);
                case RESOURCES -> openResources(serverPlayer, usedHand);
                case CAST -> castAndReport(stack, serverPlayer);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Sneaking, it copies the Cipher on an Anchor. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isSecondaryUseActive() || !(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof RuneAnchorBlockEntity anchor) || !anchor.hasCipher()) {
            return super.useOn(context);
        }
        if (player instanceof ServerPlayer serverPlayer) {
            CipherTalisman.copy(serverPlayer, context.getItemInHand(), anchor);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    /** Casts and tells the player what happened. Shared by using the talisman and by the Proof Desk. */
    public static void castAndReport(ItemStack stack, ServerPlayer player) {
        ProgramExecutionResult result = cast(stack, player);
        player.displayClientMessage(
                result.success()
                        ? ProgramMessageComponents.successfulCast(
                                ProgramNameComponents.displayName(
                                        stack,
                                        ProgramStorage.get(stack).orElseThrow()
                                ),
                                result
                        )
                        : ProgramMessageComponents.executionResult(result),
                true
        );
        if (result.success() && result.saturated()) {
            player.sendSystemMessage(ProgramMessageComponents.saturationNotice(result.saturations()));
        }
    }

    /**
     * Casts and, on success, starts the vanilla item cooldown. It is keyed by item, so every
     * talisman the player carries shares it.
     */
    public static ProgramExecutionResult cast(ItemStack stack, ServerPlayer player) {
        if (player.getCooldowns().isOnCooldown(stack.getItem())) {
            return ProgramExecutionResult.failure("item.mathmod.programmed_talisman.execute_cooldown");
        }
        ProgramExecutionResult result = ProgramExecutor.execute(stack, player);
        if (result.success() && !player.getAbilities().instabuild) {
            int complexity = ProgramStorage.validate(ProgramStorage.get(stack).orElseThrow()).budgetUsed();
            player.getCooldowns().addCooldown(stack.getItem(), CastCooldown.ticks(complexity));
        }
        return result;
    }

    public static void openProgrammer(ServerPlayer serverPlayer, InteractionHand usedHand) {
        openProgrammer(serverPlayer, usedHand, null);
    }

    /** @param table the Demonstration Table the player is using, or null when the talisman was used in hand */
    public static void openProgrammer(ServerPlayer serverPlayer, InteractionHand usedHand, @Nullable BlockPos table) {
        ScopedFunctionalProjection projection = ScopedFunctionalProjectionService.openingSnapshot(serverPlayer, usedHand);
        serverPlayer.openMenu(
                new SimpleMenuProvider(
                        (containerId, inventory, menuPlayer) ->
                                new RuneProgrammerMenu(containerId, inventory, usedHand, table, projection),
                        Component.translatable("screen.mathmod.rune_programmer")
                  ),
                  buffer -> {
                      buffer.writeEnum(usedHand);
                      buffer.writeNullable(table, BlockPos.STREAM_CODEC);
                      ScopedFunctionalProjectionWireCodec.writeFailClosed(buffer, projection);
                  }
          );
    }

    public static void openResources(ServerPlayer serverPlayer, InteractionHand usedHand) {
        openResources(serverPlayer, usedHand, null);
    }

    /** @param table where the way back to the Proof Desk leads, or null for the desk in hand */
    public static void openResources(ServerPlayer serverPlayer, InteractionHand usedHand, @Nullable BlockPos table) {
        serverPlayer.openMenu(
                new SimpleMenuProvider(
                        (containerId, inventory, menuPlayer) ->
                                new TalismanResourcesMenu(containerId, inventory, usedHand, table),
                        Component.translatable("screen.mathmod.talisman_resources")
                ),
                buffer -> buffer.writeEnum(usedHand)
        );
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            TooltipContext context,
            List<Component> tooltipComponents,
            TooltipFlag tooltipFlag
    ) {
        ProgramStorage.get(stack).ifPresentOrElse(
                graph -> {
                    Component spellName = ProgramNameComponents.displayName(stack, graph);
                    tooltipComponents.add(ItemTooltipStyles.identity(Component.translatable(
                            "item.mathmod.programmed_talisman.tooltip.name",
                            spellName
                    )));
                    tooltipComponents.add(ItemTooltipStyles.detail(Component.translatable(
                            "item.mathmod.programmed_talisman.tooltip.program",
                            graph.nodes().size(),
                            graph.budgetLimit()
                    )));
                    Map<String, Integer> requirements = ProgramCosts.requirementsFor(graph);
                    if (!requirements.isEmpty()) {
                        tooltipComponents.add(ItemTooltipStyles.detail(Component.translatable(
                                "item.mathmod.programmed_talisman.tooltip.cost",
                                ProgramMessageComponents.selectors(requirements)
                        )));
                    }
                    Map<String, Integer> attributes = ProgramCosts.attributeRequirementsFor(graph);
                    if (!attributes.isEmpty()) {
                        tooltipComponents.add(ItemTooltipStyles.detail(Component.translatable(
                                 "item.mathmod.programmed_talisman.tooltip.attributes",
                                 ProgramMessageComponents.attributes(attributes)
                         )));
                    }
                    tooltipComponents.add(ItemTooltipStyles.primaryAction(Component.translatable(
                            "item.mathmod.programmed_talisman.tooltip.action.cast"
                    )));
                    tooltipComponents.add(ItemTooltipStyles.secondaryAction(Component.translatable(
                            "item.mathmod.programmed_talisman.tooltip.action.resources"
                    )));
                },
                () -> {
                    tooltipComponents.add(ItemTooltipStyles.detail(Component.translatable(
                            "item.mathmod.programmed_talisman.tooltip.empty"
                    )));
                    tooltipComponents.add(ItemTooltipStyles.primaryAction(Component.translatable(
                            "item.mathmod.programmed_talisman.tooltip.action.programmer"
                    )));
                }
        );
    }
}
