package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.rooms.content.hub.HubHost;
import com.killclaude.rooms.content.hub.HubHost.Stand;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.world.hub.host.BuildingSite;
import com.killclaude.world.hub.host.Chore;
import com.killclaude.world.hub.host.Ways;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Claude who walks about in the hub (docs/HUB_PEOPLE.md §7): his ways, his places and his lines. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class HubHostGameTests {
    private HubHostGameTests() {}

    /** In both versions every chore has ground to stand on, and a way along the roads leads from the gate to it without a gap or a cliff. */
    @GameTest(template = "empty")
    public static void claudeGetsToAllHisChores(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (boolean after : new boolean[] {false, true}) {
            Site site = Levels.get(HubLayout.LAND.id(after)).join();
            Ways ways = new Ways(site);
            Vec3 gate = Ways.ground(site, site.labels.get("host").x, site.labels.get("host").y, site.labels.get("host").z);
            for (Map.Entry<String, List<Stand>> chore : HubHost.CHORES.entrySet()) {
                if (after && chore.getKey().equals(Chore.MENDING.id())) continue;
                for (Stand stand : chore.getValue()) {
                    Vec3 there = Ways.ground(site, stand.at().x, stand.at().y, stand.at().z);
                    String what = site.id + " " + chore.getKey() + " at " + stand.at();
                    if (there == null || Math.abs(there.y - stand.at().y) > 2.1) {
                        wrong.add(what + ": no ground, " + there);
                        continue;
                    }
                    if (stand != chore.getValue().getFirst()) continue;
                    List<Vec3> way = ways.way(gate, there);
                    Vec3 last = gate;
                    for (Vec3 next : way) {
                        double flat = next.subtract(last).horizontalDistance();
                        if (flat > 26 || Math.abs(next.y - last.y) > Math.max(2, flat)) wrong.add(what + ": from " + last + " to " + next);
                        last = next;
                    }
                }
            }
            if (Ways.ground(site, HubHost.WELCOME.at().x, HubHost.WELCOME.at().y, HubHost.WELCOME.at().z) == null) wrong.add(site.id + ": nowhere to welcome a party");
            // The plan leaves his building site bare, whatever he builds there.
            for (List<BuildingSite.Piece> thing : BuildingSite.THINGS) for (BuildingSite.Piece piece : thing) {
                BlockPos at = HubHost.BUILD.offset(piece.at());
                if (!site.volume.isOpen(at.getX(), at.getY(), at.getZ())) wrong.add(site.id + ": something stands on his building site at " + at);
            }
        }
        helper.assertTrue(wrong.isEmpty(), wrong.size() + " wrong: " + String.join(" | ", wrong));
        helper.succeed();
    }

    /** Something to mumble at every chore, short enough, numbered without a gap, and never the name nobody may know yet. */
    @GameTest(template = "empty")
    public static void claudeHasSomethingToSay(GameTestHelper helper) {
        String base = "killclaude.hub_claude.";
        Map<String, String> all = Language.getInstance().getLanguageData();
        for (Chore chore : Chore.values()) {
            if (chore == Chore.WALKING || chore == Chore.WATCHING || chore == Chore.WAITING || chore == Chore.LEADING) continue;
            helper.assertTrue(HubHost.CHORES.containsKey(chore.id()), "no place for " + chore.id());
            helper.assertTrue(all.containsKey(base + "doing." + chore.id() + ".1"), "nothing to say while " + chore.id());
        }
        for (String event : new String[] {"greet", "click", "gate", "called", "after_win", "after_loss", "watched"}) helper.assertTrue(all.containsKey(base + event + ".1"), "nothing to say for " + event);
        all.forEach((key, line) -> {
            if (!key.startsWith(base)) return;
            helper.assertTrue(line.length() <= 60, key + " is longer than 60");
            helper.assertTrue(!line.toLowerCase(Locale.ROOT).contains("grok"), key + " gives the name away");
            int dot = key.lastIndexOf('.'), n = Integer.parseInt(key.substring(dot + 1));
            helper.assertTrue(n == 1 || all.containsKey(key.substring(0, dot + 1) + (n - 1)), key + ": the number before it is missing, so nobody says it");
        });
        helper.succeed();
    }
}
