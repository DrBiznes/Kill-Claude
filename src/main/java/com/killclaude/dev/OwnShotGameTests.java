package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.OwnTuning;
import com.killclaude.combat.gun.shot.BeamShot;
import com.killclaude.combat.gun.shot.DuckShot;
import com.killclaude.combat.gun.shot.HotfixShot;
import com.killclaude.combat.gun.shot.LostShot;
import com.killclaude.combat.gun.shot.OwnShot;
import com.killclaude.combat.gun.shot.PillarShot;
import com.killclaude.combat.gun.shot.RocketShot;
import com.killclaude.combat.gun.shot.ShellShot;
import com.killclaude.combat.gun.shot.WindowShot;
import com.killclaude.combat.loot.WeaponVersions;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What our own guns shoot instead of bullets (docs/m1b/arsenal.md §2c). */
@GameTestHolder(KillClaude.MODID)
public final class OwnShotGameTests {
    private OwnShotGameTests() {}

    private static final String BATCH = "own_shots";

    private static ItemStack hold(GunRange range, String gun) {
        ItemStack stack = GunBuilds.create(gun);
        range.player().setItemInHand(InteractionHand.MAIN_HAND, stack);
        ArtificeBridge.readyForTest(range.player());
        return stack;
    }

    private static <T extends OwnShot> List<T> flying(GunRange range, Class<T> kind) {
        return range.level().getEntitiesOfClass(kind, range.player().getBoundingBox().inflate(12, 3, 12));
    }

    private static float hurt(LivingEntity e) {
        return e.getMaxHealth() - e.getHealth();
    }

