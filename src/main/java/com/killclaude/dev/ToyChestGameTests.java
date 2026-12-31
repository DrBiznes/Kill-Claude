package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.boss.JackEntity;
import com.killclaude.enemy.boss.JackEntity.Rally;
import com.killclaude.physics.GrabController;
import com.killclaude.physics.PhysicsModule;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.PhysicsTuning;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.ToolUseItem;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.jetbrains.annotations.Nullable;

/** The Toy Chest (docs/layers/sandbox/NOON_AND_TOYS.md §3): the way through the marble room, and the rally with Jack (docs/BOSSES.md §38). */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class ToyChestGameTests {
    private ToyChestGameTests() {}

    private static final String BATCH = "toy_chest";

    // ---- The marble room ------------------------------------------------------------------------

    private static final int FEET = 10, FROM = 131, TO = 163;

    /** A way two blocks wide leads round the holes, and nobody gets through by walking straight on. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void marbleRoomHasAWayRoundItsHoles(GameTestHelper helper) {
        Site site = Levels.get("toy_chest").join();
        StringBuilder map = new StringBuilder();
        for (int z = FROM; z <= TO; z++) {
            map.append('\n').append(z).append(' ');
            for (int x = -5; x <= 5; x++) map.append(free(site, x, z) ? '.' : hole(site, x, z) ? 'O' : '#');
        }
        KillClaude.LOGGER.info("[toy chest] the marble room's floor{}", map);
        helper.assertTrue(site.mapHidden(new net.minecraft.world.phys.Vec3(0.5, 10, 135.5)) && !site.mapHidden(new net.minecraft.world.phys.Vec3(0.5, 10, 183.5)), "the map shows the marble room's holes, or is gone outside it");
        for (int x = -5; x <= 5; x++) {
            int column = x;
            helper.assertTrue(java.util.stream.IntStream.rangeClosed(FROM, TO).anyMatch(z -> !free(site, column, z)), "straight through at x " + x);
        }
        Set<Long> seen = new HashSet<>();
        Deque<BlockPos> open = new ArrayDeque<>();
        open.add(new BlockPos(0, FEET, FROM));
        boolean through = false;
        while (!open.isEmpty() && !through) {
            BlockPos at = open.poll();
            through = at.getZ() >= TO;
            for (Direction way : Direction.Plane.HORIZONTAL) {
                BlockPos next = at.relative(way);
                boolean wide = true;
                for (int i = 0; i < 4; i++) wide &= free(site, next.getX() + i % 2, next.getZ() + i / 2);
                if (next.getZ() >= FROM && wide && seen.add(next.asLong())) open.add(next);
            }
        }
        helper.assertTrue(through, "no way two blocks wide" + map);
        helper.succeed();
    }

    private static boolean free(Site site, int x, int z) {
        for (int y = FEET; y <= FEET + 1; y++) {
            var shape = site.authored(new BlockPos(x, y, z)).getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
            if (!shape.isEmpty() && shape.max(Direction.Axis.Y) > 0.2) return false;
        }
        return !hole(site, x, z);
    }

    private static boolean hole(Site site, int x, int z) {
        return site.authored(new BlockPos(x, FEET - 1, z)).isAir();
    }

    // ---- The catch ------------------------------------------------------------------------------

    /** What is thrown to be caught is taken with the button down and the look well beside it, and stays in the hand. What isn't, flies on. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void toolUseCatchesWhatIsThrownToIt(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(16, 126, -10));
        String owner = "test/catch";
        PhysicsRegistry.remove(s.level, owner);
        ToolUseItem tool = (ToolUseItem) PhysicsModule.TOOL_USE.get();
        Vec3 stand = Vec3.atBottomCenterOf(s.base.offset(0, 1, 0));
        BlockPos from = s.base.offset(0, 4, 11);
        UUID[] crate = {null};
        boolean[] offered = {false};
        // 40 degrees to the side of it.
        Vec3 aim = stand.add(new Vec3(0, 1.62, 10).yRot((float) Math.toRadians(40)));
        helper.onEachTick(() -> {
            if (s.player.isRemoved()) return;
            s.tick();
            s.player.teleportTo(stand.x, stand.y, stand.z);
            s.player.setHealth(s.player.getMaxHealth());
            s.player.lookAt(EntityAnchorArgument.Anchor.EYES, aim);
            if (crate[0] == null) return;
            if (offered[0]) GrabController.offer(s.level, crate[0]);
            if (offered[0] || GrabController.held(s.player) == null) tool.heldTick(s.player, s.player.getMainHandItem(), 0, 30);
        });
        Runnable fling = () -> {
            PhysicsRegistry.remove(s.level, owner);
            s.level.setBlock(from, Blocks.OAK_PLANKS.defaultBlockState(), 3);
            crate[0] = PhysicsRegistry.track(s.level, owner, SableBridge.assemble(s.level, from, from, from, null));
            Vec3 way = stand.add(0, 1.3, 0).subtract(Vec3.atCenterOf(from));
            double time = way.horizontalDistance() / 13;
            SableBridge.steer(s.level, crate[0], way.scale(1 / time).add(0, -SableBridge.gravity(s.level).y * time / 2, 0), 1, true, 1);
        };
        helper.runAtTickTime(5, fling);
        helper.runAtTickTime(40, () -> s.check(GrabController.held(s.player) == null, "it was caught without being thrown to anybody"));
        helper.runAtTickTime(42, () -> {
            offered[0] = true;
            fling.run();
        });
        helper.runAtTickTime(75, () -> {
            s.check(crate[0].equals(GrabController.held(s.player)), "not caught: it is at " + SableBridge.position(s.level, crate[0]).subtract(stand));
            Vec3 point = s.player.getEyePosition().add(s.player.getLookAngle().scale(PhysicsTuning.HOLD_DISTANCE));
            s.check(SableBridge.position(s.level, crate[0]).distanceTo(point) < 0.8, "it doesn't hang in front of the hand");
            offered[0] = false;
            GrabController.drop(s.level, crate[0]);
            s.check(GrabController.held(s.player) == null && !GrabController.isHeld(crate[0]), "still held after it was knocked out of the hand");
            PhysicsRegistry.remove(s.level, owner);
            s.player.getServer().getPlayerList().remove(s.player);
            helper.succeed();
        });
    }

    // ---- The rally ------------------------------------------------------------------------------

    /** Two crates that fly and fall, and a hand that holds one. No physics world. */
    private static final class Room implements JackEntity.Arena {
        static final double FALL = -11;
        final Vec3 centre;
        final Map<String, Vec3> at = new HashMap<>(), speed = new HashMap<>();
        final Map<UUID, String> ids = new HashMap<>();
        @Nullable String held;
        int offers, dropped;

        Room(Vec3 centre) {
            this.centre = centre;
            for (String id : new String[] {"a", "b"}) {
                at.put(id, centre.add(id.equals("a") ? 3 : -3, 0.5, -6));
                speed.put(id, Vec3.ZERO);
                ids.put(UUID.randomUUID(), id);
            }
        }

        UUID body(String crate) {
            return ids.entrySet().stream().filter(e -> e.getValue().equals(crate)).findFirst().orElseThrow().getKey();
        }

        void tick() {
            for (String id : at.keySet()) {
                if (id.equals(held)) continue;
                speed.computeIfPresent(id, (k, v) -> v.add(0, FALL / 20, 0));
                Vec3 to = at.get(id).add(speed.get(id).scale(0.05));
                if (to.y < centre.y + 0.5) {
                    to = new Vec3(to.x, centre.y + 0.5, to.z);
                    speed.put(id, Vec3.ZERO);
                }
                at.put(id, to);
            }
        }

        @Override
        public Vec3 centre() {
            return centre;
        }

        @Override
        public Map<String, Vec3> crates() {
            Map<String, Vec3> out = new HashMap<>(at);
            out.remove(held);
            return out;
        }

        @Override
        public void steer(String crate, Vec3 velocity, double pull) {
            speed.computeIfPresent(crate, (k, v) -> v.lerp(velocity, pull));
        }

        @Override
        public double gravity() {
            return FALL;
        }

        @Override
        public @Nullable String crateOf(UUID body) {
            return ids.get(body);
        }

        @Override
        public boolean isHeld(String crate) {
            return crate.equals(held);
        }

        @Override
        public @Nullable ServerPlayer thrower(String crate) {
            return null;
        }

        @Override
        public void offer(String crate) {
            offers++;
        }

        @Override
        public void letGo(String crate) {
            held = null;
            dropped++;
        }

        @Override
        public JackEntity.@Nullable Marker marker(String crate) {
            return null;
        }
    }

    /** What the player does with a rally on purpose. */
    private enum Slip { MISS, KEEP, LOSE, NONE }

    /**
     * It takes two, three and four hits. A miss, a crate kept too long and one that is gone start the count again. In a rally he stays out and
     * the other crate is nothing to him.
     */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 6000)
    public static void jackPlaysARally(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-20, 198, -10));
        for (BlockPos at : BlockPos.betweenClosed(s.base.offset(-9, 1, -6), s.base.offset(9, 13, 18))) s.level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
        Vec3 middle = Vec3.atBottomCenterOf(s.base.offset(0, 1, 9)), stand = middle.add(0, 0, -9);
        Room room = new Room(middle);
        JackEntity boss = EnemyEntities.JACK.get().create(s.level);
        boss.moveTo(middle.x, middle.y, middle.z, 180, 0);
        boss.prepare(1, 1);
        boss.withoutBarrage();
        boss.setArena(room);
        s.level.addFreshEntity(boss);
        int[] fell = new int[4], needed = new int[4], lids = new int[4], outFor = {0}, heldFor = {0}, flew = {0}, slip = {0};
        int[] lost = new int[Slip.values().length];
        double[] high = {0}, moved = {0};
        boolean[] wasDown = {false}, wasOut = {true};
        Rally[] last = {Rally.NONE};
        TestKit.eachTick(helper, () -> {
            if (boss.isRemoved()) return;
            s.tick();
            room.tick();
            s.player.setHealth(s.player.getMaxHealth());
            s.player.teleportTo(stand.x, stand.y, stand.z);
            EnemyState state = boss.getEnemyState();
            if (boss.isFreed() || state == EnemyState.SPAWNING || state == EnemyState.BREAKING) return;
            Rally now = boss.rally();
            int round = boss.round();
            if (boss.isDown()) {
                s.check(now == Rally.NONE && boss.hits() == 0, "he lies there in the middle of a rally: " + now);
                if (!wasDown[0]) fell[round]++;
                wasDown[0] = true;
                outFor[0] = 0;
                s.hit(boss, 1000);
                return;
            }
            wasDown[0] = false;
            if (!boss.isOut()) {
                s.check(!now.on(), "he is under his lid in a rally");
                if (wasOut[0]) lids[round]++;
                boss.struckBy(room.body("a"), s.player);
                s.check(!boss.isDown() && !boss.rally().on(), "a crate went through the lid");
            }
            if (round == 3) moved[0] = Math.max(moved[0], boss.position().distanceTo(middle));
            outFor[0] = boss.isOut() ? outFor[0] + 1 : 0;
            wasOut[0] = boss.isOut();
            Slip on = Slip.values()[slip[0]];
            if (now.on()) {
                int had = boss.hits();
                boss.struckBy(room.body("b"), s.player);
                s.check(!boss.isDown() && boss.hits() == had && boss.rally() == now, "the other crate counts in a rally");
            }
            if (now == Rally.LOST && last[0] != Rally.LOST) {
                s.check(boss.hits() == 0, "the count goes on after " + on);
                s.check(on != Slip.NONE, "lost a rally nobody spoiled, in round " + round);
                lost[on.ordinal()]++;
                slip[0]++;
                room.held = null;
                room.at.putIfAbsent("a", middle.add(3, 0.5, -6));
                room.speed.putIfAbsent("a", Vec3.ZERO);
            }
            switch (now) {
                case NONE -> {
                    if (outFor[0] > 60 && state != EnemyState.TELEGRAPH && (round == 1 || lids[round] > 0)) boss.struckBy(room.body("a"), s.player);
                }
                case CAUGHT -> flew[0] = heldFor[0] = 0;
                case FLIES -> {
                    flew[0]++;
                    high[0] = Math.max(high[0], room.at.get("a").y - middle.y);
                    if (on != Slip.MISS && room.at.get("a").distanceTo(stand.add(0, 1.3, 0)) < 1.2) {
                        s.check(flew[0] >= 12, "it was there after " + flew[0] + " ticks");
                        s.check(room.offers > 0, "it can't be caught");
                        room.held = "a";
                    }
                }
                case HELD -> {
                    heldFor[0]++;
                    if (on == Slip.LOSE) {
                        room.held = null;
                        room.at.remove("a");
                    } else if (on != Slip.KEEP && heldFor[0] == 10) {
                        room.held = null;
                        int had = boss.hits();
                        needed[round] = Math.max(needed[round], had + 1);
                        boss.struckBy(room.body("a"), s.player);
                        s.check(boss.isDown() || boss.hits() == had + 1, "a hit didn't count, " + had);
                    }
                }
                default -> {}
            }
            last[0] = boss.rally();
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isFreed(), "round " + boss.round() + ", " + boss.getEnemyState() + ", " + boss.rally() + ", hits " + boss.hits() + ", lost " + Arrays.toString(lost));
            helper.assertTrue(Arrays.equals(needed, new int[] {0, 2, 3, 4}), "hits it took " + Arrays.toString(needed));
            helper.assertTrue(Arrays.equals(fell, new int[] {0, 1, 1, 1}), "fell " + Arrays.toString(fell));
            helper.assertTrue(lost[0] == 1 && lost[1] == 1 && lost[2] == 1 && room.dropped == 1, "lost " + Arrays.toString(lost) + ", knocked out of the hand " + room.dropped);
            helper.assertTrue(lids[1] == 0 && lids[2] > 0 && lids[3] > 0 && moved[0] > 5, "lids " + Arrays.toString(lids) + ", moved " + moved[0]);
            KillClaude.LOGGER.info("[toy chest] rally won: his throw went {} blocks high", String.format("%.1f", high[0]));
            boss.discard();
            s.player.getServer().getPlayerList().remove(s.player);
        });
    }
}
