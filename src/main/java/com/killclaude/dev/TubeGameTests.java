package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.rooms.content.hub.HubTubes;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.world.hub.people.Lines;
import com.killclaude.world.tube.MailmanEntity;
import com.killclaude.world.tube.TubeMap;
import com.killclaude.world.tube.TubeNet;
import com.killclaude.world.tube.TubePath;
import com.killclaude.world.tube.TubeModule;
import com.killclaude.world.tube.TubeNets;
import com.killclaude.world.tube.TubePlot;
import com.killclaude.world.tube.TubeRideEntity;
import com.killclaude.world.tube.TubeStation;
import com.killclaude.world.tube.Tubes;
import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The sums behind the mail tubes, for every way through every network. Riding is {@code TubeScript}. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class TubeGameTests {
    private TubeGameTests() {}

    private static final String BATCH = "levels";

    private static List<TubeNet> nets() {
        return List.of(TubePlot.LOCAL, HubTubes.net(false), HubTubes.net(true));
    }

    /** Every stop leads to every other, without a jump, from one pad to the next, in a time nobody gets bored in. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void tubesLeadEverywhere(GameTestHelper helper) {
        for (TubeNet net : nets()) {
            int stops = net.stops().size(), longest = 0;
            for (int from = 0; from < stops; from++) for (int to : net.addresses(from)) {
                String way = net.id() + " " + net.stops().get(from).id() + " to " + net.stops().get(to).id();
                List<Integer> route = net.route(from, to);
                helper.assertTrue(route.size() > 1 && route.get(0) == from && route.get(route.size() - 1) == to, way + ": no way there");
                TubePath path = TubePath.ride(net, route);
                helper.assertTrue(path.at(0).distanceTo(net.stops().get(from).feet()) < 1.5 && path.at(path.length).distanceTo(net.stops().get(to).feet()) < 1.5, way + ": it starts or ends elsewhere");
                for (int t = 0; t < path.ticks(); t++) {
                    double gone = path.at(path.after(t)).distanceTo(path.at(path.after(t + 1)));
                    helper.assertTrue(gone <= TubePath.FAST * 1.05, way + ": jumps " + gone + " blocks at tick " + t);
                    helper.assertTrue(Math.abs(path.when(path.after(t)) - t) < 0.01, way + ": the clock doesn't turn back at tick " + t);
                }
                longest = Math.max(longest, path.ticks());
            }
            KillClaude.LOGGER.info("[levels] tubes {}: {} stops, the longest ride takes {} ticks", net.id(), stops, longest);
            helper.assertTrue(longest < 20 * 20, net.id() + ": a ride of " + longest + " ticks");
        }
        helper.succeed();
    }

    /** On every station's map every other place can be meant, from inside the cabin and with room between their names. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void everyPlaceOnTheMapCanBeClicked(GameTestHelper helper) {
        for (TubeNet net : nets()) {
            TubeMap map = new TubeMap(net);
            for (int here = 0; here < net.stops().size(); here++) {
                TubeNet.Stop stop = net.stops().get(here);
                Vec3 eye = stop.feet().add(0, 1.62, 0);
                for (int to : net.addresses(here)) {
                    String way = net.id() + " " + stop.id() + " to " + net.stops().get(to).id();
                    Vec3 mark = map.stop(to), look = TubeStation.map(stop).add(stop.right().scale(mark.x)).add(0, mark.y, 0).subtract(eye).normalize();
                    Vec3 at = TubeMap.meets(stop, eye, look);
                    helper.assertTrue(at != null && at.distanceTo(mark) < 0.01 && map.aimedAt(at.x, at.y, here) == to, way + ": aimed at " + mark + ", met " + at);
                    helper.assertTrue(TubeMap.meets(stop, eye, look.reverse()) == null, way + ": the map is clicked from behind");
                    for (int other : net.addresses(to)) {
                        Vec3 off = map.stop(other).subtract(mark);
                        helper.assertTrue(Math.abs(off.x) > 0.7 || Math.abs(off.y) > 0.25, way + ": its name lies on the one of " + net.stops().get(other).id());
                    }
                }
            }
        }
        helper.succeed();
    }

    /** The mailman says something of his own in both versions of the hub, and introduces himself. */
    @GameTest(template = "empty")
    public static void theMailmanHasLines(GameTestHelper helper) {
        for (boolean after : new boolean[] {false, true})
            for (String event : new String[] {"greet", "chat", "leaving"}) helper.assertTrue(Lines.of(MailmanEntity.ID, after, event).size() > 1, "the mailman has too little to say for " + event);
        helper.assertTrue(!Lines.first(MailmanEntity.ID).isEmpty(), "the mailman never introduces himself");
        helper.succeed();
    }

    /** Getting out early changes where you end, never where you are. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void gettingOutEarlyDoesNotJump(GameTestHelper helper) {
        for (TubeNet net : nets()) {
            for (int from = 0; from < net.stops().size(); from++) for (int to : net.addresses(from)) {
                List<Integer> route = net.route(from, to);
                TubePath path = TubePath.ride(net, route);
                for (double at : IntStream.range(0, (int) path.length).asDoubleStream().toArray()) {
                    int next = path.nextStop(at);
                    if (next == route.size() - 1) continue;
                    TubePath shorter = TubePath.ride(net, route.subList(0, next + 1));
                    Vec3 there = shorter.at(shorter.after(shorter.when(at)));
                    helper.assertTrue(there.distanceTo(path.at(at)) < 0.05, net.id() + ": a rider jumps " + there.distanceTo(path.at(at)) + " blocks when getting out");
                }
            }
        }
        helper.succeed();
    }

    /** On the hub's land no pipe, and nobody in one, goes through a hill, a tree or a roof. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void hubTubesAreClear(GameTestHelper helper) {
        for (boolean before : new boolean[] {true, false}) {
            Site site = Levels.get(before ? "homestead_before" : "homestead").join();
            TubeNet net = HubTubes.net(before);
            for (int from = 0; from < net.stops().size(); from++) for (int to : net.addresses(from)) {
                TubePath path = TubePath.ride(net, net.route(from, to));
                for (double at = 0; at < path.length; at += 0.5) {
                    // At its ends it is a cabin; in between it is a pipe.
                    double r = Math.min(at, path.length - at) < 3 ? 0.4 : TubeNet.RADIUS;
                    for (double[] off : new double[][] {{r, 0, 0}, {-r, 0, 0}, {0, r, 0}, {0, -r, 0}, {0, 0, r}, {0, 0, -r}}) {
                        BlockPos p = BlockPos.containing(path.at(at).add(off[0], off[1], off[2]));
                        helper.assertTrue(site.volume.isAir(p.getX(), p.getY(), p.getZ()),
                                site.id + ", " + net.stops().get(from).id() + " to " + net.stops().get(to).id() + ": " + site.volume.at(p.getX(), p.getY(), p.getZ()) + " in the pipe at " + p.toShortString());
                    }
                }
            }
        }
        helper.succeed();
    }

    /** No post of the hub's tubes stands on a road or at its edge: a party walks up from the landing without one in its way. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void noTubePostStandsOnARoad(GameTestHelper helper) {
        Land land = HubTubes.land();
        for (boolean before : new boolean[] {true, false}) {
            Site site = Levels.get(before ? "homestead_before" : "homestead").join();
            TubeNet net = HubTubes.net(before);
            int posts = 0;
            for (TubeNet.Line line : net.lines()) {
                TubePath pipe = TubePath.pipe(net, line);
                for (double at : TubeStation.posts(pipe)) {
                    Vec3 p = pipe.at(at);
                    int x = (int) Math.floor(p.x), z = (int) Math.floor(p.z);
                    // A post is there if its copper cap is.
                    if (!site.volume.at(x, TubeStation.postTop(p), z).is(Blocks.WAXED_CUT_COPPER)) continue;
                    posts++;
                    helper.assertTrue(!land.paved(x, z) && land.toRoad(x, z) > 3.5, site.id + ": a tube post stands on the road at " + x + ", " + z);
                }
            }
            KillClaude.LOGGER.info("[levels] {}: {} posts hold the tubes up", site.id, posts);
            helper.assertTrue(posts >= 14, site.id + ": only " + posts + " posts hold the tubes up");
        }
        helper.succeed();
    }

    /** Four at once each get a carrier; one sneaks out halfway, one loses the connection, two ride to the end. */
    @GameTest(template = "empty", batch = "tubes", timeoutTicks = 400)
    public static void aPartyRides(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TubeNet net = TubePlot.LOCAL.moved(Vec3.atLowerCornerOf(helper.absolutePos(BlockPos.ZERO).above(60)));
        TubeNets.onTrial = net;
        // They ride out of the test's own ground. Nobody is there to keep that awake.
        ChunkPos at = new ChunkPos(helper.absolutePos(BlockPos.ZERO));
        ChunkPos.rangeClosed(at, 5).forEach(c -> level.setChunkForced(c.x, c.z, true));
        // Not in the level: Sable can't greet a player without a client. A carrier takes them all the same.
        List<ServerPlayer> party = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            GameProfile name = new GameProfile(UUID.randomUUID(), "tube" + i);
            // A FakePlayer never rides anything, but its connection to nobody is what we need.
            ServerPlayer player = new ServerPlayer(level.getServer(), level, name, ClientInformation.createDefault());
            player.connection = new FakePlayer(level, name).connection;
            player.setPos(net.stops().get(0).out());
            party.add(player);
        }
        helper.runAfterDelay(40, () -> {
            for (ServerPlayer player : party) helper.assertTrue(Tubes.send(player, net, 0, 2), "a rider was left behind");
            helper.assertTrue(party.stream().map(ServerPlayer::getVehicle).distinct().count() == 4, "two riders share a carrier");
        });
        helper.runAfterDelay(70, () -> {
            helper.assertTrue(party.stream().allMatch(p -> p.getVehicle() instanceof TubeRideEntity), "somebody fell out");
            party.get(0).setShiftKeyDown(true);
            ServerPlayer gone = party.get(1);
            // What the game calls before it saves them.
            NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(gone));
            helper.assertTrue(gone.position().distanceTo(net.stops().get(2).out()) < 0.1, "whoever drops out wakes up at " + gone.position());
        });
        helper.runAfterDelay(300, () -> {
            for (int i : new int[] {0, 2, 3}) {
                double off = party.get(i).position().distanceTo(net.stops().get(i == 0 ? 1 : 2).feet());
                helper.assertTrue(!party.get(i).isPassenger() && off < 3, "rider " + i + " ends " + off + " blocks from the stop");
            }
            helper.assertTrue(level.getEntities(TubeModule.RIDE.get(), e -> true).isEmpty(), "a carrier is left over");
            ChunkPos.rangeClosed(at, 5).forEach(c -> level.setChunkForced(c.x, c.z, false));
            TubeNets.onTrial = null;
            helper.succeed();
        });
    }
}
