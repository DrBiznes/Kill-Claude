package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.combat.status.Statuses;
import com.killclaude.director.Battle;
import com.killclaude.enemy.Cast;
import com.killclaude.enemy.ColdStartEntity;
import com.killclaude.enemy.CrawlerEntity;
import com.killclaude.enemy.DaemonEntity;
import com.killclaude.enemy.DiggerEntity;
import com.killclaude.enemy.EnemyTimings;
import com.killclaude.enemy.OutlinerEntity;
import com.killclaude.enemy.DriftEntity;
import com.killclaude.enemy.EvictorEntity;
import com.killclaude.enemy.Enemy;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.BarrierEntity;
import com.killclaude.enemy.BucketEntity;
import com.killclaude.enemy.GuardrailEntity;
import com.killclaude.enemy.CaptchaEntity;
import com.killclaude.enemy.BroadcasterEntity;
import com.killclaude.enemy.RaceConditionEntity;
import com.killclaude.enemy.EnemyProjectileEntity;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.ForkEntity;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.enemy.KcEnemyProjectile;
import com.killclaude.enemy.KiteEntity;
import com.killclaude.enemy.LegacyEntity;
import com.killclaude.enemy.LinterEntity;
import com.killclaude.enemy.ParcelEntity;
import com.killclaude.enemy.PatchEntity;
import com.killclaude.enemy.PingEntity;
import com.killclaude.enemy.PopUpEntity;
import com.killclaude.enemy.ScraperEntity;
import com.killclaude.enemy.SpeculatorEntity;
import com.killclaude.enemy.Tag;
import com.killclaude.enemy.TokenEntity;
import com.killclaude.enemy.UploaderEntity;
import com.killclaude.enemy.mod.Modifier;
import com.killclaude.enemy.mod.Modifiers;
import com.killclaude.items.ItemModule;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.level.Site;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
            world.getEntities((Entity) null, new AABB(base).inflate(120), e -> e instanceof KcEnemyEntity || e instanceof KcEnemyProjectile || e instanceof ItemEntity).forEach(Entity::discard);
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
            // One round is judged. It may start the next before these shots are gone, and that one rightly hits whoever still stands there.
            if (seen[1] && now == EnemyState.MOVE) speculator.setNoAi(true);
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

    /** Two bites, one from each jaw, and out of reach is out of both. Dead, it is two halves, and those are the end of it. */
    @GameTest(template = "empty", batch = "enemy_fork", timeoutTicks = 400)
    public static void forkSnapsTwiceAndSplits(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ForkEntity fork = s.add(EnemyEntities.FORK.get(), 0, 0, 5);
        s.begin();
        int[] bites = {0};
        float[] last = {s.player.getHealth()};
        helper.onEachTick(() -> {
            if (s.player.getHealth() < last[0]) bites[0]++;
            s.player.setHealth(s.player.getMaxHealth());
            last[0] = s.player.getHealth();
            if (fork.getEnemyState() != EnemyState.RECOVER || fork.isDeadOrDying()) return;
            check(helper, bites[0] == 2, bites[0] + " bites on someone standing right in front of it");
            strike(s.player, fork, 500, Vec3.ZERO);
            check(helper, fork.heirs().size() == 2, "it left " + fork.heirs().size() + " halves");
            for (LivingEntity half : fork.heirs()) {
                check(helper, half instanceof ForkEntity f && f.isHalf() && half.getMaxHealth() == ForkEntity.HALF_HP, "half a Fork has " + half.getMaxHealth() + " health");
                strike(s.player, half, 500, Vec3.ZERO);
                check(helper, ((ForkEntity) half).heirs().isEmpty(), "a half split again");
            }
            s.done();
        });
    }

    /** It finds the wall by itself and climbs it, its web slows and doesn't hurt, and one hit brings it down. */
    @GameTest(template = "empty", batch = "enemy_crawler", timeoutTicks = 500)
    public static void crawlerClimbsAndThrowsWebs(GameTestHelper helper) {
        Stage s = new Stage(helper);
        for (int x = -6; x <= 6; x++) for (int y = 1; y <= 6; y++) s.world.setBlock(s.base.offset(x, y, 14), Blocks.STONE.defaultBlockState(), 3);
        CrawlerEntity crawler = s.add(EnemyEntities.CRAWLER.get(), 0, 0, 5);
        s.begin();
        boolean[] seen = {false, false, false};
        helper.onEachTick(() -> {
            if (crawler.wall() != null && crawler.getY() - s.player.getY() > 1.8) seen[0] = true;
            if (s.player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) seen[1] = true;
            if (seen[0] && seen[1] && !seen[2] && crawler.wall() != null) {
                seen[2] = true;
                strike(s.player, crawler, 5, Vec3.ZERO);
                check(helper, crawler.wall() == null && crawler.isOnItsBack(), "a hit doesn't bring it off the wall");
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(seen[0], "it is not up a wall, it is at " + crawler.position().subtract(s.at(0, 0, 0)) + " in " + crawler.getEnemyState() + " on " + crawler.wall());
            helper.assertTrue(seen[1], "no web has slowed the player");
            helper.assertTrue(seen[2] && crawler.onGround() && !crawler.isOnItsBack(), "it didn't get up again");
            check(helper, s.player.getHealth() == s.player.getMaxHealth(), "a web hurt");
            s.done();
        });
    }

    /** What each modifier leaves behind, on a Token: the plainest enemy there is. */
    @GameTest(template = "empty", batch = "enemy_modifier_kinds", timeoutTicks = 900)
    public static void modifiersDoWhatTheySay(GameTestHelper helper) {
        Stage s = new Stage(helper);
        List<String> kinds = List.of("ignited", "shocking", "frozen", "echoing", "verbose");
        int[] at = {-1, 0};
        TokenEntity[] token = {null};
        Set<String> seen = new HashSet<>();
        helper.onEachTick(() -> {
            if (helper.getTick() < 65) return;
            s.player.setHealth(s.player.getMaxHealth());
            if (token[0] == null || at[1]++ > 130) {
                if (token[0] != null) {
                    String kind = kinds.get(at[0]);
                    Set<String> wanted = switch (kind) {
                        case "ignited" -> Set.of("EMBER", "burn");
                        case "shocking" -> Set.of("SHOCK");
                        case "frozen" -> Set.of("FROST", "slow");
                        case "echoing" -> Set.of("ECHO");
                        default -> Set.of("shots");
                    };
                    check(helper, seen.containsAll(wanted), kind + ": saw " + seen + ", wanted " + wanted);
                    token[0].discard();
                }
                if (++at[0] == kinds.size()) {
                    s.done();
                    return;
                }
                clean(s);
                seen.clear();
                at[1] = 0;
                token[0] = EnemyEntities.TOKEN.get().create(s.world);
                token[0].moveTo(s.at(0, 0, 8));
                Modifiers.put(token[0], Modifiers.get(kinds.get(at[0])));
                s.world.addFreshEntity(token[0]);
                s.enemies.add(token[0]);
            }
            if (at[1] == 100) strike(s.player, token[0], 5, Vec3.ZERO);
            if (at[1] == 105) strike(s.player, token[0], 500, Vec3.ZERO);
            for (PatchEntity patch : patches(s)) seen.add(patch.kind().name());
            if (!s.shots().isEmpty()) seen.add("shots");
            if (s.player.getRemainingFireTicks() > 0) seen.add("burn");
            if (s.player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) seen.add("slow");
        });
    }

    private static List<PatchEntity> patches(Stage s) {
        return s.world.getEntitiesOfClass(PatchEntity.class, new AABB(s.base).inflate(24));
    }

    private static void clean(Stage s) {
        patches(s).forEach(Entity::discard);
        s.shots().forEach(Entity::discard);
        s.player.removeAllEffects();
        s.player.clearFire();
    }

    /** Three hits, a second apart, however often it is lit again meanwhile. */
    @GameTest(template = "empty", batch = "enemy_burn", timeoutTicks = 300)
    public static void burnsDontAddUp(GameTestHelper helper) {
        Stage s = new Stage(helper);
        float[] lost = {0};
        helper.runAtTickTime(65, () -> {
            for (int i = 0; i < 5; i++) Statuses.burn(null, s.player, PatchEntity.EMBER, 1, 3);
        });
        helper.onEachTick(() -> {
            lost[0] += s.player.getMaxHealth() - s.player.getHealth();
            s.player.setHealth(s.player.getMaxHealth());
        });
        helper.runAtTickTime(180, () -> {
            check(helper, Math.abs(lost[0] - 3) < 0.05, "five burns at once took " + lost[0] + " and not 3");
            s.done();
        });
    }

    /** Any modifier on anyone: no error, and it can still be killed. */
    @GameTest(template = "empty", batch = "enemy_modifier_all", timeoutTicks = 1200)
    public static void everyModifierFitsEveryEnemy(GameTestHelper helper) {
        Stage s = new Stage(helper);
        // All of them at once can kill in one tick, and a player who dies has the whole arena cleared.
        s.player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        s.player.setHealth(1000);
        List<Enemy<?>> all = EnemyEntities.forSale().stream().filter(e -> !e.has(Tag.NO_MODIFIER)).toList();
        List<Modifier> modifiers = Modifiers.on(2);
        check(helper, modifiers.size() == 5, modifiers.size() + " modifiers on layer 2");
        for (int round = 0; round < modifiers.size(); round++) {
            Modifier modifier = modifiers.get(round);
            helper.runAtTickTime(65 + round * 200L, () -> {
                clean(s);
                for (int i = 0; i < all.size(); i++) {
                    KcEnemyEntity enemy = (KcEnemyEntity) all.get(i).get().create(s.world);
                    enemy.moveTo(s.at(-6 + i % 4 * 4, all.get(i).has(Tag.FLYING) ? 2.5 : 0, 3 + i / 4 * 3));
                    Modifiers.put(enemy, modifier);
                    s.world.addFreshEntity(enemy);
                    s.enemies.add(enemy);
                }
            });
            helper.runAtTickTime(65 + round * 200L + 180, () -> {
                for (KcEnemyEntity enemy : s.enemies) {
                    check(helper, enemy.modifierId().equals(modifier.id()), enemy.getType() + " has " + enemy.modifierId());
                    if (enemy instanceof CaptchaEntity captcha) captcha.open();
                    for (int i = 0; i < 4 && enemy.isAlive(); i++) strike(s.player, enemy, 5000, Vec3.ZERO);
                    check(helper, enemy.isDeadOrDying(), modifier.id() + " " + enemy.getType() + " doesn't die");
                    enemy.heirs().forEach(Entity::discard);
                    enemy.discard();
                }
                s.enemies.clear();
            });
        }
        helper.onEachTick(() -> s.player.setHealth(s.player.getMaxHealth()));
        helper.runAtTickTime(65 + modifiers.size() * 200L, () -> {
            clean(s);
            s.done();
        });
    }

    /** A room with one Fork in it is won when both halves are gone, and not before. */
    @GameTest(template = "empty", batch = "enemy_fork_room", timeoutTicks = 500)
    public static void aRoomWaitsForTheHalves(GameTestHelper helper) {
        Stage s = new Stage(helper);
        BlockPos origin = s.base.offset(0, 1, 12);
        Site.Fight fight = new Site.Fight("test", Site.box(-9, 0, -9, 9, 9, 9), List.of(), List.of(), List.of(Site.ground(0, 0, 0)), 3, 1, false, null, null).only("fork");
        Battle battle = Battle.of(s.world, new Site("test_fork", origin, 1), fight, 1, 1, Cast.everyone(Cast.Home.of(2)), 1);
        check(helper, battle.plan().equals(List.of(List.of("fork"))), "the fight brings " + battle.plan());
        int[] killed = {0};
        helper.onEachTick(() -> {
            s.player.setHealth(s.player.getMaxHealth());
            if (battle.tick(List.of(s.player), 0)) {
                check(helper, killed[0] == 3, "the room opened after " + killed[0] + " kills");
                battle.end();
                s.done();
                return;
            }
            if (helper.getTick() % 20 != 0 || battle.enemies().isEmpty() || !(s.world.getEntity(battle.enemies().get(0)) instanceof KcEnemyEntity enemy)) return;
            strike(s.player, enemy, 5000, Vec3.ZERO);
            killed[0]++;
        });
    }

    /** Whatever bursts moves what lies about. */
    @GameTest(template = "empty", batch = "enemy_push", timeoutTicks = 300)
    public static void popUpsThrowCrates(GameTestHelper helper) {
        Stage s = new Stage(helper);
        PopUpEntity popUp = s.add(EnemyEntities.POP_UP.get(), 0, 0.5, 5);
        BlockPos at = BlockPos.containing(s.at(1.2, 0, 5));
        s.world.setBlock(at, Blocks.OAK_PLANKS.defaultBlockState(), 3);
        UUID crate = SableBridge.assemble(s.world, at, at, at, "kc_pushed_crate");
        check(helper, crate != null, "no crate");
        Vec3[] before = {null};
        helper.runAtTickTime(80, () -> {
            before[0] = SableBridge.position(s.world, crate);
            check(helper, before[0] != null, "the crate is gone");
            strike(s.player, popUp, 500, Vec3.ZERO);
        });
        helper.runAtTickTime(110, () -> {
            Vec3 now = SableBridge.position(s.world, crate);
            check(helper, now != null && now.x - before[0].x > 0.5, "the crate went from " + before[0] + " to " + now);
            SableBridge.removeNamed(s.world, "kc_pushed_crate");
            s.done();
        });
    }

    // ---------------------------------------------------------------- met on layer 3 first

    /** One is bought and two come, one on each side. Whoever stays is cut twice, a step forward is out of both, and the fight waits for the second. */
    @GameTest(template = "empty", batch = "enemy_race", timeoutTicks = 700)
    public static void raceConditionCutsFromBothSides(GameTestHelper helper) {
        Stage s = new Stage(helper);
        RaceConditionEntity first = s.add(EnemyEntities.RACE_CONDITION.get(), 0, 0, 8);
        helper.runAtTickTime(65, () -> {
            check(helper, first.twin() != null && first.twin().isMirrored(), "it came alone");
            check(helper, first.heirs().equals(List.of(first.twin())) && first.twin().heirs().isEmpty(), "the fight doesn't know of the second");
            s.enemies.add(first.twin());
            s.enemies.forEach(e -> e.setNoAi(false));
        });
        int[] round = {0};
        EnemyState[] last = {EnemyState.SPAWNING};
        helper.onEachTick(() -> {
            if (helper.getTick() < 66 || first.twin() == null) return;
            EnemyState now = first.getEnemyState();
            if (now == EnemyState.TELEGRAPH && last[0] != now) {
                s.player.setHealth(s.player.getMaxHealth());
                Vec3 one = first.position().subtract(s.player.position()), two = first.twin().position().subtract(s.player.position());
                check(helper, first.twin().getEnemyState() == now && one.x * two.x < 0 && Math.abs(one.z) < 0.2, "they stand at " + one + " and " + two);
                // The second time, one step forward.
                if (round[0] == 1) s.stand(0, 1.3);
            }
            if (now == EnemyState.RECOVER && last[0] == EnemyState.ATTACK) {
                float lost = s.player.getMaxHealth() - s.player.getHealth();
                float due = round[0] == 0 ? 2 * RaceConditionEntity.SLASH_DAMAGE : 0;
                check(helper, Math.abs(lost - due) < 0.01, "round " + round[0] + " took " + lost + ", not " + due);
                if (++round[0] == 2) {
                    strike(s.player, first, 500, Vec3.ZERO);
                    check(helper, first.heirs().size() == 1 && first.heirs().get(0).isAlive(), "the second one is gone with the first");
                    s.done();
                }
            }
            last[0] = now;
        });
    }

    /** Its ring gets whoever stands still and leaves whoever goes to the gap. */
    @GameTest(template = "empty", batch = "enemy_broadcaster", timeoutTicks = 700)
    public static void broadcasterLeavesAGap(GameTestHelper helper) {
        Stage s = new Stage(helper);
        BroadcasterEntity broadcaster = s.add(EnemyEntities.BROADCASTER.get(), 0, 0, 5);
        s.begin();
        int[] rings = {0}, most = {0};
        EnemyState[] last = {EnemyState.SPAWNING};
        helper.onEachTick(() -> {
            EnemyState now = broadcaster.getEnemyState();
            most[0] = Math.max(most[0], s.shots().size());
            if (now == EnemyState.TELEGRAPH && last[0] != now) {
                float lost = s.player.getMaxHealth() - s.player.getHealth();
                if (rings[0] == 1) check(helper, lost > 0, "a ring went by someone who stood still");
                if (rings[0] == 2) {
                    check(helper, lost == 0, "the gap took " + lost);
                    check(helper, most[0] >= 20 && most[0] <= 40, most[0] + " shots at once");
                    s.done();
                    return;
                }
                s.player.setHealth(s.player.getMaxHealth());
                if (rings[0] == 1) {
                    double away = s.player.position().subtract(broadcaster.position()).horizontalDistance();
                    Vec3 gap = broadcaster.position().add(KcEnemyEntity.dirOfYaw(broadcaster.aimYaw() + 180).scale(away));
                    s.player.teleportTo(gap.x, gap.y, gap.z);
                }
                rings[0]++;
            }
            last[0] = now;
        });
    }

    /** Only its panels, only from the front, only in order. Blasts do it too, slowly. Open, it is an enemy like any other. */
    @GameTest(template = "empty", batch = "enemy_captcha", timeoutTicks = 500)
    public static void captchaIsSolvedInOrder(GameTestHelper helper) {
        Stage s = new Stage(helper);
        CaptchaEntity captcha = s.add(EnemyEntities.CAPTCHA.get(), 0, 0, 3);
        captcha.moveTo(captcha.getX(), captcha.getY(), captcha.getZ(), 180, 0);
        helper.runAtTickTime(65, () -> captcha.setNoAi(false));
        helper.runAtTickTime(95, () -> {
            captcha.setNoAi(true);
            press(s, captcha, 1);
            check(helper, captcha.solved() == 0, "the second panel counted first");
            press(s, captcha, 0);
            press(s, captcha, 0);
            check(helper, captcha.solved() == 1, "the first panel made it " + captcha.solved());
            press(s, captcha, 2);
            check(helper, captcha.solved() == 0, "the wrong one didn't light them again");
            press(s, captcha, 0);
            press(s, captcha, 1);
            Vec3 back = captcha.position().subtract(KcEnemyEntity.dirOfYaw(captcha.getYRot()).scale(2));
            Vec3 front = s.player.position();
            s.player.teleportTo(back.x, back.y, back.z);
            press(s, captcha, 2);
            check(helper, captcha.solved() == 2, "a panel was hit through its back");
            s.player.teleportTo(front.x, front.y, front.z);
            check(helper, captcha.getHealth() == captcha.getMaxHealth(), "it was hurt while it was shut");
            strike(s.player, captcha, 500, Vec3.ZERO);
            check(helper, captcha.solved() == 2, "a blast was as quick as aiming");
        });
        helper.runAtTickTime(130, () -> {
            strike(s.player, captcha, 500, Vec3.ZERO);
            check(helper, captcha.isOpen() && captcha.isAlive(), "a blast didn't press the last one: " + captcha.solved());
            strike(s.player, captcha, 500, Vec3.ZERO);
            check(helper, !captcha.isAlive(), "open, it isn't hurt");
            s.done();
        });
    }

    private static void press(Stage s, CaptchaEntity captcha, int panel) {
        s.player.lookAt(EntityAnchorArgument.Anchor.EYES, captcha.panelPosition(panel));
        Combat.api().damage(DamageEvent.of(s.player, captcha, KcIds.id("test"), DamageEvent.Kind.MELEE, 5).noCrit().hitStop(0));
    }

    /** It raises its wall across your way. Nobody walks through, no shot of theirs flies through, and it goes again. In a narrow place there is none. */
    @GameTest(template = "empty", batch = "enemy_guardrail", timeoutTicks = 500)
    public static void guardrailBlocksTheWay(GameTestHelper helper) {
        Stage s = new Stage(helper);
        s.stand(0, -3);
        GuardrailEntity guardrail = s.add(EnemyEntities.GUARDRAIL.get(), 0, 0, 7);
        s.begin();
        int[] stood = {0};
        helper.onEachTick(() -> {
            List<BarrierEntity> walls = s.world.getEntitiesOfClass(BarrierEntity.class, new AABB(s.base).inflate(24));
            check(helper, walls.size() <= 1, walls.size() + " walls at once");
            if (stood[0] > 0 && walls.isEmpty()) {
                check(helper, stood[0] >= BarrierEntity.STANDS - 2, "it stood for " + stood[0]);
                check(helper, s.player.getHealth() == s.player.getMaxHealth(), "a wall hurt someone");
                s.done();
                return;
            }
            if (walls.isEmpty()) return;
            BarrierEntity wall = walls.get(0);
            if (!wall.stands()) {
                check(helper, !wall.canBeCollidedWith(), "it blocks before it stands");
                return;
            }
            if (stood[0]++ != 2) return;
            check(helper, wall.isAlongX() && wall.getZ() > s.player.getZ() && wall.getZ() < guardrail.getZ(), "it stands at " + wall.position().subtract(s.at(0, 0, 0)));
            // A push of six blocks ends at the wall.
            Vec3 from = s.player.position();
            s.player.move(MoverType.SELF, new Vec3(0, 0, 6));
            check(helper, s.player.getZ() < wall.getZ(), "somebody walked through it");
            s.player.teleportTo(from.x, from.y, from.z);
            var shot = EnemyProjectiles.spawn(s.world, guardrail, wall.position().add(0, 1, 1.5), new Vec3(0, 0, -1), 8, ProjectileColor.ORANGE, 2, KcIds.id("test"), 60);
            helper.runAfterDelay(20, () -> check(helper, shot != null && shot.isRemoved() && s.player.getHealth() == s.player.getMaxHealth(), "a shot went through it"));
        });
    }

    private static void cut(Stage s, LivingEntity target) {
        Combat.api().damage(DamageEvent.of(s.player, target, KcIds.id("test"), DamageEvent.Kind.MELEE, 5).noCrit().hitStop(0));
    }

    /** It dives where you stood, hurts you once, sticks in the ground for two seconds and goes up again. A step aside is enough. */
    @GameTest(template = "empty", batch = "enemy_kite", timeoutTicks = 700)
    public static void kiteDivesAndSticks(GameTestHelper helper) {
        Stage s = new Stage(helper);
        KiteEntity kite = s.add(EnemyEntities.KITE.get(), 0, 4, 6);
        s.begin();
        String[] story = {""};
        helper.runAtTickTime(690, () -> check(helper, false, "no second dive: " + story[0]));
        EnemyState[] last = {EnemyState.IDLE};
        int[] count = {0, 0};
        float[] before = {0};
        helper.onEachTick(() -> {
            EnemyState now = kite.getEnemyState();
            if (now == EnemyState.STUNNED) {
                if (last[0] != now) count[0]++;
                count[1]++;
                check(helper, kite.getY() < s.at(0, 1, 0).y, "it sticks in the air at " + kite.position().subtract(s.at(0, 0, 0)));
            }
            if (now == EnemyState.TELEGRAPH && last[0] != now) {
                before[0] = s.player.getHealth();
                check(helper, kite.getY() > s.at(0, 1.5, 0).y, "it dives from the floor");
                // Aside of its line: a step along it doesn't help.
                Vec3 line = KcEnemyEntity.dirOfYaw(kite.getYRot()), from = s.player.position().subtract(s.at(0, 0, 0));
                if (count[0] == 1) s.stand(from.x - line.z * 2.5, from.z + line.x * 2.5);
            }
            if (now != last[0] || helper.getTick() % 100 == 0) story[0] += helper.getTick() + " " + now + " " + BlockPos.containing(kite.position().subtract(s.at(0, 0, 0))).toShortString() + "; ";
            if (now != EnemyState.STUNNED && last[0] == EnemyState.STUNNED) {
                check(helper, count[1] >= KiteEntity.STUCK_TICKS - 1, "stuck for " + count[1]);
                float lost = before[0] - s.player.getHealth();
                check(helper, count[0] == 1 ? lost > 1 && lost <= KiteEntity.DIVE_DAMAGE + 0.01 : lost <= 0, "dive " + count[0] + " took " + lost);
                count[1] = 0;
                if (count[0] == 2) s.done();
            }
            last[0] = now;
        });
    }

    /** Under the sand it comes to you, and up where you stand. Planks under your feet keep it off, and on them it has to walk. */
    @GameTest(template = "empty", batch = "enemy_digger", timeoutTicks = 900)
    public static void diggerComesUpUnderYou(GameTestHelper helper) {
        Stage s = new Stage(helper);
        BlockPos under = BlockPos.containing(s.at(0, -1, 0));
        for (BlockPos at : BlockPos.betweenClosed(under.offset(-7, 0, -8), under.offset(7, 0, 8))) s.world.setBlock(at, Blocks.SANDSTONE.defaultBlockState(), 3);
        DiggerEntity digger = s.add(EnemyEntities.DIGGER.get(), 0, 0, 6);
        s.begin();
        boolean[] swam = {false};
        int[] hurtAt = {0};
        helper.onEachTick(() -> {
            if (hurtAt[0] > 0) return;
            swam[0] |= !digger.isOut() && digger.getBbHeight() < 0.6;
            if (s.player.getHealth() == s.player.getMaxHealth()) return;
            check(helper, swam[0] && digger.isOut(), "it never swam, or isn't out after its jump");
            check(helper, Math.abs(s.player.getMaxHealth() - DiggerEntity.RISE_DAMAGE - s.player.getHealth()) < 0.01, "the player has " + s.player.getHealth());
            hurtAt[0] = 1;
            for (BlockPos at : BlockPos.betweenClosed(under.offset(-2, 0, -2), under.offset(2, 0, 2))) s.world.setBlock(at, Blocks.OAK_PLANKS.defaultBlockState(), 3);
            s.stand(0, 0);
            float before = s.player.getHealth();
            helper.runAfterDelay(25, () -> check(helper, digger.isOut() && digger.getEnemyState() == EnemyState.RECOVER, "it doesn't rest"));
            helper.runAfterDelay(200, () -> {
                check(helper, s.player.getHealth() >= before, "it came up through planks");
                digger.moveTo(s.at(0, 0, 2));
            });
            helper.runAfterDelay(215, () -> {
                check(helper, digger.isOut(), "it swims in planks");
                for (BlockPos at : BlockPos.betweenClosed(under.offset(-7, 0, -8), under.offset(7, 0, 8))) s.world.setBlock(at, Blocks.STONE.defaultBlockState(), 3);
                s.done();
            });
        });
    }

    /** Shut, a sword does nothing. While it throws it does, the sand makes you slow, and a blast takes the bucket for good. */
    @GameTest(template = "empty", batch = "enemy_bucket", timeoutTicks = 500)
    public static void bucketOpensToThrow(GameTestHelper helper) {
        Stage s = new Stage(helper);
        BucketEntity crab = s.add(EnemyEntities.BUCKET.get(), 0, 0, 7);
        s.begin();
        int[] step = {0};
        helper.onEachTick(() -> {
            if (step[0] == 0 && crab.getEnemyState() == EnemyState.MOVE) {
                cut(s, crab);
                check(helper, crab.getHealth() == crab.getMaxHealth(), "hurt through its bucket");
                step[0] = 1;
            } else if (step[0] == 1 && crab.isOpen()) {
                cut(s, crab);
                check(helper, crab.getHealth() < crab.getMaxHealth() && !crab.isBare(), "open, it isn't hurt");
                step[0] = 2;
            } else if (step[0] == 2 && s.player.getHealth() < s.player.getMaxHealth()) {
                check(helper, Math.abs(s.player.getMaxHealth() - ParcelEntity.SAND_DAMAGE - s.player.getHealth()) < 0.01, "the player has " + s.player.getHealth());
                check(helper, s.player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) || s.player.getSpeed() < 0.09, "wet sand doesn't slow");
                step[0] = 3;
            } else if (step[0] == 3 && !crab.isOpen()) {
                strike(s.player, crab, 1, Vec3.ZERO);
                check(helper, crab.isBare(), "a blast leaves the bucket on");
                float before = crab.getHealth();
                helper.runAfterDelay(12, () -> {
                    cut(s, crab);
                    check(helper, crab.getHealth() < before, "without its bucket it isn't hurt");
                    s.done();
                });
                step[0] = 4;
            }
        });
    }

    /** It slides through you once and lies there. Off a wall it comes back, and whoever hits it on its way sends it into a friend. */
    @GameTest(template = "empty", batch = "enemy_drift", timeoutTicks = 900)
    public static void driftSlidesAndIsSentBack(GameTestHelper helper) {
        Stage s = new Stage(helper);
        BlockPos under = BlockPos.containing(s.at(0, -1, 0));
        for (BlockPos at : BlockPos.betweenClosed(under.offset(-7, 1, -5), under.offset(7, 3, -5))) s.world.setBlock(at, Blocks.STONE.defaultBlockState(), 3);
        DriftEntity drift = s.add(EnemyEntities.DRIFT.get(), 0, 0, 5);
        KcEnemyEntity friend = s.add(EnemyEntities.LEGACY.get(), 0, 0, 9);
        helper.runAtTickTime(65, () -> drift.setNoAi(false));
        EnemyState[] last = {EnemyState.IDLE};
        int[] slides = {0};
        double[] nearest = {99};
        helper.onEachTick(() -> {
            EnemyState now = drift.getEnemyState();
            if (now == EnemyState.ATTACK) nearest[0] = Math.min(nearest[0], drift.getZ() - s.at(0, 0, 0).z);
            if (now == EnemyState.ATTACK && last[0] != now) slides[0]++;
            if (now == EnemyState.STUNNED && last[0] != now && slides[0] == 1) {
                check(helper, Math.abs(s.player.getMaxHealth() - DriftEntity.SLIDE_DAMAGE - s.player.getHealth()) < 0.01 || Math.abs(s.player.getMaxHealth() - 2 * DriftEntity.SLIDE_DAMAGE - s.player.getHealth()) < 0.01,
                        "the player has " + s.player.getHealth());
                check(helper, nearest[0] < -3 && drift.getZ() - s.at(0, 0, 0).z > nearest[0] + 0.8, "it didn't come back off the wall: " + nearest[0]);
                check(helper, friend.getHealth() == friend.getMaxHealth(), "by itself it hurt a friend");
                drift.teleportTo(s.at(0, 0, 5).x, s.at(0, 0, 5).y, s.at(0, 0, 5).z);
                s.stand(0, 0);
            }
            if (now == EnemyState.ATTACK && slides[0] == 2 && last[0] != now) {
                float health = s.player.getHealth();
                Combat.api().damage(DamageEvent.of(s.player, drift, KcIds.id("test"), DamageEvent.Kind.MELEE, 2).noCrit().hitStop(0));
                helper.runAfterDelay(30, () -> {
                    check(helper, Math.abs(friend.getMaxHealth() - 8 - friend.getHealth()) < 0.01, "sent off, it took " + (friend.getMaxHealth() - friend.getHealth()) + " from the Legacy, and is at " + drift.position().subtract(s.at(0, 0, 0)));
                    check(helper, s.player.getHealth() >= health, "sent off, it hurt a player");
                    for (BlockPos at : BlockPos.betweenClosed(under.offset(-7, 1, -5), under.offset(7, 3, -5))) s.world.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
                    s.done();
                });
                slides[0] = 3;
            }
            last[0] = now;
        });
    }

    /** In its ice it does nothing. Near, it cracks for a second and jumps at where you stood. */
    @GameTest(template = "empty", batch = "enemy_cold_start", timeoutTicks = 500)
    public static void coldStartWaitsAndJumps(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ColdStartEntity cold = s.add(EnemyEntities.COLD_START.get(), 0, 0, 8);
        s.begin();
        int[] seen = {0};
        helper.runAtTickTime(130, () -> {
            check(helper, cold.isFrozen() && cold.getEnemyState() == EnemyState.IDLE && cold.position().distanceTo(s.at(0, 0, 8)) < 0.1, "it didn't wait for anybody");
            s.stand(0, 4);
            seen[0] = 1;
        });
        helper.onEachTick(() -> {
            if (seen[0] == 1 && cold.getEnemyState() == EnemyState.ATTACK) {
                check(helper, !cold.isFrozen(), "it jumps in its block");
                seen[0] = 2;
            }
            if (seen[0] == 2 && cold.getEnemyState() == EnemyState.RECOVER) {
                check(helper, Math.abs(s.player.getMaxHealth() - ColdStartEntity.JUMP_DAMAGE - s.player.getHealth()) < 0.01, "the player has " + s.player.getHealth());
                check(helper, cold.position().distanceTo(s.at(0, 0, 4)) < 1, "it came down at " + cold.position().subtract(s.at(0, 0, 0)));
                seen[0] = 3;
                s.done();
            }
        });
    }

    /** A shove sends it off, block and all, and what it hits takes 8. Then it wakes. */
    @GameTest(template = "empty", batch = "enemy_cold_block", timeoutTicks = 300)
    public static void aBlockOfIceBowls(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ColdStartEntity cold = s.add(EnemyEntities.COLD_START.get(), 0, 0, 2);
        KcEnemyEntity friend = s.add(EnemyEntities.LEGACY.get(), 0, 0, 7);
        s.stand(0, -4);
        helper.runAtTickTime(65, () -> cold.setNoAi(false));
        helper.runAtTickTime(110, () -> strike(s.player, cold, 1, new Vec3(0, 0.1, 0.6)));
        helper.runAtTickTime(135, () -> {
            check(helper, Math.abs(friend.getMaxHealth() - 8 - friend.getHealth()) < 0.01, "the Legacy lost " + (friend.getMaxHealth() - friend.getHealth()) + ", the block is at " + cold.position().subtract(s.at(0, 0, 0)));
        });
        helper.runAtTickTime(175, () -> {
            check(helper, !cold.isFrozen() || cold.getEnemyState() == EnemyState.TELEGRAPH, "it sleeps on");
            s.done();
        });
    }

    /** It takes what lies about and throws it at you. A hit makes it drop the thing, and dead it gives back more than it took. */
    @GameTest(template = "empty", batch = "enemy_evictor", timeoutTicks = 700)
    public static void evictorCarriesAndThrows(GameTestHelper helper) {
        Stage s = new Stage(helper);
        s.stand(0, -3);
        ItemEntity coin = new ItemEntity(s.world, s.at(0, 0, 8).x, s.at(0, 0, 8).y, s.at(0, 0, 8).z, new ItemStack(ItemModule.TOKEN_COIN.get(), 3), 0, 0, 0);
        coin.setNeverPickUp();
        s.world.addFreshEntity(coin);
        EvictorEntity crab = s.add(EnemyEntities.EVICTOR.get(), 0, 0, 5);
        s.begin();
        int[] step = {0};
        helper.onEachTick(() -> {
            if (step[0] == 0 && crab.isCarrying()) {
                step[0] = 1;
                helper.runAfterDelay(3, () -> check(helper, coin.isAlive() && coin.getY() > crab.getY() + 1, "it isn't over its head: " + coin.isAlive() + " " + coin.position().subtract(crab.position()) + " " + crab.isCarrying() + " " + crab.getEnemyState() + ", player " + s.player.position().subtract(crab.position())));
            }
            if (step[0] == 1 && s.player.getHealth() < s.player.getMaxHealth()) {
                check(helper, Math.abs(s.player.getMaxHealth() - 3 - s.player.getHealth()) < 0.01, "the player has " + s.player.getHealth());
                step[0] = 2;
                s.stand(0, -5.5);
            }
            if (step[0] != 2 && step[0] != 3) return;
            if (step[0] == 2 && coin.isAlive()) {
                // Back to where only the crab can have it.
                coin.setPos(crab.position().add(0, 0.2, 1));
                coin.setDeltaMovement(Vec3.ZERO);
                step[0] = 3;
            }
            if (step[0] == 3 && crab.isCarrying()) {
                step[0] = 4;
                strike(s.player, crab, 1, Vec3.ZERO);
                check(helper, !crab.isCarrying() && coin.isAlive(), "hit, it holds on to it");
                strike(s.player, crab, 500, Vec3.ZERO);
                int all = s.world.getEntitiesOfClass(ItemEntity.class, crab.getBoundingBox().inflate(4), i -> i.getItem().is(ItemModule.TOKEN_COIN.get())).stream().mapToInt(i -> i.getItem().getCount()).sum();
                check(helper, all >= 4, "of three Tokens it gave back " + all);
                s.world.getEntitiesOfClass(ItemEntity.class, new AABB(s.base).inflate(24)).forEach(Entity::discard);
                s.done();
            }
        });
    }

    /** A loose crate flies at you as well. A thief doesn't attack, and is gone with its loot. */
    @GameTest(template = "empty", batch = "enemy_evictor_crate", timeoutTicks = 900)
    public static void evictorThrowsCratesAndSteals(GameTestHelper helper) {
        Stage s = new Stage(helper);
        s.stand(0, -3);
        BlockPos crateAt = BlockPos.containing(s.at(0, 0, 8));
        com.killclaude.physics.PhysicsProps.CRATE.spawn(s.world, crateAt, crateAt, "test_evictor");
        EvictorEntity crab = s.add(EnemyEntities.EVICTOR.get(), 0, 0, 5);
        s.begin();
        int[] step = {0};
        helper.onEachTick(() -> {
            if (step[0] == 0 && crab.isCarrying()) step[0] = 1;
            if (step[0] == 1 && s.player.getHealth() < s.player.getMaxHealth()) {
                float lost = s.player.getMaxHealth() - s.player.getHealth();
                KillClaude.LOGGER.info("[test] an Evictor's crate took {}", lost);
                check(helper, lost > 1 && lost <= 5, "a crate took " + lost);
                com.killclaude.physics.PhysicsRegistry.remove(s.world, "test_evictor");
                crab.discard();
                step[0] = 2;
                s.stand(0, -5.5);
                ItemEntity gold = new ItemEntity(s.world, s.at(0, 0, 8).x, s.at(0, 0, 8).y, s.at(0, 0, 8).z, new ItemStack(net.minecraft.world.item.Items.GOLD_INGOT), 0, 0, 0);
                s.world.addFreshEntity(gold);
                float health = s.player.getHealth();
                EvictorEntity thief = s.add(EnemyEntities.EVICTOR.get(), 0, 0, 5);
                thief.setNoAi(false);
                thief.steal(List.of(s.at(5, 0, 0), s.at(5, 0, 12)), thing -> {
                    check(helper, thing == gold && s.player.getHealth() >= health, "it stole something else, or attacked");
                    helper.runAfterDelay(2, () -> {
                        check(helper, thief.isRemoved() && gold.isRemoved(), "it is still there");
                        s.done();
                    });
                });
            }
        });
    }

    /** It stands still for 1.2 seconds and hits once for 4. Hit while it waits, it fires nothing and needs two seconds. */
    @GameTest(template = "empty", batch = "enemy_deadlock", timeoutTicks = 800)
    public static void deadlockDrawsAndFumbles(GameTestHelper helper) {
        Stage s = new Stage(helper);
        com.killclaude.enemy.DeadlockEntity deadlock = s.add(EnemyEntities.DEADLOCK.get(), 0, 0, 7);
        s.begin();
        int[] step = {0}, since = {0};
        float[] health = {0};
        double[] stood = {0, 0};
        helper.onEachTick(() -> {
            since[0]++;
            EnemyState state = deadlock.getEnemyState();
            switch (step[0]) {
                case 0 -> {
                    if (state != EnemyState.TELEGRAPH) return;
                    stood[0] = deadlock.getX();
                    stood[1] = deadlock.getZ();
                    next(step, since);
                }
                case 1 -> {
                    if (state == EnemyState.TELEGRAPH) {
                        check(helper, s.player.getHealth() == s.player.getMaxHealth(), "it hurts before it has drawn");
                        check(helper, Math.hypot(deadlock.getX() - stood[0], deadlock.getZ() - stood[1]) < 0.3, "it walks while it waits");
                        return;
                    }
                    check(helper, since[0] >= EnemyTimings.DEADLOCK_DRAW_TELEGRAPH - 1, "it fired after " + since[0] + " ticks");
                    next(step, since);
                }
                case 2 -> {
                    if (since[0] < 12) return;
                    check(helper, Math.abs(s.player.getMaxHealth() - com.killclaude.enemy.DeadlockEntity.SHOT_DAMAGE - s.player.getHealth()) < 0.01, "the player has " + s.player.getHealth());
                    next(step, since);
                }
                case 3 -> {
                    if (state != EnemyState.TELEGRAPH || since[0] < 5) return;
                    health[0] = s.player.getHealth();
                    cut(s, deadlock);
                    check(helper, deadlock.getEnemyState() == EnemyState.RECOVER, "a hit doesn't make it fumble");
                    next(step, since);
                }
                case 4 -> {
                    if (state == EnemyState.RECOVER) return;
                    check(helper, since[0] >= com.killclaude.enemy.DeadlockEntity.FUMBLE_TICKS, "it had itself together after " + since[0] + " ticks");
                    check(helper, s.player.getHealth() == health[0], "it fired although it fumbled");
                    s.done();
                }
                default -> { }
            }
        });
    }

    /** Its circle closes after two and a half seconds and lifts what is inside, its friend too. A hit spoils the line, and so does stepping out. */
    @GameTest(template = "empty", batch = "enemy_outliner", timeoutTicks = 1200)
    public static void outlinerDrawsItsCircle(GameTestHelper helper) {
        Stage s = new Stage(helper);
        OutlinerEntity outliner = s.add(EnemyEntities.OUTLINER.get(), 0, 0, 6);
        // Stays where it is put: it is only there to be in the picture.
        KcEnemyEntity friend = s.add(EnemyEntities.TOKEN.get(), 1.5, 0, 1);
        s.enemies.remove(friend);
        s.begin();
        int[] step = {0}, since = {0};
        float[] health = {0};
        helper.onEachTick(() -> {
            since[0]++;
            EnemyState state = outliner.getEnemyState();
            switch (step[0]) {
                case 0 -> {
                    if (state != EnemyState.TELEGRAPH) return;
                    check(helper, outliner.centre().distanceTo(s.player.position()) < 1.5, "the circle is not round the player: " + outliner.centre());
                    next(step, since);
                }
                case 1 -> {
                    if (state == EnemyState.TELEGRAPH) {
                        check(helper, s.player.getHealth() == s.player.getMaxHealth(), "it hurts before the line is closed");
                        double away = Math.hypot(outliner.getX() - outliner.centre().x, outliner.getZ() - outliner.centre().z);
                        check(helper, since[0] < 15 || Math.abs(away - OutlinerEntity.RADIUS) < 1.2, "it is " + away + " from the middle of its circle");
                        return;
                    }
                    check(helper, since[0] >= EnemyTimings.OUTLINER_DRAW_TELEGRAPH - 1, "the line closed after " + since[0] + " ticks");
                    check(helper, Math.abs(s.player.getMaxHealth() - OutlinerEntity.POP_DAMAGE - s.player.getHealth()) < 0.01, "the player has " + s.player.getHealth());
                    check(helper, Math.abs(friend.getMaxHealth() - OutlinerEntity.FRIEND_DAMAGE - friend.getHealth()) < 0.01, "its friend has " + friend.getHealth());
                    check(helper, outliner.getHealth() == outliner.getMaxHealth(), "it popped itself");
                    next(step, since);
                }
                case 2 -> {
                    if (state == EnemyState.RECOVER || state == EnemyState.ATTACK) return;
                    check(helper, since[0] >= OutlinerEntity.SHARPEN_TICKS, "it sharpened for " + since[0] + " ticks only");
                    next(step, since);
                }
                case 3 -> {
                    if (state != EnemyState.TELEGRAPH || since[0] < 10) return;
                    health[0] = s.player.getHealth();
                    cut(s, outliner);
                    check(helper, outliner.getEnemyState() != EnemyState.TELEGRAPH, "a hit doesn't spoil the line");
                    next(step, since);
                }
                case 4 -> {
                    if (state != EnemyState.TELEGRAPH) return;
                    check(helper, since[0] >= 40, "it draws again " + since[0] + " ticks after its line was spoiled");
                    check(helper, s.player.getHealth() == health[0], "a spoiled line still popped");
                    // Out of the circle. It stays where it was drawn.
                    s.stand(-6, -5);
                    next(step, since);
                }
                case 5 -> {
                    if (state == EnemyState.TELEGRAPH) return;
                    check(helper, s.player.getHealth() == health[0], "it reached somebody who had stepped over the line");
                    friend.discard();
                    step[0] = 6;
                    s.done();
                }
                default -> {}
            }
        });
    }

    private static void next(int[] step, int[] since) {
        step[0]++;
        since[0] = 0;
    }
}
