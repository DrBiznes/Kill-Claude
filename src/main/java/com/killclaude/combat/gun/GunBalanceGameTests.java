package com.killclaude.combat.gun;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.gun.GunBuilds.GunBuild;
import com.killclaude.combat.gun.own.Charge;
import com.killclaude.combat.gun.own.OwnGun;
import com.killclaude.combat.gun.own.OwnGuns;
import com.killclaude.combat.gun.shot.OwnShot;
import com.killclaude.dev.GunRange;
import io.redspace.irons_artifice.entity.Bullet;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;

/**
 * No gun does more or less than it did before the rework (docs/m1b/gun_rework.md §5). One test per gun, {@code gun_balance_<id>}: it is
 * really fired, emptied and reloaded over and over at a target three blocks away, and what the target lost is compared with
 * {@code gun_balance.csv}, measured before the rework began. Whatever it does counts, however it does it: bullets, blasts, burns, payoffs.
 *
 * <ul>
 * <li><b>one</b>: damage a second to one enemy that stands alone, the reload counted. Within {@link #DRIFT}.
 * <li><b>others</b>: damage a second to two more, 2 blocks to its left and right, together. May fall as far as it likes, but may only
 *     rise by {@link #MORE_OTHERS} of <b>one</b>: a new blast is paid for out of the hit itself.
 * <li><b>procs</b>: how readily it sets items off in a second: the proc coefficient of every hit on the one, added up. Within {@link #PROC_DRIFT}.
 * <li><b>cycle</b>: ticks from the first shot of a full magazine to the next full magazine. Written down, not checked.
 * </ul>
 */
@GameTestHolder(KillClaude.MODID)
public final class GunBalanceGameTests {
    private GunBalanceGameTests() {}

    private static final double DRIFT = 0.05, PROC_DRIFT = 0.15, MORE_OTHERS = 0.2;
    /** Guns that roll dice of their own on every shot. Even the average of all their magazines wanders. */
    private static final Map<String, Double> LUCKY = Map.of("random_seed", 0.15, "stream_of_consciousness", 0.15, "infinite_loop", 0.2, "ghost_in_the_machine", 0.15);
    private static final int MAGAZINES = 3, LUCKY_MAGAZINES = 8;
    /** At three, whole magazines for at least so long: where lightning jumps is luck. */
    private static final int TICKS_AT_THREE = 300;
    /** After the last shot: what is still in the air, on fire or about to close. */
    private static final int AFTER = 45;
    /** This far from the target a shot has missed it or is done with it. */
    private static final double PAST = 8;
    /** A gun that is not empty by then jams. */
    private static final int LONGEST = 600;

    private static final String BASELINE = "/data/killclaude/dev/gun_balance.csv";
    /** Everything measured in this run, one line per gun, in the form of the baseline. */
    private static final Path MEASURED = Path.of(System.getProperty("killclaude.dev.tests.failed", "failed-tests.txt")).resolveSibling("gun_balance.csv");

    private record Line(double one, double others, double procs, double cycle) {}

    @GameTestGenerator
    public static Collection<TestFunction> gunBalance() {
        List<TestFunction> tests = new ArrayList<>();
        for (GunBuild build : GunBuilds.all()) {
            String name = "gun_balance_" + build.id();
            // Each alone: they stand on the same spot, and some shots look for enemies far away.
            tests.add(new TestFunction(name, name, KillClaude.MODID + ":empty", Rotation.NONE, 30000, 0, true, helper -> new Trial(helper, build).start()));
        }
        return tests;
    }

    /** What an entity lost since it was last asked, and it is whole again. */
    private static double lost(LivingEntity target) {
        double lost = target.getMaxHealth() - target.getHealth();
        target.setHealth(target.getMaxHealth());
        return lost;
    }

    /** One gun: some magazines at one target, then some at three. */
    private static final class Trial {
        static final Map<UUID, Trial> RUNNING = new HashMap<>();
        static boolean listening;

