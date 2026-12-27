package com.mathmod.program;

import com.mathmod.MathMod;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.registry.ModItems;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.scene.Effect;
import com.mathmod.scene.SpellEffects;
import com.mathmod.screen.RuneProgrammerMenu;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.List;

/** The Proof Desk's server side: inscribe, change, prepare and cast through one open menu. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ProofDeskGameTests {
    private static final ProofFormula HOP = ProofFormula.defaults(
            ProofFormula.Effect.PUSH, ProofFormula.Target.SELF, ProofFormula.Argument.UP);

    private ProofDeskGameTests() {
    }

    @GameTest(template = "empty")
    public static void formulasCanBeInscribedAgainFromTheSameMenu(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        RuneProgrammerMenu menu = open(player);

        helper.assertTrue(menu.inscribeFormula(player, HOP), "the first formula must be inscribed");
        helper.assertTrue(ProgramStorage.get(held(player)).orElseThrow().equals(ProgramPresets.hop()),
                "an unchanged formula must be the catalog theorem");
        ProofFormula stronger = HOP.withAmount(0.5D);
        helper.assertTrue(menu.inscribeFormula(player, stronger), "the same menu must accept a second formula");
        helper.assertTrue(ProgramStorage.get(held(player)).orElseThrow().equals(stronger.toGraph()),
                "the talisman must hold the last formula");
        helper.assertTrue(ProgramResources.get(held(player)).equals(ProgramResources.recommendedFor(stronger.toGraph())),
                "inscribing must also choose the items that pay for the formula");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void refusesFormulasOutsideTheDeskAndForeignTalismans(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        RuneProgrammerMenu menu = open(player);

        helper.assertTrue(!menu.inscribeFormula(player, new ProofFormula(
                        HOP.effect(), HOP.target(), HOP.argument(), 50.0D, HOP.limit(), HOP.radius())),
                "a strength outside the limits must be refused");
        helper.assertTrue(ProgramStorage.get(held(player)).isEmpty(), "a refused formula must not be written");
        helper.assertTrue(menu.inscribeFormula(player, HOP), "a valid formula must still be accepted");
        ItemStack other = new ItemStack(ModItems.PROGRAMMED_TALISMAN.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, other);
        helper.assertTrue(!menu.inscribeFormula(player, HOP), "a swapped talisman must be refused");
        helper.assertTrue(ProgramStorage.get(other).isEmpty(), "the swapped talisman must stay blank");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void preparesAndCastsFromTheMenu(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.getAbilities().instabuild = false;
        RuneProgrammerMenu menu = open(player);

        helper.assertTrue(!menu.clickMenuButton(player, RuneProgrammerMenu.PREPARE_BUTTON), "a blank talisman has nothing to prepare");
        helper.assertTrue(!menu.clickMenuButton(player, RuneProgrammerMenu.CAST_BUTTON), "a blank talisman has nothing to cast");
        menu.inscribeFormula(player, HOP);
        ProgramResources.clear(held(player));
        RuneProgrammerMenu reopened = reopen(player);
        helper.assertTrue(reopened.clickMenuButton(player, RuneProgrammerMenu.PREPARE_BUTTON), "an inscribed talisman can be prepared");
        helper.assertTrue(!ProgramResources.get(held(player)).isEmpty(), "preparing must choose items again");

        player.getInventory().add(new ItemStack(Items.FEATHER, 4));
        helper.assertTrue(reopened.clickMenuButton(player, RuneProgrammerMenu.CAST_BUTTON), "a prepared talisman can be cast");
        helper.assertTrue(player.containerMenu != reopened, "casting must close the desk");
        helper.assertTrue(player.getInventory().countItem(Items.FEATHER) == 3, "casting must spend the witness once");
        helper.succeed();
    }

    /** The desk says what a cast would do here, and to look at it does nothing. */
    @GameTest(template = "empty")
    public static void theDeskForeseesWhatACastWouldDo(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos center = new BlockPos((origin.getX() & ~15) + 8, 212, (origin.getZ() & ~15) + 8);
        Iterable<BlockPos> floor = BlockPos.betweenClosed(center.offset(-7, -1, -7), center.offset(7, -1, 7));
        Iterable<BlockPos> wall = BlockPos.betweenClosed(center.offset(-2, 0, 6), center.offset(2, 3, 6));
        floor.forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
        wall.forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(center.getX() + 0.5D, center.getY(), center.getZ() + 0.5D, 0.0F, 0.0F);
        player.setDeltaMovement(Vec3.ZERO);
        Pig seen = pig(level, center.offset(-3, 0, 2));
        Pig hidden = pig(level, center.offset(0, 0, 7));
        try {
            Effect hop = SpellEffects.of(player, HOP.toGraph());
            helper.assertTrue(hop.act() == Effect.Act.PUSH && hop.until() == 0.0D && hop.bodies().size() == 1 && hop.bodies().getFirst().counts()
                    && Math.abs(hop.bodies().getFirst().push().y - HOP.amount()) < 0.001D, "a hop lifts its caster: " + hop);

            Effect lift = SpellEffects.of(player, ProgramPresets.liftNearbyEntities());
            helper.assertTrue(lift.until() == 5.0D && lift.note().isEmpty() && lift.bodies().size() == 2
                            && body(lift, player).why() == Effect.Why.NO_PLAYERS && body(lift, seen).counts() && body(lift, seen).push().y > 0.5D,
                    "a lift reaches the creature that can be seen: " + lift);

            Effect whole = SpellEffects.of(player, theorem("restoration_equation"));
            helper.assertTrue(whole.note().isPresent() && body(whole, player).why() == Effect.Why.NOT_NOW, "a caster in full health needs nothing: " + whole);
            player.setHealth(4.0F);
            Effect heal = SpellEffects.of(player, theorem("restoration_equation"));
            helper.assertTrue(heal.act() == Effect.Act.GIVE && body(heal, player).states().equals(List.of(new Mark(Spot.CENTER, Sign.HEAL, 0))), "the caster is healed: " + heal);
            Effect veil = SpellEffects.of(player, theorem("alchemical_mantle"));
            helper.assertTrue(body(veil, player).states().equals(List.of(new Mark(Spot.CENTER, Sign.SWIFTNESS, 0), new Mark(Spot.CENTER, Sign.NIGHT_SIGHT, 0))), "both states show: " + veil);

            Effect blink = SpellEffects.of(player, ProgramPresets.blink());
            helper.assertTrue(blink.act() == Effect.Act.BLINK && blink.note().isEmpty()
                    && blink.sites().equals(List.of(new Effect.Site(center.offset(0, 1, 5), false))), "a blink ends before the wall: " + blink);
            Effect construct = SpellEffects.of(player, theorem("cavalieri_projectile"));
            helper.assertTrue(construct.act() == Effect.Act.THROW && construct.trips().size() == 1
                    && construct.trips().getFirst().what().matter().equals("minecraft:stone")
                    && construct.trips().getFirst().from().equals(center.above()), "the body flies from the eyes: " + construct);
            player.setXRot(20.0F);
            Effect lower = SpellEffects.of(player, theorem("cavalieri_projectile"));
            helper.assertTrue(lower.trips().getFirst().to().getZ() >= center.getZ() + 3, "a look a little down does not end at the feet: " + lower);
            player.setXRot(0.0F);

            level.setBlockAndUpdate(center.offset(1, -1, 0), Blocks.IRON_ORE.defaultBlockState());
            Effect ores = SpellEffects.of(player, theorem("ore_centroid"));
            helper.assertTrue(ores.act() == Effect.Act.MARK && ores.until() == 5.0D && ores.sites().isEmpty() && ores.note().isEmpty(),
                    "only a cast tells where ores are: " + ores);
            level.setBlockAndUpdate(center.offset(1, -1, 0), Blocks.STONE.defaultBlockState());
            helper.assertTrue(SpellEffects.of(player, theorem("ore_centroid")).equals(ores), "and nothing tells that there are none");

            player.setXRot(-90.0F);
            Effect missed = SpellEffects.of(player, ProgramPresets.blink());
            helper.assertTrue(missed.act() == Effect.Act.BLINK && missed.note().isPresent() && missed.sites().isEmpty(), "in the open sky it says why not: " + missed);
            helper.assertTrue(player.getDeltaMovement().equals(Vec3.ZERO) && seen.getDeltaMovement().equals(Vec3.ZERO)
                    && player.position().equals(Vec3.atBottomCenterOf(center)) && player.getHealth() == 4.0F && player.getActiveEffects().isEmpty(), "nothing happened to anybody");
        } finally {
            player.discard();
            seen.discard();
            hidden.discard();
            floor.forEach(pos -> level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
            wall.forEach(pos -> level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
        }
        helper.succeed();
    }

    private static ProgramGraph theorem(String id) {
        return ProgramPresets.talismanPresets().stream().filter(preset -> preset.id().equals("mathmod:" + id)).findFirst().orElseThrow().graph();
    }

    private static Effect.Body body(Effect effect, Entity entity) {
        return effect.bodies().stream().filter(body -> body.entity() == entity.getId()).findFirst().orElseThrow();
    }

    private static Pig pig(ServerLevel level, BlockPos pos) {
        Pig pig = EntityType.PIG.create(level);
        pig.setNoAi(true);
        pig.moveTo(Vec3.atBottomCenterOf(pos));
        level.addFreshEntity(pig);
        return pig;
    }

    private static RuneProgrammerMenu open(ServerPlayer player) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PROGRAMMED_TALISMAN.get()));
        return reopen(player);
    }

    private static RuneProgrammerMenu reopen(ServerPlayer player) {
        RuneProgrammerMenu menu = new RuneProgrammerMenu(1, player.getInventory(), InteractionHand.MAIN_HAND);
        player.containerMenu = menu;
        return menu;
    }

    private static ItemStack held(ServerPlayer player) {
        return player.getItemInHand(InteractionHand.MAIN_HAND);
    }
}
