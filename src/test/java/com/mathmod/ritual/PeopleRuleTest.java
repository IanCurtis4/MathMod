package com.mathmod.ritual;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PeopleRuleTest {
    @Test
    void eachRuleAsksForWhatItsNameSays() {
        assertEquals(List.of(PeopleRule.ALTAR, PeopleRule.ALTAR_OR_SIGNATURE, PeopleRule.ANYONE), allowing(true, false));
        assertEquals(List.of(PeopleRule.SIGNATURE, PeopleRule.ALTAR_OR_SIGNATURE, PeopleRule.ANYONE), allowing(false, true));
        assertEquals(List.of(PeopleRule.ALTAR, PeopleRule.SIGNATURE, PeopleRule.ALTAR_OR_SIGNATURE, PeopleRule.ALTAR_AND_SIGNATURE, PeopleRule.ANYONE), allowing(true, true));
        assertEquals(List.of(PeopleRule.ANYONE), allowing(false, false), "who did neither is acted on only where nothing is asked");
    }

    private static List<PeopleRule> allowing(boolean altar, boolean signed) {
        return Arrays.stream(PeopleRule.values()).filter(rule -> rule.allows(altar, signed)).toList();
    }
}
