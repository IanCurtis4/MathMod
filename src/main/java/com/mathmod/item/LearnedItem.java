package com.mathmod.item;

import com.mathmod.client.LearnedWords;
import com.mathmod.knowledge.Experiments;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.fml.loading.FMLEnvironment;

import java.util.List;

/**
 * An instrument that works for whoever has compared two trials about what it does. Anybody can make one. It never does what chalk
 * cannot: it saves gestures, or shows a number.
 */
public abstract class LearnedItem extends Item {
    private final String experience;

    protected LearnedItem(String experience, Properties properties) {
        super(properties.stacksTo(1));
        this.experience = experience;
    }

    public boolean isLearned(Player player) {
        return Experiments.has(player, experience);
    }

    /** What there is to compare first, as the Field Ledger asks it. */
    public Component lacking() {
        return Component.translatable("item.mathmod.learned.lacking", Component.translatable("epiphany.mathmod.experience." + experience + ".title"),
                Component.translatable("knowledge.mathmod.route.experience." + experience));
    }

    /** What its tooltip says to somebody for whom it does not work yet. */
    public Component hint(Player player) {
        return Component.translatable("item.mathmod.learned.tooltip");
    }

    /** True, and says why, for somebody who still has to compare something. */
    protected boolean refuses(Player player) {
        if (isLearned(player)) {
            return false;
        }
        player.sendSystemMessage(lacking());
        return true;
    }

    protected MutableComponent words(String key, Object... arguments) {
        return Component.translatable("item.mathmod." + BuiltInRegistries.ITEM.getKey(this).getPath() + "." + key, arguments);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(ItemTooltipStyles.identity(words("tooltip")));
        lines.add(ItemTooltipStyles.primaryAction(words("tooltip.use")));
        lines.add(ItemTooltipStyles.primaryAction(words("tooltip.other")));
        if (FMLEnvironment.dist.isClient()) {
            LearnedWords.lacking(this).ifPresent(lines::add);
        }
    }
}
