package com.mathmod.ritual;

import com.mathmod.program.CirclePayment;
import com.mathmod.drawing.CircleReading;
import com.mathmod.MathMod;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramExecutor;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.tables.RitualSwitch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * The long trips of folded sheets. As beside a Gnomon, somebody waits until the other end is there. The sheet is spent when they
 * arrive, so whoever stays keeps it.
 */
@EventBusSubscriber(modid = MathMod.MOD_ID)
public final class FoldedTrips {
    private static final String KEY = Ritual.GNOMON.key();
    private static final int BEAT = 20;
    private static final Map<UUID, Trip> TRIPS = new HashMap<>();

    /** @param spend takes the sheet. False when it is not there any more */
    private record Trip(CircleReading circle, ResourceKey<Level> world, Vec3 from, BlockPos goal, long distance, long until, BooleanSupplier spend) {
    }

    private FoldedTrips() {
    }

    /** Starts one to where the player looks. A refusal spends nothing, and neither does this. */
    public static ProgramExecutionResult start(ServerPlayer player, SunLine line, BooleanSupplier spend) {
        ServerLevel level = player.serverLevel();
        Optional<ProgramExecutionResult> refusal = ProgramExecutor.refusal(line.reading(), level);
        if (refusal.isPresent()) {
            return refusal.get();
        }
        if (!EratosthenesGnomon.sunMoves(level)) {
            return ProgramExecutionResult.failure("fold.mathmod.no_sun");
        }
        double reach = EratosthenesGnomon.reach(level, line);
        double yaw = Math.toRadians(player.getYRot());
        BlockPos goal = BlockPos.containing(player.position().add(-Math.sin(yaw) * reach, 0.0D, Math.cos(yaw) * reach));
        if (!level.getWorldBorder().isWithinBounds(goal)) {
            return ProgramExecutionResult.failure(KEY + "border", Math.round(reach));
        }
        Trip trip = new Trip(line.reading(), level.dimension(), player.position(), goal, Math.round(reach), level.getGameTime() + EratosthenesGnomon.WAIT_TICKS, spend);
        TRIPS.put(player.getUUID(), trip);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.8F, 1.0F);
        return new ProgramExecutionResult(true, KEY + "leaves", List.of(Journey.way(goal.getX() - player.getX(), goal.getZ() - player.getZ(), trip.distance())), Map.of(), Map.of());
    }

    public static boolean waits(ServerPlayer player) {
        return TRIPS.containsKey(player.getUUID());
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (TRIPS.isEmpty() || event.getServer().getTickCount() % BEAT != 0) {
            return;
        }
        for (UUID traveler : List.copyOf(TRIPS.keySet())) {
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(traveler);
            if (player == null || !player.isAlive() || player.level().dimension() != TRIPS.get(traveler).world()) {
                TRIPS.remove(traveler);
            } else {
                beat(player);
            }
        }
    }

    /** One look at the trip of this player. */
    static void beat(ServerPlayer player) {
        Trip trip = TRIPS.get(player.getUUID());
        if (trip == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        if (!RitualSwitch.GNOMON.on() || !player.position().closerThan(trip.from(), EratosthenesGnomon.WAIT_DISTANCE)) {
            end(player, Component.translatable("fold.mathmod.stayed"));
            return;
        }
        if (!EratosthenesGnomon.there(level, trip.goal())) {
            if (level.getGameTime() > trip.until()) {
                end(player, Component.translatable("fold.mathmod.lost", trip.distance()));
                return;
            }
            // It holds for longer than one beat, and lets go by itself.
            level.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(trip.goal()), 1, trip.goal());
            Vec3 way = Vec3.atCenterOf(trip.goal()).subtract(trip.from()).multiply(1.0D, 0.0D, 1.0D).normalize();
            level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0D, player.getZ(), 0, way.x, 0.0D, way.z, 0.4D);
            return;
        }
        Optional<Vec3> landing = EratosthenesGnomon.landing(level, player, trip.goal());
        if (landing.isEmpty()) {
            end(player, ProgramMessageComponents.executionResult(ProgramExecutionResult.failure(KEY + "no_room", trip.distance())));
        } else if (!trip.spend().getAsBoolean()) {
            end(player, Component.translatable("fold.mathmod.gone"));
        } else if (CirclePayment.draw(level, trip.circle()).isEmpty()) {
            end(player, ProgramMessageComponents.executionResult(CirclePayment.missed(trip.circle(), ProgramExecutionResult.success(""))));
        } else {
            Journey.carry(level, player, landing.get());
            end(player, Component.translatable("fold.mathmod.traveled", trip.distance()));
        }
    }

    private static void end(ServerPlayer player, Component why) {
        TRIPS.remove(player.getUUID());
        player.displayClientMessage(why, true);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        TRIPS.clear();
    }
}
