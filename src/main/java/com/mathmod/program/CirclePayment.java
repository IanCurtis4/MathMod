package com.mathmod.program;

import com.mathmod.figure.AnchorCircle;
import java.util.function.UnaryOperator;
import com.mathmod.drawing.Luck;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RemainderSettings;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.WitnessPedestals;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.CircleReading;
import com.mathmod.errand.Sparks;
import com.mathmod.kubejs.RuneMaterialDefinition;
import com.mathmod.runes.MathModRuneBootstrap;
import com.mathmod.tables.Prices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * Pays for a chalk circle with what lies around its Anchor or was put in it: amethyst, or else Remainder from a Cistern. A
 * figure in dyed chalk takes materials of its quantity first, and one in the chalk of Energy takes energy itself after them. The materials of the runes lie there too. A catalyst may
 * also stand on a Witness Pedestal, and stays.
 */
public final class CirclePayment {
    private static final String KEY = "block.mathmod.rune_anchor.circle.";

    private CirclePayment() {
    }

    /** @param circle one that was {@linkplain CircleReading#found() found} */
    public static CirclePrice price(CircleReading circle) {
        MathModRuneBootstrap.bootstrap();
        return CirclePrice.of(circle, MathModRuneBootstrap.registry(), RemainderSettings.current().amethystPrice());
    }

    /**
     * The color that could pay for more of a magic.
     *
     * @param asked the points of its quantity that are not in that color yet
     * @param near those that lie around the Anchor now
     */
    public record Missing(ChalkColor color, int asked, int near) {
    }

    /** What the matter nearby pays the most of, or else what the magic asks the most of. Empty when nothing here has a price, or all of it has its color. */
    public static Optional<Missing> missing(ServerLevel level, RuneAnchorBlockEntity anchor) {
        if (!anchor.circle().found() || anchor.hasProgram() || anchor.hasCipher() || anchor.great().isPresent()) {
            return Optional.empty();
        }
        CirclePrice price = anchor.price(level);
        BlockPos pos = anchor.getBlockPos();
        List<CirclePrice.Pile> piles = Offering.near(level, pos).piles(AnchorPresetConfig.sacrificeSelector());
        piles.add(new CirclePrice.Pile(Sparks.near(level, pos).points(), Map.of(ChalkColor.ENERGY.id(), 1)));
        return ChalkColor.DYED.stream().map(color -> {
            int asked = price.quantities().getOrDefault(color.id(), 0) - price.dyed().getOrDefault(color.id(), 0);
            return new Missing(color, asked, asked <= 0 ? 0 : asked - new CirclePrice(asked, Map.of(), Map.of(color.id(), asked), Map.of()).share(piles, 1).left());
        }).filter(missing -> missing.asked > 0).max(Comparator.comparingInt(Missing::near).thenComparingInt(Missing::asked));
    }

    /** What it costs to act on each of these creatures, once each. @param circles what each one gets */
    static CirclePrice onEach(List<CircleReading> circles) {
        MathModRuneBootstrap.bootstrap();
        return circles.stream().map(circle -> CirclePrice.onEach(circle, MathModRuneBootstrap.registry(), RemainderSettings.current().amethystPrice()))
                .reduce((one, other) -> one.plus(other, CirclePayment::spent)).orElseThrow();
    }

    /**
     * What a circle of one figure costs that asks for more than it says, as for each block or each hour. All of that is paid as
     * often as it acts.
     *
     * @param all from the price of the circle to that of all that it does
     */
    public static CirclePrice price(CircleReading circle, UnaryOperator<CirclePrice> all) {
        CirclePrice sure = all.apply(price(circle.with(Luck.NONE)));
        return circle.luck().sure() ? sure : sure.part(circle.luck().odds(0, circle.phrases().size()).value());
    }

    /** What is taken once lots are drawn. The things that a rune spends are for what acts. @param acts {@code null} for nothing */
    static CirclePrice drawn(CirclePrice price, @Nullable CircleReading acts) {
        return acts == null ? again(price) : price.withMaterials(price(acts));
    }

    /** Lots are drawn on the server, at the moment in which it would act, and after it was paid. */
    public static Optional<CircleReading> draw(ServerLevel level, CircleReading circle) {
        return circle.drawn(level.random.nextDouble());
    }

