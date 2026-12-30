package com.mathmod.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;

import java.util.HashMap;
import java.util.Map;

/**
 * The chalk in a case, by kind. One of each kind may be in use, and what it has drawn is known too.
 *
 * @param used blocks of line that the one in use has drawn, for those kinds that have one
 */
public record ChalkStore(Map<String, Integer> kinds, Map<String, Integer> used) {
    public static final ChalkStore EMPTY = new ChalkStore(Map.of());
    private static final Codec<Map<String, Integer>> COUNTS = Codec.unboundedMap(Codec.STRING, Codec.intRange(1, Integer.MAX_VALUE));
    /** A case from before chalk wore down has only the counts. */
    public static final Codec<ChalkStore> CODEC = Codec.withAlternative(RecordCodecBuilder.create(instance -> instance.group(
            COUNTS.fieldOf("kinds").forGetter(ChalkStore::kinds),
            COUNTS.optionalFieldOf("used", Map.of()).forGetter(ChalkStore::used)).apply(instance, ChalkStore::new)), COUNTS, ChalkStore::new);
    private static final StreamCodec<ByteBuf, Map<String, Integer>> STREAM_COUNTS = ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT);
    public static final StreamCodec<ByteBuf, ChalkStore> STREAM_CODEC = StreamCodec.composite(STREAM_COUNTS, ChalkStore::kinds, STREAM_COUNTS, ChalkStore::used, ChalkStore::new);

    public ChalkStore(Map<String, Integer> kinds) {
        this(kinds, Map.of());
    }

    public ChalkStore {
        kinds = Map.copyOf(kinds);
        used = Map.copyOf(used);
    }

    /** Pieces, with the one in use. */
    public int count(Item kind) {
        return kind instanceof ChalkItem chalk ? kinds.getOrDefault(key(chalk), 0) : 0;
    }

    public int all() {
        return kinds.values().stream().mapToInt(Integer::intValue).sum();
    }

    /** True when one of this kind is in use. */
    public boolean opened(Item kind) {
        return kind instanceof ChalkItem chalk && count(kind) > 0 && used.containsKey(key(chalk));
    }

    /** What the one in use still draws, or a whole one when there is none. */
    public int left(Item kind) {
        return Math.max(1, ChalkPurse.whole() - (opened(kind) ? used.get(key((ChalkItem) kind)) : 0));
    }

    /** Blocks of line in all of a kind. */
    public int blocks(Item kind) {
        return count(kind) == 0 ? 0 : (int) Math.min(Integer.MAX_VALUE, (count(kind) - 1L) * ChalkPurse.whole() + left(kind));
    }

    /** @param more whole ones, less than 0 to take some out */
    public ChalkStore with(ChalkItem chalk, int more) {
        Map<String, Integer> next = new HashMap<>(kinds);
        next.merge(key(chalk), more, Integer::sum);
        next.values().removeIf(count -> count <= 0);
        Map<String, Integer> open = new HashMap<>(used);
        open.keySet().retainAll(next.keySet());
        return new ChalkStore(next, open);
    }

    /** After this many blocks of line, which have to be there. */
    public ChalkStore drawn(ChalkItem chalk, int blocks) {
        return holding(chalk, blocks(chalk) - blocks);
    }

    /** With a chalk in use from outside, which goes together with the one that is in use here. */
    public ChalkStore poured(ChalkItem chalk, int left) {
        return holding(chalk, blocks(chalk) + left);
    }

    private ChalkStore holding(ChalkItem chalk, int blocks) {
        Map<String, Integer> next = new HashMap<>(kinds);
        Map<String, Integer> open = new HashMap<>(used);
        int whole = ChalkPurse.whole();
        int count = Math.ceilDiv(blocks, whole);
        next.put(key(chalk), count);
        open.put(key(chalk), count * whole - blocks);
        next.values().removeIf(pieces -> pieces <= 0);
        open.values().removeIf(drawn -> drawn <= 0);
        open.keySet().retainAll(next.keySet());
        return new ChalkStore(next, open);
    }

    private static String key(ChalkItem chalk) {
        return chalk.color().id() + (chalk.waxed() ? "_waxed" : "");
    }
}
