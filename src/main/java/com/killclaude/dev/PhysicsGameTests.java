package com.killclaude.dev;

import static com.killclaude.dev.TestKit.arena;
import static com.killclaude.dev.TestKit.check;
import static com.killclaude.dev.TestKit.fakePlayer;
import static com.killclaude.dev.TestKit.floor;
import static com.killclaude.dev.TestKit.leave;
import static com.killclaude.dev.TestKit.token;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.DamageEvent;
import com.killclaude.items.tool.Tool;
import com.killclaude.physics.GrabController;
import com.killclaude.physics.KinematicMover;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.PlatformGuard;
import com.killclaude.physics.PhysicsTuning;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What we rely on Sable for: falling, mass, platforms that carry, turntables, floating, and the Tool Use grab. */
@GameTestHolder(KillClaude.MODID)
public final class PhysicsGameTests {
    private PhysicsGameTests() {}

    /** The Sable tests run as one batch, after {@link #clearOldBodies}. */
    private static final String SABLE = "sable";

    /**
     * Where the Sable tests build, high above the origin. Not at the test's own position: the test
     * server puts its structures millions of blocks out, and Sable simulates in 32-bit floats, which
     * that far out cannot move a body by less than a whole block.
     */
    private static final BlockPos SABLE_MASS = new BlockPos(8, 100, 8);
    private static final BlockPos SABLE_PLATFORM = new BlockPos(8, 100, 72);
    private static final BlockPos SABLE_TURNTABLE = new BlockPos(8, 100, 136);
    private static final BlockPos SABLE_FORGETS = new BlockPos(72, 100, 72);
    private static final BlockPos SABLE_TANK = new BlockPos(72, 100, 8);
    /** In the arena dimension (a combat zone), inside the arena's bounds so the player is not sent back to its spawn. */
    private static final BlockPos SABLE_WALKWAY = new BlockPos(-6, 90, -1);
    /** In the arena dimension, clear of the arena and of the walkway. */
    private static final BlockPos SABLE_TOOLS = new BlockPos(40, 110, 40);
    private static final BlockPos SABLE_PUSH = new BlockPos(40, 110, 72);

