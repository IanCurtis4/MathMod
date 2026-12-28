package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.Sign;
import com.mathmod.fold.FoldedMagic;
import com.mathmod.fold.FoldedWords;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.fold.Folding;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.structure.StructureGameTests;
import com.mathmod.tables.Prices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Magics that leave their place on a sheet: what folding takes, and what the sheet does somewhere else. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FoldedMagicGameTests {
    private static final String FOLDED = "block.mathmod.rune_anchor.circle.folded";
    private static final double WAVE = Math.PI / 3.0D;

    private FoldedMagicGameTests() {
    }

    /** What the whole part is for. */
    @GameTest(template = "empty")
    public static void aSungPushIsCastFarFromTheChoir(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos center = new BlockPos((origin.getX() & ~15) + 8, 160, (origin.getZ() & ~15) + 8);
        RuneAnchorBlockEntity anchor = RitualGameTests.built(level, center, HarmonicChoirGameTests.manual("en_us"), HarmonicChoirGameTests.wave(Sign.SELF));
        ServerPlayer player = holding(helper, center, 3);
        ItemEntity shards = RitualGameTests.drop(level, center, Items.AMETHYST_SHARD, 64);
        int price = CirclePayment.amethyst(CirclePayment.price(anchor.circle()).times(Prices.FOLDED_TIMES.count()));
        try {
            click(player, center);
            helper.assertTrue(sheet(player).isEmpty() && player.getMainHandItem().getCount() == 3 && shards.getItem().getCount() == 64, "a choir out of tune folds nothing and takes nothing");

            HarmonicChoirGameTests.tune(level, center, 0, 7, 4, 12);
            player.setDeltaMovement(Vec3.ZERO);
            click(player, center);
            ItemStack folded = sheet(player);
            helper.assertTrue(!folded.isEmpty() && player.getMainHandItem().getCount() == 2 && shards.getItem().getCount() == 64 - price,
                    "one sheet, for twice the price: " + shards.getItem() + ", not " + price);
            helper.assertTrue(player.getDeltaMovement().equals(Vec3.ZERO), "and nobody is pushed there");
            ItemStack saved = ItemStack.parse(level.registryAccess(), folded.save(level.registryAccess())).orElseThrow();
            helper.assertTrue(ItemStack.isSameItemSameComponents(folded, saved) && FoldedMagic.on(saved).isPresent(), "it is saved with its magic");
            helper.assertTrue(FoldedWords.lines(FoldedMagic.on(saved).orElseThrow()).getLast().getContents().toString().contains("args=[2, 75]"), "it says how strong the choir was: " + FoldedWords.lines(FoldedMagic.on(saved).orElseThrow()));

            // The choir may even fall.
            RitualGameTests.finish(level, center, shards);
            player.moveTo(center.getX() + 300.5D, 200.0D, center.getZ() + 0.5D);
            player.setItemInHand(InteractionHand.MAIN_HAND, saved);
            use(player);
            helper.assertTrue(Math.abs(player.getDeltaMovement().y - 2.75D * WAVE) < 0.01D, "as strong as in the choir: " + player.getDeltaMovement());
            helper.assertTrue(player.getMainHandItem().isEmpty(), "and the sheet is spent");

            player.setItemInHand(InteractionHand.MAIN_HAND, folded.copy());
            helper.assertTrue(player.getCooldowns().isOnCooldown(ModItems.PROGRAMMED_TALISMAN.get()) && Folding.cast(player, player.getMainHandItem()).messageKey().equals("fold.mathmod.rests")
                    && player.getMainHandItem().getCount() == 1, "it rests as after a talisman");
        } finally {
            RitualGameTests.finish(level, center, shards, player);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aFoldedAltarServesAllAroundOnce(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos center = new BlockPos((origin.getX() & ~15) + 8, 168, (origin.getZ() & ~15) + 8);
        RuneAnchorBlockEntity anchor = RitualGameTests.built(level, center, StructureGameTests.sample("rituals/correspondence_altar", "en_us", 0), RitualGameTests.square(Sign.CREATURES, Sign.SWIFTNESS));
        ServerPlayer player = holding(helper, center, 1);
        Pig pig = null;
        ItemEntity shards = RitualGameTests.drop(level, center, Items.AMETHYST_SHARD, 64);
        try {
            RitualGameTests.hold(level, center, Items.QUARTZ);
            helper.assertTrue(anchor.altar(level).orElseThrow().complete(), "the altar of the test must be whole: " + RitualGameTests.said(level, anchor));
            ProgramExecutionResult result = Folding.fold(player, player.getMainHandItem(), anchor);
            helper.assertTrue(result.success() && result.messageKey().startsWith(FOLDED), "it folds: " + result);
            helper.assertTrue(!RitualGameTests.shines(level, center), "without being lit");
            ItemStack folded = sheet(player);
            player.setItemInHand(InteractionHand.MAIN_HAND, folded);
            helper.assertTrue(Folding.cast(player, folded).messageKey().equals("fold.mathmod.nobody") && folded.getCount() == 1, "with nobody around it stays");
            pig = RitualGameTests.pig(level, center.offset(4, 0, 0));
            ProgramExecutionResult cast = Folding.cast(player, folded);
            helper.assertTrue(cast.success() && pig.hasEffect(MobEffects.MOVEMENT_SPEED) && folded.isEmpty(), "each creature near gets the state once: " + cast);
        } finally {
            RitualGameTests.finish(level, center, shards, player);
            if (pig != null) {
                pig.discard();
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aSheetOfALaterVersionIsKept(GameTestHelper helper) {
        ServerPlayer player = holding(helper, helper.absolutePos(BlockPos.ZERO), 1);
        CompoundTag tag = new CompoundTag();
        tag.putInt("version", 2);
        tag.putString("ritual", "a_later_one");
        ItemStack sheet = player.getMainHandItem();
        sheet.set(ModDataComponents.FOLDED_MAGIC.get(), CustomData.of(tag));
        ProgramExecutionResult result = Folding.cast(player, sheet);
        helper.assertTrue(result.messageKey().equals("fold.mathmod.later") && sheet.getCount() == 1 && sheet.get(ModDataComponents.FOLDED_MAGIC.get()).copyTag().equals(tag), "it is not lost: " + result);
        player.moveTo(player.getX(), 319.0D, player.getZ());
        helper.succeed();
    }

    // ---- hands

    /** Somebody in survival mode with as many blank sheets, and nothing else. */
    static ServerPlayer holding(GameTestHelper helper, BlockPos center, int sheets) {
        ServerPlayer player = RitualGameTests.player(helper, center);
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RITUAL_SHEET.get(), sheets));
        return player;
    }

    /** The folded sheet that this player carries, taken out of the inventory. */
    static ItemStack sheet(ServerPlayer player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (FoldedMagic.isOn(player.getInventory().getItem(slot))) {
                return player.getInventory().removeItemNoUpdate(slot);
            }
        }
        return ItemStack.EMPTY;
    }

    static void click(ServerPlayer player, BlockPos pos) {
        player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    static void use(ServerPlayer player) {
        player.gameMode.useItem(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
    }
}