    /** It was paid, and nothing came out. */
    public static ProgramExecutionResult missed(CircleReading circle, ProgramExecutionResult payment) {
        return paid("missed", AnchorCircle.chance(circle), payment.messageKey().contains(".circle.") ? ProgramMessageComponents.executionResult(payment) : Component.empty());
    }

    /** What some circles cost that act at once. */
    static CirclePrice together(List<CircleReading> circles) {
        return circles.stream().map(CirclePayment::price).reduce((one, other) -> one.plus(other, CirclePayment::spent)).orElseThrow();
    }

    /** Pays for all of them, or for none. */
    static ProgramExecutionResult each(ServerLevel level, BlockPos anchor, CirclePrice price) {
        return take(level, anchor, price, "each");
    }

    /** The amethyst that pays it, when there is no Cistern. */
    public static int amethyst(CirclePrice price) {
        return price.amethyst(RemainderSettings.current().amethystPrice());
    }

    /** The items of the game and of this mod that pay for a quantity, and the points of one unit, the best first. */
    public static Map<String, Integer> materials(String quantity) {
        Map<String, Integer> worth = new LinkedHashMap<>();
        ProgramResources.materials().stream()
                .filter(material -> material.consumed() && material.attributeAmount(quantity) > 0 && ProgramResources.isNativeMaterial(material))
                .filter(material -> !material.itemOrTag().equals(CirclePrice.AMETHYST))
                .sorted(Comparator.comparingInt(material -> -material.attributeAmount(quantity)))
                .forEach(material -> worth.put(material.itemOrTag(), material.attributeAmount(quantity)));
        return worth;
    }

    /**
     * Pays for another period of an altar that is already lit. What its runes spend was given when it was lit, but its
     * catalysts must still be there.
     */
    public static ProgramExecutionResult renew(ServerLevel level, BlockPos anchor, CirclePrice price) {
        return take(level, anchor, again(price), "lit");
    }

    /** Pays from a Cistern near a place, with exactly what it costs. */
    public static boolean fromCistern(ServerLevel level, BlockPos place, CirclePrice price) {
        return RemainderCisternBlockEntity.nearest(level, place, null, cistern -> cistern.amount() >= price.points()).filter(cistern -> cistern.take(price.points())).isPresent();
    }

    /** Pays for a corner that is marked for the first time. */
    public static ProgramExecutionResult mark(ServerLevel level, BlockPos anchor, CirclePrice price) {
        return take(level, anchor, price, "marked");
    }

    /** Pays for one trip from a marked corner. What the runes of its line spend was given when it was marked. */
    public static ProgramExecutionResult travel(ServerLevel level, BlockPos anchor, CirclePrice price) {
        return take(level, anchor, again(price), "traveled");
    }

    /** Pays for one trip as far as a shadow tells. */
    public static ProgramExecutionResult depart(ServerLevel level, BlockPos anchor, CirclePrice price) {
        return take(level, anchor, price, "departed");
    }

    /** Pays for a magic that leaves the place on a sheet. */
    public static ProgramExecutionResult fold(ServerLevel level, BlockPos anchor, CirclePrice price) {
        return take(level, anchor, price, "folded");
    }

    /** Pays for sealed blocks that have just gone somewhere else. */
    public static ProgramExecutionResult carry(ServerLevel level, BlockPos anchor, CirclePrice price) {
        return take(level, anchor, price, "carried");
    }

    /** Pays for blocks that have just been sealed. */
    public static ProgramExecutionResult seal(ServerLevel level, BlockPos anchor, CirclePrice price) {
        return take(level, anchor, price, "sealed");
    }

    /** Pays for one stack of the blocks that a Lathe puts up. */
    public static ProgramExecutionResult turn(ServerLevel level, BlockPos anchor, CirclePrice price) {
        return take(level, anchor, price);
    }

    /** Pays for one stack of the blocks that a long dig takes. */
    public static ProgramExecutionResult dig(ServerLevel level, BlockPos anchor, CirclePrice price) {
        return take(level, anchor, price);
    }

    /** Pays for strokes that turn what reaches them. */
    public static ProgramExecutionResult rebound(ServerLevel level, BlockPos anchor, CirclePrice price) {
        return take(level, anchor, price);
    }

    /** Why this could not be paid now. Takes nothing. */
    public static Optional<ProgramExecutionResult> refusal(ServerLevel level, BlockPos anchor, CirclePrice price) {
        return Optional.of(take(level, anchor, price, "executed", false)).filter(result -> !result.success());
    }

