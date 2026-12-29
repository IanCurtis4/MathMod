package com.mathmod.alloy;

import com.mathmod.alloy.ToolFigures.Digs;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ToolFiguresTest {
    private static Sheet sheet(double density, double strength, double brittleness, double heat, double magic) {
        return new Sheet(density, strength, brittleness, 0.05D, heat, magic, Optional.empty(), 0);
    }

    @Test
    void ironIsAboutWhatTheGameSays() {
        assertEquals(new ToolFigures(240, 5.9D, 2.0D, 6, Digs.IRON, false), ToolFigures.of(sheet(7.8D, 8.0D, 0.25D, 6.0D, 1.5D)));
    }

    @Test
    void eachQualityChangesItsOwnFigure() {
        ToolFigures obsidian = ToolFigures.of(sheet(4.5D, 16.0D, 0.15D, 12.0D, 4.0D));
        assertEquals(Digs.DIAMOND, obsidian.digs());
        assertTrue(obsidian.fireproof() && obsidian.uses() == 1088);
        assertTrue(ToolFigures.of(sheet(4.5D, 16.0D, 0.9D, 12.0D, 4.0D)).uses() < obsidian.uses(), "a brittle one chips");
        assertTrue(ToolFigures.of(sheet(64.0D, 16.0D, 0.15D, 12.0D, 4.0D)).speed() == 1.0D, "a heavy one still digs");
        ToolFigures nothing = ToolFigures.of(sheet(1.0D, 0.0D, 1.0D, 0.0D, 0.0D));
        assertTrue(nothing.uses() == 1 && nothing.enchanting() == 1 && nothing.digs() == Digs.WOOD);
    }

    @Test
    void strengthIsLivesOnAPedestal() {
        assertEquals(1, ToolFigures.lives(sheet(1.0D, 1.0D, 0.0D, 0.0D, 0.0D)));
        assertEquals(3, ToolFigures.lives(sheet(1.0D, 7.3D, 0.0D, 0.0D, 0.0D)));
    }
}
