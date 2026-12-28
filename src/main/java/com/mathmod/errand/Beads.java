package com.mathmod.errand;

import com.mathmod.program.CipherValues;
import com.mathmod.program.PropertyWork;
import com.mathmod.cipher.CipherText;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.Judgement;
import com.mathmod.drawing.Listing;
import com.mathmod.drawing.Listing.Bead;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.great.Roll;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** What a list in the world has on it: items of the network by how many there are, and living things by their health. */
public final class Beads {
    /**
     * Where living things are looked for.
     *
     * @param center of the network
     * @param rolls  the Anchors in it where people sign
     */
    public record Area(BlockPos center, double reach, List<BlockPos> rolls) {
    }

    private Beads() {
    }

    static Listing.Run run(Level level, Listing list, BlockPos from, Area area, Supplier<ItemStock> stock) {
        List<Bead> beads = list.ofItems() ? items(list.source(), stock.get()) : living((ServerLevel) level, list.source().sign(), from, area);
        // It counts in the world, and all beads of one value get the same.
        Map<Integer, Map<String, Integer>> counted = new HashMap<>();
        return list.run(beads, (what, thing) -> thing instanceof Item item && ErrandPost.matter(what).test(new ItemStack(item)),
                (copy, value) -> counted.computeIfAbsent(value, ignored -> new HashMap<>()).computeIfAbsent(copy, text -> CipherText.function(text)
                        .map(cipher -> cipher.of(value, filled -> CipherValues.of(filled, (ServerLevel) level, from))).orElse(0)), Beads::read);
    }

    private static int read(String property, Object thing) {
        return thing instanceof LivingEntity creature ? PropertyWork.read(property, creature) : 0;
    }

    /** Who comes to a Cipher that acts at the end of the line, in order, with the value that fills its gap. */
    public static List<Bead> arriving(ServerLevel level, Listing list, BlockPos from, Area area) {
        return list.arriving(living(level, list.source().sign(), from, area), (what, thing) -> false, (copy, value) -> CipherText.function(copy)
                        .map(cipher -> cipher.of(value, filled -> CipherValues.of(filled, level, from))).orElse(0), Beads::read)
                .stream().filter(bead -> bead.thing() instanceof LivingEntity).toList();
    }

    /**
     * The most plentiful first. Everything means what the network has. A group is all that belongs to it, so what ran out is
     * still on the list, with 0.
     */
    private static List<Bead> items(Mark source, ItemStock stock) {
        Map<Item, Long> counts = new HashMap<>();
        members(source).forEach(item -> counts.put(item, 0L));
        stock.kinds().object2IntEntrySet().stream().filter(kind -> source.sign() == Sign.ANYTHING || counts.containsKey(kind.getKey().getItem()))
                .forEach(kind -> counts.merge(kind.getKey().getItem(), (long) kind.getIntValue(), Long::sum));
        int stacks = Math.max(1, source.dots());
        return counts.entrySet().stream()
                .sorted(Comparator.comparingLong((Map.Entry<Item, Long> entry) -> -entry.getValue()).thenComparing(entry -> BuiltInRegistries.ITEM.getKey(entry.getKey())))
                .limit(Listing.MOST_BEADS)
                .map(entry -> new Bead(entry.getKey(), Judgement.value(entry.getValue(), (long) stacks * entry.getKey().getDefaultMaxStackSize()))).toList();
    }

    private static Stream<Item> members(Mark source) {
        if (source.sign() != Sign.MATTER) {
            return Stream.empty();
        }
        ResourceLocation id = ResourceLocation.tryParse(source.group() ? source.matter().substring(1) : source.matter());
        if (id == null) {
            return Stream.empty();
        }
        return source.group() ? BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, id)).stream().flatMap(tag -> tag.stream()).map(item -> item.value())
                : BuiltInRegistries.ITEM.getOptional(id).stream();
    }

    /** The nearest to the drawing first. Creatures are no players here: only those who signed a Roll can be on a list. */
    private static List<Bead> living(ServerLevel level, Sign who, BlockPos from, Area area) {
        Vec3 center = area.center().getCenter();
        Stream<? extends LivingEntity> all = who == Sign.ROLL ? level.players().stream().filter(player -> signed(level, player.getUUID(), area))
                : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, area.reach() * 2.0D, area.reach() * 2.0D, area.reach() * 2.0D),
                        creature -> who == Sign.FOES ? creature instanceof Monster : !(creature instanceof Player)).stream();
        return all.filter(being -> being.isAlive() && !being.isSpectator() && being.position().distanceTo(center) <= area.reach())
                .sorted(Comparator.comparingDouble(being -> being.distanceToSqr(from.getCenter())))
                .limit(Listing.MOST_BEADS)
                .map(being -> new Bead(being, Judgement.value(Math.round(being.getHealth() * 100.0D), Math.max(1L, Math.round(being.getMaxHealth() * 100.0D))))).toList();
    }

    /** Everybody whose name is on a Roll in the area, wherever they are. */
    public static Set<UUID> signers(ServerLevel level, Area area) {
        return area.rolls().stream().filter(level::isLoaded).map(level::getBlockEntity).filter(RuneAnchorBlockEntity.class::isInstance)
                .flatMap(anchor -> ((RuneAnchorBlockEntity) anchor).roll().signatures().stream()).map(Roll.Signature::id).collect(Collectors.toSet());
    }

    /** True for somebody whose name is on a Roll in the area. */
    static boolean signed(ServerLevel level, UUID person, Area area) {
        return area.rolls().stream().anyMatch(pos -> level.isLoaded(pos)
                && Optional.ofNullable(level.getBlockEntity(pos)).filter(RuneAnchorBlockEntity.class::isInstance).map(RuneAnchorBlockEntity.class::cast)
                .filter(anchor -> anchor.isRoll() && anchor.roll().has(person)).isPresent());
    }
}
