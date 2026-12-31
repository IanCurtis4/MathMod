package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.block.AccumulatorBlockEntity;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RuneAnchorBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModVillagers;
import com.mathmod.ruin.Ruin;
import com.mathmod.ruin.SanctuaryPlan;
import com.mathmod.seal.SealedBlockEntity;
import com.mathmod.seal.SealedContent;
import com.mathmod.worldgen.MathemagicianVillageElement;
import com.mathmod.worldgen.VillageHouses;
import com.mojang.datafixers.util.Pair;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Clearable;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.JigsawBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pools.EmptyPoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.function.Consumer;

/** The house of a Mathemagician as a village builds it, and the ritual beside it as a visitor finds and uses it. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SanctuaryGameTests {
    private static final int HEIGHT = 200;
    /** South of the places of the ruins. */
    private static final int SOUTH = 160 * 150;
    private static final int CHUNKS = 3;
    /** Two looks of an Anchor at its structure. */
    private static final int SETTLE = 220;

    private SanctuaryGameTests() {
    }

    private record Place(GameTestHelper helper, ServerLevel level, Ruin tradition, Rotation rotation, BlockPos origin, BlockPos anchor) {
        private void check(boolean right, String why) {
            helper.assertTrue(right, tradition + " " + rotation + ": " + why);
        }

        private RuneAnchorBlockEntity block() {
            return (RuneAnchorBlockEntity) level.getBlockEntity(anchor);
        }

        private BlockPos at(BlockPos cell) {
            return SanctuaryPlan.at(cell, origin, rotation);
        }

        private Villager resident() {
            List<Villager> villagers = level.getEntitiesOfClass(Villager.class, new AABB(origin).inflate(30.0D));
            check(villagers.size() == 1, "one villager lives here: " + villagers);
            return villagers.getFirst();
        }

        private ServerPlayer visitor() {
            ServerPlayer player = RitualGameTests.player(helper, anchor);
            player.moveTo(anchor.getX() + 1.5D, anchor.getY(), anchor.getZ() + 1.5D);
            return player;
        }

        private void amethyst() {
            ItemEntity shards = new ItemEntity(level, anchor.getX() + 1.5D, anchor.getY() + 0.1D, anchor.getZ() - 0.5D, new ItemStack(Items.AMETHYST_SHARD, 64));
            shards.setDeltaMovement(Vec3.ZERO);
            level.addFreshEntity(shards);
        }

        private void pearl() {
            ItemEntity pearl = new ItemEntity(level, anchor.getX() + 1.5D, anchor.getY() + 0.1D, anchor.getZ() - 0.5D, new ItemStack(Items.ENDER_PEARL));
            pearl.setDeltaMovement(Vec3.ZERO);
            level.addFreshEntity(pearl);
        }

        private int shards() {
            return level.getEntitiesOfClass(ItemEntity.class, new AABB(anchor).inflate(6.0D), item -> item.getItem().is(Items.AMETHYST_SHARD)).stream().mapToInt(item -> item.getItem().getCount()).sum();
        }

        private void touches(ServerPlayer who) {
            who.gameMode.useItemOn(who, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atBottomCenterOf(anchor.above()), Direction.UP, anchor, false));
        }

        private String around() {
            return block().altar(level).map(altar -> RitualGameTests.said(level, block()).toString()).orElseGet(() -> {
                StringBuilder all = new StringBuilder("no altar: " + block().circle());
                BlockPos.betweenClosedStream(anchor.offset(-4, 0, -4), anchor.offset(4, 5, 4)).filter(pos -> !level.getBlockState(pos).isAir())
                        .forEach(pos -> all.append(' ').append(pos.subtract(anchor).toShortString()).append('=').append(level.getBlockState(pos).getBlock().asItem()));
                return all.toString();
            });
        }
    }

    /** Builds one chunk after another, waits until the Anchor looked around, and clears it all in the end. */
    private static void visit(GameTestHelper helper, Ruin tradition, Rotation rotation, Consumer<Place> visit, Consumer<Place> later) {
        ServerLevel level = helper.getLevel();
        BlockPos corner = helper.absolutePos(BlockPos.ZERO);
        BlockPos origin = new BlockPos((corner.getX() & ~15) + 5, HEIGHT, ((corner.getZ() + SOUTH + 160 * (tradition.ordinal() * 4 + rotation.ordinal())) & ~15) + 5);
        Place place = new Place(helper, level, tradition, rotation, origin, SanctuaryPlan.at(SanctuaryPlan.ANCHOR, origin, rotation));
        List<ChunkPos> chunks = ChunkPos.rangeClosed(new ChunkPos(origin), CHUNKS).toList();
        chunks.forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, true));
        GameTestSequence steps = helper.startSequence()
                .thenWaitUntil(() -> chunks.forEach(chunk -> helper.assertTrue(level.isPositionEntityTicking(chunk.getMiddleBlockPosition(HEIGHT)), "the chunks are still loading")))
                .thenExecute(() -> {
                    MathemagicianVillageElement house = new MathemagicianVillageElement(tradition, StructureTemplatePool.Projection.RIGID);
                    chunks.forEach(chunk -> house.place(level.getStructureManager(), level, level.structureManager(), level.getChunkSource().getGenerator(), origin, origin, rotation,
                            new BoundingBox(chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ(), chunk.getMaxBlockX(), level.getMaxBuildHeight(), chunk.getMaxBlockZ()),
                            RandomSource.create(1L), LiquidSettings.IGNORE_WATERLOGGING, false));
                })
                .thenExecuteAfter(SETTLE, () -> {
                    place.check(place.block().isShown() && place.block().isAncient(), "it is an example");
                    place.check(place.block().altar(level).filter(RitualAltar::complete).isPresent(), "nothing is missing: " + place.around());
                    place.check(level.getBlockState(place.anchor()).getValue(RuneAnchorBlock.LIT) != (tradition == Ruin.LATHE), "the Anchor shines, and the Lathe waits for a hand");
                    Villager resident = place.resident();
                    place.check(resident.getVillagerData().getProfession() == ModVillagers.MATHEMAGICIAN.get() && resident.isPersistenceRequired(), "a Mathemagician lives here, and stays one");
                    place.check(level.getBlockState(place.at(SanctuaryPlan.TABLE)).is(ModBlocks.DEMONSTRATION_TABLE.get()), "with a workplace");
                    visit.accept(place);
                })
                .thenExecuteAfter(40, () -> later.accept(place))
                .thenExecuteAfter(2, () -> {
                    BlockPos.betweenClosed(origin.offset(-20, -10, -20), origin.offset(20, 10, 20)).forEach(pos -> {
                        if (!level.getBlockState(pos).isAir()) {
                            Clearable.tryClear(level.getBlockEntity(pos));
                            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                        }
                    });
                    level.getEntitiesOfClass(Entity.class, new AABB(origin).inflate(60.0D)).forEach(entity -> {
                        if (entity instanceof ServerPlayer person) {
                            level.removePlayerImmediately(person, Entity.RemovalReason.DISCARDED);
                        } else {
                            entity.discard();
                        }
                    });
                    chunks.forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, false));
                });
        steps.thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void sanctuaryOfTheAltar(GameTestHelper helper) {
        ServerPlayer[] who = new ServerPlayer[1];
        visit(helper, Ruin.CORRESPONDENCE, Rotation.NONE, place -> {
            place.check(place.block().ritual().lit() && place.block().ritual().paid() == 20 * 60 * 20, "somebody paid for 20 minutes: " + place.block().ritual().paid());
            who[0] = place.visitor();
        }, place -> {
            place.check(who[0].hasEffect(MobEffects.MOVEMENT_SPEED), "whoever comes near gets faster");
            place.check(place.block().ritual().paid() < 20 * 60 * 20, "and the time runs");
            place.touches(who[0]);
            place.check(!place.block().ritual().lit(), "a touch puts it out");
            place.touches(who[0]);
            place.check(place.block().ritual().lit(), "and the next one lights it again");
            place.check(!RitualEpiphany.has(who[0], Ritual.CORRESPONDENCE), "an example teaches nobody by itself");
            place.check(RitualGameTests.reloaded(place.level(), place.block()).isShown(), "also after a restart");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void sanctuaryOfTheChoir(GameTestHelper helper) {
        visit(helper, Ruin.CHOIR, Rotation.CLOCKWISE_90, place -> {
            ServerPlayer who = place.visitor();
            place.touches(who);
            place.check(who.getDeltaMovement().y < 0.5D, "a visitor pays the normal price, or nothing happens");
            place.amethyst();
            place.touches(who);
            place.check(who.getDeltaMovement().y > 0.5D && place.shards() < 64, "it lifts for the price: " + who.getDeltaMovement() + " " + place.shards());
            place.check(!who.causeFallDamage(40.0F, 1.0F, place.level().damageSources().fall()), "nobody is hurt on the way down");
            place.check(!RitualEpiphany.has(who, Ritual.CHOIR), "an example teaches nobody by itself");
        }, place -> { });
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void sanctuaryOfTheGnomon(GameTestHelper helper) {
        visit(helper, Ruin.GNOMON, Rotation.CLOCKWISE_180, place -> {
            ServerPlayer who = place.visitor();
            place.touches(who);
            place.check(place.block().refusal().isPresent(), "a visitor pays the normal price, or stays");
            place.amethyst();
            place.pearl();
            place.touches(who);
            place.check(place.block().refusal().isEmpty(), "it takes whoever pays: " + place.block().refusal());
            place.check(!RitualEpiphany.has(who, Ritual.GNOMON), "an example teaches nobody by itself");
        }, place -> { });
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void sanctuaryOfTheLathe(GameTestHelper helper) {
        visit(helper, Ruin.LATHE, Rotation.COUNTERCLOCKWISE_90, place -> {
            ServerPlayer who = place.visitor();
            BlockPos top = place.anchor().above(5);
            place.check(place.level().getBlockState(top.below()).is(Blocks.SPRUCE_PLANKS) && place.level().getBlockState(top).isAir(), "one of two layers is there");
            place.amethyst();
            place.touches(who);
            place.check(place.block().lathe().turns(), "it goes on where it stopped: " + place.block().refusal() + place.around());
            RitualGameTests.beats(place.level(), place.block(), 8);
            place.check(!place.block().lathe().turns() && place.level().getBlockState(top).is(Blocks.SPRUCE_PLANKS), "and ends");
            for (int x = -3; x <= 3; x++) {
                place.check(place.level().getBlockState(top.offset(x, 0, 0)).equals(place.level().getBlockState(top.offset(x, -1, 0))), "both layers are the same at " + x);
            }
            place.check(!RitualEpiphany.has(who, Ritual.LATHE), "an example teaches nobody by itself");
        }, place -> { });
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void sanctuaryOfTheCenter(GameTestHelper helper) {
        visit(helper, Ruin.NETWORK, Rotation.CLOCKWISE_90, place -> {
            place.check(place.block().center().lit(), "the center is lit");
            BlockPos cistern = place.anchor().offset(SanctuaryPlan.CISTERN);
            place.check(place.level().getBlockEntity(cistern) instanceof RemainderCisternBlockEntity filled && filled.amount() >= 9, "with something in its Cistern");
            ServerPlayer who = place.visitor();
            place.touches(who);
            place.touches(who);
            place.check(place.block().center().lit() && !RitualEpiphany.has(who, Ritual.NETWORK), "an example teaches nobody by itself");
        }, place -> {
            // The house works for its resident: the ore of the barrel burns, and the Cistern paid for the way.
            ServerLevel level = place.level();
            BlockPos furnace = place.at(SanctuaryPlan.FURNACE);
            place.check(level.getBlockState(furnace).getValue(BlockStateProperties.LIT) && ((Container) level.getBlockEntity(furnace)).countItem(Items.RAW_IRON) >= 3, "the furnace feeds itself: " + level.getBlockState(furnace));
            place.check(level.getBlockEntity(place.anchor().offset(SanctuaryPlan.CISTERN)) instanceof RemainderCisternBlockEntity filled && filled.amount() < 12 && filled.amount() >= 7, "and the Cistern pays for it");
            place.check(NetworkCenters.of(level, place.at(SanctuaryPlan.BOARD)).filter(center -> center == place.block().center()).isPresent(), "the board on the wall belongs to this network");
            place.check(level.getBlockEntity(place.at(SanctuaryPlan.ACCUMULATOR)) instanceof AccumulatorBlockEntity battery && battery.energy().getEnergyStored() > 0, "the engine in the snow works: " + place.block().center().posts());
            place.check(level.getBlockState(place.at(SanctuaryPlan.LAMP)).is(Blocks.COPPER_BULB) && place.block().center().posts().size() == 6, "three sheets on the furnace, and one on the lamp, the forge and the engine: " + place.block().center().posts().size());
            // What the resident brought along is still sealed, and nobody has looked into it.
            BlockPos chest = place.at(SanctuaryPlan.SEALED);
            place.check(level.getBlockEntity(chest) instanceof SealedBlockEntity seal && seal.content().items() == SealedContent.UNOPENED && seal.shown().is(Blocks.CHEST)
                    && !seal.getUpdateTag(level.registryAccess()).toString().contains("LootTable"), "a sealed chest that tells nothing: " + level.getBlockEntity(chest));
            ServerPlayer who = place.visitor();
            who.moveTo(chest.getX() + 0.5D, chest.getY() + 1.0D, chest.getZ() + 0.5D);
            who.gameMode.useItemOn(who, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(chest), Direction.UP, chest, false));
            place.check(level.getBlockState(chest).is(Blocks.CHEST), "it opens for whoever comes: " + level.getBlockState(chest));
            ((net.minecraft.world.RandomizableContainer) level.getBlockEntity(chest)).unpackLootTable(who);
            place.check(((Container) level.getBlockEntity(chest)).countItem(Items.BREAD) >= 3, "with bread for the way");
        });
    }

    /** Whoever takes an example apart gets normal blocks, and an Anchor that teaches like any other. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void aSanctuaryCanBeTakenApart(GameTestHelper helper) {
        visit(helper, Ruin.CORRESPONDENCE, Rotation.CLOCKWISE_180, place -> {
            ServerPlayer who = place.visitor();
            place.check(place.level().getBlockEntity(place.at(new BlockPos(5, 2, 0))) instanceof SignBlockEntity sign && sign.isWaxed(), "nobody writes on the signs by accident");
            who.gameMode.destroyBlock(place.anchor());
            List<ItemEntity> taken = place.level().getEntitiesOfClass(ItemEntity.class, new AABB(place.anchor()).inflate(3.0D));
            place.check(taken.size() == 1 && taken.getFirst().getItem().is(ModBlocks.RUNE_ANCHOR.get().asItem()), "one Anchor falls down: " + taken);
            place.level().setBlockAndUpdate(place.anchor(), ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            place.check(!place.block().isShown() && place.block().drawing().isEmpty(), "the old chalk does not come along, and neither does the example");
        }, place -> { });
    }

    /** The lists of the game keep all that they had, and get one more house. */
    @GameTest(template = "empty")
    public static void villagesKeepTheirHouses(GameTestHelper helper) {
        var pools = helper.getLevel().registryAccess().registryOrThrow(Registries.TEMPLATE_POOL);
        for (String village : VillageHouses.VILLAGES) {
            StructureTemplatePool houses = pools.get(ResourceLocation.withDefaultNamespace("village/" + village + "/houses"));
            StructureTemplatePool ours = pools.get(MathMod.id("village/" + village + "/houses"));
            List<Pair<StructurePoolElement, Integer>> all = VillageHouses.raw(houses);
            ObjectArrayList<StructurePoolElement> picked = ObfuscationReflectionHelper.getPrivateValue(StructureTemplatePool.class, houses, "templates");
            List<StructurePoolElement> added = picked.stream().filter(MathemagicianVillageElement.class::isInstance).toList();
            helper.assertTrue(added.size() == VillageHouses.raw(ours).getFirst().getSecond(), village + " gets the house once, not again each time: " + added.size());
            helper.assertTrue(picked.size() == all.stream().mapToInt(Pair::getSecond).sum(), village + ": both lists of the game say the same");
            helper.assertTrue(all.size() >= 28 && all.stream().filter(house -> !(house.getFirst() instanceof MathemagicianVillageElement)).mapToInt(Pair::getSecond).sum() >= 68, village + " keeps its own houses: " + all.size());
            for (Rotation rotation : Rotation.values()) {
                StructurePoolElement house = added.getFirst();
                var templates = helper.getLevel().getStructureManager();
                var meeting = house.getShuffledJigsawBlocks(templates, BlockPos.ZERO, rotation, RandomSource.create(1L)).getFirst();
                BoundingBox box = house.getBoundingBox(templates, BlockPos.ZERO, rotation);
                helper.assertTrue(box.isInside(meeting.pos()) && !box.isInside(meeting.pos().relative(JigsawBlock.getFrontFacing(meeting.state()))), "the street is outside of the house, " + rotation);
                helper.assertTrue(box.getXSpan() == house.getSize(templates, rotation).getX() && box.getZSpan() == house.getSize(templates, rotation).getZ(), "its size turns with it, " + rotation);
            }
        }
        helper.succeed();
    }

    /** A house that is too deep for the streets of the game stands well by itself, and yet no village ever has it. */
    @GameTest(template = "empty")
    public static void villagesFindRoomForTheHouse(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var generator = level.getChunkSource().getGenerator();
        for (String land : VillageHouses.VILLAGES) {
            Structure village = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(ResourceLocation.withDefaultNamespace("village_" + land));
            int with = 0;
            for (int i = 0; i < 20; i++) {
                with += village.generate(level.registryAccess(), generator, generator.getBiomeSource(), level.getChunkSource().randomState(), level.getStructureManager(), i, new ChunkPos(i * 40, 0), 0, level, biome -> true)
                        .getPieces().stream().anyMatch(piece -> piece instanceof PoolElementStructurePiece house && house.getElement() instanceof MathemagicianVillageElement) ? 1 : 0;
            }
            helper.assertTrue(with >= 3 && with < 20, "some villages of the " + land + " have the house, and some do not: " + with + " of 20");
        }
        helper.succeed();
    }

    /** A street that comes later, under or over the house, would lay its path and its field on it. */
    @GameTest(template = "empty")
    public static void theHouseGivesWayToAStreet(GameTestHelper helper) {
        var templates = helper.getLevel().getStructureManager();
        MathemagicianVillageElement house = new MathemagicianVillageElement(Ruin.CHOIR, StructureTemplatePool.Projection.RIGID);
        BlockPos origin = new BlockPos(100, 70, 100);
        PoolElementStructurePiece home = piece(templates, house, origin, SanctuaryPlan.box(origin, Rotation.NONE));
        PoolElementStructurePiece below = piece(templates, EmptyPoolElement.INSTANCE, origin, new BoundingBox(110, 60, 95, 120, 62, 130));
        PoolElementStructurePiece beside = piece(templates, EmptyPoolElement.INSTANCE, origin, new BoundingBox(115, 60, 95, 120, 62, 130));
        helper.assertTrue(MathemagicianVillageElement.givesWay(List.of(home, beside, below), origin), "a street runs under it");
        helper.assertFalse(MathemagicianVillageElement.givesWay(List.of(below, home, beside), origin), "its own street comes first, and the other one passes beside it");
        helper.assertFalse(MathemagicianVillageElement.givesWay(List.of(home, below), origin.above()), "another house is not this one");
        helper.succeed();
    }

    private static PoolElementStructurePiece piece(StructureTemplateManager templates, StructurePoolElement element, BlockPos at, BoundingBox box) {
        return new PoolElementStructurePiece(templates, element, at, 0, Rotation.NONE, box, LiquidSettings.IGNORE_WATERLOGGING);
    }
}
