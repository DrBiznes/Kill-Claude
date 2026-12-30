package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.enemy.boss.CollectorArmEntity;
import com.killclaude.enemy.boss.CollectorArmEntity.Phase;
import com.killclaude.enemy.boss.CollectorArmEntity.Thing;
import com.killclaude.enemy.boss.CollectorEntity;
import com.killclaude.enemy.boss.ExamYard;
import com.killclaude.enemy.boss.GhostwriterEntity;
import com.killclaude.enemy.boss.ThermostatEntity;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.jetbrains.annotations.Nullable;

/** The last bosses of the worlds of layer 3 (docs/BOSSES.md §40 to §43, docs/layers/fine_print/GHOSTWRITER.md), without their arenas: a floor that only exists on paper. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class LastBossGameTests {
    private LastBossGameTests() {}

    private static final String BATCH = "last_bosses";

    /** Stone, one lamp in it and some snow on it. */
    private static final class Paper implements ExamYard {
        private static final int RADIUS = 20;
        final Vec3 middle;
        final Map<BlockPos, BlockState> changed = new HashMap<>();
        boolean done;

        Paper(Vec3 middle) {
            this.middle = middle;
        }

        static BlockState authored(int x, int y, int z) {
            if (y == -1) return (x == 5 && z == 5 ? Blocks.SEA_LANTERN : Blocks.STONE).defaultBlockState();
            return (y == 0 && x == -6 ? Blocks.SNOW : Blocks.AIR).defaultBlockState();
        }

        int altered() {
            return (int) changed.entrySet().stream().filter(e -> e.getValue() != authored(e.getKey().getX(), e.getKey().getY(), e.getKey().getZ())).count();
        }

        @Override
        public Vec3 middle() {
            return middle;
        }

        @Override
        public double radius() {
            return RADIUS;
        }

        @Override
        public @Nullable Vec3 keeperGoes() {
            return null;
        }

        @Override
        public BlockState get(int x, int y, int z) {
            return changed.getOrDefault(new BlockPos(x, y, z), authored(x, y, z));
        }

        @Override
        public void set(int x, int y, int z, BlockState state) {
            changed.put(new BlockPos(x, y, z), state);
        }

        @Override
        public void done() {
            done = true;
        }
    }

    private static Stage stage(GameTestHelper helper, int x, int y) {
        return stage(helper, x, y, -10);
    }

    /**
     * A second row. Only two chunks round where a stage begins tick, and the Express runs 36 blocks out from its middle: its
     * stages begin where x is 8 into a chunk and z is 0, so that the middle of the floor is the middle of a chunk.
     */
    private static Stage stage(GameTestHelper helper, int x, int y, int z) {
        Stage s = new Stage(helper, new BlockPos(x, y, z));
        s.cannotDie();
        return s;
    }

    private static <T extends BossEntity> T enter(Stage s, T boss, Vec3 at, int round) {
        boss.moveTo(at.x, at.y, at.z, 180, 0);
        boss.prepare(1, round);
        // These count every hit of the boss's own. Its bullet hell has a test of its own in BossGameTests.
        boss.withoutBarrage();
        s.level.addFreshEntity(boss);
        return boss;
    }

    private static void leave(Stage s, BossEntity boss) {
        boss.discard();
        s.player.getServer().getPlayerList().remove(s.player);
    }

    private static void stand(Stage s, Vec3 at) {
        s.player.teleportTo(at.x, at.y, at.z);
        s.player.setHealth(s.player.getMaxHealth());
    }

    /** Before the dial while its needle creeps, and only then: a hit counts. From behind or at another time it does nothing. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 6000)
    public static void thermostatOpensOnlyFromTheFront(GameTestHelper helper) {
        Stage s = stage(helper, -20, 78);
        Paper floor = new Paper(Vec3.atBottomCenterOf(s.base.offset(0, 1, 6)));
        ThermostatEntity boss = enter(s, EnemyEntities.THERMOSTAT.get().create(s.level), floor.middle, 1);
        boss.setYard(floor);
        int[] knocks = new int[4], opened = new int[4], altered = {0};
        boolean[] was = {false};
        helper.onEachTick(() -> {
            s.tick();
            EnemyState state = boss.getEnemyState();
            if (boss.isFreed() || state == EnemyState.SPAWNING || state == EnemyState.BREAKING || state == EnemyState.YANKED) return;
            int round = boss.round();
            altered[0] = Math.max(altered[0], floor.altered());
            s.check(floor.get(5, -1, 5).is(Blocks.SEA_LANTERN), "it froze a lamp");
            if (boss.isDown()) {
                if (!was[0]) opened[round]++;
                was[0] = true;
                s.hit(boss, 1000);
                s.check(boss.getEnemyState() == EnemyState.BREAKING, "a big hit did not end round " + round);
                return;
            }
            was[0] = false;
            float health = boss.getHealth(), needle = Math.abs(boss.needle(1));
            Vec3 ahead = KcEnemyEntity.dirOfYaw(boss.getYRot());
            if (!boss.isCreeping()) {
                stand(s, boss.position().add(ahead.scale(4)));
                s.hit(boss, 50);
                s.check(boss.getEnemyState() == state && boss.getHealth() == health, "a hit counted while it does " + state);
                return;
            }
            // The first time in each round somebody tries it from behind.
            boolean behind = knocks[round] < 20;
            stand(s, boss.position().add(ahead.scale(behind ? -4 : 4)));
            knocks[round]++;
            s.hit(boss, 50);
            s.check(boss.getHealth() == health, "hurt while shut");
            if (behind) s.check(boss.getEnemyState() == EnemyState.TELEGRAPH, "opened from behind");
        });
        helper.runAtTickTime(5990, () -> KillClaude.LOGGER.error("[bosses] thermostat in round {}, {}, opened {}, tried {}", boss.round(), boss.getEnemyState(), Arrays.toString(opened), Arrays.toString(knocks)));
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isFreed() && floor.done, "round " + boss.round() + ", " + boss.getEnemyState());
            helper.assertTrue(opened[1] == 1 && opened[2] == 1 && opened[3] == 1, "opened " + Arrays.toString(opened));
            helper.assertTrue(altered[0] > 900, "it only laid " + altered[0] + " blocks");
            helper.assertTrue(floor.altered() == 0, floor.altered() + " blocks are not as they were");
            leave(s, boss);
        });
    }

    /** Left alone the needle gets there: the floor changes, and the blow is close by when it freezes and far out when it thaws. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 3000)
    public static void thermostatTurns(GameTestHelper helper) {
        Stage s = stage(helper, -20, 110);
        Paper floor = new Paper(Vec3.atBottomCenterOf(s.base.offset(0, 1, 6)));
        ThermostatEntity boss = enter(s, EnemyEntities.THERMOSTAT.get().create(s.level), floor.middle, 1);
        boss.setYard(floor);
        // [warm before the turn][stands inside]: how often it was hit
        int[] hits = {0, 0}, turns = {0};
        boolean[] was = {false}, warm = {false};
        int[] since = {99};
        helper.onEachTick(() -> {
            s.tick();
            if (boss.getEnemyState() == EnemyState.SPAWNING) return;
            boolean creeps = boss.isCreeping();
            if (was[0] && !creeps) {
                turns[0]++;
                since[0] = 0;
            }
            if (creeps) {
                warm[0] = boss.warm();
                // On the safe side the first two times, on the wrong one after that.
                boolean inside = warm[0] == (turns[0] >= 2);
                stand(s, boss.position().add(KcEnemyEntity.dirOfYaw(boss.getYRot()).scale(inside ? 6 : ThermostatEntity.TURN_RADIUS + 1)));
            }
            was[0] = creeps;
            if (since[0]++ < 8 && s.player.getHealth() < s.player.getMaxHealth()) {
                hits[turns[0] > 2 ? 1 : 0]++;
                since[0] = 99;
            }
            if (since[0] > 8 && !creeps) s.player.setHealth(s.player.getMaxHealth());
            if (since[0] == 40) s.check(floor.get(0, -1, 3).is(boss.warm() ? Blocks.CLAY : Blocks.PACKED_ICE), "the floor did not follow it");
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(turns[0] == 4 && since[0] > 50, "turned " + turns[0] + " times");
            helper.assertTrue(hits[0] == 0 && hits[1] == 2, "hit " + hits[0] + " times on the safe side and " + hits[1] + " on the wrong one");
            boss.discard();
            helper.assertTrue(floor.altered() == 0, "ended early, it left " + floor.altered() + " blocks");
            leave(s, boss);
        });
    }

    /**
     * The Express goes where the table points. Down a track with no buffer it gains nothing and runs over whoever is on the rail;
     * into the buffer it is open, in every round, also when the buffer is moved. It leaves the floor as it found it.
     */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 6000)
    public static void expressRunsIntoTheBuffer(GameTestHelper helper) {
        Stage s = stage(helper, -320, 206);
        Paper floor = new Paper(Vec3.atBottomCenterOf(s.base.offset(0, 1, 6)));
        com.killclaude.enemy.boss.ExpressEntity boss = enter(s, EnemyEntities.EXPRESS.get().create(s.level), floor.middle, 1);
        boss.setYard(floor);
        int[] opened = new int[4], down = {0}, run = {0}, safe = {0};
        boolean[] was = {false};
        helper.onEachTick(() -> {
            s.tick();
            boolean hurt = s.player.getHealth() < s.player.getMaxHealth();
            EnemyState state = boss.getEnemyState();
            if (boss.isFreed() || state == EnemyState.SPAWNING || state == EnemyState.BREAKING) return;
            // First down a wrong track, with somebody on the rail. Then always at the buffer, from beside the rail and out of the steam.
            boolean wrong = boss.sheds() == 0 && boss.buffered() == 0;
            int to = wrong ? boss.buffer() + 1 : boss.buffer();
            if (Math.floorMod(to, 4) != boss.heading()) boss.throwLever(to);
            Vec3 along = com.killclaude.enemy.KcEnemyEntity.dirOfYaw(com.killclaude.enemy.boss.ExpressEntity.yawOf(boss.heading()));
            if (wrong && hurt) run[0]++;
            if (!wrong && hurt && state == EnemyState.ATTACK && boss.sheds() == 1 && boss.getDeltaMovement().lengthSqr() >= 0) safe[0] += boss.position().subtract(floor.middle).horizontalDistance() > 2 ? 1 : 0;
            stand(s, wrong ? floor.middle.add(along.scale(9)) : floor.middle.add(new Vec3(-along.z, 0, along.x).scale(12)).add(along.scale(-10)));
            if (boss.isDown()) {
                if (!was[0]) opened[boss.round()]++;
                was[0] = true;
                if (++down[0] < 10) return;
                s.check(boss.position().subtract(floor.middle).horizontalDistance() > 15, "it is open away from the buffer");
                s.hit(boss, 1000);
                s.check(boss.getEnemyState() == EnemyState.BREAKING, "a big hit did not end round " + boss.round());
                return;
            }
            was[0] = false;
            down[0] = 0;
            float health = boss.getHealth();
            s.hit(boss, 50);
            s.check(boss.getHealth() == health && boss.getEnemyState() == state, "hurt while shut");
        });
        helper.runAtTickTime(5990, () -> KillClaude.LOGGER.error("[bosses] express in round {}, {}, opened {}, sheds {}, buffered {}", boss.round(), boss.getEnemyState(), Arrays.toString(opened), boss.sheds(), boss.buffered()));
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isFreed() && floor.done, "round " + boss.round() + ", " + boss.getEnemyState());
            helper.assertTrue(opened[1] == 1 && opened[2] == 1 && opened[3] == 1, "opened " + Arrays.toString(opened));
            helper.assertTrue(boss.sheds() == 1 && run[0] > 0, "down the wrong track " + boss.sheds() + " times, ran over somebody " + run[0] + " times");
            helper.assertTrue(safe[0] == 0, "run over beside the rail " + safe[0] + " times");
            helper.assertTrue(floor.altered() == 0, "it left " + floor.altered() + " blocks");
            leave(s, boss);
        });
    }

    /** Round 1: the buffer stays where it is through a run down another track, and goes to the lamp once the engine is up from a crash. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 1600)
    public static void expressBufferMovesAfterACrash(GameTestHelper helper) {
        Stage s = stage(helper, -328, 206, -128);
        Paper floor = new Paper(Vec3.atBottomCenterOf(s.base.offset(0, 1, 6)));
        com.killclaude.enemy.boss.ExpressEntity boss = enter(s, EnemyEntities.EXPRESS.get().create(s.level), floor.middle, 1);
        boss.setYard(floor);
        // [the buffer at the crash][the lamp while it was down][the buffer once it was up]
        int[] seen = {-1, -1, -1};
        helper.onEachTick(() -> {
            s.tick();
            stand(s, floor.middle.add(15, 0, 15));
            if (boss.getEnemyState() == EnemyState.SPAWNING) return;
            if (boss.buffered() == 0) s.check(boss.lamp() < 0, "the lamp is lit before anything ran into the buffer");
            else if (boss.isDown()) {
                if (seen[0] < 0) seen[0] = boss.buffer();
                seen[1] = boss.lamp();
                s.check(boss.buffer() == seen[0], "the buffer left while it lay there");
                s.check(seen[1] >= 0 && seen[1] != seen[0], "no lamp at another track while it is down");
            } else if (seen[2] < 0) seen[2] = boss.buffer();
            else s.check(boss.buffer() == seen[2] && boss.lamp() < 0, "the buffer went on without a crash");
        });
        helper.succeedWhen(() -> {
            // Its first charge happens to find the buffer. The next goes down the same track, where the buffer no longer is.
            helper.assertTrue(boss.buffered() == 1 && boss.sheds() >= 1 && boss.getEnemyState() == EnemyState.MOVE, boss.buffered() + " crashes, " + boss.sheds() + " runs into a shed");
            helper.assertTrue(seen[2] == seen[1], "the buffer went to " + seen[2] + ", the lamp stood at " + seen[1]);
            boss.discard();
            helper.assertTrue(floor.altered() == 0, "it left " + floor.altered() + " blocks");
            leave(s, boss);
        });
    }

    /**
     * Rounds 2 and 3 with nobody at a lever: it never finds the buffer by itself, and the buffer only goes where the lamp stood:
     * a track on with the clock in round 2, a quarter to either side in round 3.
     */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 2600)
    public static void expressLeftAloneNeverFindsTheBuffer(GameTestHelper helper) {
        Stage s = stage(helper, -424, 206, -128);
        Paper floor = new Paper(Vec3.atBottomCenterOf(s.base.offset(0, 1, 6)));
        com.killclaude.enemy.boss.ExpressEntity boss = enter(s, EnemyEntities.EXPRESS.get().create(s.level), floor.middle, 1);
        boss.setYard(floor);
        boss.openAt(2);
        int[] moves = new int[4], last = {-1, -1, 0}, ticks = {0};
        helper.onEachTick(() -> {
            s.tick();
            stand(s, floor.middle.add(15, 0, 15));
            if (boss.getEnemyState() == EnemyState.SPAWNING) return;
            if (++ticks[0] == 1000) boss.openAt(3);
            int buffer = boss.buffer(), round = boss.round();
            if (round == last[2] && buffer != last[0]) {
                moves[round]++;
                s.check(buffer == last[1], "round " + round + ": the buffer went to " + buffer + ", the lamp stood at " + last[1]);
                int on = Math.floorMod(buffer - last[0], 4);
                s.check(round == 2 ? on == 1 : on != 2, "round " + round + ": the buffer went " + on + " tracks on");
            }
            if (round == 3 && last[2] == 3) s.check(boss.lamp() >= 0 || boss.getEnemyState() == EnemyState.BREAKING, "round 3 without a lamp");
            last[0] = buffer;
            last[1] = boss.lamp();
            last[2] = round;
        });
        helper.runAtTickTime(2590, () -> KillClaude.LOGGER.error("[bosses] express left alone: {} ticks, round {}, {}, moved {}, sheds {}, heading {}, buffer {}, lamp {}, removed {} at {} age {}", ticks[0], boss.round(), boss.getEnemyState(), Arrays.toString(moves), boss.sheds(), boss.heading(), boss.buffer(), boss.lamp(), boss.getRemovalReason(), boss.position(), boss.tickCount)); // an age that stands still: it left the chunks that tick
        helper.succeedWhen(() -> {
            helper.assertTrue(ticks[0] >= 2000, "only " + ticks[0] + " ticks in");
            helper.assertTrue(boss.buffered() == 0, "it found the buffer by itself " + boss.buffered() + " times");
            helper.assertTrue(moves[2] >= 2 && moves[3] >= 2, "the buffer moved " + moves[2] + " times in round 2 and " + moves[3] + " in round 3");
            boss.discard();
            helper.assertTrue(floor.altered() == 0, "it left " + floor.altered() + " blocks");
            leave(s, boss);
        });
    }

    /**
     * Round 3: the first buffer does not open it. The spare stands where the lamp was at once, it is back for a second charge
     * with time to cross a quarter of the yard, and that crash opens it. A Deadlock came with its Tokens, and all go when it is free.
     */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 2400)
    public static void expressTakesTwoBuffersInRoundThree(GameTestHelper helper) {
        Stage s = stage(helper, -520, 206, -128);
        Paper floor = new Paper(Vec3.atBottomCenterOf(s.base.offset(0, 1, 6)));
        com.killclaude.enemy.boss.ExpressEntity boss = enter(s, EnemyEntities.EXPRESS.get().create(s.level), floor.middle, 1);
        boss.setYard(floor);
        boss.openAt(3);
        // [ticks][the first crash][the second charge leaves][the lamp before][crashes before][its own at the start of the round]
        int[] at = {0, -1, -1, -1, 0, -1};
        helper.onEachTick(() -> {
            s.tick();
            EnemyState state = boss.getEnemyState();
            if (boss.isFreed() || state == EnemyState.SPAWNING || state == EnemyState.BREAKING) return;
            at[0]++;
            if (boss.round() < 3) return;
            if (at[5] < 0) at[5] = boss.crew();
            if (boss.buffered() == 1 && at[4] == 0) {
                at[1] = at[0];
                s.check(!boss.isDown() && boss.dents() == 1, "one buffer opened it");
                s.check(boss.buffer() == at[3], "the spare stands at " + boss.buffer() + ", the lamp stood at " + at[3]);
            }
            if (at[1] >= 0 && at[2] < 0 && state == EnemyState.ATTACK && boss.position().subtract(floor.middle).horizontalDistance() > 2) at[2] = at[0];
            at[3] = boss.lamp();
            at[4] = boss.buffered();
            if (boss.buffer() != boss.heading()) boss.throwLever(boss.buffer());
            Vec3 along = com.killclaude.enemy.KcEnemyEntity.dirOfYaw(com.killclaude.enemy.boss.ExpressEntity.yawOf(boss.heading()));
            stand(s, floor.middle.add(new Vec3(-along.z, 0, along.x).scale(12)).add(along.scale(-10)));
            if (boss.isDown() && boss.buffered() >= 2) s.hit(boss, 1000);
        });
        helper.runAtTickTime(2390, () -> KillClaude.LOGGER.error("[bosses] express two buffers: {}, {}, crashes {}, dents {}", Arrays.toString(at), boss.getEnemyState(), boss.buffered(), boss.dents()));
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isFreed() && floor.done, "round " + boss.round() + ", " + boss.getEnemyState());
            helper.assertTrue(boss.buffered() == 2 && boss.sheds() == 0, boss.buffered() + " crashes, " + boss.sheds() + " runs into a shed");
            int between = at[2] - at[1], least = com.killclaude.enemy.boss.ExpressEntity.REEL + com.killclaude.enemy.boss.ExpressEntity.AGAIN_IN + 40;
            helper.assertTrue(between >= least - 2, "its second charge left " + between + " ticks after the first crash, not " + least);
            helper.assertTrue(at[5] == 3, at[5] + " came with round 3, not two Tokens and a Deadlock");
            helper.assertTrue(boss.crew() == 0, boss.crew() + " of its own are still about");
            helper.assertTrue(floor.altered() == 0, "it left " + floor.altered() + " blocks");
            leave(s, boss);
        });
    }

    /**
     * The Player Piano's notes hit whoever stands in their row and nobody who has learned the tune. Only something thrown into its
     * top opens it. Round 1 plays two tunes in turn, rounds 2 and 3 the first of them backwards and the second, and in round 2 it
     * takes two kegs.
     */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 6000)
    public static void playerPianoPlaysItAgain(GameTestHelper helper) {
        Stage s = stage(helper, -420, 206);
        Vec3 middle = Vec3.atBottomCenterOf(s.base.offset(0, 1, 6));
        boolean[] thrown = {false}, was = {false};
        com.killclaude.enemy.boss.PlayerPianoEntity boss = enter(s, EnemyEntities.PLAYER_PIANO.get().create(s.level), middle.add(0, 0, 12), 1);
        boss.setRoom(new com.killclaude.enemy.boss.PlayerPianoEntity.Room() {
            @Override
            public Vec3 centre() {
                return middle;
            }

            @Override
            public double radius() {
                return 16;
            }

            @Override
            public boolean struck(Vec3 top) {
                boolean now = thrown[0];
                thrown[0] = false;
                return now;
            }
        });
        int[] opened = new int[4], down = {0}, caught = {0}, dodged = {0}, tunes = {0, 0};
        List<String> played = new ArrayList<>();
        helper.onEachTick(() -> {
            s.tick();
            boolean hurt = s.player.getHealth() < s.player.getMaxHealth();
            s.player.setHealth(s.player.getMaxHealth());
            EnemyState state = boss.getEnemyState();
            if (boss.isFreed() || state == EnemyState.SPAWNING || state == EnemyState.BREAKING || state == EnemyState.YANKED) return;
            int into = boss.into();
            int[] rows = boss.phrase();
            if (boss.isDown()) {
                if (!was[0]) opened[boss.round()]++;
                was[0] = true;
                if (++down[0] < 10) return;
                s.hit(boss, 1000);
                s.check(boss.getEnemyState() == EnemyState.BREAKING, "a big hit did not end round " + boss.round());
                return;
            }
            was[0] = false;
            down[0] = 0;
            float health = boss.getHealth();
            s.hit(boss, 50);
            s.check(boss.getHealth() == health && boss.getEnemyState() == state, "hurt while it plays");
            if (boss.round() != tunes[1]) {
                tunes[1] = boss.round();
                tunes[0] = 0;
            }
            if (into == 1) {
                tunes[0]++;
                played.add(boss.round() + ":" + Arrays.toString(rows));
            }
            // The first tune of each round is stood through in the row of its fourth note, which hits once. Later ones are danced:
            // in the last note's row until the first has sounded, then in the first one's, which is over.
            boolean stays = tunes[0] <= 1;
            if (hurt) (stays ? caught : dodged)[0]++;
            int row = stays ? rows[3] : into >= 0 && into <= com.killclaude.enemy.boss.PlayerPianoEntity.sounds(0) + 3 ? rows[7] : rows[0];
            stand(s, boss.inRow(row, 10));
            // After three tunes of a round a keg goes in.
            if (state == EnemyState.RECOVER && tunes[0] >= 3) thrown[0] = true;
        });
        helper.runAtTickTime(5990, () -> KillClaude.LOGGER.error("[bosses] player piano in round {}, {}, opened {}, caught {}, dodged {}, played {}", boss.round(), boss.getEnemyState(), Arrays.toString(opened), caught[0], dodged[0], played));
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isFreed(), "round " + boss.round() + ", " + boss.getEnemyState());
            helper.assertTrue(opened[1] == 1 && opened[2] == 1 && opened[3] == 1 && boss.torn() == 3, "opened " + Arrays.toString(opened));
            helper.assertTrue(boss.dents() == 1, "round 2 took " + (boss.dents() + 1) + " kegs");
            helper.assertTrue(caught[0] == 3 && dodged[0] == 0, "caught standing still " + caught[0] + " times, dancing " + dodged[0] + " times");
            String one = played.get(0).substring(2), back = played.stream().filter(p -> p.startsWith("3:")).findFirst().orElse("").substring(2);
            String two = played.stream().filter(p -> p.startsWith("2:")).findFirst().orElse("").substring(2);
            int[] first = boss.phrase();
            helper.assertTrue(played.stream().filter(p -> p.startsWith("1:")).map(p -> p.substring(2)).distinct().count() == 2, "round 1 played " + played);
            helper.assertTrue(played.stream().filter(p -> p.startsWith("2:")).map(p -> p.substring(2)).distinct().count() == 2, "round 2 played " + played);
            helper.assertTrue(!back.equals(one) && back.equals(two) && back.contains(one.substring(1, 2)) && first.length == 8, "round 2 began with " + two + ", round 3 with " + back);
            leave(s, boss);
        });
    }

    /**
     * The Player Piano's later rounds. Round 2: one keg only stops the tune and leaves it smoking, a roll left alone is whole again,
     * and a second keg in time tears it. Round 3: a keg counts only while its room holds its top open, and when it gets up again
     * it stamps.
     */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 3000)
    public static void playerPianoTwoKegsThenAnOpenTop(GameTestHelper helper) {
        Stage s = stage(helper, -720, 206);
        Vec3 middle = Vec3.atBottomCenterOf(s.base.offset(0, 1, 6));
        boolean[] thrown = {false}, open = {false};
        List<Integer> stamped = new ArrayList<>();
        com.killclaude.enemy.boss.PlayerPianoEntity boss = enter(s, EnemyEntities.PLAYER_PIANO.get().create(s.level), middle.add(0, 0, 12), 2);
        boss.setRoom(new com.killclaude.enemy.boss.PlayerPianoEntity.Room() {
            @Override
            public Vec3 centre() {
                return middle;
            }

            @Override
            public double radius() {
                return 16;
            }

            @Override
            public boolean struck(Vec3 top) {
                boolean now = thrown[0];
                thrown[0] = false;
                return now;
            }

            @Override
            public boolean open() {
                return open[0];
            }

            @Override
            public void stamp(int turn) {
                stamped.add(turn);
            }
        });
        int[] step = {0}, wait = {0};
        Runnable next = () -> {
            step[0]++;
            wait[0] = 0;
        };
        helper.onEachTick(() -> {
            s.tick();
            stand(s, middle);
            EnemyState state = boss.getEnemyState();
            if (boss.isFreed() || state == EnemyState.SPAWNING || state == EnemyState.BREAKING || state == EnemyState.YANKED) return;
            int waited = ++wait[0];
            String now = "step " + step[0] + ", " + state + ", torn " + boss.torn() + ", dents " + boss.dents() + ", shut top " + boss.bounced() + ", stamped " + stamped;
            switch (step[0]) {
                // The first keg, in the middle of a tune.
                case 0 -> {
                    if (state != EnemyState.ATTACK || boss.into() < 40) return;
                    thrown[0] = true;
                    next.run();
                }
                case 1 -> {
                    if (waited < 3) return;
                    s.check(boss.dents() == 1 && boss.torn() == 0 && boss.dented() && !boss.isDown(), "one keg in round 2: " + now);
                    next.run();
                }
                // Left alone, the roll is whole again, and the next keg is a first one.
                case 2 -> {
                    s.check(waited < com.killclaude.enemy.boss.PlayerPianoEntity.MEND + 40, "the roll never mended: " + now);
                    if (boss.dented()) return;
                    s.check(boss.torn() == 0, "it tore by itself: " + now);
                    thrown[0] = true;
                    next.run();
                }
                case 3 -> {
                    if (waited < 3) return;
                    s.check(boss.dents() == 2 && boss.torn() == 0 && boss.dented(), "a keg after the roll had mended: " + now);
                    if (waited < 30) return;
                    thrown[0] = true;
                    next.run();
                }
                case 4 -> {
                    s.check(waited < 40, "the second keg did not tear it: " + now);
                    if (!boss.isDown()) return;
                    s.check(boss.torn() == 1, now);
                    s.hit(boss, 1000);
                    next.run();
                }
                // Round 3, and its top is shut.
                case 5 -> {
                    if (boss.round() != 3 || waited < 5) return;
                    thrown[0] = true;
                    next.run();
                }
                case 6 -> {
                    if (waited < 3) return;
                    s.check(boss.bounced() == 1 && boss.torn() == 1 && !boss.isDown(), "a keg at its shut top: " + now);
                    if (waited < 30) return;
                    open[0] = true;
                    thrown[0] = true;
                    next.run();
                }
                case 7 -> {
                    s.check(waited < 40, "a keg into its open top did nothing: " + now);
                    if (!boss.isDown()) return;
                    s.check(boss.torn() == 2 && stamped.isEmpty(), now);
                    next.run();
                }
                // Nobody hits it: it gets up, and stamps.
                case 8 -> {
                    if (boss.isDown()) return;
                    s.check(stamped.equals(List.of(0)), "it got up in round 3: " + now);
                    thrown[0] = true;
                    next.run();
                }
                case 9 -> {
                    s.check(waited < 40, "the next keg did nothing: " + now);
                    if (!boss.isDown()) return;
                    s.hit(boss, 1000);
                    next.run();
                }
                default -> {}
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isFreed(), "step " + step[0] + ", round " + boss.round() + ", " + boss.getEnemyState());
            helper.assertTrue(boss.torn() == 3 && boss.dents() == 2 && boss.bounced() == 1 && stamped.equals(List.of(0)), "torn " + boss.torn() + ", dents " + boss.dents() + ", stamped " + stamped);
            leave(s, boss);
        });
    }

    /**
     * The Stamp Mill: a blast between two stamps only rocks it, one under a stamp that is coming down opens it, and in round 3
     * only under the cracked one. Whoever stands under a stamp is hit.
     */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 6000)
    public static void stampMillLetsABlastIn(GameTestHelper helper) {
        Stage s = stage(helper, -520, 206);
        Vec3 middle = Vec3.atBottomCenterOf(s.base.offset(0, 1, 6));
        com.killclaude.enemy.boss.StampMillEntity boss = enter(s, EnemyEntities.STAMP_MILL.get().create(s.level), middle, 1);
        int[] opened = new int[4], down = {0}, caught = {0}, wrong = {0}, uncracked = {0};
        boolean[] was = {false};
        helper.onEachTick(() -> {
            s.tick();
            boolean hurt = s.player.getHealth() < s.player.getMaxHealth();
            s.player.setHealth(s.player.getMaxHealth());
            EnemyState state = boss.getEnemyState();
            if (boss.isFreed() || state == EnemyState.SPAWNING || state == EnemyState.BREAKING) return;
            int round = boss.round();
            if (hurt) caught[0]++;
            // Under the middle stamp until it has hit once, then well away, behind it.
            Vec3 away = boss.position().subtract(com.killclaude.enemy.KcEnemyEntity.dirOfYaw(boss.getYRot()).scale(7));
            stand(s, caught[0] == 0 ? boss.under(2) : away);
            if (boss.isDown()) {
                if (!was[0]) opened[round]++;
                was[0] = true;
                if (++down[0] < 10) return;
                s.hit(boss, 1000);
                s.check(boss.getEnemyState() == EnemyState.BREAKING, "a big hit did not end round " + round);
                return;
            }
            was[0] = false;
            down[0] = 0;
            float health = boss.getHealth();
            s.hit(boss, 50);
            s.check(boss.getHealth() == health && boss.getEnemyState() == state, "hurt while it stamps");
            if (caught[0] == 0) return;
            int into = boss.into();
            // Once a round between two stamps, which only rocks it.
            if (wrong[0] < round && into >= 0 && !boss.lets()) {
                s.check(!boss.blast(boss.under(2)) && !boss.isDown(), "a blast between two stamps went in");
                wrong[0]++;
                return;
            }
            // In round 3 an uncracked stamp is coming down while the cracked one is not: nothing.
            if (round == 3 && into >= 0 && !boss.lets() && uncracked[0] == 0) {
                for (int beat = 0; beat < 5; beat++) if (Math.abs(into - com.killclaude.enemy.boss.StampMillEntity.lands(beat)) <= 2) {
                    s.check(!boss.blast(boss.under(2)), "a blast under an uncracked stamp went in");
                    uncracked[0]++;
                }
            }
            if (wrong[0] >= round && boss.lets() && (round < 3 || uncracked[0] > 0)) {
                s.check(!boss.blast(boss.under(2).add(9, 0, 0)), "a blast far from it went in");
                s.check(boss.blast(boss.under(2)) && boss.isDown(), "a blast under a falling stamp did not go in");
            }
        });
        helper.runAtTickTime(5990, () -> KillClaude.LOGGER.error("[bosses] stamp mill in round {}, {}, opened {}, caught {}, rocked {}, burst {}", boss.round(), boss.getEnemyState(), Arrays.toString(opened), caught[0], boss.rocked(), boss.burst()));
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isFreed(), "round " + boss.round() + ", " + boss.getEnemyState());
            helper.assertTrue(opened[1] == 1 && opened[2] == 1 && opened[3] == 1 && boss.burst() == 3, "opened " + Arrays.toString(opened));
            helper.assertTrue(caught[0] == 1, "a stamp hit somebody under it " + caught[0] + " times");
            helper.assertTrue(boss.rocked() >= 3 && uncracked[0] > 0, "rocked " + boss.rocked() + " times, tried an uncracked stamp " + uncracked[0] + " times");
            leave(s, boss);
        });
    }

    /** The Collector is parked (rooms/content/parked/collector), and still has to work. The head is out of reach until every hand is empty. In round 3 what it let go is fetched once, and not a second time. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 6000)
    public static void collectorComesUpWithEmptyHands(GameTestHelper helper) {
        Stage s = stage(helper, -20, 142);
        Paper floor = new Paper(Vec3.atBottomCenterOf(s.base.offset(0, 1, 6)));
        CollectorEntity boss = enter(s, EnemyEntities.COLLECTOR.get().create(s.level), floor.middle, 1);
        boss.setYard(floor);
        int[] opened = new int[4], hands = new int[4], fetched = {0}, down = {0};
        boolean[] was = {false};
        Map<CollectorArmEntity, Boolean> lay = new HashMap<>();
        helper.onEachTick(() -> {
            s.tick();
            s.player.setHealth(s.player.getMaxHealth());
            stand(s, floor.middle.add(0, 0, -7));
            EnemyState state = boss.getEnemyState();
            if (boss.isFreed() || state == EnemyState.SPAWNING || state == EnemyState.BREAKING || state == EnemyState.YANKED) return;
            int round = boss.round();
            List<CollectorArmEntity> arms = boss.arms();
            if (boss.isDown()) {
                if (!was[0]) opened[round]++;
                was[0] = true;
                if (++down[0] < 10) return;
                s.check(boss.getY() > floor.middle.y - 0.1, "it lies there sunk");
                s.hit(boss, 1000);
                s.check(boss.getEnemyState() == EnemyState.BREAKING, "a big hit did not end round " + round);
                return;
            }
            was[0] = false;
            down[0] = 0;
            float health = boss.getHealth();
            s.hit(boss, 50);
            s.check(boss.getHealth() == health && boss.getEnemyState() == state, "hurt while sunk");
            hands[round] = Math.max(hands[round], arms.size());
            for (CollectorArmEntity arm : arms) {
                if (lay.getOrDefault(arm, false) && !arm.isEmpty()) fetched[0]++;
                lay.put(arm, arm.isEmpty());
            }
            // In round 3 one of them is left lying until it has been fetched.
            boolean waits = round == 3 && fetched[0] == 0;
            int empty = (int) arms.stream().filter(CollectorArmEntity::isEmpty).count();
            for (CollectorArmEntity arm : arms) {
                if (arm.isEmpty() || arm.phase() == Phase.UNDER || waits && empty > 0) continue;
                s.hit(arm, 12);
                return;
            }
        });
        helper.runAtTickTime(5990, () -> KillClaude.LOGGER.error("[bosses] collector in round {}, {}, opened {}, fetched {}, arms {}", boss.round(), boss.getEnemyState(), Arrays.toString(opened), fetched[0],
                boss.arms().stream().map(CollectorArmEntity::phase).toList()));
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isFreed() && floor.done, "round " + boss.round() + ", " + boss.getEnemyState());
            helper.assertTrue(opened[1] == 1 && opened[2] == 1 && opened[3] == 1, "opened " + Arrays.toString(opened));
            helper.assertTrue(hands[1] == 3 && hands[2] == 4 && hands[3] == 5, "arms " + Arrays.toString(hands));
            helper.assertTrue(fetched[0] == 1, "fetched " + fetched[0]);
            helper.assertTrue(s.level.getEntitiesOfClass(CollectorArmEntity.class, boss.getBoundingBox().inflate(30)).isEmpty(), "arms are left");
            leave(s, boss);
        });
    }

    /** Everything an arm does can be got out of the way of, and hits whoever stays: the bell's ring by a jump. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 3000)
    public static void collectorArmsStrike(GameTestHelper helper) {
        Stage s = stage(helper, -20, 174);
        Paper floor = new Paper(Vec3.atBottomCenterOf(s.base.offset(0, 1, 6)));
        CollectorEntity boss = enter(s, EnemyEntities.COLLECTOR.get().create(s.level), floor.middle, 2);
        boss.setYard(floor);
        // Each has its turn, one after the other, and the bell a second one with the player in the air.
        List<Thing> turns = List.of(Thing.ANCHOR, Thing.BELL, Thing.HOSE, Thing.IDOL, Thing.BELL);
        int[] turn = {0}, hits = new int[turns.size()];
        boolean[] strikes = {false};
        helper.onEachTick(() -> {
            s.tick();
            s.player.invulnerableTime = 0;
            if (turn[0] == turns.size()) return;
            Thing thing = turns.get(turn[0]);
            boss.letOnly(thing);
            CollectorArmEntity arm = boss.arms().stream().filter(a -> a.thing() == thing).findFirst().orElse(null);
            if (arm == null) return;
            boolean attacks = arm.phase() == Phase.ATTACK;
            if (strikes[0] && s.player.getHealth() < s.player.getMaxHealth()) hits[turn[0]]++;
            if (strikes[0] && !attacks) turn[0]++;
            strikes[0] = attacks;
            // On the far side of it from the middle, out of reach of the slap.
            Vec3 out = arm.position().subtract(floor.middle).multiply(1, 0, 1).normalize();
            stand(s, arm.position().add(out.scale(6)).add(0, attacks && turn[0] == 4 ? 0.8 : 0, 0));
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(turn[0] == turns.size(), "at turn " + turn[0] + ", hits " + Arrays.toString(hits));
            for (int i = 0; i < 4; i++) s.check(hits[i] > 0, turns.get(i) + " struck nobody");
            s.check(hits[4] == 0, "the ring hit somebody in the air");
            leave(s, boss);
        });
    }

    /**
     * A letter stamped where the press would land opens it at the next page, once a round. The first page only shows how. Shut it
     * takes nothing, and at the end every block is as it was.
     */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 8000)
    public static void ghostwriterIsOpenedByItsOwnLetter(GameTestHelper helper) {
        Stage s = stage(helper, -120, 206);
        Paper floor = new Paper(Vec3.atBottomCenterOf(s.base.offset(0, 1, 6)));
        GhostwriterEntity boss = enter(s, EnemyEntities.GHOSTWRITER.get().create(s.level), floor.middle, 1);
        boss.setYard(floor);
        int[] opened = new int[4], quarters = new int[4], most = {0};
        boolean[] was = {false}, shownFirst = {false};
        helper.onEachTick(() -> {
            s.tick();
            s.player.setOnGround(true);
            EnemyState state = boss.getEnemyState();
            if (boss.isFreed() || state == EnemyState.SPAWNING || state == EnemyState.BREAKING || state == EnemyState.YANKED) return;
            int round = boss.round();
            most[0] = Math.max(most[0], boss.letters().size());
            quarters[round] |= 1 << boss.quarter();
            s.check(floor.get(5, -1, 5).is(Blocks.SEA_LANTERN) || boss.letters().isEmpty() && state == EnemyState.IDLE, "it took a lamp out of the floor for good");
            if (boss.isDown()) {
                if (!was[0]) {
                    opened[round]++;
                    if (round == 1) shownFirst[0] = boss.hasShown();
                }
                was[0] = true;
                s.hit(boss, 1000);
                s.check(boss.getEnemyState() == EnemyState.BREAKING, "a big hit did not end round " + round);
                return;
            }
            was[0] = false;
            float health = boss.getHealth();
            s.hit(boss, 50);
            s.check(boss.getHealth() == health, "hurt while shut");
            // On the place that lands on it, until the page is about to turn. Then well off it.
            boolean page = boss.attack() == GhostwriterEntity.Attack.PAGE && (state == EnemyState.TELEGRAPH || state == EnemyState.ATTACK);
            stand(s, page ? floor.middle.add(boss.along().scale(-15)).subtract(boss.across().scale(3)) : boss.landsOnIt());
        });
        helper.runAtTickTime(7990, () -> KillClaude.LOGGER.error("[bosses] ghostwriter in round {}, {}, {}, opened {}, letters {}", boss.round(), boss.getEnemyState(), boss.attack(), Arrays.toString(opened), boss.letters()));
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isFreed() && floor.done, "round " + boss.round() + ", " + boss.getEnemyState());
            helper.assertTrue(opened[1] == 1 && opened[2] == 1 && opened[3] == 1, "opened " + Arrays.toString(opened));
            helper.assertTrue(shownFirst[0], "the letter that shows how opened it");
            helper.assertTrue(quarters[1] == 1 && quarters[2] == 1 && (quarters[3] & 2) != 0, "the crease lay " + Arrays.toString(quarters));
            helper.assertTrue(most[0] > 0 && most[0] <= GhostwriterEntity.MOST, most[0] + " letters at once");
            helper.assertTrue(floor.altered() == 0, floor.altered() + " blocks are not as they were");
            leave(s, boss);
        });
    }

    /**
     * Stamped anywhere else, a letter only changes sides with each page and opens nothing. Whoever stands on the floor goes over with
     * it, whoever is in the air stays, and never are there more letters than it can keep.
     */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 3000)
    public static void ghostwriterTurnsThePage(GameTestHelper helper) {
        Stage s = stage(helper, -220, 206);
        Paper floor = new Paper(Vec3.atBottomCenterOf(s.base.offset(0, 1, 6)));
        GhostwriterEntity boss = enter(s, EnemyEntities.GHOSTWRITER.get().create(s.level), floor.middle, 1);
        boss.setYard(floor);
        boss.attackOnly(GhostwriterEntity.Attack.CAPITAL);
        int[] pages = {0}, rode = {0}, stayed = {0}, wrong = {0};
        boolean[] flying = {false};
        double[] side = {0};
        java.util.List<java.util.List<GhostwriterEntity.Letter>> lay = new java.util.ArrayList<>();
        helper.onEachTick(() -> {
            s.tick();
            s.player.setHealth(s.player.getMaxHealth());
            EnemyState state = boss.getEnemyState();
            if (state == EnemyState.SPAWNING) return;
            s.check(!boss.isDown() && boss.round() == 1, "it opened");
            // Every other page from the air.
            boolean jumps = pages[0] % 2 == 1;
            s.player.setOnGround(!jumps);
            boolean page = boss.attack() == GhostwriterEntity.Attack.PAGE && state == EnemyState.ATTACK;
            if (!page && !flying[0]) {
                // Far along the crease from where the press would land, on its far side.
                stand(s, floor.middle.subtract(boss.across().scale(7)).add(boss.along().scale(-13)));
                side[0] = s.player.position().subtract(floor.middle).dot(boss.across());
                lay.clear();
                lay.add(boss.letters());
            }
            if (flying[0] && !page) {
                pages[0]++;
                double now = s.player.position().subtract(floor.middle).dot(boss.across());
                if (jumps && now * side[0] > 0) stayed[0]++;
                if (!jumps && now * side[0] < 0) rode[0]++;
                java.util.List<GhostwriterEntity.Letter> before = lay.getFirst();
                s.check(boss.letters().size() == before.size(), "letters were lost in the turn: " + before.size() + " to " + boss.letters().size());
                for (GhostwriterEntity.Letter letter : before) {
                    GhostwriterEntity.Letter to = boss.mirrored(letter);
                    if (!boss.letters().contains(to) || floor.get(to.x(), 0, to.z()).isAir() || floor.get(to.x() + 3, 1, to.z() + 3).isAir()) wrong[0]++;
                    if (!to.equals(letter) && !boss.letters().contains(letter) && !floor.get(letter.x(), 0, letter.z()).isAir()
                            && boss.letters().stream().noneMatch(o -> Math.abs(o.x() - letter.x()) < 4 && Math.abs(o.z() - letter.z()) < 4)) wrong[0]++;
                }
            }
            flying[0] = page;
            s.check(boss.letters().size() <= GhostwriterEntity.MOST, boss.letters().size() + " letters");
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(pages[0] >= 6, "page " + pages[0]);
            helper.assertTrue(rode[0] == 3 && stayed[0] == 3, "rode " + rode[0] + ", stayed " + stayed[0]);
            helper.assertTrue(wrong[0] == 0, wrong[0] + " letters did not land mirrored");
            boss.discard();
            helper.assertTrue(floor.altered() == 0, "ended early, it left " + floor.altered() + " blocks");
            leave(s, boss);
        });
    }
}