    /** The price of a circle that goes on with what its runes spend, because that was already given. */
    public static CirclePrice again(CirclePrice price) {
        Map<String, Integer> kept = new HashMap<>(price.materials());
        kept.keySet().removeIf(CirclePayment::spent);
        return new CirclePrice(price.points(), price.quantities(), price.dyed(), kept);
    }

    /** Pays for a circle that a choir makes stronger, which costs what the circle costs. */
    static ProgramExecutionResult sing(ServerLevel level, BlockPos anchor, CirclePrice price) {
        return take(level, anchor, price, "sung");
    }

    /** Pays for the lighting of an altar. */
    public static ProgramExecutionResult light(ServerLevel level, BlockPos anchor, CirclePrice price) {
        return take(level, anchor, price, "lit");
    }

    static ProgramExecutionResult take(ServerLevel level, BlockPos anchor, CirclePrice price) {
        return take(level, anchor, price, "executed");
    }

    /**
     * Takes all of the price, or nothing.
     *
     * @param done the messages that say what was spent
     */
    private static ProgramExecutionResult take(ServerLevel level, BlockPos anchor, CirclePrice price, String done) {
        return take(level, anchor, price, done, true);
    }

    /** @param really false to leave everything where it is */
    private static ProgramExecutionResult take(ServerLevel level, BlockPos anchor, CirclePrice price, String done, boolean really) {
        Offering offering = Offering.near(level, anchor);
        for (Map.Entry<String, Integer> material : price.materials().entrySet()) {
            boolean lies = offering.count(material.getKey()) >= material.getValue();
            if (!lies && (spent(material.getKey()) || !WitnessPedestals.hold(level, anchor, material.getKey(), material.getValue()))) {
                return ProgramExecutionResult.failure(KEY + "missing_material", ProgramMessageComponents.selectors(Map.ofEntries(material)));
            }
            if (spent(material.getKey())) {
                offering.take(material.getKey(), material.getValue());
            }
        }
        String amethyst = AnchorPresetConfig.sacrificeSelector();
        int shardPrice = RemainderSettings.current().amethystPrice();
        List<CirclePrice.Pile> piles = offering.piles(amethyst);
        Sparks sparks = price.dyed().getOrDefault(ChalkColor.ENERGY.id(), 0) > 0 ? Sparks.near(level, anchor) : null;
        if (sparks != null) {
            // The last pile. What somebody threw there on purpose goes before it.
            piles.add(new CirclePrice.Pile(sparks.points(), Map.of(ChalkColor.ENERGY.id(), 1)));
        }
        CirclePrice.Share share = price.share(piles, shardPrice);
        int shards = Math.ceilDiv(share.left(), shardPrice);
        if (offering.count(amethyst) >= shards && spend(sparks, share, really)) {
            Component dyed = spent(offering.take(share), sparks, share);
            offering.take(amethyst, shards);
            if (really) {
                offering.spend();
            }
            return dyed == null ? paid(done + "_amethyst", shards)
                    : shards == 0 ? paid(done + "_dyed", dyed)
                    : paid(done + "_dyed_amethyst", dyed, shards);
        }
        CirclePrice.Share exact = price.share(piles, 1);
        if (ItemSelectors.matches(new ItemStack(Items.AMETHYST_SHARD), amethyst) && RemainderCisternBlockEntity
                .nearest(level, anchor, null, cistern -> cistern.amount() >= exact.left())
                .filter(cistern -> spend(sparks, exact, really) && (!really || cistern.take(exact.left()))).isPresent()) {
            Component dyed = spent(offering.take(exact), sparks, exact);
            if (really) {
                offering.spend();
            }
            return dyed == null ? paid(done + "_remainder", exact.left()) : paid(done + "_dyed_remainder", dyed, exact.left());
        }
        return ProgramExecutionResult.failure(KEY + "missing_payment", shards, exact.left());
    }

    private static int points(@Nullable Sparks sparks, CirclePrice.Share share) {
        return sparks == null ? 0 : share.units()[share.units().length - 1];
    }

    private static boolean spend(@Nullable Sparks sparks, CirclePrice.Share share, boolean really) {
        return sparks == null || sparks.spend(points(sparks, share), !really);
    }

