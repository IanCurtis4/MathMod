package com.mathmod.gametest;

import com.mathmod.MathMod;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.gametest.framework.TestFunction;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Runs only some of the GameTests, while a feature is being written. {@code MATHMOD_GAMETESTS} has parts of their names with
 * commas between them. Without it, all of them run.
 */
@EventBusSubscriber(modid = MathMod.MOD_ID)
public final class ChosenGameTests {
    private static final String VARIABLE = "MATHMOD_GAMETESTS";

    private ChosenGameTests() {
    }

    @SubscribeEvent
    @SuppressWarnings("unchecked")
    public static void onServerAboutToStart(ServerAboutToStartEvent event) throws ReflectiveOperationException {
        String chosen = System.getenv(VARIABLE);
        if (chosen == null || chosen.isBlank() || !(event.getServer() instanceof GameTestServer server)) {
            return;
        }
        List<String> parts = Arrays.stream(chosen.toLowerCase(Locale.ROOT).split(",")).map(String::strip).filter(part -> !part.isEmpty()).toList();
        Field field = GameTestServer.class.getDeclaredField("testFunctions");
        field.setAccessible(true);
        List<TestFunction> tests = (List<TestFunction>) field.get(server);
        int all = tests.size();
        tests.removeIf(test -> parts.stream().noneMatch(test.testName().toLowerCase(Locale.ROOT)::contains));
        if (tests.isEmpty()) {
            throw new IllegalArgumentException(VARIABLE + " names no test: " + chosen);
        }
        MathMod.LOGGER.info("Only {} of {} GameTests run: {}", tests.size(), all, tests.stream().map(TestFunction::testName).toList());
    }
}
