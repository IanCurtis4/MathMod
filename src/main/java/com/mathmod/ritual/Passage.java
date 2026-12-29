package com.mathmod.ritual;

import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieceBlockEntity;
import com.mathmod.block.SolidPieces;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.figure.ChalkTrigger;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.solid.Doorway;
import com.mathmod.solid.Node;
import com.mathmod.tables.Prices;
import com.mathmod.tables.RitualSwitch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;

/**
 * One side of a doorway: a {@link Doorway} that is open. What touches its inside goes on straight across from there, out of the
 * other piece with the same address.
 */
public final class Passage {
    public static final String KEY = "ritual.mathmod.doorway.";
    private static final String ADDRESS_TAG = "address";
    private static final String LEFT_TAG = "left";
    /** Blocks that somebody may be moved, up or on, so that no wall is in the way. */
    private static final int ROOM = 3;
    private static final int SPARKS = 24;

    /** {@code null} while it is closed. */
    @Nullable
    private String address;
    /** Passages that are paid for. */
    private int left;

    // Not saved.
    /** Those who came out here and have not left it since. Whoever is there when it opens is one of them. */
    private final Set<UUID> arrived = new HashSet<>();
    /** Those who could not go, and were told so. */
    private final Set<UUID> refused = new HashSet<>();
    /** False until it knows who stood in it. */
    private boolean looked;
    /** What the counting nodes say, looked at once in a second. */
    private boolean lets = true;

    public boolean open() {
        return address != null;
    }

    public boolean shines() {
        return open() && RitualSwitch.DOORWAY.on();
    }

    /** What this piece is called now. Empty when it is no doorway, or when a part of it cannot be seen. */
    private static Optional<String> address(ServerLevel level, RuneAnchorBlockEntity anchor) {
        return anchor.doorway().map(door -> door.address(node -> level.getBlockEntity(SolidPieces.place(anchor.getBlockPos(), node)) instanceof SolidPieceBlockEntity piece
                ? BuiltInRegistries.BLOCK.getKey(piece.block().getBlock()).toString() : ""));
    }

    boolean isOpenAs(ServerLevel level, RuneAnchorBlockEntity anchor, String asked) {
        return asked.equals(address) && address(level, anchor).filter(asked::equals).isPresent();
    }

    private static GlobalPos place(ServerLevel level, BlockPos pos) {
        return GlobalPos.of(level.dimension(), pos.immutable());
    }

