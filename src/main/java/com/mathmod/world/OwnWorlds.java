package com.mathmod.world;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieceBlockEntity;
import com.mathmod.block.SolidPieces;
import com.mathmod.drawing.Sign;
import com.mathmod.mixin.MinecraftServerAccessor;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.registry.ModBlocks;
import com.mathmod.ritual.Passage;
import com.mathmod.solid.Rooms;
import com.mathmod.solid.WorldCube;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundInitializeBorderPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.progress.ChunkProgressListener;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * The worlds that players have written. Each one is a dimension that is made while the game runs, and made again from what was
 * saved about it when the server starts. The same cube of the same blocks is the same world, wherever it stands.
 */
@EventBusSubscriber(modid = MathMod.MOD_ID)
public final class OwnWorlds extends SavedData {
    public static final String KEY = "ritual.mathmod.world.";
    /** What a world can be made of. */
    public static final TagKey<Block> GROUND = TagKey.create(Registries.BLOCK, MathMod.id("world_ground"));
    private static final String DATA_ID = "mathmod_worlds";
    private static final int FALL = 8;
    private static final int LOOK = 16;
    private static final int ROOM = 8;
    private static final Factory<OwnWorlds> FACTORY = new Factory<>(OwnWorlds::new, OwnWorlds::load);

    /** @param doors where everybody stood who came in, to go back there */
    private record Known(String cube, int radius, UUID maker, Map<UUID, Door> doors) {
    }

    private record Door(ResourceKey<Level> level, Vec3 at) {
    }

    private final Map<String, Known> worlds = new LinkedHashMap<>();

    private OwnWorlds() {
    }

