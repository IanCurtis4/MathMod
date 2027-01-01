package com.mathmod.ritual;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Rebound;
import com.mathmod.drawing.Spot;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.CirclePrice;
import com.mathmod.tables.Prices;
import com.mathmod.tables.RitualSwitch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Things that lie on the floor or fly over it, and meet a stroke of {@link Rebound}. The stroke is as good as a wall: they leave it
 * at the same angle and as fast as they came, and then keep that speed until something stops them. Otherwise the floor would end
 * every trip after a few blocks. Each stroke turns one thing once in a trip, so a closed curve is no cage, and a second stroke may
 * send things out through the first one.
 */
public final class Rebounds {
    public static final String KEY = "ritual.mathmod.rebound.";
    /** How high over the floor of the Anchor a stroke still turns something, in blocks. */
    private static final double HIGH = 2.0D;
    private static final double LOW = 0.5D;
    /** Slower than this it lies there, in blocks for each tick. */
    private static final double STILL = 0.02D;
    /** Things that one Anchor leads at the same time, so that a heap of them is no burden. */
    private static final int MOST = 64;
    /** After a price that nobody paid, it looks for one again after so many ticks. */
    private static final int ASKS_AGAIN = 20;
    private static final Rebound NONE = Rebound.in(ChalkDrawing.EMPTY);

    /** @param met a bit for each stroke that has turned it */
    private record Trip(double x, double z, long met, long seen) {
    }

    /** What is paid already. Only this is saved: after a restart, things on their way just slow down. */
    private int left;
    private final Map<UUID, Trip> trips = new HashMap<>();
    private ChalkDrawing read;
    private Rebound said = NONE;
    private long poorUntil;

    /** The strokes that turn things here. None for a theorem, a Cipher or a great figure, which use the floor for something else. */
    public Rebound said(RuneAnchorBlockEntity anchor) {
        if (anchor.hasProgram() || anchor.hasCipher() || anchor.great().isPresent()) {
            return NONE;
        }
        ChalkDrawing drawing = anchor.said();
        if (drawing != read) {
            read = drawing;
            said = Rebound.in(drawing);
            trips.clear();
        }
        return said;
    }

    public boolean shines(RuneAnchorBlockEntity anchor) {
        return !said(anchor).isEmpty() && RitualSwitch.REBOUND.on() && poorUntil == 0L;
    }

    /** @return true when what is paid has changed */
    public boolean tick(ServerLevel level, RuneAnchorBlockEntity anchor) {
        Rebound walls = said(anchor);
        if (walls.isEmpty() || !RitualSwitch.REBOUND.on()) {
            trips.clear();
            return false;
        }
        long now = level.getGameTime();
        if (poorUntil != 0L && now >= poorUntil) {
            poorUntil = 0L;
        }
        int before = left;
        BlockPos pos = anchor.getBlockPos();
        double wide = ChalkDrawing.REACH + 1.0D;
        AABB area = new AABB(pos.getX() + 0.5D - wide, pos.getY() - LOW, pos.getZ() + 0.5D - wide, pos.getX() + 0.5D + wide, pos.getY() + HIGH, pos.getZ() + 0.5D + wide);
        List<ItemEntity> things = level.getEntitiesOfClass(ItemEntity.class, area, thing -> !thing.isRemoved() && !thing.isPassenger());
        for (ItemEntity thing : things.size() > MOST ? things.subList(0, MOST) : things) {
            lead(level, pos, walls, thing, now);
        }
        trips.values().removeIf(trip -> trip.seen != now);
        return left != before;
    }

    private void lead(ServerLevel level, BlockPos pos, Rebound walls, ItemEntity thing, long now) {
        Trip trip = trips.get(thing.getUUID());
        if (trip != null && (thing.horizontalCollision || level.getBlockState(BlockPos.containing(thing.getX(), thing.getY() - 0.2D, thing.getZ())).getBlock() instanceof HopperBlock)) {
            // Something stands in the way, or takes it from the floor.
            trips.remove(thing.getUUID());
            move(thing, 0.0D, 0.0D);
            return;
        }
        Vec3 speed = thing.getDeltaMovement();
        double x = trip != null ? trip.x : speed.x;
        double z = trip != null ? trip.z : speed.z;
        double fast = Math.hypot(x, z);
        if (fast < STILL) {
            return;
        }
        Spot from = new Spot(thing.getX() - pos.getX() - 0.5D, thing.getZ() - pos.getZ() - 0.5D);
        Spot to = new Spot(from.x() + x, from.z() + z);
        Rebound.Hit hit = walls.next(from, to, trip != null ? trip.met : 0L).orElse(null);
        Vec3 there = hit == null ? null : new Vec3(pos.getX() + 0.5D + hit.spot().x(), thing.getY(), pos.getZ() + 0.5D + hit.spot().z());
        if (hit != null && level.noCollision(thing, thing.getBoundingBox().move(there.subtract(thing.position()))) && pays(level, pos, now)) {
            double leaves = hit.leaves(Spot.CENTER.angleTo(new Spot(x, z)));
            Spot way = Spot.CENTER.at(fast, leaves);
            thing.setPos(there);
            trip = new Trip(way.x(), way.z(), (trip != null ? trip.met : 0L) | 1L << hit.wall(), now);
            level.sendParticles(ParticleTypes.END_ROD, there.x, pos.getY() + 0.15D, there.z, 2, 0.05D, 0.05D, 0.05D, 0.01D);
            level.playSound(null, there.x, there.y, there.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.3F, 1.4F);
        }
        if (trip != null) {
            trips.put(thing.getUUID(), new Trip(trip.x, trip.z, trip.met, now));
            move(thing, trip.x, trip.z);
        }
    }

    /** What falls goes on falling. */
    private static void move(ItemEntity thing, double x, double z) {
        thing.setDeltaMovement(x, thing.getDeltaMovement().y, z);
        thing.hasImpulse = true;
    }

    /** One price is for many times. Without it things go over the stroke as over any other. */
    private boolean pays(ServerLevel level, BlockPos pos, long now) {
        if (left <= 0) {
            if (poorUntil != 0L) {
                return false;
            }
            if (!CirclePayment.rebound(level, pos, price()).success()) {
                poorUntil = now + ASKS_AGAIN;
                return false;
            }
            left = Prices.REBOUND_TIMES.count();
        }
        left--;
        return true;
    }

    private static CirclePrice price() {
        return new CirclePrice(Prices.REBOUND_POINTS.count(), Map.of(), Map.of(), Map.of());
    }

    public List<Component> describe(ServerLevel level, RuneAnchorBlockEntity anchor) {
        int walls = said(anchor).walls().size();
        if (walls == 0) {
            return List.of();
        }
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(KEY + (walls == 1 ? "says" : "says_many"), walls));
        lines.add(Component.translatable(KEY + "price", CirclePayment.amethyst(price()), price().points(), Prices.REBOUND_TIMES.count()));
        lines.add(left > 0 ? Component.translatable(KEY + "left", left)
                : Component.translatable(KEY + (CirclePayment.refusal(level, anchor.getBlockPos(), price()).isPresent() ? "waits" : "ready")));
        return lines;
    }

    public int left() {
        return left;
    }

    public void load(int saved) {
        left = Math.max(0, saved);
    }
}
