package com.mathmod.item;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;

import java.util.HashMap;
import java.util.Map;

/** The chalk in a case, by kind. */
public record ChalkStore(Map<String, Integer> kinds) {
    public static final ChalkStore EMPTY = new ChalkStore(Map.of());
    public static final Codec<ChalkStore> CODEC = Codec.unboundedMap(Codec.STRING, Codec.intRange(1, Integer.MAX_VALUE)).xmap(ChalkStore::new, ChalkStore::kinds);
    public static final StreamCodec<ByteBuf, ChalkStore> STREAM_CODEC = ByteBufCodecs.<ByteBuf, String, Integer, Map<String, Integer>>map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT)
            .map(ChalkStore::new, ChalkStore::kinds);

    public ChalkStore {
        kinds = Map.copyOf(kinds);
    }

    public int count(Item kind) {
        return kind instanceof ChalkItem chalk ? kinds.getOrDefault(key(chalk), 0) : 0;
    }

    public int all() {
        return kinds.values().stream().mapToInt(Integer::intValue).sum();
    }

    /** @param more less than 0 to take some out */
    public ChalkStore with(ChalkItem chalk, int more) {
        Map<String, Integer> next = new HashMap<>(kinds);
        next.merge(key(chalk), more, Integer::sum);
        next.values().removeIf(count -> count <= 0);
        return new ChalkStore(next);
    }

    private static String key(ChalkItem chalk) {
        return chalk.color().id() + (chalk.waxed() ? "_waxed" : "");
    }
}