    /** What dyed figures took, in words, or {@code null} when it was nothing. */
    @Nullable
    private static Component spent(Map<String, Integer> items, @Nullable Sparks sparks, CirclePrice.Share share) {
        int points = points(sparks, share);
        if (points == 0) {
            return items.isEmpty() ? null : ProgramMessageComponents.selectors(items);
        }
        Component energy = Component.translatable(KEY + "spark", points * Prices.SPARK_POINT.count());
        return items.isEmpty() ? energy : Component.empty().append(ProgramMessageComponents.selectors(items)).append(", ").append(energy);
    }

    private static ProgramExecutionResult paid(String message, Object... arguments) {
        return new ProgramExecutionResult(true, KEY + message, List.of(arguments), Map.of(), Map.of());
    }

    private static boolean spent(String selector) {
        return ProgramResources.materialForSelector(selector).map(RuneMaterialDefinition::consumed).orElse(true);
    }

    /** One stack that can be taken from. */
    private interface Pile {
        ItemStack stack();

        void leave(int count);
    }

    private record OnFloor(ItemEntity entity) implements Pile {
        @Override
        public ItemStack stack() {
            return entity.getItem();
        }

        @Override
        public void leave(int count) {
            // A new stack, because clients are only told about one that is another object.
            entity.setItem(entity.getItem().copyWithCount(count));
            if (entity.getItem().isEmpty()) {
                entity.discard();
            }
        }
    }

    private record InAnchor(ItemStackHandler offerings, int slot) implements Pile {
        @Override
        public ItemStack stack() {
            return offerings.getStackInSlot(slot);
        }

        @Override
        public void leave(int count) {
            offerings.setStackInSlot(slot, stack().copyWithCount(count));
        }
    }

    /** The items on the floor, the nearest first, and then those in the Anchor. Nothing leaves its place before {@link #spend}. */
    private record Offering(List<Pile> items, int[] left) {
        private static Offering near(ServerLevel level, BlockPos anchor) {
            Vec3 center = Vec3.atCenterOf(anchor);
            double size = 2.0D * AnchorPresetConfig.sacrificeRadius();
            List<Pile> items = new ArrayList<>(level.getEntitiesOfClass(ItemEntity.class, AABB.ofSize(center, size, size, size), entity -> !entity.isRemoved())
                    .stream().sorted(Comparator.comparingDouble(entity -> entity.distanceToSqr(center))).map(OnFloor::new).toList());
            if (level.getBlockEntity(anchor) instanceof RuneAnchorBlockEntity entity) {
                IntStream.range(0, entity.offerings().getSlots()).mapToObj(slot -> new InAnchor(entity.offerings(), slot)).forEach(items::add);
            }
            return new Offering(items, items.stream().mapToInt(pile -> pile.stack().getCount()).toArray());
        }

        private int count(String selector) {
            return IntStream.range(0, left.length).filter(item -> ItemSelectors.matches(items.get(item).stack(), selector)).map(item -> left[item]).sum();
        }

        private void take(String selector, int units) {
            int open = units;
            for (int item = 0; item < left.length; item++) {
                if (open > 0 && ItemSelectors.matches(items.get(item).stack(), selector)) {
                    int taken = Math.min(open, left[item]);
                    left[item] -= taken;
                    open -= taken;
                }
            }
        }

        /** What each item is worth in dyed chalk. The other payment is not, because it is worth more as itself. */
        private List<CirclePrice.Pile> piles(String payment) {
            return new ArrayList<>(IntStream.range(0, left.length).mapToObj(item -> {
                ItemStack stack = items.get(item).stack();
                Map<String, Integer> worth = new HashMap<>();
                if (!ItemSelectors.matches(stack, payment)) {
                    ProgramResources.materialsMatching(stack).stream().filter(RuneMaterialDefinition::consumed)
                            .forEach(material -> material.attributes().forEach((quantity, amount) -> worth.merge(quantity, amount, Math::max)));
                }
                return new CirclePrice.Pile(left[item], worth);
            }).toList());
        }

        /** @return the items it takes, by id */
        private Map<String, Integer> take(CirclePrice.Share share) {
            Map<String, Integer> taken = new LinkedHashMap<>();
            for (int item = 0; item < left.length; item++) {
                if (share.units()[item] > 0) {
                    left[item] -= share.units()[item];
                    taken.merge(BuiltInRegistries.ITEM.getKey(items.get(item).stack().getItem()).toString(), share.units()[item], Integer::sum);
                }
            }
            return taken;
        }

        private void spend() {
            for (int item = 0; item < left.length; item++) {
                if (left[item] < items.get(item).stack().getCount()) {
                    items.get(item).leave(left[item]);
                }
            }
        }
    }
}