    /** A duck bursts on whom it hits, and the one beside them gets as much. A gun found on layer 3 hits harder. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void ducksBurst(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 110, -10), 5);
        IronGolem beside = GunRange.golem(range, 2, 5);
        WeaponVersions.set(hold(range, "duck_launcher"), 3);
        helper.runAtTickTime(5, () -> {
            range.reset();
            check(helper, range.fire(), "did not fire");
            check(helper, flying(range, DuckShot.class).size() == 1, "ducks: " + flying(range, DuckShot.class).size());
        });
        helper.runAtTickTime(20, () -> {
            float want = (float) (OwnTuning.DUCK_DAMAGE * WeaponVersions.power(3));
            check(helper, GunRange.near(range.dealt(), want, 1), "dealt " + range.dealt() + ", not " + want);
            check(helper, GunRange.near(hurt(beside), want, 1), "beside it " + hurt(beside));
            beside.discard();
            range.done(helper);
        });
    }

    /** Our own shots know a boss's coupling too. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "bosses", timeoutTicks = 1600)
    public static void ownShotsUncoupleTheStationmaster(GameTestHelper helper) {
        BossGameTests.shootTheCoupling(helper, new BlockPos(-52, 110, -10), java.util.stream.Stream.of("duck_launcher", "popup_blocker", "not_found")
                .map(gun -> BossGameTests.gun(GunBuilds.create(gun))).toList());
    }

    /** Shot at the floor it comes up again, twice, and bursts at the third touch. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 120)
    public static void ducksBounce(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 118, -10), 5);
        range.target().discard();
        hold(range, "duck_launcher");
        int[] turns = {0};
        double[] fell = {0};
        helper.runAtTickTime(5, () -> check(helper, ArtificeBridge.fireForTest(range.player(), new Vec3(0, -1, 0.05).normalize()), "did not fire"));
        for (int i = 6; i < 100; i++) helper.runAtTickTime(i, () -> flying(range, DuckShot.class).forEach(duck -> {
            double y = duck.getDeltaMovement().y;
            if (fell[0] < 0 && y > 0) turns[0]++;
            fell[0] = y;
        }));
        // The first touch may come within the tick it was shot in.
        helper.runAtTickTime(100, () -> {
            check(helper, flying(range, DuckShot.class).isEmpty(), "it never burst");
            check(helper, turns[0] >= 1 && turns[0] <= OwnTuning.DUCK_BOUNCES, "it came up " + turns[0] + " times");
            range.done(helper);
        });
    }

    /** Four windows stick, the fifth closes them all. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 80)
    public static void windowsPileUp(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 126, -10), 3);
        hold(range, "popup_blocker");
        for (int i = 0; i < OwnTuning.WINDOWS; i++) {
            int shot = i;
            helper.runAtTickTime(5 + i * 8, () -> {
                if (shot == 0) range.reset();
                check(helper, range.fire(), "shot " + shot);
            });
            helper.runAtTickTime(11 + i * 8, () -> {
                int open = WindowShot.on(range.target()).size(), want = shot + 1 == OwnTuning.WINDOWS ? 0 : shot + 1;
                check(helper, open == want, "after shot " + (shot + 1) + " there are " + open);
            });
        }
        helper.runAtTickTime(50, () -> {
            float want = (float) (OwnTuning.WINDOW_DAMAGE * (OwnTuning.WINDOWS + OwnTuning.WINDOW_BANG));
            check(helper, GunRange.near(range.dealt(), want, 1), "dealt " + range.dealt() + ", not " + want);
            range.done(helper);
        });
    }

    /** Shot at a wall, it finds the one behind it. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void lostBulletsArrive(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 134, -10), 5);
        for (int x = -2; x <= 2; x++) for (int y = 1; y <= 4; y++) range.level().setBlockAndUpdate(range.base().offset(x, y, 2), Blocks.STONE.defaultBlockState());
        hold(range, "not_found");
        helper.runAtTickTime(5, () -> {
            range.reset();
            check(helper, range.fire(), "did not fire");
        });
        helper.runAtTickTime(20, () -> {
            for (int x = -2; x <= 2; x++) for (int y = 1; y <= 4; y++) range.level().setBlockAndUpdate(range.base().offset(x, y, 2), Blocks.AIR.defaultBlockState());
            check(helper, GunRange.near(range.dealt(), (float) OwnTuning.LOST_DAMAGE, 1), "dealt " + range.dealt());
            check(helper, flying(range, LostShot.class).isEmpty(), "it is still there");
            range.done(helper);
        });
    }

    /** With nobody about, the round comes back. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void lostBulletsComeBack(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 190, -10), 5);
        range.target().discard();
        hold(range, "not_found");
        helper.runAtTickTime(5, () -> {
            check(helper, ArtificeBridge.fireForTest(range.player(), new Vec3(0, 0, 1)), "did not fire");
            check(helper, ArtificeBridge.magazineCount(range.player().getMainHandItem()) == OwnTuning.LOST_MAGAZINE - 1, "it cost no round");
        });
        helper.runAtTickTime(20, () -> {
            check(helper, ArtificeBridge.magazineCount(range.player().getMainHandItem()) == OwnTuning.LOST_MAGAZINE, "the round is gone");
            range.done(helper);
        });
    }

    /** Kernel Panic: the shell goes off on whom it hits and again a moment later, harder, and the one beside them gets both. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 80)
    public static void shellsGoOffTwice(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(64, 100, -10), 5);
        IronGolem beside = GunRange.golem(range, 2, 5);
        hold(range, "kernel_panic");
        float[] first = {0};
        helper.runAtTickTime(5, () -> {
            range.reset();
            check(helper, range.fire(), "did not fire");
        });
        helper.runAtTickTime(5 + OwnTuning.PANIC_GAP - 2, () -> first[0] = range.dealt());
        helper.runAtTickTime(40, () -> {
            float both = (float) (OwnTuning.PANIC_DAMAGE * (1 + OwnTuning.PANIC_AGAIN));
            check(helper, GunRange.near(first[0], (float) OwnTuning.PANIC_DAMAGE, 1), "the first blast dealt " + first[0]);
            check(helper, GunRange.near(range.dealt(), both, 1), "both dealt " + range.dealt() + ", not " + both);
            check(helper, GunRange.near(hurt(beside), both, 1), "beside it " + hurt(beside));
            check(helper, flying(range, ShellShot.class).isEmpty(), "the shell is still there");
            beside.discard();
            range.done(helper);
        });
    }

    /** Beam Search: every round is a pulse that arrives at once, the one beside gets half, and one light stays for all of them. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 80)
    public static void beamsFork(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(96, 100, -10), 5);
        IronGolem beside = GunRange.golem(range, 2, 5);
        hold(range, "beam_search");
        for (int i = 0; i < 3; i++) {
            int shot = i;
            helper.runAtTickTime(5 + i * 5, () -> {
                if (shot == 0) range.reset();
                check(helper, range.fire(), "pulse " + shot);
                check(helper, flying(range, BeamShot.class).size() == 1, "lights: " + flying(range, BeamShot.class).size());
            });
        }
        helper.runAtTickTime(18, () -> {
            check(helper, GunRange.near(range.dealt(), (float) (3 * OwnTuning.BEAM_DAMAGE), 1), "dealt " + range.dealt());
            check(helper, GunRange.near(hurt(beside), (float) (3 * OwnTuning.BEAM_DAMAGE * OwnTuning.BEAM_FORK), 1), "the fork dealt " + hurt(beside));
        });
        helper.runAtTickTime(40, () -> {
            check(helper, flying(range, BeamShot.class).isEmpty(), "the light stayed on");
            beside.discard();
            range.done(helper);
        });
    }

    /** Ship It: the rocket takes the one beside too, for less, and all its hotfixes arrive at somebody. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 120)
    public static void rocketsShipHotfixes(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(128, 100, -10), 8);
        IronGolem beside = GunRange.golem(range, 3, 8);
        hold(range, "ship_it");
        helper.runAtTickTime(5, () -> {
            range.reset();
            check(helper, range.fire(), "did not fire");
            check(helper, flying(range, RocketShot.class).size() == 1, "rockets: " + flying(range, RocketShot.class).size());
        });
        helper.runAtTickTime(90, () -> {
            double fixes = OwnTuning.SHIP_HOTFIXES * OwnTuning.SHIP_HOTFIX * OwnTuning.SHIP_DAMAGE;
            float both = range.dealt() + hurt(beside);
            check(helper, range.dealt() >= OwnTuning.SHIP_DAMAGE - 1, "the rocket dealt " + range.dealt());
            check(helper, hurt(beside) >= OwnTuning.SHIP_DAMAGE * OwnTuning.SHIP_EDGE - 1 && hurt(beside) < OwnTuning.SHIP_DAMAGE + fixes, "beside it " + hurt(beside));
            // All four went to one of the two.
            check(helper, both >= OwnTuning.SHIP_DAMAGE * (1 + OwnTuning.SHIP_EDGE) + fixes - 2, "rocket and hotfixes dealt " + both);
            check(helper, range.level().getEntitiesOfClass(HotfixShot.class, range.player().getBoundingBox().inflate(40)).isEmpty(), "a hotfix is still out");
            beside.discard();
            range.done(helper);
        });
    }

    /** Uplink: the first rounds only mark the spot, the pillar comes down with a pulse, then every round is one, and it goes when the rounds stop. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 120)
    public static void pillarComesDown(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(160, 100, -10), 6);
        hold(range, "uplink");
        int rounds = 8, every = OwnTuning.UPLINK_FIRE_DELAY + 2;
        float[] early = {0};
        for (int i = 0; i < rounds; i++) {
            int shot = i;
            helper.runAtTickTime(5 + i * every, () -> {
                if (shot == 0) range.reset();
                check(helper, range.fire(), "round " + shot);
                check(helper, flying(range, PillarShot.class).size() == 1, "pillars: " + flying(range, PillarShot.class).size());
            });
        }
        helper.runAtTickTime(5 + OwnTuning.UPLINK_LOCK - 3, () -> early[0] = range.dealt());
        helper.runAtTickTime(5 + rounds * every + 2, () -> {
            // Its coming down is a pulse. After that a round fired at tick t is one if the pillar, born with the first, is UPLINK_LOCK old by then.
            int pulses = 1;
            for (int i = 0; i < rounds; i++) if (i * every >= OwnTuning.UPLINK_LOCK) pulses++;
            check(helper, early[0] == 0, "it hurt before it was down: " + early[0]);
            check(helper, GunRange.near(range.dealt(), (float) (pulses * OwnTuning.UPLINK_DAMAGE), 1), "dealt " + range.dealt() + " in " + pulses + " pulses");
        });
        helper.runAtTickTime(5 + rounds * every + OwnTuning.UPLINK_LINGER + 6, () -> {
            check(helper, flying(range, PillarShot.class).isEmpty(), "the pillar stayed");
            range.done(helper);
        });
    }
}
