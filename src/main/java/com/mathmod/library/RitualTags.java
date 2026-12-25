package com.mathmod.library;

import com.mathmod.drawing.ChalkColor;
import com.mathmod.registry.ModAttachments;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The tags that a player made for the rituals around. Nobody else ever hears of them.
 *
 * @param colors the chalk of each tag that is on some ritual, in the order in which they were made
 * @param places the tags of each ritual
 */
public record RitualTags(Map<String, ChalkColor> colors, Map<GlobalPos, Set<String>> places) {
    public static final RitualTags NONE = new RitualTags(Map.of(), Map.of());
    public static final int MOST_LETTERS = 18;
    /** On one ritual. */
    public static final int MOST_TAGS = 8;
    static final int MOST_PLACES = 256;

    private record Color(String name, ChalkColor color) {
        private static final Codec<Color> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("name").forGetter(Color::name),
                Codec.STRING.xmap(id -> ChalkColor.fromId(id).orElse(ChalkColor.WHITE), ChalkColor::id).fieldOf("color").forGetter(Color::color)
        ).apply(instance, Color::new));
    }

    private record Place(GlobalPos pos, List<String> tags) {
        private static final Codec<Place> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                GlobalPos.CODEC.fieldOf("pos").forGetter(Place::pos),
                Codec.STRING.listOf().fieldOf("tags").forGetter(Place::tags)
        ).apply(instance, Place::new));
    }

    public static final Codec<RitualTags> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Color.CODEC.listOf().fieldOf("colors").forGetter(tags -> tags.colors.entrySet().stream().map(entry -> new Color(entry.getKey(), entry.getValue())).toList()),
            Place.CODEC.listOf().fieldOf("places").forGetter(tags -> tags.places.entrySet().stream().map(entry -> new Place(entry.getKey(), List.copyOf(entry.getValue()))).toList())
    ).apply(instance, RitualTags::read));

    private static RitualTags read(List<Color> colors, List<Place> places) {
        Map<String, ChalkColor> byName = new LinkedHashMap<>();
        colors.forEach(color -> byName.put(color.name, color.color));
        Map<GlobalPos, Set<String>> byPlace = new LinkedHashMap<>();
        places.forEach(place -> byPlace.put(place.pos, new LinkedHashSet<>(place.tags)));
        return new RitualTags(byName, byPlace);
    }

    public static RitualTags of(Player player) {
        return player.getData(ModAttachments.RITUAL_TAGS);
    }

    public Set<String> at(GlobalPos pos) {
        return places.getOrDefault(pos, Set.of());
    }

    /** The name as it is kept, or nothing for one that says nothing. */
    public static String clean(String name) {
        String cleaned = StringUtil.filterText(name).strip().replaceAll("\\s+", " ");
        return cleaned.length() > MOST_LETTERS ? cleaned.substring(0, MOST_LETTERS).strip() : cleaned;
    }

    /** With a tag on a ritual, or the same when there is no room. A tag that exists takes the new color everywhere. */
    RitualTags with(GlobalPos pos, String name, ChalkColor color) {
        Set<String> there = new LinkedHashSet<>(at(pos));
        if (name.isEmpty() || !there.contains(name) && there.size() >= MOST_TAGS || there.isEmpty() && places.size() >= MOST_PLACES) {
            return this;
        }
        there.add(name);
        Map<String, ChalkColor> nextColors = new LinkedHashMap<>(colors);
        nextColors.put(name, color);
        Map<GlobalPos, Set<String>> nextPlaces = new LinkedHashMap<>(places);
        nextPlaces.put(pos, there);
        return new RitualTags(nextColors, nextPlaces);
    }

    RitualTags without(GlobalPos pos, String name) {
        Set<String> there = new LinkedHashSet<>(at(pos));
        there.remove(name);
        Map<GlobalPos, Set<String>> next = new LinkedHashMap<>(places);
        if (there.isEmpty()) {
            next.remove(pos);
        } else {
            next.put(pos, there);
        }
        return kept(next);
    }

    private RitualTags without(List<GlobalPos> gone) {
        Map<GlobalPos, Set<String>> next = new LinkedHashMap<>(places);
        gone.forEach(next::remove);
        return kept(next);
    }

    /** A tag that no ritual has any more is gone. */
    private RitualTags kept(Map<GlobalPos, Set<String>> next) {
        Map<String, ChalkColor> left = new LinkedHashMap<>(colors);
        left.keySet().removeIf(name -> next.values().stream().noneMatch(tags -> tags.contains(name)));
        return new RitualTags(left, next);
    }

    /** Puts a tag on a ritual of the list, or takes it off. */
    public static void change(ServerPlayer player, BlockPos pos, String written, ChalkColor color, boolean on) {
        GlobalPos place = GlobalPos.of(player.level().dimension(), pos);
        String name = clean(written);
        if (on && !RitualLibrary.lists(player, pos)) {
            return;
        }
        RitualTags before = of(player);
        set(player, before, on ? before.with(place, name, color) : before.without(place, name));
    }

    /** Forgets the rituals that are not there any more. Those that are not loaded stay. */
    public static void forgetLost(ServerPlayer player) {
        RitualTags before = of(player);
        List<GlobalPos> gone = new ArrayList<>(before.places.keySet());
        gone.removeIf(pos -> !pos.dimension().equals(player.level().dimension()) || !player.level().isLoaded(pos.pos())
                || RitualLibrary.written(player.level().getBlockEntity(pos.pos())));
        if (!gone.isEmpty()) {
            set(player, before, before.without(gone));
        }
    }

    private static void set(ServerPlayer player, RitualTags before, RitualTags next) {
        if (!next.equals(before)) {
            player.setData(ModAttachments.RITUAL_TAGS, next);
        }
    }
}
