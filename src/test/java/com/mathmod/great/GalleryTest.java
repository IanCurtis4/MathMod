package com.mathmod.great;

import com.mathmod.drawing.DrawnPixels.Cell;
import com.mathmod.drawing.Shape;
import com.mathmod.great.Gallery.Place;
import com.mathmod.great.GreatProfile.Drawn;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GalleryTest {
    private static final GreatFigure FIGURE = new GreatFigure(new Shape(3, 1), new Cell(0, -12), Set.of(0, 1, 2));
    private static final GreatProfile TIP = GreatProfile.tip(true, 8).with(Drawn.SECOND);

    @Test
    void theFigureSaysHowFarAndTheArmHowDense() {
        Gallery gallery = Gallery.of(FIGURE, TIP, 0.0D);
        assertEquals(new Gallery(16.0D, 48.0D, 8.0D, 0.0D), gallery);
        assertEquals(804.0D, gallery.length(), 1.0D);
        assertEquals(4.0D, gallery.turning() / (Math.PI * 2.0D), 1.0E-9D);
        assertEquals(24.0D, gallery.away(Math.PI * 2.0D), 1.0E-9D, "one Step farther in each turn");
        assertEquals(Math.PI, Gallery.of(FIGURE, TIP.with(Drawn.FIRST), 0.0D).from(), "it starts where the arm points");
        assertEquals(24.0D, Gallery.of(FIGURE, TIP, 9.0D).start(), "a wide corner is left alone");
    }

    @Test
    void thePlacesAreOneGallery() {
        Gallery gallery = Gallery.of(FIGURE, TIP, 0.0D);
        List<Place> places = gallery.places();
        Set<Place> all = new HashSet<>(places);
        assertEquals(places.size(), all.size(), "each place once");
        assertEquals(places, gallery.places(), "and always in the same order");
        // A round tip of radius 1.5 takes about seven blocks of each block of the way.
        assertTrue(places.size() > 5_000 && places.size() < 6_500, "blocks: " + places.size());
        for (Place place : places) {
            double away = Math.hypot(place.x(), place.z());
            assertTrue(place.y() >= 0 && place.y() <= 2, "one floor, level with the Anchor");
            assertTrue(away > 14.0D && away < 50.0D, "outside of the figure: " + away);
        }
        for (double turned = 0.0D; turned < gallery.turning(); turned += 0.01D) {
            double[] at = gallery.at(turned);
            int x = (int) Math.round(at[0]);
            int z = (int) Math.round(at[1]);
            for (int y = 0; y < 3; y++) {
                assertTrue(all.contains(new Place(x, y, z)), "somebody can walk through it");
            }
        }
        assertFalse(all.contains(new Place(20, 1, 0)), "rock is left between two turns");
    }

    @Test
    void theTipIsAnArmWithARing() {
        assertEquals(15, TIP.cells(Drawn.SECOND).size());
        assertEquals(29, TIP.cells().size(), "both sides share the block over the Anchor");
        assertEquals(Drawn.SECOND, TIP.ready(TIP.cells(Drawn.SECOND)));
        assertEquals(3, TIP.top());
        assertEquals(1, TIP.cells().stream().mapToInt(GreatProfile.Cell::up).min().orElseThrow());
        assertEquals(14, TIP.chalk(Drawn.SECOND));
        assertEquals(48.0D, TIP.reach(FIGURE));
        assertTrue(GreatProfile.fits(6, GreatProfile.TIP) && GreatProfile.fits(12, GreatProfile.TIP) && !GreatProfile.fits(5, GreatProfile.TIP) && !GreatProfile.fits(13, GreatProfile.TIP));
        for (int cut = 0; cut <= TIP.cuts(); cut++) {
            double[] at = TIP.at(cut, 0.0D);
            assertEquals(0.0D, TIP.away(at[0], at[1]), 1.0E-9D, "cut " + cut);
            if (cut < TIP.cuts()) {
                double[] next = TIP.at(cut + 1, 0.0D);
                assertTrue(Math.hypot(next[0] - at[0], next[1] - at[1]) < 0.6D, "no gap after cut " + cut);
            }
        }
    }

    @Test
    void theArmEndsWhereSomebodyLooks() {
        assertEquals(Optional.of(GreatProfile.tip(true, 8)), GreatProfile.aimedTip(0.0D, 2.0D, -10.0D, -8.0D, 0.0D, 10.0D, 40.0D));
        assertEquals(Optional.of(GreatProfile.tip(true, 6)), GreatProfile.aimedTip(0.0D, 2.0D, -10.0D, 4.0D, 0.0D, 10.0D, 40.0D), "never too near");
        assertTrue(GreatProfile.aimedTip(0.0D, 2.0D, -10.0D, 20.0D, 0.0D, 10.0D, 40.0D).isEmpty());
    }
}
