package com.mathmod.program;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProgramAttributesTest {
    @Test
    void customAttributesHaveStableKeysAndReadableFallbacks() {
        assertEquals("attribute.mathmod.energy", ProgramAttributes.translationKey("energy"));
        assertEquals("attribute.mathmod.energy", ProgramAttributes.translationKey("motion"));
        assertEquals("attribute.mathmod.ancient_entropy", ProgramAttributes.translationKey("ancient_entropy"));
        assertEquals("Ancient Entropy", ProgramAttributes.fallbackLabel("ancient_entropy"));
        assertEquals("Pack Resonance", ProgramAttributes.fallbackLabel("pack:resonance"));
    }
}