    /** Opens it, or closes it. */
    public ProgramExecutionResult touch(ServerLevel level, RuneAnchorBlockEntity anchor, @Nullable ServerPlayer toucher) {
        BlockPos pos = anchor.getBlockPos();
        if (open()) {
            forget(level, pos);
            level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.8F, 1.2F);
            return ProgramExecutionResult.success(KEY + "closed");
        }
        if (toucher == null || toucher instanceof FakePlayer) {
            return ProgramExecutionResult.failure(KEY + "in_person");
        }
        Doorway door = anchor.doorway().orElse(null);
        if (door == null) {
            return ProgramExecutionResult.failure(KEY + "problem." + anchor.doorwayProblem().orElse(Doorway.Problem.NOT_THE_SAME).name().toLowerCase(java.util.Locale.ROOT));
        }
        String now = address(level, anchor).orElseThrow();
        DoorwayNet net = DoorwayNet.of(level.getServer());
        if (!net.open(level.getServer(), now, place(level, pos))) {
            return ProgramExecutionResult.failure(KEY + "taken");
        }
        int price = Prices.DOORWAY_OPENS.count();
        if (!toucher.hasInfiniteMaterials() && !pay(level, pos, price)) {
            net.close(now, place(level, pos));
            return ProgramExecutionResult.failure(KEY + "cistern_empty", price);
        }
        address = now;
        looked = false;
        lets = lets(level, pos, anchor);
        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8F, 1.4F);
        return ProgramExecutionResult.success(KEY + (net.across(now, place(level, pos)).isPresent() ? "opened" : "opened_alone"));
    }

    public static boolean pay(ServerLevel level, BlockPos pos, int remainder) {
        return payer(level, pos, remainder).filter(cistern -> cistern.take(remainder)).isPresent();
    }

    /** True when {@link #pay} would find so much now. */
    static boolean has(ServerLevel level, BlockPos pos, int remainder) {
        return payer(level, pos, remainder).isPresent();
    }

    private static Optional<RemainderCisternBlockEntity> payer(ServerLevel level, BlockPos pos, int remainder) {
        return NetworkCenters.of(level, pos).flatMap(center -> center.payer(level)).filter(cistern -> cistern.amount() >= remainder)
                .or(() -> RemainderCisternBlockEntity.nearest(level, pos, null, near -> near.amount() >= remainder));
    }

    /** Nobody comes out here any more. What is paid stays for the next time. */
    public void forget(ServerLevel level, BlockPos pos) {
        if (address != null) {
            DoorwayNet.of(level.getServer()).close(address, place(level, pos));
        }
        address = null;
        arrived.clear();
        refused.clear();
    }

    /** Once a second. @return true when something changed that has to be saved */
    public boolean beat(ServerLevel level, RuneAnchorBlockEntity anchor) {
        if (!open()) {
            return false;
        }
        BlockPos pos = anchor.getBlockPos();
        Doorway door = anchor.doorway().orElse(null);
        if (door != null && door.solid().nodes().stream().anyMatch(node -> !level.isLoaded(SolidPieces.place(pos, node)))) {
            return false;
        }
        if (!isOpenAs(level, anchor, address)) {
            forget(level, pos);
            level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.8F, 1.2F);
            return true;
        }
        boolean before = lets;
        lets = lets(level, pos, anchor);
        if (lets && !before) {
            refused.clear();
        }
        return false;
    }

    /** False while a node with a whole magic counts nothing. */
    private static boolean lets(ServerLevel level, BlockPos pos, RuneAnchorBlockEntity anchor) {
        return around(anchor).entrySet().stream().allMatch(entry -> {
            BlockPos node = SolidPieces.place(pos, entry.getKey());
            if (entry.getValue().sign() == Sign.PLUMB && NodeSense.signed(level, pos, node).isPresent()) {
                return true;
            }
            OptionalInt count = NodeSense.count(level, pos, node, entry.getValue());
            return count.isPresent() && count.getAsInt() > 0;
        });
    }

    /** The nodes that say who goes, and when. */
    private static Map<Node, Mark> around(RuneAnchorBlockEntity anchor) {
        Map<Node, Mark> marks = new java.util.HashMap<>(anchor.solid().orElseThrow().marks());
        anchor.doorway().ifPresent(door -> marks.remove(door.top()));
        return marks;
    }

    /** Only players sign, so a Roll keeps nobody else out. */
    private static boolean knows(ServerLevel level, RuneAnchorBlockEntity anchor, ServerPlayer player) {
        BlockPos pos = anchor.getBlockPos();
        List<RuneAnchorBlockEntity> rolls = around(anchor).keySet().stream().flatMap(node -> NodeSense.signed(level, pos, SolidPieces.place(pos, node)).stream()).toList();
        return rolls.isEmpty() || rolls.stream().anyMatch(roll -> roll.roll().has(player.getUUID()));
    }

    /** Each tick, because an arrow is through it in two. */
    public void tick(ServerLevel level, RuneAnchorBlockEntity anchor) {
        Doorway door = open() && RitualSwitch.DOORWAY.on() ? anchor.doorway().orElse(null) : null;
        if (door == null) {
            return;
        }
        BlockPos pos = anchor.getBlockPos();
        AABB around = null;
        for (Node node : door.solid().nodes()) {
            AABB block = new AABB(SolidPieces.place(pos, node));
            around = around == null ? block : around.minmax(block);
        }
        List<Entity> there = level.getEntities((Entity) null, around, entity -> goes(entity) && touches(door, pos, entity));
        Set<UUID> known = new HashSet<>();
        there.forEach(entity -> known.add(entity.getUUID()));
        arrived.retainAll(known);
        refused.retainAll(known);
        if (!looked) {
            looked = true;
            arrived.addAll(known);
            return;
        }
        for (Entity entity : there) {
            if (address != null && !arrived.contains(entity.getUUID()) && !refused.contains(entity.getUUID())) {
                pass(level, anchor, door, entity).ifPresent(why -> {
                    refused.add(entity.getUUID());
                    if (entity instanceof ServerPlayer player) {
                        player.displayClientMessage(why, true);
                    }
                });
            }
        }
    }

    private static boolean goes(Entity entity) {
        return !entity.isPassenger() && !entity.isSpectator() && entity.canUsePortal(true) && !entity.getType().is(Tags.EntityTypes.TELEPORTING_NOT_SUPPORTED)
                && (entity instanceof LivingEntity || entity instanceof ItemEntity || entity instanceof Projectile || entity instanceof VehicleEntity || entity instanceof ExperienceOrb);
    }

    /** True when a corner or the middle of its body is inside, now or halfway from where it was. */
    private static boolean touches(Doorway door, BlockPos pos, Entity entity) {
        Vec3 middle = pos.getCenter();
        AABB body = entity.getBoundingBox();
        Vec3 back = entity.getDeltaMovement().scale(-0.5D);
        for (AABB at : List.of(body, body.move(back))) {
            for (int i = 0; i < 8; i++) {
                if (door.holds((i & 1) == 0 ? at.minX - middle.x : at.maxX - middle.x, (i & 2) == 0 ? at.minY - middle.y : at.maxY - middle.y, (i & 4) == 0 ? at.minZ - middle.z : at.maxZ - middle.z)) {
                    return true;
                }
            }
            Vec3 center = at.getCenter().subtract(middle);
            if (door.holds(center.x, center.y, center.z)) {
                return true;
            }
        }
        return false;
    }

    /** @return why it stays here, or nothing when it is on the other side */
    private Optional<Component> pass(ServerLevel level, RuneAnchorBlockEntity anchor, Doorway door, Entity entity) {
        BlockPos pos = anchor.getBlockPos();
        // Looked at again for each one: a Roll that is gone since the last look must not let everybody in.
        if (!lets || !lets(level, pos, anchor)) {
            return Optional.of(Component.translatable(KEY + "waits"));
        }
        if (entity instanceof ServerPlayer player && !knows(level, anchor, player)) {
            return Optional.of(Component.translatable(KEY + "not_signed"));
        }
        DoorwayNet net = DoorwayNet.of(level.getServer());
        GlobalPos across = net.across(address, place(level, pos)).orElse(null);
        RuneAnchorBlockEntity other = across == null ? null : DoorwayNet.standing(level.getServer(), address, across).orElse(null);
        if (other == null) {
            if (across != null) {
                net.close(address, across);
            }
            return Optional.of(Component.translatable(KEY + "alone"));
        }
        ServerLevel there = (ServerLevel) other.getLevel();
        Vec3 to = room(there, entity, across(pos, door, other, entity.position())).orElse(null);
        if (to == null) {
            return Optional.of(Component.translatable(KEY + "blocked"));
        }
        int counts = there == level ? 1 : Prices.DOORWAY_FAR.count();
        boolean free = entity instanceof ServerPlayer player && player.hasInfiniteMaterials();
        while (!free && left < counts) {
            if (!pay(level, pos, 1)) {
                return Optional.of(Component.translatable(KEY + "unpaid"));
            }
            left += Prices.DOORWAY_PASSAGES.count();
            anchor.setChanged();
        }
        Vec3 from = entity.position();
        other.passage().arrived.add(entity.getUUID());
        Entity gone = entity.changeDimension(new DimensionTransition(there, to, entity.getDeltaMovement(), entity.getYRot(), entity.getXRot(),
                DimensionTransition.PLACE_PORTAL_TICKET.then(next -> ChalkTrigger.arrive(there, next))));
        if (gone == null) {
            other.passage().arrived.remove(entity.getUUID());
            return Optional.of(Component.translatable(KEY + "blocked"));
        }
        if (!free) {
            left -= counts;
            anchor.setChanged();
        }
        flash(level, from);
        flash(there, to);
        return Optional.empty();
    }

    /** As far from the middle on the other side, at the same height, and straight across. */
    private static Vec3 across(BlockPos pos, Doorway door, RuneAnchorBlockEntity other, Vec3 at) {
        Vec3 from = at.subtract(SolidPieces.place(pos, door.low()).getCenter());
        return SolidPieces.place(other.getBlockPos(), other.doorway().orElseThrow().low()).getCenter().add(-from.x, from.y, -from.z);
    }

    /** That place, or the nearest one above it or farther out where nothing is in the way. */
    private static Optional<Vec3> room(ServerLevel level, Entity entity, Vec3 at) {
        AABB body = entity.getBoundingBox().move(at.subtract(entity.position()));
        Vec3 on = entity.getDeltaMovement().multiply(1.0D, 0.0D, 1.0D);
        Vec3 way = on.lengthSqr() < 1.0E-4D ? Vec3.directionFromRotation(0.0F, entity.getYRot()) : on.normalize();
        for (int out = 0; out <= ROOM; out++) {
            for (int up = 0; up <= ROOM; up++) {
                Vec3 step = way.scale(out).add(0.0D, up, 0.0D);
                if (level.noCollision(body.move(step)) && (!(entity instanceof LivingEntity)
                        || BlockPos.betweenClosedStream(body.move(step)).noneMatch(pos -> level.getFluidState(pos).is(FluidTags.LAVA)))) {
                    return Optional.of(at.add(step));
                }
            }
        }
        return Optional.empty();
    }

    private static void flash(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.PORTAL, at.x, at.y + 0.5D, at.z, SPARKS, 0.25D, 0.4D, 0.25D, 0.05D);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.BLOCKS, 0.5F, 1.2F);
    }

    /** What it is, what it costs, and how it is, for a player who inspects it. */
    public List<Component> describe(ServerLevel level, RuneAnchorBlockEntity anchor) {
        List<Component> lines = new ArrayList<>();
        BlockPos pos = anchor.getBlockPos();
        Doorway door = anchor.doorway().orElse(null);
        if (door == null) {
            return anchor.doorwayProblem().<List<Component>>map(problem -> List.of(Component.translatable(KEY + "problem." + problem.name().toLowerCase(java.util.Locale.ROOT)))).orElse(lines);
        }
        Component sign = Component.translatable(door.sign().sign().translationKey());
        lines.add(Component.translatable(KEY + "what", ProgramMessageComponents.number(door.solid().nodes().size()), door.sign().dots() == 0 ? sign : Component.translatable(KEY + "dots", sign, door.sign().dots())));
        if (!open()) {
            lines.add(Component.translatable(KEY + "price", Prices.DOORWAY_OPENS.count(), Prices.DOORWAY_PASSAGES.count(), Prices.DOORWAY_FAR.count()));
            return lines;
        }
        GlobalPos across = DoorwayNet.of(level.getServer()).across(address, place(level, pos)).orElse(null);
        lines.add(across == null ? Component.translatable(KEY + "alone") : across.dimension() == level.dimension()
                ? Component.translatable(KEY + "leads", Journey.way(across.pos().getX() - pos.getX(), across.pos().getZ() - pos.getZ(), Math.round(Math.sqrt(across.pos().distSqr(pos)))))
                : Component.translatable(KEY + "leads_far", across.dimension().location().toString()));
        lines.add(Component.translatable(KEY + "left", left));
        if (!lets(level, pos, anchor)) {
            lines.add(Component.translatable(KEY + "waits"));
        }
        return lines;
    }

    public Optional<CompoundTag> save() {
        if (address == null && left == 0) {
            return Optional.empty();
        }
        CompoundTag tag = new CompoundTag();
        if (address != null) {
            tag.putString(ADDRESS_TAG, address);
        }
        tag.putInt(LEFT_TAG, left);
        return Optional.of(tag);
    }

    public void load(CompoundTag tag) {
        address = tag.contains(ADDRESS_TAG) ? tag.getString(ADDRESS_TAG) : null;
        left = tag.getInt(LEFT_TAG);
        looked = false;
    }
}
