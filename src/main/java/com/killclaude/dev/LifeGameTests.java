package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.meta.Profiles;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.life.Hands;
import com.killclaude.ranch.life.HomePet;
import com.killclaude.ranch.life.Idea;
import com.killclaude.ranch.life.Ideas;
import com.killclaude.ranch.life.Meadow;
import com.killclaude.ranch.life.Shares;
import com.killclaude.ranch.life.Toy;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.rooms.content.hub.RanchSites;
import com.killclaude.rooms.content.hub.RanchSpots;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.SubagentSkin;
import com.killclaude.subagent.Subagents;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The pets at home on the server (docs/RANCH.md §7, §9). The ranch of the real hub is put down for them, without the rest of it. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class LifeGameTests {
    private LifeGameTests() {}

    static void check(GameTestHelper helper, boolean fine, String otherwise) {
        if (!fine) helper.fail(otherwise);
    }

    // ---- Shares -------------------------------------------------------------------------------------

    /** Sixteen places for one to four players, as evenly as it goes, and none empty while somebody would like it. */
    @GameTest(template = "empty")
    public static void lifeSharesAreEven(GameTestHelper helper) {
        for (int[] wants : new int[][] {{3}, {40}, {20, 20}, {20, 2}, {20, 20, 20}, {1, 40, 40}, {20, 20, 20, 20}, {0, 3, 9, 30}, {2, 2, 2, 2}}) {
            int[] got = Shares.split(wants, Shares.AWAKE);
            int all = IntStream.of(got).sum(), wanted = IntStream.of(wants).sum();
            check(helper, all == Math.min(Shares.AWAKE, wanted), all + " places given of " + wanted + " wanted");
            for (int i = 0; i < wants.length; i++) for (int k = 0; k < wants.length; k++) {
                check(helper, got[i] <= wants[i] && (got[i] == wants[i] || got[i] >= got[k] - 1), java.util.Arrays.toString(wants) + " got " + java.util.Arrays.toString(got));
            }
        }
        // Whoever is out stays out while their owner's share lasts, and a new one comes before them.
        UUID a = UUID.randomUUID(), b = UUID.randomUUID();
        Map<UUID, List<String>> homes = new LinkedHashMap<>();
        homes.put(a, IntStream.range(0, 30).mapToObj(i -> "p" + i).toList());
        List<Shares.Who> out = IntStream.range(10, 26).mapToObj(i -> new Shares.Who(a, "p" + i)).toList();
        check(helper, Shares.plan(homes, 18, out, List.of()).awake().equals(Set.copyOf(out)), "somebody was sent in for no reason");
        homes.put(b, List.of("p0", "p1"));
        Shares.Plan plan = Shares.plan(homes, 18, out, List.of(new Shares.Who(a, "p3")));
        check(helper, plan.awake().size() == 16 && plan.awake().contains(new Shares.Who(b, "p0")) && plan.awake().contains(new Shares.Who(a, "p3")), "out are " + plan.awake());
        check(helper, plan.naps().size() == 16 && plan.naps().stream().noneMatch(plan.awake()::contains), "asleep are " + plan.naps());
        helper.succeed();
    }

    /** What a pet is told to do has to be in the model's file, or it stands there with its arms down. */
    @GameTest(template = "empty")
    public static void lifeMovesExist(GameTestHelper helper) {
        try (var in = LifeGameTests.class.getResourceAsStream("/assets/killclaude/animations/entity/subagent.animation.json")) {
            var all = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in)).getAsJsonObject().getAsJsonObject("animations").keySet();
            check(helper, all.containsAll(com.killclaude.ranch.life.Moves.ONCE), "missing: " + com.killclaude.ranch.life.Moves.ONCE.stream().filter(name -> !all.contains(name)).toList());
        } catch (java.io.IOException e) {
            helper.fail(e.toString());
        }
        helper.succeed();
    }

    // ---- A ranch to stand on --------------------------------------------------------------------------

    /** Not before a test asks: whoever sculpts while the classes load has no block tags yet, and the hub's paths go round its flowers. */
    static Site land() {
        return Levels.get(HubLayout.LAND.id(true)).join();
    }

    private static final int WEST = 74, EAST = 154, NORTH = -6, SOUTH = 78;
    private static boolean laid;

    /** The real ranch, where the hub has it, once for all of these tests. The dimension of the hub doesn't exist here. */
    static ServerLevel ranch(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // A test that failed has not taken its players off the ranch, and the pets of the next one would make room for them.
        AABB there = AABB.ofSize(land().world(HubRanch.MIDDLE), 160, 90, 160);
        for (ServerPlayer stayed : List.copyOf(level.players())) if (there.contains(stayed.position())) TestKit.leave(stayed);
        Site land = land();
        BlockPos from = land.world(new BlockPos(WEST, 0, NORTH)), to = land.world(new BlockPos(EAST, 0, SOUTH));
        for (int x = (from.getX() >> 4) - 1; x <= (to.getX() >> 4) + 1; x++) for (int z = (from.getZ() >> 4) - 1; z <= (to.getZ() >> 4) + 1; z++) {
            level.setChunkForced(x, z, true);
            level.getChunk(x, z);
        }
        if (laid) return level;
        laid = true;
        int feet = (int) HubRanch.MIDDLE.y;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int y = feet - 6; y <= feet + 24; y++) for (int z = NORTH; z <= SOUTH; z++) for (int x = WEST; x <= EAST; x++) {
            BlockState want = land.volume.at(x, y, z);
            if (want == null) continue;
            level.setBlock(at.set(land.origin.getX() + x, land.origin.getY() + y, land.origin.getZ() + z), want, Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS);
        }
        return level;
    }

    static ServerPlayer player(ServerLevel level, int pets) {
        ServerPlayer player = TestKit.fakePlayer(level);
        Vec3 at = land().world(HubRanch.MIDDLE);
        player.teleportTo(level, at.x, at.y, at.z, Set.of(), 0, 0);
        Profiles.change(player, Herd.PART, old -> Herd.NONE);
        for (int i = 0; i < pets; i++) Herd.give(player.getUUID(), SubagentKind.values()[i % SubagentKind.values().length], SubagentSkin.values()[(i * 2 + i / 10) % SubagentSkin.GOLD.ordinal()]);
        return player;
    }

    private static Meadow open;

    /** One at a time: a test that failed has not closed its own. */
    static Meadow meadow(ServerLevel level, int built) {
        return meadow(level, one -> one.boost() == null ? one.first() : built);
    }

    static Meadow meadow(ServerLevel level, java.util.function.ToIntFunction<Building> built) {
        if (open != null) open.close();
        return open = new Meadow(level, land().world(Vec3.ZERO), built);
    }

    static List<HomePet> of(Meadow meadow, ServerPlayer player) {
        return meadow.pets().stream().filter(pet -> pet.of(player)).toList();
    }

    static int left(ServerLevel level) {
        AABB all = AABB.ofSize(land().world(HubRanch.MIDDLE), 200, 100, 200);
        return level.getEntitiesOfClass(Entity.class, all, one -> one instanceof HomePet || one instanceof Toy).size();
    }

    /** Ticks it until that is so, then goes on. Fails after so many ticks. */
    static void until(GameTestHelper helper, Meadow meadow, List<ServerPlayer> here, int most, BooleanSupplier done, String what, Runnable then) {
        until(helper, meadow, here, most, done, () -> what, then);
    }

    private static void until(GameTestHelper helper, Meadow meadow, List<ServerPlayer> here, int most, BooleanSupplier done, java.util.function.Supplier<String> what, Runnable then) {
        meadow.tick(here);
        if (done.getAsBoolean()) then.run();
        else if (most <= 0) helper.fail(what.get());
        else helper.runAfterDelay(1, () -> until(helper, meadow, here, most - 1, done, what, then));
    }

    // ---- Whose they are ----------------------------------------------------------------------------------

    /** Everybody's pets on one meadow, only the owner takes one along or opens its bundle, and whoever leaves takes theirs with them. */
    @GameTest(template = "empty", timeoutTicks = 600, batch = "ranch_life_1")
    public static void lifeIsShared(GameTestHelper helper) {
        ServerLevel level = ranch(helper);
        ServerPlayer a = player(level, 20), b = player(level, 20);
        Meadow meadow = meadow(level, 0);
        List<ServerPlayer> both = List.of(a, b);
        until(helper, meadow, both, 20, () -> meadow.ticks() > 5, "", () -> {
            check(helper, of(meadow, a).stream().filter(pet -> pet.seen() != HomePet.Seen.NAP).count() == 8, "of the first are out: " + of(meadow, a).size());
            check(helper, meadow.pets().size() == 16 + HubRanch.BEDS.size(), meadow.pets().size() + " are at home");
            // The same kind in the same skin, twice: one each.
            HomePet hers = of(meadow, b).stream().filter(pet -> pet.seen() != HomePet.Seen.NAP && !pet.wrapped()).findFirst().orElseThrow();
            String key = hers.one().key();
            int petted = Hands.petted;
            a.interactOn(hers, InteractionHand.MAIN_HAND);
            check(helper, Profiles.get(a, Herd.PART).with().isEmpty() && Profiles.get(b, Herd.PART).with().isEmpty(), "somebody took what isn't theirs");
            check(helper, Hands.petted == petted + 1, "it wasn't petted");
            b.setShiftKeyDown(true);
            b.interactOn(hers, InteractionHand.MAIN_HAND);
            check(helper, Hands.petted == petted + 2 && Profiles.get(b, Herd.PART).with().isEmpty(), "a pat took it along");
            b.setShiftKeyDown(false);
            b.interactOn(hers, InteractionHand.MAIN_HAND);
            check(helper, Profiles.get(b, Herd.PART).with().equals(key) && Subagents.body(b) != null, "its owner couldn't take it: " + Profiles.get(b, Herd.PART).with());
            meadow.tick(both);
            check(helper, of(meadow, b).stream().noneMatch(pet -> pet.one().key().equals(key)) && hers.isRemoved(), "it is still at home too");
            check(helper, meadow.pets().stream().filter(pet -> pet.seen() != HomePet.Seen.NAP).count() == 16, "its place stayed empty");
            // A new one for the first, in its bundle.
            Profiles.change(a, Herd.PART, herd -> new Herd(List.of(new Herd.One("fork", "starry", "", true, "", "", "")), "", List.of(), 0, List.of()));
            meadow.tick(both);
            HomePet fresh = of(meadow, a).getFirst();
            check(helper, of(meadow, a).size() == 1 && fresh.wrapped() && fresh.skin() == SubagentSkin.CLAY, "the new one is " + fresh.one());
            b.interactOn(fresh, InteractionHand.MAIN_HAND);
            check(helper, Profiles.get(a, Herd.PART).all().getFirst().wrapped(), "somebody else opened it");
            a.interactOn(fresh, InteractionHand.MAIN_HAND);
            meadow.tick(both);
            check(helper, !fresh.wrapped() && fresh.skin() == SubagentSkin.STARRY, "its owner couldn't open it");
            // Whoever leaves takes theirs along.
            TestKit.leave(b);
            meadow.tick(List.of(a));
            check(helper, meadow.pets().size() == 1 && left(level) == 4, "left behind: " + left(level));
            meadow.close();
            check(helper, left(level) == 0, left(level) + " are left after the ranch closed");
            TestKit.leave(a);
            helper.succeed();
        });
    }

    // ---- What they do -------------------------------------------------------------------------------------

    /** Each thing they may think of begins, two never use one place, and when it ends in the middle nobody is left busy, seated or in the air. */
    @GameTest(template = "empty", timeoutTicks = 20000, batch = "ranch_life_2")
    public static void lifeEndsCleanly(GameTestHelper helper) {
        ServerLevel level = ranch(helper);
        ServerPlayer a = player(level, 34);
        Meadow meadow = meadow(level, 3);
        until(helper, meadow, List.of(a), 10, () -> meadow.ticks() > 3, "", () -> each(helper, meadow, a, new ArrayList<>(Ideas.all())));
    }

    private static void each(GameTestHelper helper, Meadow meadow, ServerPlayer a, List<Idea> left) {
        if (left.isEmpty()) {
            meadow.close();
            check(helper, left(meadow.level) == 0, "left after all of it: " + left(meadow.level));
            TestKit.leave(a);
            helper.succeed();
            return;
        }
        Idea idea = left.removeFirst();
        check(helper, meadow.force(idea.id()), idea.id() + " doesn't begin with sixteen pets");
        int until = meadow.ticks() + 120;
        until(helper, meadow, List.of(a), 130, () -> meadow.ticks() >= until, "", () -> {
            var now = meadow.going().stream().filter(one -> one.id().equals(idea.id())).findFirst().orElse(null);
            List<HomePet> cast = now == null ? List.of() : now.cast();
            // One of them is taken along in the middle of it.
            if (!cast.isEmpty()) {
                Herd.take(a, cast.getFirst().one().key());
                meadow.tick(List.of(a));
                check(helper, cast.getFirst().isRemoved(), idea.id() + " holds on to one that was taken along");
                Herd.take(a, "");
            }
            meadow.stopAll();
            check(helper, meadow.going().isEmpty() && meadow.taken("") == 0, idea.id() + " left places taken");
            for (HomePet pet : meadow.pets()) {
                check(helper, pet.seen() == HomePet.Seen.NAP || !pet.isPassenger() && !pet.propped() && !pet.leaping() && pet.loop().isEmpty() && !pet.isInvisible(), idea.id() + " left " + pet.one().key() + " as it was");
            }
            each(helper, meadow, a, left);
        });
    }

    // ---- Ways ----------------------------------------------------------------------------------------------

    /** From the meadow, the barn and the house a way leads to every place, whatever is built, and not over the play things. */
    @GameTest(template = "empty", timeoutTicks = 400, batch = "ranch_life_3")
    public static void lifeReachesEverything(GameTestHelper helper) {
        ServerLevel level = ranch(helper);
        ServerPlayer a = player(level, 1);
        reach(helper, level, a, 0);
    }

    private static void reach(GameTestHelper helper, ServerLevel level, ServerPlayer a, int built) {
        if (built > Building.TOP) {
            TestKit.leave(a);
            helper.succeed();
            return;
        }
        Meadow meadow = meadow(level, built);
        meadow.tick(List.of(a));
        HomePet pet = meadow.pets().iterator().next();
        Map<String, Vec3> to = new LinkedHashMap<>(RanchSpots.walkable());
        to.put("seesaw_left", HubRanch.SEESAW.add(-2, 0, 0.9));
        to.put("seesaw_right", HubRanch.SEESAW.add(2, 0, 0.9));
        to.put("seesaw_behind", HubRanch.SEESAW.add(0, 0, -1.2));
        for (int i = 0; i < HubRanch.BEDS.size(); i++) to.put("bed_" + i, HubRanch.BEDS.get(i));
        for (Building one : Building.values()) if (one.boost() != null && one != Building.RAILWAY) to.put("before_" + one.id(), RanchSites.of(one).before(1));
        List<String> none = new ArrayList<>();
        for (Vec3 from : List.of(HubRanch.MIDDLE, HubRanch.SEESAW.add(0, 0, -1.2), HubRanch.BEDS.getLast(), RanchSpots.SEWING)) {
            Vec3 start = meadow.floor(meadow.world(from));
            pet.moveTo(start);
            pet.setOnGround(true);
            to.forEach((name, spot) -> {
                if (!pet.reaches(meadow.floor(meadow.world(spot)))) none.add(name + " from " + from);
            });
        }
        meadow.close();
        check(helper, none.isEmpty(), "at level " + built + " no way leads to " + none);
        helper.runAfterDelay(1, () -> reach(helper, level, a, built + 1));
    }

    /** One really walks it, up the stairs of the house too, without a puff. */
    @GameTest(template = "empty", timeoutTicks = 4000, batch = "ranch_life_4")
    public static void lifeWalksThere(GameTestHelper helper) {
        // On a ranch nobody else has built on since.
        laid = false;
        ServerLevel level = ranch(helper);
        ServerPlayer a = player(level, 1);
        Meadow meadow = meadow(level, 3);
        meadow.quiet = true;
        meadow.tick(List.of(a));
        HomePet pet = meadow.pets().iterator().next();
        pet.moveTo(meadow.world(HubRanch.MIDDLE));
        walk(helper, meadow, a, pet, new ArrayList<>(List.of(HubRanch.SEESAW.add(0, 0, -1.2), RanchSpots.SEWING, RanchSpots.KITCHEN, HubRanch.BEDS.getFirst(), RanchSpots.FIELD, RanchSpots.DOCK)));
    }

    private static void walk(GameTestHelper helper, Meadow meadow, ServerPlayer a, HomePet pet, List<Vec3> left) {
        if (left.isEmpty()) {
            meadow.close();
            TestKit.leave(a);
            helper.succeed();
            return;
        }
        Vec3 to = meadow.floor(meadow.world(left.removeFirst()));
        until(helper, meadow, List.of(a), 900, () -> {
            pet.go(to, HomePet.RUN);
            check(helper, !pet.gaveUp(), "it gave up on its way to " + meadow.local(to) + " at " + meadow.local(pet.position()));
            return pet.there(to, 0.5);
        }, () -> "it never came to " + meadow.local(to) + ", it is at " + meadow.local(pet.position()), () -> walk(helper, meadow, a, pet, left));
    }
}
