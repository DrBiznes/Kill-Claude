package com.killclaude.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.gun.GunTuning;
import com.killclaude.items.Hotfix;
import com.killclaude.playground.BoardLayout.Board;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.world.Playground;
import com.killclaude.run.Run;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunEvents;
import com.killclaude.stats.report.RunRecord;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.EventHooks;

/** For the robot: reads the file a run left behind ({@code stats}) and compares it with how the run really went. */
final class StatsCheck {
    private StatsCheck() {}

    /** Counted here a second time, since the run last began: that is all a run played in one go has. */
    private static int fights, paid;
    /** Whether {@link #tryOut} was called in this run. */
    private static boolean tried;

    static void init() {
        RunEvents.listen((run, event) -> {
            // The next layer is the same run.
            if (event instanceof RunEvent.Began began && (began.again() || run.layer() == 1)) {
                fights = paid = 0;
                tried = false;
            }
            if (event instanceof RunEvent.FightBegan) fights++;
            if (event instanceof RunEvent.Got got) paid += got.price();
        });
    }

    /** The playground board, for {@link PlaygroundSelfTest}: what its buttons leave in the folder. */
    static void buttons(Map<String, PlacedButton> buttons) {
        Path page = FMLPaths.GAMEDIR.get().resolve("logs/runs/report.html");
        int[] before = new int[1];
        // In front of it: a command block far from everybody does nothing.
        Board board = PlaygroundBuilder.layout().boards().stream().filter(b -> b.station().id().equals("stats")).findFirst().orElseThrow();
        BlockPos front = buttons.get("stats/made_up").buttonPos().relative(board.facing(), 6);
        PlaygroundSelfTest.view(60, front.getX() + 0.5, Playground.STAND_Y, front.getZ() + 0.5, board.facing().getOpposite().toYRot(), -8, false);
        PlaygroundSelfTest.then(60, player -> before[0] = files(page));
        PlaygroundSelfTest.press(buttons, "stats/made_up", 20);
        PlaygroundSelfTest.press(buttons, "stats/report_all", 40);
        PlaygroundSelfTest.then(1, player -> {
            PlaygroundSelfTest.check("a made-up run is one more file", files(page) == before[0] + 1, before[0] + " before, " + files(page) + " now");
            PlaygroundSelfTest.check("the report page is there", Files.isRegularFile(page), page.toString());
        });
        PlaygroundSelfTest.press(buttons, "stats/last", 20);
        PlaygroundSelfTest.press(buttons, "stats/report", 40);
    }

    private static int files(Path page) {
        String[] names = page.getParent().toFile().list((folder, name) -> name.endsWith(".jsonl"));
        return names == null ? 0 : names.length;
    }

    /** What the robot never does by itself, since its hits are magic and nothing hurts it: shooting, eating, healing. All in one tick. */
    static void tryOut(ServerPlayer player) {
        tried = true;
        ItemStack held = player.getMainHandItem().copy();
        player.setItemInHand(InteractionHand.MAIN_HAND, GunKit.gun(GunTuning.SIX_SHOOTER));
        ArtificeBridge.readyForTest(player);
        if (!ArtificeBridge.fireForTest(player, player.getLookAngle())) KillClaude.LOGGER.error("[runtest] PROBLEM the robot's gun didn't fire");
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        Combat.api().damage(DamageEvent.of(null, player, KcIds.id("cursor_beam"), DamageEvent.Kind.RANGED, 3).noCrit().hitStop(0));
        player.setHealth(player.getMaxHealth() - 6);
        Combat.api().heal(player, 4, "robot");
        Combat.api().heal(player, 5, "robot");
        Hotfix.refill(player);
        Hotfix.drain(player);
        Hotfix.refill(player);
        int hunger = player.getFoodData().getFoodLevel();
        player.getFoodData().setFoodLevel(18);
        ItemStack bread = new ItemStack(Items.BREAD);
        EventHooks.onItemUseTick(player, bread, 1);
        EventHooks.onItemUseFinish(player, bread.copy(), 0, bread.finishUsingItem(player.level(), player));
        player.getFoodData().setFoodLevel(hunger);
        player.setHealth(player.getMaxHealth());
    }

    private static void tried(RunRecord stats, List<String> out) {
        String tag = "P1";
        if (stats.get(tag, "used", "bullets") != 1 || stats.get(tag, "uses", "six_shooter") != 1) out.add("one shot counts as " + stats.of(tag, "used") + " and " + stats.of(tag, "uses"));
        if (stats.get(tag, "taken", "cursor/cursor_beam") < 1) out.add("a hit without its enemy counts as " + stats.of(tag, "taken"));
        if (stats.get(tag, "healed", "robot") != 6 || stats.get(tag, "wasted", "health") < 3) out.add("6 health back and 3 too many count as " + stats.of(tag, "healed") + " and " + stats.of(tag, "wasted"));
        if (stats.get(tag, "used", "healing") < 1 || stats.get(tag, "found", "healing/refill") < 1) out.add("a drained and filled Hotfix counts as " + stats.of(tag, "used") + " and " + stats.of(tag, "found"));
        if (stats.get(tag, "eaten", "bread") != 1 || stats.get(tag, "wasted", "food") != 3) out.add("a bread with 2 points to fill counts as " + stats.of(tag, "eaten") + " and " + stats.of(tag, "wasted"));
    }

