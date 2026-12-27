package com.mathmod.tables;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TradeListTest {
    private static final String CHALK = "{'level':1,'asks':{'item':'minecraft:emerald'},'gives':[{'item':'mathmod:chalk','count':2}],'max_uses':12,'villager_xp':1}";

    /** The code of 5ce12d8 had these, in this order. */
    @Test
    void withoutAPackTheTradesAreWhatTheyWere() {
        TradeList.Goods emerald = goods("minecraft:emerald", 1);
        List<TradeList.Goods> witnesses = Stream.of("energy", "inertia", "space", "duration", "information", "precision", "stability", "vitality")
                .map(quantity -> goods("mathmod:" + quantity + "_witness", 4)).toList();
        assertEquals(List.of(
                new TradeList.Exchange(1, goods("minecraft:paper", 24), List.of(emerald), 16, 2, 0.05D, true),
                new TradeList.Exchange(1, emerald, List.of(goods("mathmod:chalk", 2)), 12, 1, 0.05D, false),
                new TradeList.Exchange(2, goods("minecraft:amethyst_shard", 10), List.of(emerald), 12, 10, 0.05D, false),
                new TradeList.Exchange(3, emerald, witnesses, 12, 10, 0.05D, false),
                new TradeList.Exchange(4, goods("minecraft:emerald", 2), Stream.of("vital_salt", "mercurial_draught", "umbral_powder").map(id -> goods("mathmod:" + id, 1)).toList(), 12, 15, 0.05D, false),
                new TradeList.Exchange(5, goods("minecraft:emerald", 14), List.of(goods("mathmod:noctilucent_lens", 1)), 3, 30, 0.05D, false)), TradeList.now().exchanges());
    }

    private static TradeList.Goods goods(String item, int count) {
        return new TradeList.Goods(item, count);
    }

    @Test
    void aListMayBeEmptyAndSlipsAreNamed() {
        assertEquals(List.of(), read("").exchanges());
        assertEquals("trades is missing", refused("{'schema_version':1}"));
        assertEquals("trades[1].level must be between 1 and 5, got 6", refused(CHALK + "," + CHALK.replace("'level':1", "'level':6")));
        assertEquals("trades[0].max_uses is missing", refused(CHALK.replace("'max_uses':12,", "")));
        assertEquals("trades[0].gives[0].count must be between 1 and 64, got 65", refused(CHALK.replace("'count':2", "'count':65")));
        assertEquals("trades[0].gives must be a list with 1 to 32 entries", refused(CHALK.replace("[{'item':'mathmod:chalk','count':2}]", "[]")));
        assertEquals("unknown field trades[0].price", refused(CHALK.replace("'level':1", "'level':1,'price':3")));
        assertEquals("trades must be a list with 0 to 64 entries", refused(String.join(",", java.util.Collections.nCopies(65, CHALK))));
    }

    private static TradeList read(String trades) {
        return TradeList.parse(JsonParser.parseString(trades.startsWith("{'schema") ? trades : "{'schema_version':1,'trades':[" + trades + "]}"));
    }

    private static String refused(String trades) {
        return assertThrows(IllegalArgumentException.class, () -> read(trades)).getMessage();
    }
}
