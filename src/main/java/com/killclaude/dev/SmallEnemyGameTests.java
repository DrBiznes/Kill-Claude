package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.DaemonEntity;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.EnemyProjectileEntity;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.enemy.KcEnemyProjectile;
import com.killclaude.enemy.LegacyEntity;
import com.killclaude.enemy.LinterEntity;
import com.killclaude.enemy.ParcelEntity;
import com.killclaude.enemy.PingEntity;
import com.killclaude.enemy.PopUpEntity;
import com.killclaude.enemy.ScraperEntity;
import com.killclaude.enemy.SpeculatorEntity;
import com.killclaude.enemy.TokenEntity;
import com.killclaude.enemy.UploaderEntity;
import com.killclaude.enemy.mod.Modifier;
import com.killclaude.enemy.mod.Modifiers;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What each small enemy promises (docs/ENEMIES.md §4), against a player who stands still. One batch each: an enemy goes for any player near. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class SmallEnemyGameTests {
    private SmallEnemyGameTests() {}

    private static final BlockPos FLOOR = new BlockPos(20, 86, -10);

    /** The floor, a player in the middle of it, and enemies round them. */
    private static final class Stage {
        final GameTestHelper helper;
        final BlockPos base;
        final ServerPlayer player;
        final ServerLevel world;
        final List<KcEnemyEntity> enemies = new ArrayList<>();

        Stage(GameTestHelper helper) {
            this.helper = helper;
            this.base = TestKit.floor(helper, FLOOR);
            this.world = TestKit.arena(helper);
            // Flyers go higher and wider than a floor is cleared, and other tests leave blocks about.
            for (BlockPos at : BlockPos.betweenClosed(base.offset(-10, 1, -9), base.offset(10, 12, 21))) world.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
            // A test that failed leaves its player and its enemies behind, and they would join in here. Each of these runs alone.
            List.copyOf(world.getServer().getPlayerList().getPlayers()).forEach(TestKit::leave);
            world.getEntities((Entity) null, new AABB(base).inflate(120), e -> e instanceof KcEnemyEntity || e instanceof KcEnemyProjectile).forEach(Entity::discard);
            this.player = TestKit.fakePlayer(world);
            player.setGameMode(GameType.ADVENTURE);
            stand(0, 0);
        }

        void stand(double x, double z) {
            Vec3 at = at(x, 0, z);
            player.teleportTo(world, at.x, at.y, at.z, 0, 0);
            player.hasChangedDimension();
            player.setOnGround(true);
        }

        /** Lets the enemies go. A new player can't be hurt for its first 60 ticks. */
        void begin() {
            helper.runAtTickTime(65, () -> enemies.forEach(e -> e.setNoAi(false)));
        }

        Vec3 at(double x, double y, double z) {
            return new Vec3(base.getX() + 0.5 + x, base.getY() + 1 + y, base.getZ() + 6.5 + z);
        }

        <T extends KcEnemyEntity> T add(EntityType<T> type, double x, double y, double z) {
            T enemy = type.create(world);
            enemy.moveTo(at(x, y, z));
            enemy.setNoAi(true);
            world.addFreshEntity(enemy);
            enemies.add(enemy);
            return enemy;
        }

        List<EnemyProjectileEntity> shots() {
            return world.getEntitiesOfClass(EnemyProjectileEntity.class, new AABB(base).inflate(24));
        }

        void done() {
            enemies.forEach(e -> e.discard());
            shots().forEach(e -> e.discard());
            TestKit.leave(player);
            helper.succeed();
        }
    }

    private static void strike(LivingEntity by, LivingEntity target, double amount, Vec3 push) {
        Combat.api().damage(DamageEvent.of(by, target, KcIds.id("test"), DamageEvent.Kind.AREA, amount).noCrit().knockback(push));
    }

    /** Six of them are a light rain: they take turns, and the one that fired comes down to where a sword reaches. */
    @GameTest(template = "empty", batch = "enemy_ping", timeoutTicks = 500)
    public static void pingsTakeTurns(GameTestHelper helper) {
        Stage s = new Stage(helper);
        for (int i = 0; i < 6; i++) s.add(EnemyEntities.PING.get(), i - 2.5, 2.5, 4);
        s.begin();
        Set<UUID> shots = new HashSet<>();
        int[] ticks = {0, 0};
        boolean[] low = {false}, hurt = {false};
        List<Integer> fired = new ArrayList<>();
        helper.onEachTick(() -> {
            if (s.enemies.stream().noneMatch(e -> e.getEnemyState() == EnemyState.MOVE) && ticks[0] == 0) return;
            ticks[0]++;
            for (EnemyProjectileEntity shot : s.shots()) if (shots.add(shot.getUUID())) fired.add(ticks[0]);
            for (KcEnemyEntity ping : s.enemies) if (ping.getEnemyState() == EnemyState.RECOVER && ping.getY() - s.player.getY() < 1.8) low[0] = true;
            if (s.player.getHealth() < s.player.getMaxHealth()) hurt[0] = true;
            s.player.setHealth(s.player.getMaxHealth());
            if (ticks[0] < 300) return;
            check(helper, fired.size() >= 7 && fired.size() <= 11, "six Pings fired " + fired.size() + " shots in 15 seconds, at " + fired);
            for (int i = 1; i < fired.size(); i++) check(helper, fired.get(i) - fired.get(i - 1) >= PingEntity.TURN - 2, "two shots at once: " + fired);
            check(helper, low[0], "no Ping came down after its shot");
            check(helper, hurt[0], "nobody was hit standing still at " + s.player.position().subtract(s.at(0, 0, 0)) + ", they hunt " + s.enemies.get(0).huntedPlayer());
            s.done();
        });
    }

    /** A thrown one flies: its own steering doesn't eat the push. */
    @GameTest(template = "empty", batch = "enemy_thrown", timeoutTicks = 300)
    public static void flyersCanBeThrown(GameTestHelper helper) {
        Stage s = new Stage(helper);
        PingEntity ping = s.add(EnemyEntities.PING.get(), 0, 2.5, 4);
        s.begin();
        Vec3[] from = {null};
        int[] at = {0};
        helper.onEachTick(() -> {
            if (from[0] == null) {
                if (ping.getEnemyState() != EnemyState.MOVE) return;
                from[0] = ping.position();
                strike(s.player, ping, 1, new Vec3(0, 0.1, 0.8));
                return;
            }
            if (++at[0] < 14) return;
            double flew = ping.position().subtract(from[0]).z;
            check(helper, flew > 4, "a hard throw moved a Ping " + flew + " blocks");
            s.done();
        });
    }

    /** Closed by a player, a Pop-up takes the next one with it, down the whole row, and hurts no player who stands in the middle of it. */
    @GameTest(template = "empty", batch = "enemy_chain", timeoutTicks = 300)
    public static void popUpsSetEachOtherOff(GameTestHelper helper) {
        Stage s = new Stage(helper);
        for (int i = 0; i < 5; i++) s.add(EnemyEntities.POP_UP.get(), -5 + i * 2, 0.5, 5);
        KcEnemyEntity token = s.add(EnemyEntities.TOKEN.get(), -6.5, 0, 5);
        s.stand(-4, 4);
        boolean[] struck = {false};
        helper.onEachTick(() -> {
            KcEnemyEntity first = s.enemies.getFirst();
            if (!struck[0] && helper.getTick() > 70) {
                struck[0] = true;
                strike(s.player, first, 50, Vec3.ZERO);
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(s.enemies.stream().filter(e -> e instanceof PopUpEntity).noneMatch(LivingEntity::isAlive), "a Pop-up is still open");
            helper.assertTrue(token.isAlive() && token.getHealth() < 4, "the Token beside it has " + token.getHealth());
            helper.assertTrue(s.player.getHealth() == s.player.getMaxHealth(), "a closed Pop-up hurt a player");
            s.done();
        });
    }

    /** Let one come and it bursts: you and whoever is beside it. */
    @GameTest(template = "empty", batch = "enemy_burst", timeoutTicks = 500)
    public static void popUpBurstsAtYou(GameTestHelper helper) {
        Stage s = new Stage(helper);
        PopUpEntity popUp = s.add(EnemyEntities.POP_UP.get(), 0, 1, 5);
        s.begin();
        boolean[] warned = {false};
        helper.onEachTick(() -> {
            if (popUp.getEnemyState() == EnemyState.TELEGRAPH) {
                warned[0] = true;
                check(helper, s.player.getHealth() == s.player.getMaxHealth(), "hurt before the burst");
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(!popUp.isAlive(), "it never burst: " + popUp.getEnemyState() + " at " + popUp.position().subtract(s.player.position()));
            helper.assertTrue(warned[0] && s.player.getHealth() == s.player.getMaxHealth() - PopUpEntity.BURST_DAMAGE, "warned " + warned[0] + ", the player has " + s.player.getHealth() + " and it went off "
                    + popUp.position().subtract(s.player.position()) + " from them, after " + popUp.huntedPlayer());
            s.done();
        });
    }

    /** It runs the line it showed, throws a Token out of the way, hits you, and the wall behind you leaves it dazed. */
    @GameTest(template = "empty", batch = "enemy_scraper", timeoutTicks = 500)
    public static void scraperRunsIntoTheWall(GameTestHelper helper) {
        Stage s = new Stage(helper);
        for (int x = -7; x <= 7; x++) for (int y = 1; y <= 3; y++) s.world.setBlock(s.base.offset(x, y, 11), Blocks.STONE.defaultBlockState(), 3);
        s.stand(0, 1.5);
        ScraperEntity scraper = s.add(EnemyEntities.SCRAPER.get(), 0, 0, -7);
        KcEnemyEntity token = s.add(EnemyEntities.TOKEN.get(), 0.2, 0, -3);
        helper.runAtTickTime(65, () -> scraper.setNoAi(false));
        helper.succeedWhen(() -> {
            helper.assertTrue(scraper.getEnemyState() == EnemyState.STUNNED, "not dazed: " + scraper.getEnemyState() + " at " + scraper.position().subtract(s.at(0, 0, 0)));
            helper.assertTrue(s.player.getHealth() == s.player.getMaxHealth() - ScraperEntity.RAM_DAMAGE, "the player has " + s.player.getHealth());
            helper.assertTrue(token.getHealth() == 12 - ScraperEntity.FRIEND_DAMAGE, "the Token has " + token.getHealth());
            for (int x = -7; x <= 7; x++) for (int y = 1; y <= 3; y++) s.world.setBlock(s.base.offset(x, y, 11), Blocks.AIR.defaultBlockState(), 3);
            s.done();
        });
    }

    /** With an edge behind you it stops in time, every time. */
    @GameTest(template = "empty", batch = "enemy_edge", timeoutTicks = 600)
    public static void scraperStaysOnTheFloor(GameTestHelper helper) {
        Stage s = new Stage(helper);
        s.stand(0, 10);
        ScraperEntity scraper = s.add(EnemyEntities.SCRAPER.get(), 0, 0, 2);
        s.begin();
        int[] runs = {0};
        EnemyState[] last = {EnemyState.SPAWNING};
        helper.onEachTick(() -> {
            EnemyState now = scraper.getEnemyState();
            if (now == EnemyState.RECOVER && last[0] == EnemyState.ATTACK) runs[0]++;
            last[0] = now;
            s.player.setHealth(s.player.getMaxHealth());
            check(helper, scraper.getY() > s.base.getY() + 0.5, "it fell off the floor at " + scraper.position().subtract(s.at(0, 0, 0)));
            if (runs[0] >= 2) s.done();
        });
    }

    /** Nothing gets through the shield from the front. Behind it, over it and round it with a blast does. And its wave has to be jumped. */
    @GameTest(template = "empty", batch = "enemy_linter", timeoutTicks = 400)
    public static void linterIsHitFromBehind(GameTestHelper helper) {
        Stage s = new Stage(helper);
        LinterEntity linter = s.add(EnemyEntities.LINTER.get(), 0, 0, 5);
        s.begin();
        helper.onEachTick(() -> {
            float full = linter.getMaxHealth();
            if (linter.getEnemyState() != EnemyState.TELEGRAPH || linter.getHealth() < full) return;
            Vec3 front = KcEnemyEntity.dirOfYaw(linter.getYRot()), back = linter.position();
            swing(s, linter, back.add(front.scale(2)));
            check(helper, linter.getHealth() == full, "hurt through its shield");
            swing(s, linter, back.add(front.scale(1.5)).add(0, 1.2, 0));
            check(helper, linter.getHealth() == full - 1, "not hurt from above");
            swing(s, linter, back.add(front.scale(-2)));
            check(helper, linter.getHealth() == full - 2, "not hurt from behind");
            s.player.teleportTo(back.x + front.x * 5, back.y, back.z + front.z * 5);
            strike(s.player, linter, 1, Vec3.ZERO);
            check(helper, linter.getHealth() == full - 3, "a blast does not go round the shield");
        });
        helper.succeedWhen(() -> {
            float lost = s.player.getMaxHealth() - s.player.getHealth();
            helper.assertTrue(Math.abs(lost - LinterEntity.WAVE_DAMAGE) < 0.01, "one wave took " + lost + ", it is in " + linter.getEnemyState());
            s.done();
        });
    }

    private static void swing(Stage s, LivingEntity target, Vec3 from) {
        s.player.teleportTo(from.x, from.y, from.z);
        Combat.api().damage(DamageEvent.of(s.player, target, KcIds.id("test"), DamageEvent.Kind.MELEE, 1).noCrit().hitStop(0));
    }

    /** It backs off from you, and its parcel comes down where you stood: only the one who stays is hit. */
    @GameTest(template = "empty", batch = "enemy_uploader", timeoutTicks = 500)
    public static void uploaderHitsWhoStandsStill(GameTestHelper helper) {
        Stage s = new Stage(helper);
        UploaderEntity uploader = s.add(EnemyEntities.UPLOADER.get(), 0, 0, 5);
        s.stand(0, 0);
        s.begin();
        int[] thrown = {0};
        ParcelEntity[] seen = {null};
        helper.onEachTick(() -> {
            List<ParcelEntity> flying = s.world.getEntitiesOfClass(ParcelEntity.class, new AABB(s.base).inflate(24));
            if (flying.isEmpty() || flying.get(0) == seen[0]) return;
            seen[0] = flying.get(0);
            check(helper, seen[0].landing().distanceTo(s.player.position()) < 0.1, "it aims at " + seen[0].landing() + ", not at " + s.player.position());
            // The first one is walked away from, the second is not.
            if (++thrown[0] == 1) s.stand(3, 0);
            else check(helper, s.player.getHealth() == s.player.getMaxHealth(), "hit by the one that was walked away from");
        });
        helper.succeedWhen(() -> {
            float lost = s.player.getMaxHealth() - s.player.getHealth();
            helper.assertTrue(thrown[0] == 2 && Math.abs(lost - ParcelEntity.DAMAGE) < 0.01, thrown[0] + " parcels took " + lost);
            double away = uploader.position().subtract(s.player.position()).horizontalDistance();
            helper.assertTrue(away > 6.5, "it stayed " + away + " away");
            s.done();
        });
    }

    /** The slam gets whoever stands by it, its own friends most of all. A jump is over the slam and over its wave. */
    @GameTest(template = "empty", batch = "enemy_legacy", timeoutTicks = 500)
    public static void legacySlamsTheFloor(GameTestHelper helper) {
        Stage s = new Stage(helper);
        LegacyEntity legacy = s.add(EnemyEntities.LEGACY.get(), 0, 0, 4);
        TokenEntity token = s.add(EnemyEntities.TOKEN.get(), 3, 0, 4);
        helper.runAtTickTime(65, () -> legacy.setNoAi(false));
        int[] slams = {0};
        EnemyState[] last = {EnemyState.SPAWNING};
        int[] into = {0};
        helper.onEachTick(() -> {
            EnemyState now = legacy.getEnemyState();
            if (now == EnemyState.ATTACK && last[0] != EnemyState.ATTACK) {
                slams[0]++;
                into[0] = 0;
            }
            last[0] = now;
            if (slams[0] == 0) return;
            into[0]++;
            // As high as a jump is, for as long as it is that high.
            if (slams[0] == 1 && into[0] <= 9) s.player.teleportTo(s.player.getX(), s.base.getY() + 1.9, s.player.getZ());
            if (slams[0] == 1 && into[0] == 10) s.stand(0, 0);
            if (slams[0] == 1) check(helper, s.player.getHealth() == s.player.getMaxHealth(), "hurt in the air " + into[0] + " ticks in");
        });
        helper.succeedWhen(() -> {
            float lost = s.player.getMaxHealth() - s.player.getHealth();
            helper.assertTrue(slams[0] == 2 && lost >= LegacyEntity.SLAM_DAMAGE - 0.01, "slam " + slams[0] + " took " + lost);
            helper.assertTrue(!token.isAlive(), "the Token beside it has " + token.getHealth());
            s.done();
        });
    }

    @GameTest(template = "empty", batch = "enemy_guess_on", timeoutTicks = 300)
    public static void speculatorHitsWhoGoesOn(GameTestHelper helper) {
        walkPastSpeculator(helper, false);
    }

    @GameTest(template = "empty", batch = "enemy_guess_stop", timeoutTicks = 300)
    public static void speculatorMissesWhoStops(GameTestHelper helper) {
        walkPastSpeculator(helper, true);
    }

    /** Straight across in front of it, stopping when the line shows or not. Walking starts before it does, so that its first guess counts. */
    private static void walkPastSpeculator(GameTestHelper helper, boolean stops) {
        Stage s = new Stage(helper);
        SpeculatorEntity speculator = s.add(EnemyEntities.SPECULATOR.get(), 0, 0, 7);
        double[] x = {-6.5};
        s.stand(x[0], -4);
        s.begin();
        boolean[] seen = {false, false};
        // The most it ever took: a player who dies has full health again.
        float[] lost = {0};
        helper.onEachTick(() -> {
            lost[0] = Math.max(lost[0], s.player.getMaxHealth() - s.player.getHealth());
            EnemyState now = speculator.getEnemyState();
            if (now == EnemyState.TELEGRAPH) seen[0] = true;
            if (now == EnemyState.ATTACK) seen[1] = true;
            if (helper.getTick() > 65 && x[0] < 6.5 && !(stops && seen[0])) x[0] += 0.1;
            s.stand(x[0], -4);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(seen[1] && speculator.getEnemyState() == EnemyState.MOVE && s.shots().isEmpty(), "still at it: " + speculator.getEnemyState());
            check(helper, stops ? lost[0] == 0 : lost[0] > 2 * SpeculatorEntity.SHOT_DAMAGE - 0.01, "it took " + lost[0] + " from someone who " + (stops ? "stopped" : "went on"));
            s.done();
        });
    }

    /** Whoever hangs on its cable takes half, until it is gone. It never picks more than three. */
    @GameTest(template = "empty", batch = "enemy_daemon", timeoutTicks = 400)
    public static void daemonHalvesDamage(GameTestHelper helper) {
        Stage s = new Stage(helper);
        s.stand(0, -5);
        DaemonEntity daemon = s.add(EnemyEntities.DAEMON.get(), 0, 2, 7);
        KcEnemyEntity scraper = s.add(EnemyEntities.SCRAPER.get(), 3, 0, 6);
        for (int i = 0; i < 3; i++) s.add(EnemyEntities.TOKEN.get(), -2 + i, 0, 5);
        helper.runAtTickTime(65, () -> daemon.setNoAi(false));
        helper.succeedWhen(() -> {
            helper.assertTrue(daemon.friends().size() == DaemonEntity.CABLES, daemon.friends().size() + " cables, it is in " + daemon.getEnemyState());
            helper.assertTrue(DaemonEntity.guard(scraper) == daemon, "the strongest of them has no cable");
            strike(s.player, scraper, 10, Vec3.ZERO);
            check(helper, Math.abs(scraper.getMaxHealth() - 5 - scraper.getHealth()) < 0.01, "10 took " + (scraper.getMaxHealth() - scraper.getHealth()));
            strike(s.player, daemon, 500, Vec3.ZERO);
            strike(s.player, scraper, 10, Vec3.ZERO);
            check(helper, Math.abs(scraper.getMaxHealth() - 15 - scraper.getHealth()) < 0.01, "still guarded by a dead Daemon");
            s.done();
        });
    }

    /** One hook after another, on an enemy that knows nothing of it. */
    @GameTest(template = "empty", batch = "enemy_modifier", timeoutTicks = 300)
    public static void modifiersHearWhatHappens(GameTestHelper helper) {
        List<String> heard = new ArrayList<>();
        Modifier spy = new Modifier("spy", 1) {
            @Override
            public void onSpawn(KcEnemyEntity enemy) {
                heard.add("spawn");
            }

            @Override
            public void onTick(KcEnemyEntity enemy) {
                if (!heard.contains("tick")) heard.add("tick");
            }

            @Override
            public void onAttack(KcEnemyEntity enemy) {
                if (!heard.contains("attack")) heard.add("attack");
            }

            @Override
            public void onHitPlayer(KcEnemyEntity enemy, Player player, DamageEvent hit) {
                if (!heard.contains("hit")) heard.add("hit");
            }

            @Override
            public void onHurt(KcEnemyEntity enemy, DamageSource source, float amount) {
                heard.add("hurt");
            }

            @Override
            public void onDeath(KcEnemyEntity enemy) {
                heard.add("death");
            }
        };
        Stage s = new Stage(helper);
        TokenEntity token = EnemyEntities.TOKEN.get().create(s.world);
        token.moveTo(s.at(0, 0, 8));
        Modifiers.put(token, spy);
        s.world.addFreshEntity(token);
        token.setNoAi(true);
        s.enemies.add(token);
        s.begin();
        check(helper, token.getMaxHealth() == 60 && token.getTags().contains(Modifiers.STRONG), "a modified Token has " + token.getMaxHealth() + " health");
        helper.onEachTick(() -> {
            if (heard.contains("hit") && !heard.contains("hurt")) strike(s.player, token, 5, Vec3.ZERO);
            else if (heard.contains("hurt") && token.isAlive()) strike(s.player, token, 500, Vec3.ZERO);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(heard.equals(List.of("spawn", "tick", "attack", "hit", "hurt", "death")), "it heard " + heard);
            s.done();
        });
    }
}
