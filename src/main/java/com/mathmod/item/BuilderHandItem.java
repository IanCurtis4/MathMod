package com.mathmod.item;

import com.mathmod.block.AnchorDrawing;
import com.mathmod.drawing.Stroke;
import com.mathmod.knowledge.Helpers;
import com.mathmod.program.ProgramMessageComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Fills the golden guide that somebody looks at, one stretch for each use, with what they carry. It shows no guide, chooses no
 * form, breaks nothing and ends nothing: symbols, the plumb and the chalk on an arc are left to the same hand as ever.
 */
public class BuilderHandItem extends LearnedItem {
    private static final String KEY = "item.mathmod.builders_hand.";

    public BuilderHandItem(Properties properties) {
        super("", properties);
    }

    static MutableComponent text(String message, Object... arguments) {
        return Component.translatable(KEY + message, arguments);
    }

    @Override
    public boolean isLearned(Player player) {
        return Helpers.handRefusal(player).isEmpty();
    }

    @Override
    public Component hint(Player player) {
        return Helpers.handRefusal(player).map(ProgramMessageComponents::executionResult).orElse(Component.empty());
    }

    /** True when a use there is about chalk on the floor, which goes before what is in the air. */
    public static boolean isFloor(Level level, BlockHitResult hit) {
        return AnchorDrawing.click(level, hit, null).filter(click -> ChalkGuide.under(click.anchor(), click.pointer())).isPresent() || GreatDrawing.side(level, hit, false).isPresent();
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.FAIL;
        }
        if (player instanceof ServerPlayer builder) {
            fill(builder, context.getHand(), new BlockHitResult(context.getClickLocation(), context.getClickedFace(), context.getClickedPos(), context.isInside()));
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer builder) {
            fill(builder, hand, null);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    private static void fill(ServerPlayer player, InteractionHand hand, @Nullable BlockHitResult hit) {
        if (HeldButton.repeats(player)) {
            return;
        }
        var refusal = Helpers.handRefusal(player);
        if (refusal.isPresent()) {
            player.sendSystemMessage(ProgramMessageComponents.executionResult(refusal.get()));
            return;
        }
        if (!player.getAbilities().mayBuild) {
            return;
        }
        if (BuilderJobs.works(player)) {
            tell(player, "busy");
            return;
        }
        if (hit != null && floor(player, hit)) {
            return;
        }
        BuilderAim.Stretch stretch = BuilderAim.of(player).orElse(null);
        if (stretch == null) {
            tell(player, hit != null && onLine(player.level(), hit) ? "only_crossings" : "nothing");
        } else if (!BuilderJobs.start(player, hand, stretch)) {
            tell(player, "choose");
        }
    }

    /** The same as chalk does to the guide under it, with the same price and the same refusals. A symbol is not copied. */
    private static boolean floor(ServerPlayer player, BlockHitResult hit) {
        AnchorDrawing.Click click = AnchorDrawing.click(player.level(), hit, null).filter(found -> ChalkGuide.under(found.anchor(), found.pointer())).orElse(null);
        if (click != null) {
            if (click.anchor().plan().markAt(click.pointer(), AnchorDrawing.SNAP).isPresent()) {
                tell(player, "symbol");
            } else {
                ItemStack held = ChalkItem.held(player);
                ChalkGuide.trace(click.anchor(), click.pointer(), player, held.isEmpty() ? new ItemStack(ChalkItem.white(player)) : held);
            }
            return true;
        }
        return GreatDrawing.side(player.level(), hit, false).map(side -> {
            GreatDrawing.trace(player, side);
            return true;
        }).orElse(false);
    }

    /** A light line of a ruler or a compass runs on past the drawing, so there is no stretch of it to fill. */
    private static boolean onLine(Level level, BlockHitResult hit) {
        return AnchorDrawing.click(level, hit, null).flatMap(click -> click.anchor().drawing().strokeAt(click.pointer(), AnchorDrawing.TOUCH)).filter(Stroke::guide).isPresent();
    }

    private static void tell(Player player, String message) {
        player.displayClientMessage(text(message), true);
    }
}
