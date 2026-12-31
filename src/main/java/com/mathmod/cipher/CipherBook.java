package com.mathmod.cipher;

import com.mathmod.drawing.PlaceGlyph;
import java.util.stream.IntStream;
import com.mojang.serialization.Codec;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** The Ciphers that a player knows, in the order in which they were learned. They stay after death. */
public record CipherBook(List<KeptCipher> kept) {
    public static final CipherBook NONE = new CipherBook(List.of());
    public static final Codec<CipherBook> CODEC = KeptCipher.CODEC.listOf().xmap(CipherBook::new, CipherBook::kept);

    /** What keeps a Cipher from being written down. */
    public enum Refusal {
        NO_NAME,
        /** Another one has this name. */
        TAKEN,
        /** The player knows as many as one can. */
        FULL,
        TOO_FEW,
        /** Another one looks almost the same. */
        TOO_ALIKE,
        /** Chalk already reads this as a figure. */
        FIGURE;

        public String translationKey() {
            return "cipher.mathmod.refusal." + name().toLowerCase(Locale.ROOT);
        }
    }

    /** @param other the Cipher that is in the way, or nothing */
    public record Problem(Refusal refusal, String other) {
    }

    public CipherBook {
        kept = List.copyOf(kept);
    }

    /** Those that this version can read. */
    public List<Cipher> ciphers() {
        return kept.stream().flatMap(one -> one.cipher().stream()).toList();
    }

    /** How many a later version wrote. */
    public int unread() {
        return kept.size() - ciphers().size();
    }

    public Optional<Cipher> byId(String id) {
        return ciphers().stream().filter(cipher -> cipher.id().equals(id)).findFirst();
    }

    /** A Cipher, and how many quarters of a turn it has on a floor. */
    public record Meant(Cipher cipher, int turn) {
        /** The pixels as they are on the floor. */
        public CipherPixels pixels() {
            return cipher.drawn().orElse(CipherPixels.EMPTY).turned(turn);
        }
    }

    /**
     * The one that a floor means: the same pixels, or else the nearest that no other one can be mistaken for. One that looks to the
     * north comes first, so a symbol that a turn does not change always looks there.
     */
    public Optional<Meant> meant(CipherPixels floor, int leastDifference) {
        List<Cipher> drawn = ciphers().stream().filter(cipher -> cipher.drawn().isPresent()).toList();
        return IntStream.range(0, 4).boxed().flatMap(turn -> drawn.stream().map(cipher -> new Meant(cipher, turn)))
                .filter(meant -> meant.pixels().difference(floor) < leastDifference)
                .min(Comparator.comparingInt(meant -> meant.pixels().difference(floor)));
    }

    /** @param own the id of the one that is changed, or nothing for a new one */
    public Optional<Problem> problem(String own, String name, Optional<CipherPixels> pixels, CipherLimits limits) {
        List<Cipher> others = ciphers().stream().filter(cipher -> !cipher.id().equals(own)).toList();
        if (own.isEmpty() && kept.size() >= limits.most()) {
            return Optional.of(new Problem(Refusal.FULL, Integer.toString(limits.most())));
        }
        if (pixels.isPresent()) {
            CipherPixels drawn = pixels.get();
            if (drawn.count() < limits.fewestPixels()) {
                return Optional.of(new Problem(Refusal.TOO_FEW, Integer.toString(limits.fewestPixels())));
            }
            Optional<Cipher> alike = others.stream().filter(cipher -> cipher.drawn().filter(other -> other.difference(drawn) < limits.leastDifference()).isPresent()).findFirst();
            if (alike.isPresent()) {
                return Optional.of(new Problem(Refusal.TOO_ALIKE, alike.get().name()));
            }
            if (drawn.readsAsFigure()) {
                return Optional.of(new Problem(Refusal.FIGURE, ""));
            }
        }
        if (name.isEmpty()) {
            return Optional.of(new Problem(Refusal.NO_NAME, ""));
        }
        return others.stream().filter(cipher -> PlaceGlyph.same(cipher.name(), name)).findFirst().map(cipher -> new Problem(Refusal.TAKEN, cipher.name()));
    }

    /** What keeps the copy of somebody else out. How it looks was judged when it was made. */
    public Optional<Problem> clash(Cipher cipher, CipherLimits limits) {
        if (kept.size() >= limits.most()) {
            return Optional.of(new Problem(Refusal.FULL, Integer.toString(limits.most())));
        }
        for (Cipher own : ciphers()) {
            if (cipher.drawn().isPresent() && own.drawn().filter(drawn -> drawn.difference(cipher.drawn().get()) < limits.leastDifference()).isPresent()) {
                return Optional.of(new Problem(Refusal.TOO_ALIKE, own.name()));
            }
            if (PlaceGlyph.same(own.name(), cipher.name())) {
                return Optional.of(new Problem(Refusal.TAKEN, own.name()));
            }
        }
        return Optional.empty();
    }

    /** With one more, or with one in the place of the one that has its id. */
    public CipherBook with(Cipher cipher) {
        List<KeptCipher> next = new ArrayList<>(kept);
        KeptCipher written = KeptCipher.of(cipher);
        for (int i = 0; i < next.size(); i++) {
            if (is(next.get(i), cipher.id())) {
                next.set(i, written);
                return new CipherBook(next);
            }
        }
        next.add(written);
        return new CipherBook(next);
    }

    public CipherBook without(String id) {
        return new CipherBook(kept.stream().filter(one -> !is(one, id)).toList());
    }

    private static boolean is(KeptCipher one, String id) {
        return one.cipher().filter(cipher -> cipher.id().equals(id)).isPresent();
    }

    /** True for whoever is told what a Cipher does: its owner, or one who learned a copy, or knows the same by the same symbol. */
    public boolean knows(Cipher cipher) {
        return byId(cipher.id()).isPresent() || ciphers().stream().anyMatch(own -> own.drawn().equals(cipher.drawn()) && own.function().equals(cipher.function()));
    }

    /** True for this very copy, or for one that has it inside. Whoever learns a Cipher has the copies inside of it. */
    public boolean holds(Cipher cipher) {
        String text = CipherText.of(cipher);
        return ciphers().stream().anyMatch(own -> holds(own, text));
    }

    private static boolean holds(Cipher whole, String text) {
        return CipherText.of(whole).equals(text) || CipherText.inside(whole.function()).anyMatch(inside -> holds(inside, text));
    }
}
