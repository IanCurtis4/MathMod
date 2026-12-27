package com.mathmod.tables;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The common exchanges of the Mathemagician, by level. Manuscripts, maps and Ciphers have files of their own. Villagers write
 * down what they offer when they reach a level, so a change only counts for levels that somebody reaches after it.
 */
public record TradeList(List<Exchange> exchanges) {
    static final String FILE = "mathemagician_trades";
    /** All of them together. The game picks two for each level. */
    public static final int MOST = 64;
    private static final int MOST_RESULTS = 32;
    private static final int LEVELS = 5;
    private static final int STACK = 64;
    private static final int MOST_USES = 1000;
    private static final int MOST_XP = 1000;
    private static final double USUAL_MULTIPLIER = 0.05D;
    private static final TradeList OWN = shipped();
    private static volatile TradeList now = OWN;

    public TradeList {
        exchanges = List.copyOf(exchanges);
    }

    /** Some of one item, by its id. */
    public record Goods(String item, int count) {
    }

    /**
     * @param gives         one of these, which each villager settles on
     * @param maxUses       until the villager has to restock
     * @param multiplier    how much the price follows demand and reputation, as the game counts it
     * @param withoutTrades true for what stays when the server turned the trades of the mod off
     */
    public record Exchange(int level, Goods asks, List<Goods> gives, int maxUses, int villagerXp, double multiplier, boolean withoutTrades) {
        public Exchange {
            gives = List.copyOf(gives);
        }
    }

    public static TradeList now() {
        return now;
    }

    static void publish(TradeList next) {
        now = next;
    }

    /** Back to what the mod ships. */
    static void reset() {
        now = OWN;
    }

    /** Strict reader: whatever is wrong refuses the whole file, and is named. Whether the items exist is asked elsewhere. */
    public static TradeList parse(JsonElement element) {
        Fields file = Fields.file(element, Set.of("schema_version", "trades"));
        JsonArray trades = list(file, "trades", 0, MOST);
        List<Exchange> exchanges = new ArrayList<>();
        for (int i = 0; i < trades.size(); i++) {
            exchanges.add(exchange(trades.get(i), "trades[" + i + "]"));
        }
        return new TradeList(exchanges);
    }

    private static Exchange exchange(JsonElement element, String at) {
        Fields trade = Fields.of(element, at + ".", at, Set.of("level", "asks", "gives", "max_uses", "villager_xp", "price_multiplier", "without_trades"));
        JsonArray gives = list(trade, "gives", 1, MOST_RESULTS);
        List<Goods> goods = new ArrayList<>();
        for (int i = 0; i < gives.size(); i++) {
            goods.add(goods(gives.get(i), at + ".gives[" + i + "]"));
        }
        Double multiplier = trade.number("price_multiplier", 0.0D, 1.0D);
        return new Exchange(needed(trade.whole("level", 1, LEVELS), at + ".level"), goods(needed(trade.json().get("asks"), at + ".asks"), at + ".asks"), goods,
                needed(trade.whole("max_uses", 1, MOST_USES), at + ".max_uses"), needed(trade.whole("villager_xp", 0, MOST_XP), at + ".villager_xp"),
                multiplier == null ? USUAL_MULTIPLIER : multiplier, Boolean.TRUE.equals(trade.yesOrNo("without_trades")));
    }

    private static Goods goods(JsonElement element, String at) {
        Fields goods = Fields.of(element, at + ".", at, Set.of("item", "count"));
        Integer count = goods.whole("count", 1, STACK);
        return new Goods(needed(goods.text("item"), at + ".item"), count == null ? 1 : count);
    }

    private static JsonArray list(Fields fields, String field, int least, int most) {
        String name = fields.at() + field;
        JsonElement value = needed(fields.json().get(field), name);
        if (!value.isJsonArray() || value.getAsJsonArray().size() < least || value.getAsJsonArray().size() > most) {
            throw new IllegalArgumentException(name + " must be a list with " + least + " to " + most + " entries");
        }
        return value.getAsJsonArray();
    }

    private static <T> T needed(T value, String name) {
        if (value == null) {
            throw new IllegalArgumentException(name + " is missing");
        }
        return value;
    }

    private static TradeList shipped() {
        String path = "/data/mathmod/mathmod/" + FILE + ".json";
        try (InputStream file = TradeList.class.getResourceAsStream(path)) {
            if (file == null) {
                throw new IllegalStateException("The jar has no " + path);
            }
            return parse(JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8)));
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read " + path, exception);
        }
    }
}