    /**
     * @param breaks    how often it was left and gone on with
     * @param abandoned how often from inside something, which is undone
     */
    static List<String> problems(Run run, int breaks, int abandoned) {
        List<String> out = new ArrayList<>();
        List<RunRecord> found = new ArrayList<>();
        // Its writer has a thread of its own.
        for (int i = 0; i < 50 && (found.isEmpty() || found.getFirst().outcome.equals(RunRecord.UNFINISHED)); i++) {
            found.clear();
            try (Stream<Path> files = Files.list(FMLPaths.GAMEDIR.get().resolve("logs/runs"))) {
                for (Path file : files.filter(f -> f.toString().endsWith(run.id().toString().substring(0, 8) + ".jsonl")).toList()) found.add(RunRecord.read(file));
                Thread.sleep(100);
            } catch (IOException e) {
                return List.of("stats: " + e);
            } catch (InterruptedException e) {
                return List.of("stats: interrupted");
            }
        }
        if (found.size() != 1) return List.of("stats: " + found.size() + " files about one run");
        RunRecord stats = found.getFirst();
        if (!stats.id.equals(run.id().toString())) out.add("another run's id");
        if (run.outcome() == null || !stats.outcome.equals(run.outcome().name().toLowerCase(Locale.ROOT))) out.add("the end is " + stats.outcome);
        if (stats.unreadable > 0) out.add(stats.unreadable + " lines can't be read");
        if (stats.wools != run.woolsPlaced()) out.add(stats.wools + " wools");
        if (stats.breaks != breaks || stats.abandoned.size() != abandoned) out.add(stats.breaks + " breaks, not " + breaks + ", and given up in " + stats.abandoned);
        if (Math.abs(stats.ticks - run.ticks()) > 400) out.add("it lasted " + stats.ticks + " ticks, not " + run.ticks());
        if (breaks == 0 && stats.fights.size() != fights) out.add(stats.fights.size() + " fights, not " + fights);
        double dealt = 0, spent = 0;
        for (String tag : stats.players.keySet()) {
            double time = stats.get(tag, "time", "all") * 20;
            // A friend's connection drops on the way, and nobody counts for them meanwhile.
            if (RunSelfTest.GUEST ? time > stats.ticks + 400 || time < stats.ticks * 0.8 : Math.abs(time - stats.ticks) > 400) out.add(tag + " was there for " + time + " ticks of " + stats.ticks);
            // Every Token somebody has came from somewhere.
            double has = stats.sum(tag, "earned") - stats.sum(tag, "spent");
            RunRecord.Look last = stats.last(tag);
            if (last == null || Math.abs(has - last.tokens()) > 0.5) out.add(tag + " earned and spent up to " + has + " Tokens but has " + (last == null ? "nothing" : last.tokens()));
            dealt += stats.sum(tag, "dealt");
            spent += stats.sum(tag, "spent") - stats.get(tag, "spent", "other") - stats.get(tag, "spent", "left_behind");
            KillClaude.LOGGER.info("[runtest]   stats of {}: {}", tag, List.of("found", "picked", "used", "kills", "downs", "spared", "healed", "taken", "earned", "spent", "opened", "left_shut", "uses").stream()
                    .map(measure -> measure + " " + stats.of(tag, measure)).toList());
        }
        if (breaks == 0 && Math.abs(spent - paid) > 0.5) out.add("spent " + spent + " Tokens on what cost " + paid);
        if (tried) tried(stats, out);
        if (dealt <= 0) out.add("nobody did any damage");
        double downs = stats.sum("downs");
        if (run.outcome() == Run.Outcome.WIPED && downs < 1) out.add("everybody died and nobody went down");
        if (downs != stats.downs.size()) out.add(downs + " downs in the totals and " + stats.downs.size() + " lines about one");
        Map<String, Double> causes = new java.util.TreeMap<>();
        for (String tag : stats.players.keySet()) causes.putAll(stats.of(tag, "downs"));
        if (causes.containsKey("unknown")) out.add("nobody knows what killed somebody");
        KillClaude.LOGGER.info("[runtest]   stats: {} {} after {} ticks, {} fights, {} looks, {} breaks, party {}", stats.file, stats.outcome, stats.ticks, stats.fights.size(), stats.looks.size(), stats.breaks, stats.party);
        return out.stream().map(line -> "stats: " + line).toList();
    }
}