    private static OwnWorlds of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_ID);
    }

    private static ResourceKey<Level> key(String name) {
        return ResourceKey.create(Registries.DIMENSION, MathMod.id(name));
    }

    public static boolean isOne(Level level) {
        return level.dimension().location().getNamespace().equals(MathMod.MOD_ID) && level.dimension().location().getPath().startsWith(WorldCube.FOLDER);
    }

    /** What this cube is called: what it says, and what it is made of. */
    private static String name(ServerLevel level, RuneAnchorBlockEntity anchor, WorldCube cube) {
        String nodes = anchor.solid().orElseThrow().nodes().stream().map(node -> level.getBlockEntity(SolidPieces.place(anchor.getBlockPos(), node)) instanceof SolidPieceBlockEntity piece
                ? BuiltInRegistries.BLOCK.getKey(piece.block().getBlock()).toString() : "").sorted().collect(Collectors.joining(","));
        return WorldCube.FOLDER + cube.law() + "/" + UUID.nameUUIDFromBytes((cube.text() + "#" + nodes).getBytes(StandardCharsets.UTF_8)).toString().replace("-", "");
    }

    public static boolean known(ServerLevel level, RuneAnchorBlockEntity anchor, WorldCube cube) {
        return of(level.getServer()).worlds.containsKey(name(level, anchor, cube));
    }

    public static int price(WorldCube cube) {
        return Prices.WORLD_MADE.count() + (cube.ore() ? Prices.WORLD_ORE.count() : 0);
    }

    /** Goes there, and makes it first when it is new. */
    public static ProgramExecutionResult enter(ServerLevel level, RuneAnchorBlockEntity anchor, WorldCube cube, @Nullable ServerPlayer player) {
        if (player == null || player instanceof FakePlayer) {
            return ProgramExecutionResult.failure(KEY + "in_person");
        }
        MinecraftServer server = level.getServer();
        OwnWorlds all = of(server);
        String name = name(level, anchor, cube);
        Known known = all.worlds.get(name);
        if (known == null) {
            if (!SolidPieces.areAllPrecious(level, anchor)) {
                return ProgramExecutionResult.failure(KEY + "precious");
            }
            Block block = cube.block().isEmpty() ? Blocks.STONE : BuiltInRegistries.BLOCK.get(ResourceLocation.parse(cube.block()));
            if (!block.defaultBlockState().is(GROUND)) {
                return ProgramExecutionResult.failure(KEY + "not_ground", block.getName());
            }
            int most = Ranges.WORLDS_EACH.count();
            if (all.worlds.values().stream().filter(world -> world.maker.equals(player.getUUID())).count() >= most) {
                return ProgramExecutionResult.failure(KEY + "too_many", most);
            }
            if (!player.hasInfiniteMaterials() && !Passage.pay(level, anchor.getBlockPos(), price(cube))) {
                return ProgramExecutionResult.failure(KEY + "cistern_empty", price(cube));
            }
            // Its ends meet only where the longest wave fits, so its size is a power of two.
            known = new Known(cube.text(), cube.rooms() != null ? Ranges.WORLD_ROOM.count() | 1 : Integer.highestOneBit(Ranges.WORLD_RADIUS.count()), player.getUUID(), new HashMap<>());
            all.worlds.put(name, known);
        }
        ServerLevel there = open(server, name, known);
        if (there == level) {
            return ProgramExecutionResult.failure(KEY + "here");
        }
        known.doors.put(player.getUUID(), new Door(level.dimension(), player.position()));
        all.setDirty();
        BlockPos arrival = arrival(there);
        level.playSound(null, anchor.getBlockPos(), SoundEvents.PORTAL_TRAVEL, SoundSource.BLOCKS, 0.3F, 1.4F);
        go(player, there, arrival.south().getBottomCenter());
        return ProgramExecutionResult.success(KEY + "entered");
    }

    private static void go(ServerPlayer player, ServerLevel level, Vec3 at) {
        player.changeDimension(new DimensionTransition(level, free(level, player, at), Vec3.ZERO, player.getYRot(), player.getXRot(), DimensionTransition.PLACE_PORTAL_TICKET));
        player.resetFallDistance();
    }

    /** That place, or the next one above it where nothing is in the way. */
    private static Vec3 free(ServerLevel level, Player player, Vec3 at) {
        for (int up = 0; up < ROOM; up++) {
            if (level.noCollision(player.getBoundingBox().move(at.subtract(player.position())).move(0.0D, up, 0.0D))) {
                return at.add(0.0D, up, 0.0D);
            }
        }
        return at;
    }

    /** An Anchor that nobody has to draw at leads back. The first who comes finds it there, on a bit of ground. */
    private static BlockPos arrival(ServerLevel level) {
        FormulaGenerator generator = (FormulaGenerator) level.getChunkSource().getGenerator();
        BlockPos floor = BlockPos.betweenClosedStream(-LOOK, 0, -LOOK, LOOK, 0, LOOK).map(BlockPos::immutable).sorted(java.util.Comparator.comparingDouble(pos -> pos.distSqr(BlockPos.ZERO)))
                .map(pos -> pos.atY(generator.top(pos.getX(), pos.getZ()))).filter(pos -> pos.getY() >= 0).findFirst().orElse(new BlockPos(0, 64, 0));
        BlockPos middle = floor.above();
        ArrivalData data = level.getDataStorage().computeIfAbsent(ArrivalData.FACTORY, ArrivalData.ID);
        if (!data.built) {
            BlockPos.betweenClosed(floor.offset(-1, 0, -1), floor.offset(1, 0, 1)).forEach(pos -> level.setBlockAndUpdate(pos, generator.matter()));
            BlockPos.betweenClosed(middle.offset(-1, 0, -1), middle.offset(1, 2, 1)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
            level.setBlockAndUpdate(middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            if (level.getBlockEntity(middle) instanceof RuneAnchorBlockEntity anchor) {
                anchor.leadHome();
            }
            data.built = true;
            data.setDirty();
        }
        return middle;
    }

    /** Back to where that player stood when coming in. */
    public static ProgramExecutionResult leave(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        MinecraftServer server = level.getServer();
        Known known = isOne(level) ? of(server).worlds.get(level.dimension().location().getPath()) : null;
        Door door = known == null ? null : known.doors.get(player.getUUID());
        ServerLevel back = door == null ? null : server.getLevel(door.level());
        if (back == null || back == level) {
            go(player, server.overworld(), server.overworld().getSharedSpawnPos().getBottomCenter());
        } else {
            go(player, back, door.at());
        }
        return ProgramExecutionResult.success(KEY + "left");
    }

    /** The dimension, which is made when it is not there. */
    private static ServerLevel open(MinecraftServer server, String name, Known known) {
        ServerLevel there = server.getLevel(key(name));
        if (there != null) {
            return there;
        }
        WorldCube cube = WorldCube.parse(known.cube);
        var types = server.registryAccess().registryOrThrow(Registries.DIMENSION_TYPE);
        var type = types.getHolderOrThrow(ResourceKey.create(Registries.DIMENSION_TYPE, MathMod.id("own_world" + (cube.sky().isEmpty() ? "" : "_" + cube.sky()))));
        var biome = server.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(ResourceKey.create(Registries.BIOME,
                MathMod.id("own_world" + (cube.life() == null ? "" : cube.life() == Sign.FOES ? "_foes" : "_creatures"))));
        FormulaGenerator generator = new FormulaGenerator(new FixedBiomeSource(biome), known.cube, known.radius);
        ServerLevel level = new ServerLevel(server, Util.backgroundExecutor(), ((MinecraftServerAccessor) server).mathmod$storage(),
                new DerivedLevelData(server.getWorldData(), server.getWorldData().overworldData()), key(name), new LevelStem(type, generator), Quiet.LISTENER, false,
                BiomeManager.obfuscateSeed(server.getWorldData().worldGenOptions().seed()), List.of(), false, server.overworld().getRandomSequences());
        if (!cube.around() && cube.rooms() == null) {
            level.getWorldBorder().setSize(known.radius * 2.0D);
        }
        server.forgeGetWorldMap().put(key(name), level);
        server.markWorldsDirty();
        NeoForge.EVENT_BUS.post(new LevelEvent.Load(level));
        return level;
    }

    @SubscribeEvent
    public static void onStart(ServerStartingEvent event) {
        MinecraftServer server = event.getServer();
        of(server).worlds.forEach((name, known) -> open(server, name, known));
    }

    /** Everything that goes through a door of a piece that is walked on comes out of the one across the edge. */
    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !isOne(level) || !(level.getChunkSource().getGenerator() instanceof FormulaGenerator generator) || generator.rooms() == null) {
            return;
        }
        List<Entity> all = new java.util.ArrayList<>();
        level.getAllEntities().forEach(all::add);
        for (Entity entity : all) {
            if (entity.isPassenger() || entity.isRemoved() || entity.getY() < Rooms.FLOOR || entity.getY() > Rooms.FLOOR + Rooms.ROOF) {
                continue;
            }
            // The server knows only from the steps of a player how fast that one goes.
            Vec3 way = entity instanceof ServerPlayer player ? player.getKnownMovement() : entity.getDeltaMovement();
            Rooms.Step step = generator.rooms().step(entity.getX(), entity.getZ(), way.x, way.z);
            if (step != null) {
                level.getChunk(BlockPos.containing(step.x(), 0.0D, step.z()));
                entity.teleportTo(level, step.x(), entity.getY(), step.z(), java.util.Set.of(), entity.getYRot() + step.turned(), entity.getXRot());
                entity.setDeltaMovement(step.wayX(), way.y, step.wayZ());
                entity.hurtMarked = true;
            }
        }
    }

    /** Whoever falls out of such a world comes out of it. Where it has no end, the other side begins. */
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !isOne(player.level())) {
            return;
        }
        if (player.getY() < player.level().getMinBuildHeight() - FALL) {
            leave(player);
            return;
        }
        Known known = of(player.server).worlds.get(player.level().dimension().location().getPath());
        if (known == null || player.isPassenger() || !WorldCube.parse(known.cube).around()) {
            return;
        }
        double x = around(player.getX(), known.radius);
        double z = around(player.getZ(), known.radius);
        if (x != player.getX() || z != player.getZ()) {
            Vec3 on = player.getDeltaMovement();
            player.serverLevel().getChunk(BlockPos.containing(x, 0.0D, z));
            Vec3 to = free(player.serverLevel(), player, new Vec3(x, player.getY(), z));
            player.teleportTo(player.serverLevel(), to.x, to.y, to.z, java.util.Set.of(net.minecraft.world.entity.RelativeMovement.X_ROT, net.minecraft.world.entity.RelativeMovement.Y_ROT), 0.0F, 0.0F);
            player.setDeltaMovement(on);
        }
    }

    private static double around(double at, int radius) {
        return at >= radius ? at - 2.0D * radius : at < -radius ? at + 2.0D * radius : at;
    }

    /** The game tells everybody only about the border of the first world. */
    private static void border(Player player) {
        if (player instanceof ServerPlayer there && isOne(there.level())) {
            there.connection.send(new ClientboundInitializeBorderPacket(there.level().getWorldBorder()));
        }
    }

    @SubscribeEvent
    public static void onChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        border(event.getEntity());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        border(event.getEntity());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        border(event.getEntity());
    }

    private enum Quiet implements ChunkProgressListener {
        LISTENER;

        @Override
        public void updateSpawnPos(ChunkPos center) {
        }

        @Override
        public void onStatusChange(ChunkPos pos, @Nullable ChunkStatus status) {
        }

        @Override
        public void start() {
        }

        @Override
        public void stop() {
        }
    }

    /** Whether the way back was put into a world. */
    private static final class ArrivalData extends SavedData {
        private static final String ID = "mathmod_arrival";
        private static final Factory<ArrivalData> FACTORY = new Factory<>(ArrivalData::new, (tag, registries) -> {
            ArrivalData data = new ArrivalData();
            data.built = tag.getBoolean("built");
            return data;
        });
        private boolean built;

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putBoolean("built", built);
            return tag;
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        worlds.forEach((name, known) -> {
            CompoundTag one = new CompoundTag();
            one.putString("name", name);
            one.putString("cube", known.cube);
            one.putInt("radius", known.radius);
            one.putUUID("maker", known.maker);
            ListTag doors = new ListTag();
            known.doors.forEach((player, door) -> {
                CompoundTag saved = new CompoundTag();
                saved.putUUID("player", player);
                saved.putString("level", door.level().location().toString());
                saved.putDouble("x", door.at().x);
                saved.putDouble("y", door.at().y);
                saved.putDouble("z", door.at().z);
                doors.add(saved);
            });
            one.put("doors", doors);
            list.add(one);
        });
        tag.put("worlds", list);
        return tag;
    }

    /** For checks that make more worlds than one player may. */
    public static void disown(MinecraftServer server) {
        of(server).worlds.replaceAll((name, known) -> new Known(known.cube(), known.radius(), net.minecraft.Util.NIL_UUID, known.doors()));
    }

    public static boolean areAllOpen(MinecraftServer server) {
        return of(server).worlds.keySet().stream().allMatch(name -> server.getLevel(key(name)) != null);
    }

    /** For tests: what is written comes back the same. */
    public static boolean savedAgain(MinecraftServer server) {
        CompoundTag written = of(server).save(new CompoundTag(), server.registryAccess());
        return !written.getList("worlds", Tag.TAG_COMPOUND).isEmpty() && load(written, server.registryAccess()).save(new CompoundTag(), server.registryAccess()).equals(written);
    }

    private static OwnWorlds load(CompoundTag tag, HolderLookup.Provider registries) {
        OwnWorlds all = new OwnWorlds();
        for (Tag any : tag.getList("worlds", Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) any;
            Map<UUID, Door> doors = new HashMap<>();
            for (Tag each : one.getList("doors", Tag.TAG_COMPOUND)) {
                CompoundTag door = (CompoundTag) each;
                doors.put(door.getUUID("player"), new Door(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(door.getString("level"))),
                        new Vec3(door.getDouble("x"), door.getDouble("y"), door.getDouble("z"))));
            }
            all.worlds.put(one.getString("name"), new Known(one.getString("cube"), one.getInt("radius"), one.getUUID("maker"), doors));
        }
        return all;
    }
}
