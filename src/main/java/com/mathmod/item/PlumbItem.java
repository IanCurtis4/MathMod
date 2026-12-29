package com.mathmod.item;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieceBlockEntity;
import com.mathmod.block.SolidPieces;
import com.mathmod.figure.OverheadWords;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.solid.Node;
import com.mathmod.solid.Solid;
import com.mathmod.solid.SolidReading;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Locale;

/** Hangs from the chalk in the air down to an Anchor, and makes one piece of it. Sneaking, it takes the piece apart. */
public class PlumbItem extends Item {
    private static final String KEY = "item.mathmod.plumb.";
    /** Blocks that shine when something is wrong with them. */
    private static final int SHOWN = 24;

    public PlumbItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player user = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        if (level.getBlockEntity(pos) instanceof SolidPieceBlockEntity piece && piece.piece() != null) {
            pos = piece.piece().middle(pos);
        }
        if (user == null || !user.getAbilities().mayBuild || !level.mayInteract(user, pos)) {
            return InteractionResult.FAIL;
        }
        if (user instanceof ServerPlayer player && !HeldButton.repeats(player)) {
            if (!player.isSecondaryUseActive() && NodeScribe.hang(player, context.getClickedPos())) {
                return InteractionResult.CONSUME;
            }
            if (!(level.getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor)) {
                tell(player, Component.translatable(KEY + "no_anchor"));
            } else if (player.isSecondaryUseActive()) {
                undo(player, anchor);
            } else {
                hang(player, anchor);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void undo(ServerPlayer player, RuneAnchorBlockEntity anchor) {
        if (anchor.solid().isEmpty()) {
            tell(player, Component.translatable(KEY + "nothing_stands"));
            return;
        }
        anchor.undoSolid();
        tell(player, Component.translatable(KEY + "undone"));
        sound(player, SoundEvents.CALCITE_BREAK, 1.4F);
    }

    private static void hang(ServerPlayer player, RuneAnchorBlockEntity anchor) {
        if (anchor.solid().isPresent() && !anchor.solid().get().lost().isEmpty()) {
            int mended = SolidPieces.mend(player.serverLevel(), anchor, player);
            Set<Node> lost = anchor.solid().get().lost();
            lost.stream().limit(SHOWN).forEach(node -> shine(player, anchor.getBlockPos(), node));
            tell(player, mended < 0 ? Component.translatable(KEY + "guarded") : lost.isEmpty() ? Component.translatable(KEY + "mended") : OverheadWords.wound(anchor.solid().get()));
            if (mended > 0) {
                sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F);
            }
            return;
        }
        if (anchor.solid().isPresent()) {
            tell(player, Component.empty().append(words(anchor.solid().get().reading().solid())).append(" ").append(OverheadWords.line(anchor.solid().get())));
            return;
        }
        SolidPieces.Found found = SolidPieces.find(player.serverLevel(), anchor.getBlockPos());
        if (found.form() == null) {
            tell(player, Component.translatable(KEY + "search." + found.search().name().toLowerCase(Locale.ROOT), SolidPieces.REACH, SolidPieces.HEIGHT));
            return;
        }
        SolidReading reading = found.form().reading();
        if (reading.fault() != null) {
            reading.where().stream().limit(SHOWN).forEach(node -> shine(player, anchor.getBlockPos(), node));
            tell(player, fault(reading));
            return;
        }
        if (!SolidPieces.fuse(player.serverLevel(), anchor, found.form(), player)) {
            tell(player, Component.translatable(KEY + "guarded"));
            return;
        }
        tell(player, words(reading.solid()));
        sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F);
    }

    private static Component fault(SolidReading reading) {
        Object[] limits = switch (reading.fault()) {
            case TOO_MANY_NODES -> new Object[]{SolidReading.MOST_NODES};
            case TOO_MANY_FACES -> new Object[]{SolidReading.MOST_FACES};
            case LOOSE_NODE, LOOSE_CHALK -> new Object[]{reading.where().size(), Math.round(SolidReading.SHORTEST)};
            default -> new Object[0];
        };
        return Component.translatable(KEY + "fault." + reading.fault().name().toLowerCase(Locale.ROOT), limits);
    }

    /** What stands there, by its parts. It has no name, because it was not looked up anywhere. */
    public static Component words(Solid solid) {
        MutableComponent parts = Component.translatable(KEY + "parts", solid.nodes().size(), solid.edges().size(), solid.faces().size());
        String form = solid.closed() ? solid.holes() > 0 ? "closed_with_hole" : "closed" : solid.flat() ? "flat" : "open";
        Component said = Component.translatable(KEY + form, parts, solid.closed() ? solid.holes() : 0);
        return solid.closed() ? Component.empty().append(said).append(" ").append(Component.translatable(KEY + "sum", points(solid.strength()))) : said;
    }

    /** With at most one digit after the point. */
    static Component points(double strength) {
        return ProgramMessageComponents.number(Math.round(strength * 10.0D) / 10.0D);
    }

    private static void shine(ServerPlayer player, BlockPos middle, Node node) {
        Vec3 at = SolidPieces.place(middle, node).getCenter();
        player.serverLevel().sendParticles(player, ParticleTypes.END_ROD, true, at.x, at.y, at.z, 6, 0.4D, 0.4D, 0.4D, 0.0D);
    }

    private static void tell(ServerPlayer player, Component line) {
        player.displayClientMessage(line, true);
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float pitch) {
        player.level().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 0.6F, pitch);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(ItemTooltipStyles.identity(Component.translatable(getDescriptionId() + ".tooltip")));
        lines.add(ItemTooltipStyles.primaryAction(Component.translatable(getDescriptionId() + ".tooltip.use")));
        lines.add(ItemTooltipStyles.destructiveAction(Component.translatable(getDescriptionId() + ".tooltip.undo")));
    }
}