        final GameTestHelper helper;
        final GunBuild build;
        final GunRange range;
        final int alone, whole;
        final List<IronGolem> beside = new ArrayList<>();
        final Vec3 stand;

        int tick, magazines, ticksInMagazine, after = -1;
        boolean three, reloading;
        long firingTicks, cycles;
        double one, others, procs, cycleOne;

        Trial(GameTestHelper helper, GunBuild build) {
            this.helper = helper;
            this.build = build;
            this.range = GunRange.at(helper, new BlockPos(0, 70, -10), 3);
            this.stand = range.player().position();
            this.whole = magazinesPerPayoff(build);
            int least = LUCKY.containsKey(build.id()) ? LUCKY_MAGAZINES : MAGAZINES;
            this.alone = (least + whole - 1) / whole * whole;
        }

        /** After so many magazines a payoff that comes every so many shots has come a whole number of times. */
        static int magazinesPerPayoff(GunBuild build) {
            OwnGun gun = OwnGuns.get(build.id());
            if (gun == null || gun.charge() == 0) return 1;
            return gun.charge() / BigInteger.valueOf(gun.charge()).gcd(BigInteger.valueOf(GunKit.magazineCapacity(GunBuilds.create(build)))).intValue();
        }

        void start() {
            if (!listening) {
                listening = true;
                Combat.api().registerTrigger(TriggerType.ON_HIT, ctx -> {
                    Trial trial = RUNNING.get(ctx.owner().getUUID());
                    if (trial != null && !trial.three && ctx.other() == trial.range.target()) trial.procs += ctx.procCoefficient();
                });
            }
            range.reset();
            clearBehind();
            RUNNING.put(range.player().getUUID(), this);
            range.player().setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create(build));
            helper.onEachTick(this::tick);
        }

        /** The arena's stand-in is solid rock. A bullet that has gone through the target needs room until {@link #pastIsGone} takes it. */
        void clearBehind() {
            BlockPos.betweenClosed(range.base().offset(-4, 1, 4), range.base().offset(4, 10, 32)).forEach(at -> range.level().setBlock(at, Blocks.AIR.defaultBlockState(), 2));
        }

        /** What has passed the target is gone, or it would come back from the next wall and hit it again: that is luck, not damage. */
        void pastIsGone() {
            range.level().getEntitiesOfClass(Entity.class, new AABB(range.spot(), range.spot()).inflate(64), e -> (e instanceof Bullet || e instanceof OwnShot) && e.position().distanceTo(range.spot()) > PAST).forEach(Entity::discard);
        }

        /** Over the middle of the target, away from the floor. */
        Vec3 aim() {
            return range.target().getBoundingBox().getCenter().add(0, 0.6, 0).subtract(range.player().getEyePosition()).normalize();
        }

        void tick() {
            if (!RUNNING.containsKey(range.player().getUUID()) || tick++ < 10) return;
            ServerPlayer player = range.player();
            ItemStack gun = player.getMainHandItem();
            player.setPos(stand);
            player.setDeltaMovement(Vec3.ZERO);
            ArtificeBridge.steadyForTest(player);
            pastIsGone();
            hold(range.target(), range.spot());
            double now = lost(range.target());
            if (three) for (IronGolem golem : beside) {
                // Still too: a shot's hitbox test stretches a moving target the way it drifts, and catches bullets that went past.
                golem.setDeltaMovement(Vec3.ZERO);
                others += lost(golem);
            }
            else one += now;

            if (after >= 0) {
                if (++after >= AFTER) next();
                return;
            }
            ticksInMagazine++;
            check(helper, ticksInMagazine < LONGEST, build.id() + " is not through a magazine after " + LONGEST + " ticks");
            if (reloading && ArtificeBridge.magazineCount(gun) >= GunKit.magazineCapacity(gun) && !ArtificeBridge.isReloading(gun)) {
                reloading = false;
                firingTicks += ticksInMagazine - 1;
                ticksInMagazine = 1;
                magazines++;
                if (three ? firingTicks >= TICKS_AT_THREE && magazines % whole == 0 : magazines >= alone) {
                    after = 0;
                    return;
                }
            }
            if (!reloading && ArtificeBridge.magazineCount(gun) == 0 && ArtificeBridge.restedForTest(player)) {
                GunKit.bullets(64).forEach(player.getInventory()::add);
                ArtificeBridge.reloadForTest(player);
                reloading = true;
            }
            if (!reloading) {
                if (ArtificeBridge.magazineCount(gun) == GunKit.magazineCapacity(gun)) player.getRandom().setSeed(1000 + magazines);
                ArtificeBridge.fireForTest(player, aim());
            }
            player.doTick();
        }

