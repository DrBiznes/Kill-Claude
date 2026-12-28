package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.mixin.GameTestServerAccess;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.gametest.framework.GlobalTestReporter;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.gametest.framework.TestReporter;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import org.objectweb.asm.Type;

/**
 * Picks which game tests run ({@code -Ptests=}) and how often ({@code -Ptimes=}), writes why one failed as soon as it does, and at the end which took longest.
 * The game-test server itself always runs all of them, and only lists the names of the failed ones at the end.
 */
public final class GameTestLog implements TestReporter {
    /** Written after a run with failures, read by {@code -Ptests=failed}. */
    private static final Path FAILED = Path.of(System.getProperty("killclaude.dev.tests.failed", "failed-tests.txt"));
    private static final int SLOWEST = 10;

    private final Map<String, Long> batches = new LinkedHashMap<>(), bodies = new HashMap<>();
    private final List<String> failed = new ArrayList<>();
    private long since = System.nanoTime();

    private GameTestLog() {}

    public static void register(IEventBus gameBus) {
        // Before the server sorts its tests into batches.
        gameBus.addListener((ServerAboutToStartEvent event) -> {
            if (!(event.getServer() instanceof GameTestServer server)) return;
            GameTestLog log = new GameTestLog();
            List<TestFunction> tests = ((GameTestServerAccess) server).killclaude$tests();
            String asked = System.getProperty("killclaude.dev.tests", "");
            if (!asked.isBlank()) {
                int all = tests.size();
                tests.removeIf(chosen(asked).negate());
                if (tests.isEmpty()) throw new IllegalStateException("No game test, batch or class is called " + asked);
                KillClaude.LOGGER.info("[tests] {} of {} tests, for -Ptests={}", tests.size(), all, asked);
            }
            // A whole run needs all of them sooner or later.
            else TestKit.startLevels();
            tests.replaceAll(log::timed);
            List<TestFunction> once = List.copyOf(tests);
            for (int i = 2; i <= Integer.getInteger("killclaude.dev.tests.times", 1); i++) {
                String again = " again " + i;
                once.forEach(test -> tests.add(copy(test, test.batchName() + again, test.function())));
            }
            GlobalTestReporter.replaceWith(log);
        });
    }

    /** @param asked names of tests, batches or classes, with commas, whole or in part; or {@code failed} */
    private static Predicate<TestFunction> chosen(String asked) {
        try {
            if (asked.equals("failed")) {
                if (!Files.exists(FAILED)) throw new IllegalStateException("Nothing failed last time: no " + FAILED);
                List<String> names = Files.readAllLines(FAILED);
                return test -> names.contains(test.testName());
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        Type marked = Type.getType(GameTest.class);
        Map<String, String> classes = ModList.get().getAllScanData().stream().flatMap(scan -> scan.getAnnotations().stream()).filter(a -> marked.equals(a.annotationType()))
                .collect(Collectors.toMap(a -> a.memberName().substring(0, a.memberName().indexOf('(')).toLowerCase(Locale.ROOT), a -> a.clazz().getClassName(), (a, b) -> a + " " + b));
        List<String> words = Arrays.stream(asked.toLowerCase(Locale.ROOT).split(",")).map(String::trim).filter(w -> !w.isEmpty()).toList();
        return test -> {
            String all = (test.testName() + " " + test.batchName() + " " + classes.getOrDefault(test.testName(), "").replaceAll("\\S*\\.", "")).toLowerCase(Locale.ROOT);
            return words.stream().anyMatch(all::contains);
        };
    }

    /** What a test does later, on its ticks, is only in the time of its batch. */
    private TestFunction timed(TestFunction test) {
        return copy(test, test.batchName(), helper -> {
            long start = System.nanoTime();
            try {
                test.run(helper);
            } finally {
                bodies.merge(test.testName(), System.nanoTime() - start, Long::sum);
            }
        });
    }

    private static TestFunction copy(TestFunction test, String batch, Consumer<GameTestHelper> body) {
        return new TestFunction(batch, test.testName(), test.structureName(), test.rotation(), test.maxTicks(), test.setupTicks(), test.required(), test.manualOnly(),
                test.maxAttempts(), test.requiredSuccesses(), test.skyAccess(), body);
    }

    /** Batches run one after the other, so what passed since the last test ended belongs to this one's. */
    private void ended(GameTestInfo test) {
        long now = System.nanoTime();
        batches.merge(test.getTestFunction().batchName(), now - since, Long::sum);
        since = now;
    }

    @Override
    public void onTestFailed(GameTestInfo test) {
        ended(test);
        if (!failed.contains(test.getTestName())) failed.add(test.getTestName());
        KillClaude.LOGGER.error("GAME TEST FAILED: {}: {}", test.getTestName(),
                test.getError() == null ? "no reason given" : test.getError().getMessage(), test.getError());
    }

    @Override
    public void onTestSuccess(GameTestInfo test) {
        ended(test);
    }

    @Override
    public void finish() {
        KillClaude.LOGGER.info("[tests] slowest batches: {}", slowest(batches));
        KillClaude.LOGGER.info("[tests] slowest tests, without what they do on later ticks: {}", slowest(bodies));
        try {
            if (failed.isEmpty()) {
                Files.deleteIfExists(FAILED);
                return;
            }
            if (FAILED.getParent() != null) Files.createDirectories(FAILED.getParent());
            Files.write(FAILED, failed);
            KillClaude.LOGGER.info("[tests] only the failed ones again: gradlew runGameTestServer -Ptests=failed");
        } catch (IOException e) {
            KillClaude.LOGGER.error("[tests] can't note what failed", e);
        }
    }

    private static String slowest(Map<String, Long> times) {
        return times.entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed()).limit(SLOWEST)
                .map(e -> String.format(Locale.ROOT, "%s %.1f s", e.getKey(), e.getValue() / 1e9)).collect(Collectors.joining(", "));
    }
}
