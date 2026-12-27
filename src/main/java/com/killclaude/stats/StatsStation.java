package com.killclaude.stats;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.stats.report.PlaytestReport;
import com.killclaude.stats.report.RunRecord;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/** What runs leave behind for balancing (docs/dev/PLAYTEST_STATS.md), without typing or leaving the game. */
@PlaygroundStation
public final class StatsStation extends BasicStation {
    public StatsStation() {
        super("stats", "PLAYTEST STATS", District.PLOTS, 90, Blocks.LIGHT_BLUE_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("last", "Last run", "in the chat", player -> later(player, StatsStation::last)),
                StationButton.action("report", "Report page", "yours, all", player -> later(player, say -> report(say, "playground"))),
                StationButton.action("made_up", "Made-up run", "write a file", player -> {
                    Path file = MadeUpRun.write(new Random());
                    player.sendSystemMessage(Component.literal("Wrote " + file));
                }),
                StationButton.action("report_all", "Report page", "made-up too", player -> later(player, say -> report(say, "all"))));
    }

    /** Files are read off the server thread, and what they say comes back to whoever asked. */
    private static void later(ServerPlayer player, Consumer<Consumer<String>> work) {
        var server = player.server;
        var id = player.getUUID();
        StatsFile.after(() -> work.accept(text -> server.execute(() -> {
            ServerPlayer here = server.getPlayerList().getPlayer(id);
            if (here != null) here.sendSystemMessage(Component.literal(text));
        })));
    }

    private static void report(Consumer<String> say, String with) {
        Path page = StatsFile.folder().resolve("report.html");
        try {
            say.accept("Report of " + PlaytestReport.write(page, List.of(StatsFile.folder()), with) + ". Open it in a browser: " + page.toAbsolutePath().normalize());
        } catch (IOException e) {
            say.accept("The report could not be written: " + e);
        }
    }

    /** The newest that somebody really played, from the hub or from here. */
    private static void last(Consumer<String> say) {
        List<Path> files = new ArrayList<>();
        if (Files.isDirectory(StatsFile.folder())) {
            try (Stream<Path> all = Files.list(StatsFile.folder())) {
                files.addAll(all.filter(f -> f.getFileName().toString().endsWith(".jsonl")).sorted(Comparator.reverseOrder()).toList());
            } catch (IOException e) {
                say.accept("The files could not be read: " + e);
                return;
            }
        }
        for (Path file : files) {
            RunRecord run;
            try {
                run = RunRecord.read(file);
            } catch (IOException e) {
                continue;
            }
            if (!run.kind.equals("real")) continue;
            say.accept("Run of " + run.at.replace('T', ' ') + ": " + run.outcome + " after " + run.ticks / 1200 + " min, " + run.wools + " wools, " + run.fights.size() + " fights");
            for (String tag : run.players.keySet()) {
                RunRecord.Look end = run.last(tag);
                say.accept(tag + ": dealt " + whole(run.sum(tag, "dealt")) + ", lost " + whole(run.sum(tag, "taken")) + " health, got back " + whole(run.sum(tag, "healed")) + ", down " + whole(run.sum(tag, "downs"))
                        + " times. Shot " + whole(run.get(tag, "used", "bullets")) + " bullets" + (end == null || Double.isNaN(end.bullets()) ? "" : ", " + whole(end.bullets()) + " left") + ". Tokens: "
                        + whole(run.sum(tag, "earned")) + " earned, " + whole(run.sum(tag, "spent")) + " spent");
            }
            say.accept("File: " + file.getFileName());
            return;
        }
        say.accept("No real run has been recorded here yet.");
    }

    private static long whole(double much) {
        return Math.round(much);
    }
}
