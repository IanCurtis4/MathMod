package com.mathmod.language;

import com.mathmod.runes.RuneDefinition;
import com.mathmod.runes.RunePurity;
import com.mathmod.runes.RuneRegistry;
import com.mathmod.runes.RuneType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ScopedTypeCheckerTest {
    @Test
    void acceptsAWellTypedTailEffect() {
        RuneRegistry registry = registry();
        ScopedExpression expression = new ScopedExpression.RuneCall("test:emit", List.of(
                new ScopedExpression.Argument("value", new ScopedExpression.RuneCall("test:add", List.of(
                        new ScopedExpression.Argument("left", number("2")),
                        new ScopedExpression.Argument("right", number("3"))
                )))
        ));
        ScopedTypeCheckResult result = new ScopedTypeChecker(registry).check(source(expression, RuneType.UNIT));
        assertTrue(result.valid(), () -> result.issues().toString());
    }

    @Test
    void rejectsAnInputWithTheWrongType() {
        RuneRegistry registry = registry();
        ScopedExpression expression = new ScopedExpression.RuneCall("test:emit", List.of(
                new ScopedExpression.Argument("value", new ScopedExpression.Literal(
                        RuneTypeExpression.value(RuneType.BOOL), "true"))
        ));
        ScopedTypeCheckResult result = new ScopedTypeChecker(registry).check(source(expression, RuneType.UNIT));
        assertTrue(result.issues().stream().anyMatch(issue -> issue.code() == ScopedLanguageIssue.Code.TYPE_MISMATCH));
    }

    /** A function may write a plan. What it writes is used once, where it is written. */
    @Test
    void aFunctionMayGiveAPlanThatIsUsedAtOnce() {
        ScopedExpression called = new ScopedExpression.Application(new ScopedExpression.Lambda("much", RuneTypeExpression.value(RuneType.NUMBER),
                plan(new ScopedExpression.ParameterReference(0))), number("2"));
        ScopedTypeCheckResult result = new ScopedTypeChecker(registry()).check(source(enact(called), RuneType.UNIT));
        assertTrue(result.valid(), () -> result.issues().toString());
    }

    @Test
    void aPlanIsNeverKept() {
        ScopedExpression plan = plan(number("2"));
        assertTrue(misused(plan, RuneType.EFFECT_PLAN), "not the result of a program");
        assertTrue(misused(new ScopedExpression.Let("kept", plan, enact(new ScopedExpression.ParameterReference(0))), RuneType.UNIT), "not a name");
        assertTrue(misused(enact(new ScopedExpression.Application(new ScopedExpression.Lambda("one", RuneTypeExpression.value(RuneType.EFFECT_PLAN),
                new ScopedExpression.ParameterReference(0)), plan)), RuneType.UNIT), "not what a function takes");
    }

    private static boolean misused(ScopedExpression expression, RuneType type) {
        return new ScopedTypeChecker(registry()).check(source(expression, type)).issues().stream().anyMatch(issue -> issue.code() == ScopedLanguageIssue.Code.PLAN_NOT_USED_ONCE);
    }

    private static ScopedExpression plan(ScopedExpression much) {
        return new ScopedExpression.RuneCall("test:plan", List.of(new ScopedExpression.Argument("value", much)));
    }

    private static ScopedExpression enact(ScopedExpression plan) {
        return new ScopedExpression.RuneCall("test:enact", List.of(new ScopedExpression.Argument("plan", plan)));
    }

    static RuneRegistry registry() {
        RuneRegistry registry = new RuneRegistry();
        registry.register(RuneDefinition.builder("test:add")
                .input("left", RuneType.NUMBER).input("right", RuneType.NUMBER).output(RuneType.NUMBER)
                .purity(RunePurity.PURE).build());
        registry.register(RuneDefinition.builder("test:emit")
                .input("value", RuneType.NUMBER).output(RuneType.UNIT).purity(RunePurity.EFFECT).build());
        registry.register(RuneDefinition.builder("test:plan")
                .input("value", RuneType.NUMBER).output(RuneType.EFFECT_PLAN).purity(RunePurity.PLAN).build());
        registry.register(RuneDefinition.builder("test:enact")
                .input("plan", RuneType.EFFECT_PLAN).output(RuneType.UNIT).purity(RunePurity.EFFECT).build());
        registry.register(RuneDefinition.builder("mathmod:constant_number")
                .output(RuneType.NUMBER).purity(RunePurity.PURE).executorKey("constant_number").build());
        return registry;
    }

    static ScopedProgramSource source(ScopedExpression expression, RuneType type) {
        return new ScopedProgramSource(1, expression, RuneTypeExpression.value(type), 16);
    }

    static ScopedExpression.Literal number(String value) {
        return new ScopedExpression.Literal(RuneTypeExpression.value(RuneType.NUMBER), value);
    }
}
