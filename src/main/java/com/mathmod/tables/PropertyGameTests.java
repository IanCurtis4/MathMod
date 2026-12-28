package com.mathmod.tables;

import com.google.gson.JsonParser;
import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Kind;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.program.CirclePayment;
import com.mathmod.network.PropertiesPayload;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.PropertyWork;
import com.mathmod.registry.ModBlocks;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** A file that describes a property is enough to read and write it. The files of a test are in force within one tick, so no other test sees them. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PropertyGameTests {
    private static final String BATCH = "property_";
    private static final int HEIGHT = 270;
    private static final int RADIUS = 7;
    private static final String FEATHER = """
            {'schema_version': 1, 'way': 'effect', 'effect': 'minecraft:slow_falling', 'name': 'Pluma', 'icon': 'minecraft:feather', 'most': 40, 'most_level': 2,
             'price': {'quantity': 'space', 'per_point': 10}}""";

    private PropertyGameTests() {
    }

    /** Runs this while the server also has these files. */
    public static void with(List<Property> more, Runnable test) {
        Collection<Property> before = PropertyTable.all();
        List<Property> all = new ArrayList<>(before);
        all.addAll(more);
        PropertyTable.publish(all);
        try {
            test.run();
        } finally {
            PropertyTable.publish(before);
        }
    }

    public static Property read(String id, String text) {
        return PropertyReloadListener.checked(Property.parse(id, JsonParser.parseString(text)));
    }

    /** Nothing in the code knows this effect. */
    @GameTest(template = "empty", batch = BATCH + 1)
    public static void propertyOfANewFileWorksWithoutCode(GameTestHelper helper) {
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(helper, center);
        ServerPlayer player = player(helper, center);
        ItemEntity offering = drop(helper, center);
        ChalkFunction function = gives(Sign.SELF, "pack:feather", new Answer.Symbol(Sign.AMOUNT, 8), new Answer.Symbol(Sign.TIME, 4));
        with(List.of(read("pack:feather", FEATHER)), () -> {
            anchor.setDrawing(function.drawing());
            int points = CirclePayment.price(anchor.circle()).points();
            int shards = CirclePayment.amethyst(CirclePayment.price(anchor.circle()));
            ProgramExecutionResult done = anchor.execute(helper.getLevel(), player);
            var falls = player.getEffect(MobEffects.SLOW_FALLING);
            helper.assertTrue(done.success() && falls != null && falls.getDuration() == 400 && falls.getAmplifier() == 1, "20 s at level 2: " + done + ", " + falls);
            helper.assertTrue(points >= 4 && offering.getItem().getCount() == 64 - shards, "20 s at 10 s for each point, twice: " + points + ", " + offering.getItem());
        });
        helper.assertTrue(anchor.circle().trouble() == null || anchor.circle().trouble().problem() == CircleReading.Problem.UNKNOWN_PROPERTY, "the pack is gone");
        ProgramExecutionResult gone = anchor.execute(helper.getLevel(), player);
        helper.assertTrue(!gone.success(), "without the file nobody casts it: " + gone);
        finish(helper, center, offering);
    }

    @GameTest(template = "empty", batch = BATCH + 2)
    public static void propertyThatHarmsNeverReachesPeople(GameTestHelper helper) {
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(helper, center);
        ServerPlayer player = player(helper, center);
        ServerPlayer other = player(helper, center.offset(2, -1, 2));
        ItemEntity offering = drop(helper, center);
        Mob zombie = mob(helper, EntityType.ZOMBIE, center.offset(3, 0, 0));
        Mob pig = mob(helper, EntityType.PIG, center.offset(-3, 0, 0));

        anchor.setDrawing(gives(Sign.CREATURES, "mathmod:wound", new Answer.Symbol(Sign.AMOUNT, 6), new Answer.Usual()).drawing());
        ProgramExecutionResult done = anchor.execute(helper.getLevel(), player);
        helper.assertTrue(done.success() && zombie.getHealth() == zombie.getMaxHealth() - 6.0F && pig.getHealth() == pig.getMaxHealth() - 6.0F, "6 of health each: " + done + ", " + zombie.getHealth() + ", " + pig.getHealth());
        helper.assertTrue(player.getHealth() == 20.0F && other.getHealth() == 20.0F, "and nobody else");

        anchor.setDrawing(gives(Sign.SELF, "mathmod:wound", new Answer.Usual(), new Answer.Usual()).drawing());
        helper.assertTrue(anchor.circle().trouble().problem() == CircleReading.Problem.WRONG_TARGET, "it is no circle for oneself: " + anchor.circle().trouble());
        Property poison = read("pack:poison", FEATHER.replace("slow_falling", "poison").replace("'most_level'", "'harms': false, 'most_level'"));
        helper.assertTrue(poison.harms(), "the game knows that it is a bad one, whatever the file says");
        with(List.of(poison), () -> {
            anchor.setDrawing(gives(Sign.SELF, "pack:poison", new Answer.Usual(), new Answer.Usual()).drawing());
            helper.assertTrue(anchor.circle().trouble().problem() == CircleReading.Problem.WRONG_TARGET, "so it is refused too: " + anchor.circle().trouble());
            anchor.setDrawing(gives(Sign.CREATURES, "pack:poison", new Answer.Usual(), new Answer.Usual()).drawing());
            ProgramExecutionResult bad = anchor.execute(helper.getLevel(), player);
            helper.assertTrue(bad.success() && pig.hasEffect(MobEffects.POISON) && !player.hasEffect(MobEffects.POISON) && !other.hasEffect(MobEffects.POISON), "only the pig: " + bad);
        });
        zombie.discard();
        pig.discard();
        finish(helper, center, offering);
    }

    @GameTest(template = "empty", batch = BATCH + 3)
    public static void propertiesOfTheModAreReadAndWritten(GameTestHelper helper) {
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(helper, center);
        ServerPlayer player = player(helper, center);
        ItemEntity offering = drop(helper, center);
        Mob zombie = mob(helper, EntityType.ZOMBIE, center.offset(3, 0, 0));
        AgeableMob pig = (AgeableMob) mob(helper, EntityType.PIG, center.offset(-3, 0, 0));
        helper.assertTrue(PropertyWork.read("mathmod:fire", zombie) == 0 && PropertyWork.read("mathmod:wound", zombie) == 0 && PropertyWork.read("mathmod:growth", pig) == 8, "nothing yet");

        anchor.setDrawing(gives(Sign.FOES, "mathmod:fire", new Answer.Usual(), new Answer.Symbol(Sign.TIME, 4)).drawing());
        ProgramExecutionResult burns = anchor.execute(helper.getLevel(), player);
        helper.assertTrue(burns.success() && zombie.getRemainingFireTicks() == 150 && !pig.isOnFire(), "7.5 s, only for monsters: " + burns + ", " + zombie.getRemainingFireTicks());
        helper.assertTrue(PropertyWork.read("mathmod:fire", zombie) == 4, "half of the most: " + PropertyWork.read("mathmod:fire", zombie));

        anchor.setDrawing(gives(Sign.CREATURES, "mathmod:growth", new Answer.Symbol(Sign.AMOUNT, 4), new Answer.Usual()).drawing());
        int before = offering.getItem().getCount();
        ProgramExecutionResult grown = anchor.execute(helper.getLevel(), player);
        helper.assertTrue(!grown.success() && grown.messageKey().equals("property.mathmod.nothing_to_change") && offering.getItem().getCount() == before, "there is no young one, so nobody pays: " + grown);
        pig.setAge(AgeableMob.BABY_START_AGE);
        helper.assertTrue(PropertyWork.read("mathmod:growth", pig) == 0, "it was born now");
        ProgramExecutionResult older = anchor.execute(helper.getLevel(), player);
        helper.assertTrue(older.success() && pig.getAge() == AgeableMob.BABY_START_AGE / 2 && offering.getItem().getCount() == before - 2, "10 minutes older, for two amethysts: " + older + ", " + pig.getAge());
        helper.assertTrue(PropertyWork.read("mathmod:growth", pig) == 4, "half of the way: " + PropertyWork.read("mathmod:growth", pig));
        anchor.setDrawing(gives(Sign.CREATURES, "mathmod:growth", new Answer.Symbol(Sign.AMOUNT, 8), new Answer.Usual()).drawing());
        pig.setAge(AgeableMob.BABY_START_AGE);
        AgeableMob twin = (AgeableMob) mob(helper, EntityType.PIG, center.offset(-3, 0, 1));
        twin.setAge(AgeableMob.BABY_START_AGE);
        int left = offering.getItem().getCount();
        ProgramExecutionResult adults = anchor.execute(helper.getLevel(), player);
        helper.assertTrue(adults.success() && !pig.isBaby() && !twin.isBaby() && offering.getItem().getCount() == left - 2, "eight dots make adults of all of them at once, for two amethysts: " + adults + ", " + pig.getAge() + ", " + twin.getAge());
        twin.discard();
        pig.setAge(-10);
        anchor.execute(helper.getLevel(), player);
        helper.assertTrue(pig.getAge() == 0, "never more than grown up, and ready for nothing: " + pig.getAge());

        player.setAirSupply(0);
        anchor.setDrawing(gives(Sign.SELF, "mathmod:breath", new Answer.Symbol(Sign.AMOUNT, 4), new Answer.Usual()).drawing());
        ProgramExecutionResult breath = anchor.execute(helper.getLevel(), player);
        helper.assertTrue(breath.success() && player.getAirSupply() == 150 && PropertyWork.read("mathmod:breath", player) == 4, "7.5 s of air: " + breath + ", " + player.getAirSupply());
        zombie.discard();
        pig.discard();
        finish(helper, center, offering);
    }

    @GameTest(template = "empty")
    public static void propertyWithAMistakeKeepsTheLastOne(GameTestHelper helper) {
        Property feather = read("pack:feather", FEATHER);
        with(List.of(feather), () -> {
            helper.assertTrue(loaded(helper, FEATHER.replace("40", "20")).orElseThrow().most() == 20.0D, "a good file counts");
            for (String bad : List.of(FEATHER.replace("40", "'long'"), FEATHER.replace("slow_falling", "falling_up"), FEATHER.replace("minecraft:feather", "minecraft:fether"), "{", "[]")) {
                helper.assertTrue(loaded(helper, bad).equals(Optional.of(feather)), "the last one stays in the place of: " + bad);
            }
            helper.assertTrue(loaded(helper, FEATHER.replace("'most'", "'enabled': false, 'most'")).isEmpty(), "a file can turn it off");
        });
        helper.assertTrue(loaded(helper, "{").isEmpty(), "one that never was good is not there");
        helper.succeed();
    }

    private static Optional<Property> loaded(GameTestHelper helper, String text) {
        byte[] bytes = text.replace('\'', '"').getBytes(StandardCharsets.UTF_8);
        var pack = helper.getLevel().getServer().getResourceManager().listPacks().findFirst().orElseThrow();
        return PropertyReloadListener.read("pack:feather", ResourceLocation.parse("pack:" + Property.FOLDER + "/feather.json"), new Resource(pack, () -> new ByteArrayInputStream(bytes)));
    }

    @GameTest(template = "empty")
    public static void propertiesReachThePlayer(GameTestHelper helper) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        with(List.of(read("pack:feather", FEATHER)), () -> {
            PropertiesPayload.STREAM_CODEC.encode(buffer, PropertiesPayload.now());
            PropertiesPayload told = PropertiesPayload.STREAM_CODEC.decode(buffer);
            helper.assertTrue(told.properties().equals(List.copyOf(PropertyTable.all())) && buffer.readableBytes() == 0, "each one as the server has it: " + told);
        });
        helper.assertTrue(PropertyTable.find("pack:feather").isEmpty(), "the test leaves nothing behind");
        helper.succeed();
    }

    private static ChalkFunction gives(Sign who, String property, Answer level, Answer time) {
        return new ChalkFunction(List.of(new Phrase(Kind.KEEP, Spot.CENTER, List.of(new Answer.Symbol(who, 0), new Answer.Symbol(Sign.PROPERTY, 0, property), level, time), null)),
                List.of(), who == Sign.SELF ? 0.0D : 5.0D, 0.0D, Optional.empty());
    }

    private static BlockPos floor(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos center = new BlockPos((origin.getX() & ~15) + 8, HEIGHT, (origin.getZ() & ~15) + 8);
        clear(helper.getLevel(), center);
        BlockPos.betweenClosed(center.offset(-RADIUS, -1, -RADIUS), center.offset(RADIUS, -1, RADIUS))
                .forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
        return center;
    }

    private static RuneAnchorBlockEntity anchor(GameTestHelper helper, BlockPos pos) {
        helper.getLevel().setBlockAndUpdate(pos, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        return (RuneAnchorBlockEntity) helper.getLevel().getBlockEntity(pos);
    }

    private static ServerPlayer player(GameTestHelper helper, BlockPos near) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(near.getX() + 0.5D, near.getY() + 1.0D, near.getZ() + 0.5D);
        player.setDeltaMovement(Vec3.ZERO);
        player.getInventory().clearContent();
        return player;
    }

    private static Mob mob(GameTestHelper helper, EntityType<? extends Mob> type, BlockPos pos) {
        Mob mob = type.create(helper.getLevel());
        mob.setNoAi(true);
        mob.setNoGravity(true);
        mob.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        helper.getLevel().addFreshEntity(mob);
        return mob;
    }

    private static ItemEntity drop(GameTestHelper helper, BlockPos anchor) {
        ItemEntity entity = new ItemEntity(helper.getLevel(), anchor.getX() + 0.5D, anchor.getY() + 1.0D, anchor.getZ() + 0.5D, new ItemStack(Items.AMETHYST_SHARD, 64), 0.0D, 0.0D, 0.0D);
        entity.setNeverPickUp();
        helper.getLevel().addFreshEntity(entity);
        return entity;
    }

    private static void clear(ServerLevel level, BlockPos center) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RADIUS, -1, -RADIUS), center.offset(RADIUS, 2, RADIUS))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private static void finish(GameTestHelper helper, BlockPos center, ItemEntity offering) {
        offering.discard();
        clear(helper.getLevel(), center);
        helper.succeed();
    }
}
