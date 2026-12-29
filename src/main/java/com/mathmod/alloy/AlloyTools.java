package com.mathmod.alloy;

import com.mathmod.MathMod;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.runes.RuneAspect;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

import java.util.List;
import java.util.Optional;

/** Pickaxe, axe, shovel and sword of any alloy. Their figures are written on them when they are made, and stay as they were foreseen. */
@EventBusSubscriber(modid = MathMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class AlloyTools {
    /** What an aspect does in the hand. Each is one attribute of the game, so its own tooltip says it. */
    public record InHand(RuneAspect aspect, double amount, AttributeModifier.Operation operation) {
        static final Codec<InHand> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Sheets.ASPECT.fieldOf("aspect").forGetter(InHand::aspect), Codec.DOUBLE.fieldOf("amount").forGetter(InHand::amount),
                AttributeModifier.Operation.CODEC.fieldOf("operation").forGetter(InHand::operation)).apply(instance, InHand::new));
    }

    public static final DataMapType<Attribute, InHand> MAP = DataMapType.builder(MathMod.id("aspect_in_hand"), Registries.ATTRIBUTE, InHand.CODEC).build();

    /** Damage and speed in the hand are those of the same tool of wood. */
    private enum Kind {
        PICKAXE(BlockTags.MINEABLE_WITH_PICKAXE, 1.0D, -2.8D), AXE(BlockTags.MINEABLE_WITH_AXE, 6.0D, -3.2D), SHOVEL(BlockTags.MINEABLE_WITH_SHOVEL, 1.5D, -3.0D), SWORD(null, 3.0D, -2.4D);

        private final TagKey<Block> digs;
        private final double damage;
        private final double speed;

        Kind(TagKey<Block> digs, double damage, double speed) {
            this.digs = digs;
            this.damage = damage;
            this.speed = speed;
        }
    }

    private AlloyTools() {
    }

    @SubscribeEvent
    static void register(RegisterDataMapTypesEvent event) {
        event.register(MAP);
    }

    private static Optional<Kind> kind(ItemStack stack) {
        return stack.is(ModItems.ALLOY_PICKAXE.get()) ? Optional.of(Kind.PICKAXE) : stack.is(ModItems.ALLOY_AXE.get()) ? Optional.of(Kind.AXE)
                : stack.is(ModItems.ALLOY_SHOVEL.get()) ? Optional.of(Kind.SHOVEL) : stack.is(ModItems.ALLOY_SWORD.get()) ? Optional.of(Kind.SWORD) : Optional.empty();
    }

    /** Makes this be of that alloy. For a tool that is all it can do. */
    public static ItemStack of(ItemStack stack, AlloyContent content) {
        stack.set(ModDataComponents.ALLOY.get(), content);
        kind(stack).ifPresent(kind -> {
            ToolFigures figures = ToolFigures.of(content.sheet());
            stack.set(DataComponents.MAX_DAMAGE, figures.uses());
            stack.set(DataComponents.ATTRIBUTE_MODIFIERS, attributes(kind, figures, content));
            if (kind.digs != null) {
                stack.set(DataComponents.TOOL, new Tool(List.of(Tool.Rule.deniesDrops(refuses(figures.digs())), Tool.Rule.minesAndDrops(kind.digs, (float) figures.speed())), 1.0F, 1));
            }
            if (figures.fireproof()) {
                stack.set(DataComponents.FIRE_RESISTANT, Unit.INSTANCE);
            }
        });
        return stack;
    }

    private static ItemAttributeModifiers attributes(Kind kind, ToolFigures figures, AlloyContent content) {
        ItemAttributeModifiers.Builder all = ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, kind.damage + figures.damage(), AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, kind.speed, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        content.sheet().aspect().ifPresent(aspect -> BuiltInRegistries.ATTRIBUTE.getDataMap(MAP).forEach((key, hand) -> {
            if (hand.aspect() == aspect) {
                all.add(BuiltInRegistries.ATTRIBUTE.getHolderOrThrow(key), new AttributeModifier(MathMod.id("alloy_aspect"), hand.amount(), hand.operation()), EquipmentSlotGroup.MAINHAND);
            }
        }));
        return all.build();
    }

    private static TagKey<Block> refuses(ToolFigures.Digs digs) {
        return switch (digs) {
            case WOOD -> BlockTags.INCORRECT_FOR_WOODEN_TOOL;
            case STONE -> BlockTags.INCORRECT_FOR_STONE_TOOL;
            case IRON -> BlockTags.INCORRECT_FOR_IRON_TOOL;
            case DIAMOND -> BlockTags.INCORRECT_FOR_DIAMOND_TOOL;
        };
    }

    /** True for a new ingot of the same alloy. */
    private static boolean mends(ItemStack tool, ItemStack with) {
        AlloyContent content = tool.get(ModDataComponents.ALLOY.get());
        return content != null && with.is(ModItems.ALLOY_INGOT.get()) && content.equals(with.get(ModDataComponents.ALLOY.get()));
    }

    private static int enchanting(ItemStack stack) {
        AlloyContent content = stack.get(ModDataComponents.ALLOY.get());
        return content == null ? 1 : ToolFigures.of(content.sheet()).enchanting();
    }

    /** For anything that is of an alloy: what it is, and of what. */
    static Component name(ItemStack stack, Component plain) {
        AlloyContent content = stack.get(ModDataComponents.ALLOY.get());
        return content == null ? plain : Component.translatable(AlloyWords.KEY + "thing", plain, AlloyWords.names(content));
    }

    static void tooltip(ItemStack stack, List<Component> lines) {
        AlloyContent content = stack.get(ModDataComponents.ALLOY.get());
        if (content != null) {
            AlloyWords.content(content).forEach(line -> lines.add(line.copy().withStyle(ChatFormatting.GRAY)));
        }
    }

    // The game puts no damage of two different alloys together: only an anvil mends one.

    public static final class Pickaxe extends PickaxeItem {
        public Pickaxe() {
            super(Tiers.WOOD, new Properties().setNoRepair());
        }

        @Override
        public Component getName(ItemStack stack) {
            return name(stack, super.getName(stack));
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            tooltip(stack, lines);
        }

        @Override
        public boolean isValidRepairItem(ItemStack stack, ItemStack with) {
            return mends(stack, with);
        }

        @Override
        public int getEnchantmentValue(ItemStack stack) {
            return enchanting(stack);
        }
    }

    public static final class Axe extends AxeItem {
        public Axe() {
            super(Tiers.WOOD, new Properties().setNoRepair());
        }

        @Override
        public Component getName(ItemStack stack) {
            return name(stack, super.getName(stack));
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            tooltip(stack, lines);
        }

        @Override
        public boolean isValidRepairItem(ItemStack stack, ItemStack with) {
            return mends(stack, with);
        }

        @Override
        public int getEnchantmentValue(ItemStack stack) {
            return enchanting(stack);
        }
    }

    public static final class Shovel extends ShovelItem {
        public Shovel() {
            super(Tiers.WOOD, new Properties().setNoRepair());
        }

        @Override
        public Component getName(ItemStack stack) {
            return name(stack, super.getName(stack));
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            tooltip(stack, lines);
        }

        @Override
        public boolean isValidRepairItem(ItemStack stack, ItemStack with) {
            return mends(stack, with);
        }

        @Override
        public int getEnchantmentValue(ItemStack stack) {
            return enchanting(stack);
        }
    }

    public static final class Sword extends SwordItem {
        public Sword() {
            super(Tiers.WOOD, new Properties().setNoRepair());
        }

        @Override
        public Component getName(ItemStack stack) {
            return name(stack, super.getName(stack));
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            tooltip(stack, lines);
        }

        @Override
        public boolean isValidRepairItem(ItemStack stack, ItemStack with) {
            return mends(stack, with);
        }

        @Override
        public int getEnchantmentValue(ItemStack stack) {
            return enchanting(stack);
        }
    }
}
