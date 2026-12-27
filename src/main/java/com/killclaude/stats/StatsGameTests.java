package com.killclaude.stats;

import com.killclaude.KillClaude;
import com.killclaude.combat.DamageEvent;
import com.killclaude.stats.report.PlaytestReport;
import com.killclaude.stats.report.RunRecord;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The stats of a run (docs/dev/PLAYTEST_STATS.md), as far as they need no run. The robot checks the rest (dev/StatsCheck). */
@GameTestHolder(KillClaude.MODID)
public final class StatsGameTests {
    private StatsGameTests() {}

    private static final UUID ANN = new UUID(1, 2), BEN = new UUID(3, 4);

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty")
    public static void statsComeBackFromTheSave(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        RunStats before = new RunStats("20261227-101010-terraces-abcdef12.jsonl");
        before.playerOrNew(ANN).at("1/terraces").add(Measure.DEALT, "blade", 12.5);
        before.playerOrNew(ANN).at("1/greenhouse").add(Measure.DEALT, "blade", 3);
        before.playerOrNew(ANN).at("1/greenhouse").add(Measure.KILLS_BY, "melee", 2);
        before.playerOrNew(BEN).at("1/terraces").add(Measure.DOWNS, "pit", 1);
        before.party.add(Measure.FELL, "bullets", 16);
        before.before = 700;
        RunStats after = new RunStats("other.jsonl");
        // What a run goes back to replaces what it had.
        after.playerOrNew(BEN).at("1/terraces").add(Measure.DOWNS, "pit", 5);
        after.load(before.save(registries), 1, registries);
        helper.assertTrue(after.toJson().equals(before.toJson()) && after.file.equals(before.file) && after.before == 700, "saved " + before.toJson() + " and read " + after.toJson());
        PlayerStats ann = java.util.Objects.requireNonNull(after.player(ANN)), ben = java.util.Objects.requireNonNull(after.player(BEN));
        helper.assertTrue(ann.tag.equals("P1") && ben.tag.equals("P2"), "players changed places");
        helper.assertTrue(ann.sum(Measure.DEALT) == 15.5 && ann.kills(DamageEvent.Kind.MELEE) == 2 && ben.downs() == 1, "wrong sums");
        helper.succeed();
    }

    /** Quitting inside a branch goes back to before it: what came after the save doesn't count, but that it happened is kept. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty")
    public static void statsForgetWhatWasUndone(GameTestHelper helper) {
        inFolder(helper, folder -> {
            String run = "{'what':'run','t':%d,'id':'r','again':%b,'build':'b','kind':'real','from':'hub','at':'2026-12-27T10:00:00','layer':{'layer':1,'map':'terraces','seed':'1'}}";
            String look = "{'what':'look','t':%d,'players':{'P1':{'place':'%s','health':20,'max':20,'hunger':20,'tokens':3}}}";
            String totals = "{'what':'totals','t':%d,'players':{'P1':{'1/terraces':{'time':{'all':%d}}}},'party':{}}";
            Path file = folder.resolve("run.jsonl");
            List<String> lines = List.of(run.formatted(0, false), look.formatted(1000, "1/terraces"), look.formatted(1900, "1/greenhouse"),
                    "{'what':'down','t':1800,'player':'P1','place':'1/greenhouse','by':'pit'}", totals.formatted(1900, 95), "{'what':'left','t':1900,'outcome':'left','wools':0}",
                    run.formatted(1100, true), totals.formatted(1200, 60), "{'what':'over','t':1200,'outcome':'won','wools':2}", "{'what':'lo");
            Files.writeString(file, String.join("\n", lines).replace('\'', '"'));
            RunRecord read = RunRecord.read(file);
            helper.assertTrue(read.outcome.equals("won") && read.ticks == 1200 && read.breaks == 1 && read.unreadable == 1, "wrong end: " + read.outcome + " " + read.ticks);
            helper.assertTrue(read.looks.size() == 1 && read.downs.isEmpty() && read.sum("time") == 60, "something undone still counts");
            helper.assertTrue(read.abandoned.equals(List.of(new RunRecord.Abandoned("1/greenhouse", "", 800))), "given up in " + read.abandoned);
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty")
    public static void statsReportLeavesOutWhatNobodyPlayed(GameTestHelper helper) {
        inFolder(helper, folder -> {
            Path made = MadeUpRun.write(new Random(7));
            StatsFile.flush();
            RunRecord run = RunRecord.read(made);
            Files.move(made, folder.resolve("run.jsonl"));
            helper.assertTrue(run.unreadable == 0 && !run.outcome.equals(RunRecord.UNFINISHED) && !run.fights.isEmpty(), "the made-up run is not whole");
            Path page = folder.resolve("report.html");
            helper.assertTrue(PlaytestReport.write(page, List.of(folder), "").startsWith("0 runs"), "a made-up run counts as played");
            helper.assertTrue(PlaytestReport.write(page, List.of(folder), "all").startsWith("1 run"), "a made-up run can't be shown");
            String text = Files.readString(page);
            helper.assertTrue(text.contains("Too much or too little") && !text.contains("NaN"), "the page is not whole");
        });
    }

    private interface Work {
        void in(Path folder) throws IOException;
    }

    /** A folder of its own, gone afterwards. */
    private static void inFolder(GameTestHelper helper, Work work) {
        try {
            Path folder = Files.createTempDirectory("kc_stats");
            try {
                work.in(folder);
            } finally {
                try (var left = Files.list(folder)) {
                    for (Path path : left.toList()) Files.delete(path);
                }
                Files.delete(folder);
            }
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        helper.succeed();
    }
}