        void next() {
            if (three) {
                finish();
                return;
            }
            cycles = magazines;
            cycleOne = firingTicks / (double) magazines;
            three = true;
            Charge.set(range.player().getMainHandItem(), 0);
            after = -1;
            magazines = ticksInMagazine = 0;
            firingTicks = 0;
            for (int dx : new int[] {-2, 2}) beside.add(GunRange.golem(range, dx, 3));
        }

        void finish() {
            RUNNING.remove(range.player().getUUID());
            Line is = new Line(one * 20 / (cycles * cycleOne), others * 20 / firingTicks, procs * 20 / (cycles * cycleOne), cycleOne);
            beside.forEach(IronGolem::discard);
            String line = String.format(Locale.ROOT, "%s,%.2f,%.2f,%.3f,%.1f", build.id(), is.one, is.others, is.procs, is.cycle);
            KillClaude.LOGGER.info("[balance] {}", line);
            write(line);
            Line was = baseline().get(build.id());
            check(helper, was != null, build.id() + " has no line in gun_balance.csv; it does " + line);
            double lucky = LUCKY.getOrDefault(build.id(), 0.0), drift = Math.max(DRIFT, lucky), procDrift = Math.max(PROC_DRIFT, lucky);
            check(helper, Math.abs(is.one - was.one) <= drift * was.one, String.format(Locale.ROOT, "%s does %.1f a second to one enemy, it did %.1f", build.id(), is.one, was.one));
            check(helper, is.others <= was.others + MORE_OTHERS * was.one + drift * was.others,
                    String.format(Locale.ROOT, "%s does %.1f a second to two others beside its target, it did %.1f and may do %.1f more", build.id(), is.others, was.others, MORE_OTHERS * was.one));
            check(helper, Math.abs(is.procs - was.procs) <= procDrift * was.procs, String.format(Locale.ROOT, "%s sets off items %.2f times a second, it did %.2f", build.id(), is.procs, was.procs));
            range.done(helper);
        }

        static void hold(LivingEntity target, Vec3 at) {
            target.setPos(at);
            target.setDeltaMovement(Vec3.ZERO);
        }
    }

    private static void write(String line) {
        try {
            Files.createDirectories(MEASURED.toAbsolutePath().getParent());
            List<String> lines = Files.exists(MEASURED) ? new ArrayList<>(Files.readAllLines(MEASURED)) : new ArrayList<>();
            lines.removeIf(old -> old.startsWith(line.substring(0, line.indexOf(',') + 1)));
            lines.add(line);
            Files.write(MEASURED, lines);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Map<String, Line> baseline() {
        Map<String, Line> lines = new HashMap<>();
        var in = GunBalanceGameTests.class.getResourceAsStream(BASELINE);
        if (in == null) return lines;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            reader.lines().filter(l -> !l.startsWith("#") && !l.isBlank()).map(l -> l.split(",")).forEach(l ->
                    lines.put(l[0], new Line(Double.parseDouble(l[1]), Double.parseDouble(l[2]), Double.parseDouble(l[3]), Double.parseDouble(l[4]))));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return lines;
    }
}
