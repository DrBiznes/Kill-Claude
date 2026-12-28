package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.OwnTuning;
import com.killclaude.combat.gun.shot.DuckShot;
import com.killclaude.combat.gun.shot.LostShot;
import com.killclaude.combat.gun.shot.OwnShot;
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
}