    /**
     * M1c spike, first question: does Sable run next to our mod at all? A block handed to the bridge
     * must leave the world, become a body, fall, and be removable again.
     */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = SABLE, timeoutTicks = 200)
    public static void sableCrateFalls(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos start = helper.absolutePos(BlockPos.ZERO).above(12);
        level.setBlock(start, Blocks.OAK_PLANKS.defaultBlockState(), 3);
        UUID body = SableBridge.assemble(level, start, start, start, "kc_smoke_crate");
        check(helper, body != null, "Sable assembled nothing");
        check(helper, level.getBlockState(start).isAir(), "the crate block is still in the world after assembly");
        Vec3 before = SableBridge.position(level, body);
        check(helper, before != null, "no position for the new body");
        KillClaude.LOGGER.info("[smoke] sable crate block {} assembled at {}", start, before);
        helper.runAtTickTime(80, () -> {
            Vec3 after = SableBridge.position(level, body);
            KillClaude.LOGGER.info("[smoke] sable crate after 80 ticks: {}", after);
            check(helper, after != null, "the body vanished while falling");
            check(helper, after.y < before.y - 3.0, "the body did not fall: y " + before.y + " -> " + after.y);
            check(helper, SableBridge.removeNamed(level, "kc_smoke_crate") == 1, "could not remove the body");
            check(helper, SableBridge.position(level, body) == null, "the body is still there after removal");
            helper.succeed();
        });
    }

    /**
     * A ride that starts on the lawn, as the carousel of layer 1 does: the flowers and grass that grow in its box stay where
     * they are. Taken along they had nothing under them, broke, and lay about as items at every visit.
     */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = SABLE, timeoutTicks = 200)
    public static void sableLeavesTheFlowersOnTheLawn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos lawn = helper.absolutePos(BlockPos.ZERO).above(6);
        for (BlockPos p : BlockPos.betweenClosed(lawn.offset(-2, 0, -2), lawn.offset(2, 0, 2))) level.setBlock(p, Blocks.GRASS_BLOCK.defaultBlockState(), 3);
        BlockPos tulip = lawn.offset(-2, 1, -2), grass = lawn.offset(2, 1, 2), lilac = lawn.offset(-2, 1, 2), potted = lawn.offset(0, 3, 0);
        level.setBlock(tulip, Blocks.WHITE_TULIP.defaultBlockState(), 3);
        level.setBlock(grass, Blocks.SHORT_GRASS.defaultBlockState(), 3);
        net.minecraft.world.level.block.DoublePlantBlock.placeAt(level, Blocks.LILAC.defaultBlockState(), lilac, 3);
        // The ride: a post, and a flower that grows on it and goes with it.
        level.setBlock(lawn.above(), Blocks.OAK_PLANKS.defaultBlockState(), 3);
        level.setBlock(lawn.above(2), Blocks.GRASS_BLOCK.defaultBlockState(), 3);
        level.setBlock(potted, Blocks.DANDELION.defaultBlockState(), 3);
        AABB around = new AABB(lawn).inflate(8);
        level.getEntitiesOfClass(ItemEntity.class, around).forEach(Entity::discard);
        UUID body = SableBridge.assemble(level, lawn.offset(-2, 1, -2), lawn.offset(2, 4, 2), lawn.above(), "kc_smoke_lawn");
        check(helper, body != null, "Sable assembled nothing");
        KinematicMover.start(level, body, KinematicMover.turntable(Vec3.ZERO, 0.22));
        helper.runAtTickTime(40, () -> {
            int items = level.getEntitiesOfClass(ItemEntity.class, around).size();
            KillClaude.LOGGER.info("[smoke] lawn under a ride: tulip {}, grass {}, lilac {} and {}, {} items lying about", level.getBlockState(tulip).getBlock(), level.getBlockState(grass).getBlock(),
                    level.getBlockState(lilac).getBlock(), level.getBlockState(lilac.above()).getBlock(), items);
            check(helper, level.getBlockState(tulip).is(Blocks.WHITE_TULIP) && level.getBlockState(grass).is(Blocks.SHORT_GRASS), "the ride took the flowers of the lawn with it");
            check(helper, level.getBlockState(lilac).is(Blocks.LILAC) && level.getBlockState(lilac.above()).is(Blocks.LILAC), "the ride took the lilac, or half of it");
            check(helper, level.getBlockState(lawn.above()).isAir() && level.getBlockState(potted).isAir(), "the ride left its own blocks behind");
            check(helper, items == 0, items + " items lie where the ride was built");
            SableBridge.removeNamed(level, "kc_smoke_lawn");
            helper.succeed();
        });
    }

    private static final BlockPos SABLE_SEAT = new BlockPos(72, 100, 72);

    /**
     * Six decks resting flush in their holes, as every lift does, must not cost Sable a contact for every pair of blocks.
     * Against the same six hanging free they took 80 times as long before {@link SableBridge#slim}, and take 15 times as long with it.
     */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "sable_seat", timeoutTicks = 600)
    public static void sableSeatedPlatformsAreCheap(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        String owner = "test/seat";
        SableBridge.removeAll(level);
        keepLoaded(level, SABLE_SEAT, true);
        long[] from = {0};
        // The quickest substep: whatever else the machine is doing only ever adds to it.
        long[] best = {0};
        SableBridge.PhysicsTick before = (at, seconds) -> { if (at == level) from[0] = System.nanoTime(); };
        SableBridge.PhysicsTick after = (at, seconds) -> { if (at == level) best[0] = Math.min(best[0], System.nanoTime() - from[0]); };
        SableBridge.onPrePhysicsTick(before);
        SableBridge.onPostPhysicsTick(after);
        // The first round only warms the code up.
        boolean[] seated = {true, false, true};
        double[] cost = new double[3];
        for (int i = 0; i < 3; i++) {
            int round = i;
            helper.runAtTickTime(2 + round * 150, () -> {
                // All of them: an earlier run that was cut short leaves its own, and they come back with their chunks.
                SableBridge.removeAll(level);
                decks(level, owner, seated[round]);
            });
            helper.runAtTickTime(42 + round * 150, () -> best[0] = Long.MAX_VALUE - round);
            helper.runAtTickTime(142 + round * 150, () -> cost[round] = best[0] / 1.0e3);
        }
        helper.runAtTickTime(460, () -> {
            KillClaude.LOGGER.info("[smoke] six decks, microseconds of physics per substep: hanging free {}, seated {}", cost[1], cost[2]);
            check(helper, cost[2] < cost[1] * 35, "decks in their holes cost " + cost[2] + " microseconds a substep, and " + cost[1] + " hanging free");
            PhysicsRegistry.remove(level, owner);
            keepLoaded(level, SABLE_SEAT, false);
            helper.succeed();
        });
    }

    /**
     * The three lifts of Moving Parts, built in a place that others have just left, as they are when a level wakes again.
     * What was left of the old ones stuck to them as invisible walls, and each time a lift came down it slammed into its
     * hole: 1500 sounds in this time, and up to 487 in one go in james's game, with dust for each.
     */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "sable_lifts", timeoutTicks = 1000)
    public static void sableLiftsComeDownQuietly(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        String owner = "test/lifts";
        // The hall from z 128 on, at x 0 and z 0 of the test world.
        BlockPos hall = new BlockPos(0, 90, -128);
        keepLoaded(level, SABLE_MASS, true);
        SableBridge.removeAll(level);
        Site site = Levels.get("moving_parts").join();
        for (BlockPos p : BlockPos.betweenClosed(-16, -3, 128, 16, 30, 160)) level.setBlock(hall.offset(p), site.volume.at(p.getX(), p.getY(), p.getZ()), 2);
        // Only here: every finished test has a humming beacon.
        AABB near = new AABB(-16, 80, 0, 17, 125, 33);
        int[] sounds = {0};
        List<UUID> lifts = new java.util.ArrayList<>();
        Consumer<PlayLevelSoundEvent.AtPosition> count = event -> { if (event.getLevel() == level && near.contains(event.getPosition())) sounds[0]++; };
        helper.runAtTickTime(5, () -> {
            for (int i = 0; i < 3; i++) {
                BlockPos from = SABLE_MASS.offset(i * 10, 40, 0), to = from.offset(6, 1, 6);
                for (BlockPos p : BlockPos.betweenClosed(from, to)) level.setBlock(p, Blocks.STONE.defaultBlockState(), 2);
                PhysicsRegistry.track(level, owner, SableBridge.assemble(level, from, to, from, null));
            }
            PhysicsRegistry.remove(level, owner);
            NeoForge.EVENT_BUS.addListener(PlayLevelSoundEvent.AtPosition.class, count);
            for (String id : List.of("lift_a", "lift_b", "lift_c")) {
                Site.Body body = site.bodies.get(id);
                BlockPos from = hall.offset(body.from()), to = hall.offset(body.to());
                UUID lift = PhysicsRegistry.track(level, owner, SableBridge.assemble(level, from, to, from, null));
                SableBridge.setMass(level, lift, body.mass());
                KinematicMover.start(level, lift, body.path());
                // As in a level: what stands under them while they are up must never be in their way down.
                PlatformGuard.watch(level, lift, from, to, 0.05, 9);
                lifts.add(lift);
            }
        });
        helper.runAtTickTime(120, () -> check(helper, PlatformGuard.standing(level, lifts.get(0)) > 0, "the lift of Moving Parts that leaves a hole in the floor has no guard under it"));
        // Four times up and down.
        helper.runAtTickTime(850, () -> {
            NeoForge.EVENT_BUS.unregister(count);
            KillClaude.LOGGER.info("[smoke] three lifts in their holes: {} sounds", sounds[0]);
            PhysicsRegistry.remove(level, owner);
            keepLoaded(level, SABLE_MASS, false);
            check(helper, sounds[0] < 20, "the lifts of Moving Parts knock against the level: " + sounds[0] + " sounds");
            helper.succeed();
        });
    }

    private static final BlockPos SABLE_GUARD = new BlockPos(72, 100, 136);

    /**
     * A lift in a hole in the floor, and a crate that is pushed at the hole for as long as the lift is away: it must never
     * get into the hole or under the deck, and the lift must come back down to where it started, twice. Without the
     * guard the crate lies in the hole after one round and the lift rests on it, most of a block too high.
     */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = SABLE, timeoutTicks = 500)
    public static void sableNothingGetsUnderALift(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        String owner = "test/guard";
        PhysicsRegistry.remove(level, owner);
        BlockPos min = SABLE_GUARD, max = min.offset(2, 0, 2);
        keepLoaded(level, min, true);
        for (BlockPos p : BlockPos.betweenClosed(min.offset(-5, -1, -5), max.offset(5, 8, 5))) level.setBlock(p, (p.getY() <= min.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 3);
        UUID[] made = new UUID[2];
        Vec3[] start = new Vec3[1];
        // What an earlier run that failed left here comes out of storage with the chunks, a few ticks on.
        helper.runAtTickTime(5, () -> {
            SableBridge.removeInside(level, new AABB(min.offset(-6, -2, -6).getCenter(), max.offset(6, 9, 6).getCenter()));
            for (BlockPos p : BlockPos.betweenClosed(min, max)) level.setBlock(p, Blocks.SMOOTH_STONE.defaultBlockState(), 3);
            made[0] = PhysicsRegistry.track(level, owner, SableBridge.assemble(level, min, max, min, "kc_smoke_guarded"));
            check(helper, made[0] != null, "Sable assembled no deck");
            SableBridge.setMass(level, made[0], 100.0);
            start[0] = SableBridge.position(level, made[0]);
            // 2 s wait, 2.5 s up, 2 s wait, 2.5 s down: 179 ticks a round.
            KinematicMover.start(level, made[0], KinematicMover.shuttle(new Vec3(0, 0.05, 0), new Vec3(0, 5, 0), 2.0, 2.0));
            PlatformGuard.watch(level, made[0], min, max, 0.05, 5);
            made[1] = block(level, min.offset(-2, 1, 1), com.killclaude.rooms.block.RoomBlocks.PUSH_CRATE.get(), owner);
            SableBridge.setMass(level, made[1], 0.5);
        });
        int[] t = {0};
        double[] furthest = {-1e9}, lowest = {1e9};
        helper.onEachTick(() -> {
            if (++t[0] < 50 || t[0] > 405) return;
            Vec3 lift = SableBridge.position(level, made[0]), at = SableBridge.position(level, made[1]);
            if (lift == null || at == null) return;
            // Only while the lift is away: once it is down again, a crate that is pushed goes on board, as it should.
            if (lift.y > start[0].y + 1.2) SableBridge.steer(level, made[1], new Vec3(3, 0, 0), 0.5, false, 0);
            furthest[0] = Math.max(furthest[0], at.x);
            lowest[0] = Math.min(lowest[0], at.y);
        });
        helper.runAtTickTime(93, () -> {
            KillClaude.LOGGER.info("[smoke] guarded lift at the top: deck {} crate {} guard blocks {}", SableBridge.position(level, made[0]), SableBridge.position(level, made[1]), PlatformGuard.standing(level, made[0]));
            check(helper, PlatformGuard.standing(level, made[0]) >= 9 * 3, "only " + PlatformGuard.standing(level, made[0]) + " guard blocks under a lift that is up");
            check(helper, level.getBlockState(min).is(com.killclaude.rooms.block.RoomBlocks.PLATFORM_GUARD.get()), "the hole the lift left is open");
        });
        for (int round = 1; round <= 2; round++) {
            int at = round * 179 + 25;
            helper.runAtTickTime(at, () -> {
                Vec3 now = SableBridge.position(level, made[0]);
                KillClaude.LOGGER.info("[smoke] guarded lift down again after {} ticks: deck {} crate {} furthest in {} lowest {}", at, now, SableBridge.position(level, made[1]), furthest[0], lowest[0]);
                check(helper, now != null && Math.abs(now.y - start[0].y - 0.05) < 0.1, "the lift did not come back down: " + now + ", started at " + start[0]);
                check(helper, PlatformGuard.standing(level, made[0]) == 0, PlatformGuard.standing(level, made[0]) + " guard blocks under a lift that is down");
            });
        }
        helper.runAtTickTime(410, () -> {
            Vec3 at = SableBridge.position(level, made[1]);
            check(helper, at != null && lowest[0] > min.getY() + 1.2, "the crate got into the lift's hole: as low as " + lowest[0]);
            // Half a block in, for the moment the deck is over an open cell, and out again.
            check(helper, furthest[0] < min.getX() + 0.6 && at.x < min.getX() - 0.4, "the crate got under the lift: as far as " + furthest[0] + ", and is at " + at);
            PhysicsRegistry.remove(level, owner);
        });
        helper.runAtTickTime(415, () -> {
            for (BlockPos p : BlockPos.betweenClosed(min, max.above(6))) check(helper, !level.getBlockState(p).is(com.killclaude.rooms.block.RoomBlocks.PLATFORM_GUARD.get()), "a guard block is left at " + p);
            keepLoaded(level, min, false);
            helper.succeed();
        });
    }

    private static void decks(ServerLevel level, String owner, boolean seated) {
        for (BlockPos p : BlockPos.betweenClosed(SABLE_SEAT.offset(-1, -1, -1), SABLE_SEAT.offset(19, 0, 12))) level.setBlock(p, (seated ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2);
        for (int i = 0; i < 6; i++) {
            BlockPos a = SABLE_SEAT.offset(i % 3 * 7, 0, i / 3 * 7), b = a.offset(4, 0, 4);
            for (BlockPos p : BlockPos.betweenClosed(a, b)) level.setBlock(p, Blocks.STONE.defaultBlockState(), 2);
            UUID deck = PhysicsRegistry.track(level, owner, SableBridge.assemble(level, a, b, a, null));
            SableBridge.setMass(level, deck, 100);
            KinematicMover.start(level, deck, KinematicMover.turntable(new Vec3(0, 0.05, 0), 0));
        }
    }

    /** Bodies saved by an earlier, failed run would collide with this one's. */
    @BeforeBatch(batch = SABLE)
    public static void clearOldBodies(ServerLevel level) {
        int removed = SableBridge.removeAll(level);
        if (removed > 0) KillClaude.LOGGER.info("[smoke] removed {} bodies left by an earlier run", removed);
    }

    /**
     * Sable gives the place of a removed body to the next one. A crate dropped on the next one must neither
     * land on what stood on the old one, nor fall through.
     */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = SABLE, timeoutTicks = 200)
    public static void sableForgetsRemovedBodies(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        String owner = "test/forgets";
        PhysicsRegistry.remove(level, owner);
        BlockPos at = SABLE_FORGETS;
        keepLoaded(level, at, true);
        UUID[] crate = new UUID[1], platform = new UUID[1];
        Vec3[] floor = new Vec3[1];
        plate(helper, at, owner);
        helper.runAtTickTime(5, () -> post(level, owner, at));
        helper.runAtTickTime(40, () -> {
            PhysicsRegistry.remove(level, owner);
            platform[0] = plate(helper, at, owner);
            floor[0] = SableBridge.toBody(level, platform[0], at.getCenter());
        });
        // Something high in the corner, because Sable looks no further than a body's own box.
        helper.runAtTickTime(45, () -> post(level, owner, at.offset(-2, 0, -2)));
        helper.runAtTickTime(50, () -> crate[0] = block(level, at.above(24), Blocks.OAK_PLANKS, owner));
        helper.runAtTickTime(140, () -> {
            // Measured on the platform, which sinks a little under a post in its corner.
            Vec3 lies = SableBridge.toBody(level, platform[0], SableBridge.position(level, crate[0])).subtract(floor[0]);
            PhysicsRegistry.remove(level, owner);
            int items = level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(30)).size();
            keepLoaded(level, at, false);
            check(helper, items == 0, items + " items lie about");
            check(helper, Math.abs(lies.y - 1) < 0.3, "the crate lies at " + lies + " on the platform");
            helper.succeed();
        });
    }

    /** Twenty blocks up from here on the platform. */
    private static void post(ServerLevel level, String owner, BlockPos at) {
        BlockPos on = BlockPos.containing(SableBridge.toBody(level, PhysicsRegistry.bodies(level, owner).iterator().next(), at.getCenter()));
        for (int up = 1; up <= 20; up++) level.setBlock(on.above(up), Blocks.OAK_PLANKS.defaultBlockState(), 3);
    }

    /** A platform five wide, held in the air. */
    private static UUID plate(GameTestHelper helper, BlockPos at, String owner) {
        ServerLevel level = helper.getLevel();
        BlockPos low = at.offset(-2, 0, -2), high = at.offset(2, 0, 2);
        for (BlockPos pos : BlockPos.betweenClosed(low, high)) level.setBlock(pos, Blocks.OAK_PLANKS.defaultBlockState(), 3);
        UUID plate = PhysicsRegistry.track(level, owner, SableBridge.assemble(level, low, high, at, null));
        check(helper, plate != null, "Sable assembled nothing");
        // Lighter than its blocks, like most platforms.
        SableBridge.setMass(level, plate, 5);
        KinematicMover.start(level, plate, KinematicMover.hold());
        return plate;
    }

    /**
     * Room kit question: can we set a body's mass, so every skin of a prop weighs the same? A plank
     * block and an iron block are both set to mass 5; the same push must then move them equally, and
     * ten times less than an untouched plank block (mass 0.5).
     */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = SABLE, timeoutTicks = 100)
    public static void sableMassOverride(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        String owner = "test/mass";
        PhysicsRegistry.remove(level, owner);
        BlockPos at = SABLE_MASS;
        keepLoaded(level, at, true);
        UUID plain = block(level, at, Blocks.OAK_PLANKS, owner);
        UUID wood = block(level, at.offset(6, 0, 0), Blocks.OAK_PLANKS, owner);
        UUID iron = block(level, at.offset(12, 0, 0), Blocks.IRON_BLOCK, owner);
        double plainMass = SableBridge.mass(level, plain);
        double ironMass = SableBridge.mass(level, iron);
        check(helper, SableBridge.setMass(level, wood, 5.0), "setMass refused the plank body");
        check(helper, SableBridge.setMass(level, iron, 5.0), "setMass refused the iron body");
        KillClaude.LOGGER.info("[smoke] sable mass: plank {} iron {} -> both set to {} / {}", plainMass, ironMass,
                SableBridge.mass(level, wood), SableBridge.mass(level, iron));
        check(helper, Math.abs(SableBridge.mass(level, wood) - 5.0) < 1.0e-6, "plank body mass reads " + SableBridge.mass(level, wood));
        check(helper, Math.abs(SableBridge.mass(level, iron) - 5.0) < 1.0e-6, "iron body mass reads " + SableBridge.mass(level, iron));
        helper.runAtTickTime(2, () -> {
            for (UUID body : new UUID[] {plain, wood, iron}) SableBridge.applyImpulse(level, body, new Vec3(1.0, 0.0, 0.0));
        });
        helper.runAtTickTime(4, () -> {
            double vPlain = SableBridge.velocity(level, plain).x;
            double vWood = SableBridge.velocity(level, wood).x;
            double vIron = SableBridge.velocity(level, iron).x;
            KillClaude.LOGGER.info("[smoke] sable mass: same impulse -> speed plain {} wood(5) {} iron(5) {}", vPlain, vWood, vIron);
            check(helper, vWood > 0.05, "the impulse did not move the mass-5 plank body");
            check(helper, Math.abs(vWood - vIron) < 0.15 * vWood, "two bodies set to the same mass moved differently: " + vWood + " vs " + vIron);
            double expected = 5.0 / plainMass;
            check(helper, Math.abs(vPlain / vWood - expected) < 0.2 * expected,
                    "mass override is not what the solver uses: speed ratio " + (vPlain / vWood) + ", expected " + expected);
            PhysicsRegistry.remove(level, owner);
            keepLoaded(level, at, false);
            helper.succeed();
        });
    }

    /**
     * A driven platform must follow its path, stay level, and carry what stands on it: a loose crate
     * and an idle Token. Answers "do our enemies stand on moving bodies" for the server side.
     */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = SABLE, timeoutTicks = 200)
    public static void sablePlatformCarries(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        String owner = "test/platform";
        PhysicsRegistry.remove(level, owner);
        BlockPos min = SABLE_PLATFORM;
        keepLoaded(level, min, true);
        BlockPos max = min.offset(4, 0, 4);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) level.setBlock(pos, Blocks.SMOOTH_STONE.defaultBlockState(), 3);
        UUID deck = PhysicsRegistry.track(level, owner, SableBridge.assemble(level, min, max, min, "kc_smoke_deck"));
        check(helper, deck != null, "Sable assembled no deck");
        SableBridge.setMass(level, deck, 100.0);
        Vec3 home = SableBridge.position(level, deck);
        // 1 s wait, 2 s to cross 8 blocks, 1 s wait: at tick 70 it rests at the far end.
        Vec3 travel = new Vec3(8.0, 0.0, 0.0);
        check(helper, KinematicMover.start(level, deck, KinematicMover.shuttle(Vec3.ZERO, travel, 4.0, 1.0)), "could not start the path");
        UUID crate = block(level, min.offset(1, 2, 1), Blocks.OAK_PLANKS, owner);
        Entity[] token = {null};
        helper.runAtTickTime(2, () -> {
            token[0] = BuiltInRegistries.ENTITY_TYPE.get(KcIds.TOKEN).create(level);
            token[0].moveTo(home.x + 1.0, home.y + 0.6, home.z + 1.0, 0f, 0f);
            level.addFreshEntity(token[0]);
        });
        helper.runAtTickTime(18, () -> {
            KillClaude.LOGGER.info("[smoke] sable platform before the run: deck {} crate {} token {} onGround {} riding {}", SableBridge.position(level, deck),
                    SableBridge.position(level, crate), token[0].position(), token[0].onGround(), deck.equals(SableBridge.bodyUnder(token[0])));
            check(helper, home.distanceTo(SableBridge.position(level, deck)) < 0.1, "the deck did not hold still while waiting, with a crate and a Token landing on it");
        });
        helper.runAtTickTime(40, () -> KillClaude.LOGGER.info("[smoke] sable platform mid run: deck {} speed {} token {}",
                SableBridge.position(level, deck), SableBridge.velocity(level, deck), token[0].position()));
        helper.runAtTickTime(72, () -> {
            Vec3 at = SableBridge.position(level, deck);
            Vec3 crateAt = SableBridge.position(level, crate);
            Vec3 tokenAt = token[0].position();
            KillClaude.LOGGER.info("[smoke] sable platform after the run: deck {} tilt {} crate {} token {} onGround {} riding {}", at,
                    SableBridge.tilt(level, deck), crateAt, tokenAt, token[0].onGround(), deck.equals(SableBridge.bodyUnder(token[0])));
            check(helper, at != null && at.distanceTo(home.add(travel)) < 0.15, "the deck is not at the end of its path: " + at + ", expected " + home.add(travel));
            check(helper, SableBridge.tilt(level, deck) < 0.03, "the deck tilted: " + SableBridge.tilt(level, deck) + " rad");
            check(helper, crateAt != null && Math.abs(crateAt.x - at.x) < 2.5 && Math.abs(crateAt.z - at.z) < 2.5 && crateAt.y > at.y,
                    "the crate did not ride the deck: crate " + crateAt + ", deck " + at);
            check(helper, token[0].isAlive() && Math.abs(tokenAt.x - at.x) < 2.6 && Math.abs(tokenAt.z - at.z) < 2.6 && Math.abs(tokenAt.y - (at.y + 0.5)) < 0.3,
                    "the Token did not ride the deck: Token " + tokenAt + ", deck " + at);
            token[0].discard();
            PhysicsRegistry.remove(level, owner);
            check(helper, !SableBridge.exists(level, deck) && !SableBridge.exists(level, crate), "PhysicsRegistry.remove left a body behind");
            check(helper, !KinematicMover.isPlatform(level, deck), "the mover still drives a removed deck");
            keepLoaded(level, min, false);
            helper.succeed();
        });
    }

    /** A turntable must turn at the rate its path says, on the spot and level. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = SABLE, timeoutTicks = 150)
    public static void sableTurntableTurns(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        String owner = "test/turntable";
        PhysicsRegistry.remove(level, owner);
        BlockPos min = SABLE_TURNTABLE;
        keepLoaded(level, min, true);
        BlockPos max = min.offset(4, 0, 4);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) level.setBlock(pos, Blocks.SMOOTH_STONE.defaultBlockState(), 3);
        UUID deck = PhysicsRegistry.track(level, owner, SableBridge.assemble(level, min, max, min, "kc_smoke_turntable"));
        check(helper, deck != null, "Sable assembled no deck");
        Vec3 home = SableBridge.position(level, deck);
        KinematicMover.start(level, deck, KinematicMover.turntable(Vec3.ZERO, 1.0));
        // A push sideways mid-turn: the mover has to bring a turned body back in world space.
        helper.runAtTickTime(30, () -> SableBridge.addVelocity(level, deck, new Vec3(3.0, 0.0, 0.0)));
        helper.runAtTickTime(60, () -> {
            // 60 ticks at 1 rad/s is 3 rad; the test's tick count and the physics clock can be a tick or two apart.
            double yaw = SableBridge.yaw(level, deck);
            Vec3 at = SableBridge.position(level, deck);
            KillClaude.LOGGER.info("[smoke] sable turntable after 60 ticks: yaw {} tilt {} drift {}", yaw, SableBridge.tilt(level, deck), at.distanceTo(home));
            check(helper, Math.abs(yaw - 3.0) < 0.15, "turntable yaw is " + yaw + ", expected about 3.0");
            check(helper, at.distanceTo(home) < 0.1, "turntable drifted " + at.distanceTo(home) + " blocks");
            check(helper, SableBridge.tilt(level, deck) < 0.03, "turntable tilted " + SableBridge.tilt(level, deck) + " rad");
            PhysicsRegistry.remove(level, owner);
            keepLoaded(level, min, false);
            helper.succeed();
        });
    }

    /**
     * Room kit question: do our walking enemies path on a body? A Token and a (fake, motionless)
     * player stand 9 blocks apart on a held deck in the arena dimension, which is a combat
     * zone. The Token must cross the deck to the player. Further than its 4-block direct-steer
     * range, so the path navigator has to find the way.
     */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = SABLE, timeoutTicks = 400)
    public static void sableWalkerOnBody(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerLevel level = server.getLevel(KcIds.ARENA);
        check(helper, level != null, "arena dimension missing");
        String owner = "test/walker";
        PhysicsRegistry.remove(level, owner);
        BlockPos min = SABLE_WALKWAY;
        keepLoaded(level, min, true);
        BlockPos max = min.offset(12, 0, 2);
        // The stand-in arena dimension may have terrain up here.
        for (BlockPos pos : BlockPos.betweenClosed(min.offset(-2, -2, -2), max.offset(2, 4, 2))) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) level.setBlock(pos, Blocks.SMOOTH_STONE.defaultBlockState(), 3);
        UUID deck = PhysicsRegistry.track(level, owner, SableBridge.assemble(level, min, max, min, "kc_smoke_walkway"));
        check(helper, deck != null, "Sable assembled no deck");
        SableBridge.setMass(level, deck, 100.0);
        KinematicMover.start(level, deck, KinematicMover.hold());
        Vec3 home = SableBridge.position(level, deck);
        double top = home.y + 0.5;

        ServerPlayer player = fakePlayer(helper.getLevel());
        Vec3 stand = new Vec3(home.x + 4.5, top, home.z);
        player.teleportTo(level, stand.x, stand.y, stand.z, Set.of(), 90f, 0f);
        player.hasChangedDimension();
        helper.onEachTick(() -> {
            if (player.hasDisconnected() || player.isRemoved()) return;
            player.doTick();
            // No client moves this player, and without one it sinks through the deck: pin it in place.
            player.setPos(stand);
            player.setDeltaMovement(Vec3.ZERO);
        });
        Entity[] token = {null};
        double[] startGap = {0};
        helper.runAtTickTime(5, () -> {
            token[0] = BuiltInRegistries.ENTITY_TYPE.get(KcIds.TOKEN).create(level);
            token[0].moveTo(home.x - 4.5, top + 0.1, home.z, -90f, 0f);
            level.addFreshEntity(token[0]);
            startGap[0] = token[0].distanceTo(player);
        });
        for (int tick = 40; tick <= 200; tick += 40) {
            helper.runAtTickTime(tick, () -> {
                if (token[0] instanceof com.killclaude.enemy.KcEnemyEntity enemy) {
                    KillClaude.LOGGER.info("[smoke] sable walker: token {} state {} onGround {} navDone {} riding {} gap {}", enemy.position(),
                            enemy.getEnemyState(), enemy.onGround(), enemy.getNavigation().isDone(), deck.equals(SableBridge.bodyUnder(enemy)),
                            enemy.distanceTo(player));
                }
            });
        }
        helper.runAtTickTime(200, () -> {
            double gap = token[0].distanceTo(player);
            boolean onDeck = Math.abs(token[0].getY() - top) < 0.3;
            KillClaude.LOGGER.info("[smoke] sable walker result: gap {} -> {}, on deck {}, deck drift {}", startGap[0], gap, onDeck,
                    SableBridge.position(level, deck).distanceTo(home));
            token[0].discard();
            PhysicsRegistry.remove(level, owner);
            server.getPlayerList().remove(player);
            keepLoaded(level, min, false);
            check(helper, onDeck, "the Token left the deck: y " + token[0].getY() + ", deck top " + top);
            check(helper, gap < 3.0, "the Token did not walk across the body to the player: gap " + startGap[0] + " -> " + gap);
            helper.succeed();
        });
    }

    /**
     * Room kit question: does buoyancy work? A wooden crate and an iron block are dropped into a
     * glass tank of water four deep. The crate must end up floating at the surface.
     */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = SABLE, timeoutTicks = 400)
    public static void sableBuoyancy(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        String owner = "test/buoyancy";
        PhysicsRegistry.remove(level, owner);
        BlockPos floor = SABLE_TANK;
        keepLoaded(level, floor, true);
        BlockPos outer = floor.offset(6, 4, 6);
        for (BlockPos pos : BlockPos.betweenClosed(floor, outer)) level.setBlock(pos, Blocks.GLASS.defaultBlockState(), 3);
        for (BlockPos pos : BlockPos.betweenClosed(floor.offset(1, 1, 1), outer.offset(-1, 0, -1))) level.setBlock(pos, Blocks.WATER.defaultBlockState(), 3);
        double bottom = floor.getY() + 1.0;
        double surface = floor.getY() + 5.0;
        UUID crate = block(level, floor.offset(2, 8, 2), Blocks.OAK_PLANKS, owner);
        UUID iron = block(level, floor.offset(4, 8, 4), Blocks.IRON_BLOCK, owner);
        for (int tick = 60; tick <= 300; tick += 60) {
            helper.runAtTickTime(tick, () -> KillClaude.LOGGER.info("[smoke] sable buoyancy: surface y {} bottom y {} | crate {} | iron {}", surface, bottom,
                    SableBridge.position(level, crate), SableBridge.position(level, iron)));
        }
        helper.runAtTickTime(300, () -> {
            Vec3 crateAt = SableBridge.position(level, crate);
            Vec3 ironAt = SableBridge.position(level, iron);
            PhysicsRegistry.remove(level, owner);
            for (BlockPos pos : BlockPos.betweenClosed(floor, outer)) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            keepLoaded(level, floor, false);
            check(helper, crateAt != null && ironAt != null, "a body vanished in the tank");
            // Resting on the tank floor a block's centre is at bottom + 0.5.
            check(helper, crateAt.y > surface - 1.2, "the wooden crate did not float: y " + crateAt.y + ", surface " + surface);
            helper.succeed();
        });
    }

    /** One block turned into a loose body. */
    /**
     * M1c slices 1 and 2 (COMBAT §2.7a), in the arena dimension because damage only counts in a
     * combat zone. A fake player grabs a crate with Tool Use and it must come to the hold point; the
     * throw must hurt a Token through the pipeline, as a capped {@code PHYSICS} hit credited to the
     * thrower; an iron block is too heavy to grab; and walking into a crate must slide it.
     */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = SABLE, timeoutTicks = 300)
    public static void sableToolUse(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerLevel level = server.getLevel(KcIds.ARENA);
        check(helper, level != null, "arena dimension missing");
        String owner = "test/tool_use";
        PhysicsRegistry.remove(level, owner);
        BlockPos min = SABLE_TOOLS;
        keepLoaded(level, min, true);
        for (BlockPos pos : BlockPos.betweenClosed(min.offset(-3, -2, -3), min.offset(18, 6, 7))) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        for (BlockPos pos : BlockPos.betweenClosed(min.offset(-1, -1, 0), min.offset(15, -1, 4))) level.setBlock(pos, Blocks.STONE.defaultBlockState(), 3);

        ServerPlayer player = fakePlayer(helper.getLevel());
        UUID id = player.getUUID();
        Vec3[] stand = {new Vec3(min.getX() + 1.5, min.getY(), min.getZ() + 2.5)};
        // Where the player looks. Set every tick: a player with no client behind it does not keep its rotation.
        Vec3[] aim = {stand[0].add(8.0, 1.62, 0.0)};
        player.teleportTo(level, stand[0].x, stand[0].y, stand[0].z, Set.of(), -90f, 0f);
        player.hasChangedDimension();
        helper.onEachTick(() -> {
            if (player.hasDisconnected() || player.isRemoved()) return;
            player.doTick();
            player.setPos(stand[0]);
            player.setDeltaMovement(Vec3.ZERO);
            player.lookAt(EntityAnchorArgument.Anchor.EYES, aim[0]);
        });
        AtomicInteger physicsHits = new AtomicInteger();
        double[] physicsDamage = {0};
        Combat.api().registerTrigger(TriggerType.ON_HIT, ctx -> {
            if (ctx.owner().getUUID().equals(id) && ctx.damage() != null && ctx.damage().kind == DamageEvent.Kind.PHYSICS) {
                physicsHits.incrementAndGet();
                physicsDamage[0] = ctx.damage().amount;
            }
        });

        UUID crate = block(level, min.offset(6, 0, 2), Blocks.OAK_PLANKS, owner);
        check(helper, crate != null, "Sable assembled no crate");
        helper.runAtTickTime(5, () -> {
            aim[0] = SableBridge.position(level, crate);
            player.lookAt(EntityAnchorArgument.Anchor.EYES, aim[0]);
            check(helper, GrabController.grab(player), "Tool Use did not grab a crate 5 blocks away, mass " + SableBridge.mass(level, crate));
            check(helper, crate.equals(GrabController.held(player)), "the player does not hold the crate after a grab");
        });
        helper.runAtTickTime(10, () -> aim[0] = player.getEyePosition().add(8.0, 0.0, 0.0));
        helper.runAtTickTime(45, () -> {
            Vec3 point = player.getEyePosition().add(player.getLookAngle().scale(PhysicsTuning.HOLD_DISTANCE));
            Vec3 at = SableBridge.position(level, crate);
            KillClaude.LOGGER.info("[smoke] tool use: held crate at {}, hold point {}, gap {}", at, point, at.distanceTo(point));
            check(helper, at.distanceTo(point) < 0.6, "the held crate is " + at.distanceTo(point) + " from its hold point");
        });
        LivingEntity[] token = {null};
        float[] healthBefore = {0};
        helper.runAtTickTime(58, () -> {
            Entity made = BuiltInRegistries.ENTITY_TYPE.get(KcIds.TOKEN).create(level);
            check(helper, made instanceof LivingEntity, "could not create a Token");
            // Far enough that it cannot walk into the held crate before the throw.
            made.moveTo(min.getX() + 12.5, min.getY(), min.getZ() + 2.5, 90f, 0f);
            level.addFreshEntity(made);
            token[0] = (LivingEntity) made;
        });
        helper.runAtTickTime(59, () -> {
            aim[0] = token[0].getBoundingBox().getCenter();
            healthBefore[0] = token[0].getHealth();
        });
        helper.runAtTickTime(62, () -> {
            // Over its head: the crate drops on the way, and one aimed at a small enemy's middle skids along the floor first.
            aim[0] = token[0].position().add(0.0, 1.5, 0.0);
            player.lookAt(EntityAnchorArgument.Anchor.EYES, aim[0]);
            check(helper, GrabController.launch(player), "launch found nothing held");
            check(helper, GrabController.held(player) == null, "the crate is still held after the launch");
        });
        helper.runAtTickTime(63, () -> KillClaude.LOGGER.info("[smoke] tool use: thrown crate speed {}", SableBridge.velocity(level, crate)));
        helper.runAtTickTime(90, () -> {
            float lost = healthBefore[0] - token[0].getHealth();
            KillClaude.LOGGER.info("[smoke] tool use: token lost {} HP to the crate, {} PHYSICS hits credited to the thrower, last amount {}",
                    lost, physicsHits.get(), physicsDamage[0]);
            check(helper, lost > 0.5f, "the thrown crate did not hurt the Token (lost " + lost + ")");
            check(helper, lost <= PhysicsTuning.DAMAGE_CAP_ENEMY + 0.01, "the crate took " + lost + " HP, over the cap");
            check(helper, physicsHits.get() >= 1, "the hit was not credited to the thrower as a PHYSICS hit");
            token[0].discard();
            PhysicsRegistry.remove(level, owner);
        });

        UUID[] iron = {null}, pushed = {null};
        helper.runAtTickTime(95, () -> iron[0] = block(level, min.offset(5, 0, 2), Blocks.IRON_BLOCK, owner));
        helper.runAtTickTime(105, () -> {
            aim[0] = SableBridge.position(level, iron[0]);
            player.lookAt(EntityAnchorArgument.Anchor.EYES, aim[0]);
            double mass = SableBridge.mass(level, iron[0]);
            boolean grabbed = GrabController.grab(player);
            KillClaude.LOGGER.info("[smoke] tool use: iron block mass {}, grabbed {}", mass, grabbed);
            check(helper, mass > PhysicsTuning.DRAG_MASS, "an iron block weighs " + mass + ", not over the drag limit: pick a heavier test block");
            check(helper, !grabbed, "Tool Use grabbed an iron block alone");
            PhysicsRegistry.remove(level, owner);
        });

        double[] startX = {0};
        helper.runAtTickTime(110, () -> pushed[0] = block(level, min.offset(4, 0, 2), com.killclaude.rooms.block.RoomBlocks.PUSH_CRATE.get(), owner));
        helper.runAtTickTime(125, () -> startX[0] = SableBridge.position(level, pushed[0]).x);
        // Walk at the crate: 0.12 blocks a tick, a slow walk, until the player's front is where the crate's face was.
        for (int tick = 126; tick <= 146; tick++) helper.runAtTickTime(tick, () -> stand[0] = stand[0].add(0.12, 0.0, 0.0));
        double[] let = {0, 0};
        helper.runAtTickTime(147, () -> {
            let[0] = SableBridge.position(level, pushed[0]).x;
            let[1] = SableBridge.velocity(level, pushed[0]).x;
        });
        helper.runAtTickTime(175, () -> {
            double moved = SableBridge.position(level, pushed[0]).x - startX[0], slid = SableBridge.position(level, pushed[0]).x - let[0];
            KillClaude.LOGGER.info("[smoke] player push: the crate went {} blocks, {} of them after the player stopped (then {} blocks/s), mass {}, player at x {}",
                    moved, slid, let[1], SableBridge.mass(level, pushed[0]), stand[0].x - min.getX());
            check(helper, moved > 0.3, "walking into a crate moved it only " + moved);
            check(helper, slid < 1.0, "the crate slid on for " + slid + " blocks after the player stopped");
            PhysicsRegistry.remove(level, owner);
            server.getPlayerList().remove(player);
            keepLoaded(level, min, false);
            helper.succeed();
        });
    }

    /**
     * Walking into a crate (GAME_DESIGN §1b): it goes at about the walker's pace, evenly, straight away from the side they are at, without
     * turning or tipping, and stays where they stop. Then at a slant: it still goes straight, and not along its side.
     */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = SABLE, timeoutTicks = 300)
    public static void sablePlayerPush(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerLevel level = server.getLevel(KcIds.ARENA);
        check(helper, level != null, "arena dimension missing");
        String owner = "test/player_push";
        PhysicsRegistry.remove(level, owner);
        BlockPos min = SABLE_PUSH;
        keepLoaded(level, min, true);
        for (BlockPos pos : BlockPos.betweenClosed(min.offset(-3, -2, -3), min.offset(26, 6, 7))) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        for (BlockPos pos : BlockPos.betweenClosed(min.offset(-1, -1, 0), min.offset(24, -1, 4))) level.setBlock(pos, Blocks.STONE.defaultBlockState(), 3);
        ServerPlayer player = fakePlayer(helper.getLevel());
        Vec3[] stand = {new Vec3(min.getX() + 1.5, min.getY(), min.getZ() + 2.5)}, step = {Vec3.ZERO};
        player.teleportTo(level, stand[0].x, stand[0].y, stand[0].z, Set.of(), -90f, 0f);
        player.hasChangedDimension();
        UUID crate = block(level, min.offset(6, 0, 2), com.killclaude.rooms.block.RoomBlocks.PUSH_CRATE.get(), owner);
        check(helper, crate != null, "Sable assembled no crate");
        java.util.List<Double> speeds = new java.util.ArrayList<>();
        int[] tick = {0};
        helper.onEachTick(() -> {
            if (player.hasDisconnected() || player.isRemoved()) return;
            tick[0]++;
            stand[0] = stand[0].add(step[0]);
            player.doTick();
            player.setPos(stand[0]);
            player.setDeltaMovement(Vec3.ZERO);
            Vec3 speed = SableBridge.velocity(level, crate);
            if (speed != null && tick[0] >= 54 && tick[0] <= 62) speeds.add(speed.x);
        });
        // A walk: 0.18 blocks a tick is 3.6 a second. The crate's side is 4.2 blocks ahead of the player's front. This player goes through
        // a crate, as none with a client does, so it is a little slower than a crate may go and the crate can get out of its way.
        helper.runAtTickTime(20, () -> step[0] = new Vec3(0.18, 0, 0));
        double[] let = new double[2];
        helper.runAtTickTime(62, () -> {
            step[0] = Vec3.ZERO;
            let[0] = SableBridge.position(level, crate).x;
            double least = speeds.stream().mapToDouble(d -> d).min().orElse(0), most = speeds.stream().mapToDouble(d -> d).max().orElse(0);
            double ahead = let[0] - 0.5 - (stand[0].x + 0.3), aside = Math.abs(SableBridge.position(level, crate).z - (min.getZ() + 2.5));
            KillClaude.LOGGER.info("[smoke] player push: speeds {} ahead {} aside {} yaw {} tilt {} pushing {}", speeds, ahead, aside,
                    SableBridge.yaw(level, crate), SableBridge.tilt(level, crate), com.killclaude.physics.PlayerPush.pushing(player));
            check(helper, least > 3.2 && most < 4.3, "a pushed crate should go at about the walker's 3.6 blocks a second: between " + least + " and " + most);
            check(helper, most - least < 0.6, "a pushed crate goes unevenly: between " + least + " and " + most + " blocks a second");
            check(helper, ahead > -0.1 && ahead < 1.3, "the crate is " + ahead + " in front of its pusher");
            check(helper, aside < 0.1, "pushed straight, the crate went " + aside + " to the side");
            check(helper, Math.abs(SableBridge.yaw(level, crate)) < 0.1 && SableBridge.tilt(level, crate) < 0.1, "the pushed crate turned or tipped");
            check(helper, com.killclaude.physics.PlayerPush.pushing(player), "the server does not say the player pushes");
        });
        helper.runAtTickTime(85, () -> {
            double slid = SableBridge.position(level, crate).x - let[0], speed = SableBridge.velocity(level, crate).horizontalDistance();
            KillClaude.LOGGER.info("[smoke] player push: slid {} after the stop, then {} blocks/s", slid, speed);
            check(helper, slid < 0.75, "the crate slid on for " + slid + " blocks after the player stopped");
            check(helper, speed < 0.1, "the crate still moves a second after the player stopped: " + speed);
            check(helper, !com.killclaude.physics.PlayerPush.pushing(player), "the server says the player still pushes");
            // Behind it again, a little to one side, and at it at a slant of 30 degrees.
            Vec3 at = SableBridge.position(level, crate);
            let[0] = at.x;
            let[1] = at.z;
            stand[0] = new Vec3(at.x - 1.6, min.getY(), at.z - 0.45);
        });
        helper.runAtTickTime(90, () -> step[0] = new Vec3(0.17, 0, 0.1));
        helper.runAtTickTime(98, () -> step[0] = Vec3.ZERO);
        helper.runAtTickTime(120, () -> {
            Vec3 at = SableBridge.position(level, crate);
            KillClaude.LOGGER.info("[smoke] player push at a slant: the crate went {} on and {} aside, yaw {}", at.x - let[0], at.z - let[1], SableBridge.yaw(level, crate));
            check(helper, at.x - let[0] > 0.4, "pushed at a slant the crate went on only " + (at.x - let[0]));
            check(helper, Math.abs(at.z - let[1]) < 0.15, "pushed at a slant the crate went " + (at.z - let[1]) + " along its side");
            check(helper, Math.abs(SableBridge.yaw(level, crate)) < 0.15, "pushed at a slant the crate turned");
            PhysicsRegistry.remove(level, owner);
            server.getPlayerList().remove(player);
            keepLoaded(level, min, false);
            helper.succeed();
        });
    }

    private static UUID block(ServerLevel level, BlockPos pos, net.minecraft.world.level.block.Block block, String owner) {
        level.setBlock(pos, block.defaultBlockState(), 3);
        return PhysicsRegistry.track(level, owner, SableBridge.assemble(level, pos, pos, pos, null));
    }

    /**
     * Keeps the chunks around a spot loaded. Sable puts a body into storage as soon as its chunk
     * unloads, and the test server only loads the chunks its structures stand in.
     */
    private static void keepLoaded(ServerLevel level, BlockPos centre, boolean loaded) {
        int cx = centre.getX() >> 4, cz = centre.getZ() >> 4;
        // The test server ticks flat out, faster than chunks generate: load a wider ring first, so the
        // forced chunks are entity-ticking at once (as combatSlice does for the arena).
        for (int x = cx - 3; x <= cx + 3; x++) {
            for (int z = cz - 3; z <= cz + 3; z++) {
                if (loaded) level.getChunk(x, z);
            }
        }
        for (int x = cx - 1; x <= cx + 1; x++) {
            for (int z = cz - 1; z <= cz + 1; z++) level.setChunkForced(x, z, loaded);
        }
    }
}
