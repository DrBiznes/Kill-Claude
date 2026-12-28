package com.killclaude.dev;

import com.killclaude.Build;
import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.join.SameBuild;
import com.killclaude.rooms.content.hub.HubGate;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.watch.Watchers;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.payload.ModdedNetworkQueryComponent;

/** Who may connect, and who only watches. Whole runs with a watcher: {@link WatchRobot}. */
@GameTestHolder(KillClaude.MODID)
public final class WatchGameTests {
    private WatchGameTests() {}

    private static Map<ConnectionProtocol, Set<ModdedNetworkQueryComponent>> client(ResourceLocation channel, String version) {
        return Map.of(ConnectionProtocol.PLAY, Set.of(new ModdedNetworkQueryComponent(channel, version, Optional.empty(), false)));
    }

    private static void refused(GameTestHelper helper, Component why, String key) {
        helper.assertTrue(why != null && why.getContents() instanceof TranslatableContents text && text.getKey().equals(key), "expected " + key + ", got " + why);
        String fallback = ((TranslatableContents) why.getContents()).getFallback();
        // Without our texts it is the only thing a player can read.
        helper.assertTrue(fallback != null && !fallback.equals(key) && fallback.contains("Kill Claude"), key + " has no words of its own: " + fallback);
        helper.assertTrue(why.getString().contains(Build.NAME), key + " does not name the host's version: " + why.getString());
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty")
    public static void onlyTheSameBuildComesIn(GameTestHelper helper) {
        helper.assertTrue(SameBuild.refusal(client(SameBuild.CHANNEL, Build.NAME)) == null, "the same build is turned away");
        Component other = SameBuild.refusal(client(SameBuild.CHANNEL, "0.0.0-other"));
        refused(helper, other, "killclaude.join.other");
        helper.assertTrue(other.getString().contains("0.0.0-other"), "it does not name the guest's version");
        refused(helper, SameBuild.refusal(client(KcIds.id("click"), "1")), "killclaude.join.older");
        refused(helper, SameBuild.refusal(client(ResourceLocation.fromNamespaceAndPath("sable", "x"), "1")), "killclaude.join.missing");
        refused(helper, SameBuild.refusal(Map.of()), "killclaude.join.missing");
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty")
    public static void watchersDontStartRuns(GameTestHelper helper) {
        ServerPlayer ann = TestKit.fakePlayer(helper.getLevel()), ben = TestKit.fakePlayer(helper.getLevel());
        try {
            Watchers.toggle(ben);
            helper.assertTrue(Watchers.playing(List.of(ann, ben)).equals(List.of(ann)), "whoever watches is asked along");
            Watchers.toggle(ben);
            helper.assertTrue(Watchers.playing(List.of(ann, ben)).equals(List.of(ann, ben)), "whoever stopped watching is not asked along");
        } finally {
            TestKit.leave(ann);
            TestKit.leave(ben);
        }
        helper.succeed();
    }

    /** Somebody's lawn or path may move. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", timeoutTicks = 2400)
    public static void theBenchStandsInBothHubs(GameTestHelper helper) {
        for (String id : List.of("homestead", "homestead_before")) {
            Site site = Levels.get(id).join();
            var box = HubGate.BENCH;
            int seats = 0, signs = 0;
            for (BlockPos at : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                if (site.authored(at).is(Blocks.SPRUCE_STAIRS)) seats++;
                if (site.authored(at).is(Blocks.BIRCH_SIGN)) signs++;
                helper.assertTrue(!site.authored(at.below()).isAir(), id + ": the bench hangs in the air at " + at.toShortString());
            }
            helper.assertTrue(seats == 3 && signs == 1, id + ": the bench has " + seats + " seats and " + signs + " signs");
        }
        helper.succeed();
    }
}
