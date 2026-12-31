package com.killclaude.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.gun.GunTuning;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.enemy.boss.DockhandEntity;
import com.killclaude.enemy.boss.FinalBossEntity;
import com.killclaude.enemy.boss.Friend;
import com.killclaude.enemy.boss.FriendEntity;
import com.killclaude.enemy.boss.GardenerEntity;
import com.killclaude.enemy.boss.Waterworks;
import com.killclaude.enemy.boss.HallMonitorEntity;
import com.killclaude.enemy.boss.HighStrikerEntity;
import com.killclaude.enemy.boss.SkaterEntity;
import com.killclaude.enemy.boss.StargazerEntity;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.combat.weapon.KitTuning;
import com.killclaude.enemy.boss.StationmasterEntity;
import com.killclaude.enemy.boss.TutorialEntity;
import com.killclaude.items.tool.HookEntity;
import com.killclaude.layout.FinalBoss;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Layers;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The bosses' rules (docs/BOSSES.md §1), without their rooms. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class BossGameTests {
    private BossGameTests() {}

    private static final String BATCH = "bosses";

    /** A shake catches The Skater in her big jump only: not on the ice, not crouching, and in round 3 not in the fib. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 1600)
    public static void skaterIsCaughtInTheAirOnly(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(30, 78, -10));
        SkaterEntity boss = EnemyEntities.SKATER.get().create(s.level);
        Vec3 centre = Vec3.atBottomCenterOf(s.base.offset(0, 1, 6));
        List<SkaterEntity.Cue> cues = new ArrayList<>();
        boss.setArena(new SkaterEntity.Arena() {
            @Override
            public Vec3 centre() {
                return centre;
            }

            @Override
            public double radius() {
                return 12;
            }

            @Override
            public void cue(SkaterEntity.Cue cue) {
                cues.add(cue);
            }
        });
        boss.moveTo(centre.x, centre.y, centre.z, 180, 0);
        boss.withoutBarrage();
        boss.prepare(1, 3);
        s.level.addFreshEntity(boss);
        helper.onEachTick(() -> {
            s.ride();
            s.player.setHealth(s.player.getMaxHealth());
            if (boss.isDown()) return;
            if (boss.cue() == SkaterEntity.Cue.UP) {
                s.check(boss.onGlobeShaken() && boss.isDown(), "a shake in the big jump did not bring her down");
                s.check(cues.contains(SkaterEntity.Cue.FIB), "round 3 jumped without its little hop");
                helper.succeed();
            } else {
                s.check(!boss.onGlobeShaken(), "a shake caught her in " + boss.cue());
            }
        });
    }

    /** Shut it takes nothing, a round can't be skipped, and each round's hook works from the right place only. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 1600)
    public static void stargazerIsHookedDownThreeTimes(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-20, 78, -10));
        // The last hook is fired from higher than a stage is cleared, and depending on the order other tests have left stone and barriers there.
        for (BlockPos at : BlockPos.betweenClosed(s.base.offset(-9, 1, -6), s.base.offset(9, 13, 18))) s.level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
        StargazerEntity boss = EnemyEntities.STARGAZER.get().create(s.level);
        Vec3 centre = Vec3.atBottomCenterOf(s.base.offset(0, 1, 6));
        boss.setArena(new StargazerEntity.Arena() {
            @Override
            public Vec3 centre() {
                return centre;
            }

            @Override
            public double floorRadius(int round) {
                return 7;
            }

            @Override
            public List<BlockPos> anchors() {
                return List.of();
            }

            @Override
            public void setAnchor(BlockPos at, boolean live) {}
        });
        boss.moveTo(centre.x, centre.y + 3, centre.z, 180, 0);
        boss.prepare(1, 1);
        s.level.addFreshEntity(boss);
        float full = boss.getMaxHealth();
        int[] fired = {0, 0};
        boolean[] seen = new boolean[4];
        helper.onEachTick(() -> {
            s.ride();
            s.player.setHealth(s.player.getMaxHealth());
            if (boss.isFreed()) return;
            int round = boss.round();
            EnemyState state = boss.getEnemyState();
            if (boss.isDown()) {
                seen[round] = true;
                float before = boss.getHealth();
                s.hit(boss, 1000);
                s.check(before - boss.getHealth() < full / 3 + 1.5f, "one hit took " + (before - boss.getHealth()));
                s.check(boss.getEnemyState() == EnemyState.BREAKING, "a big hit did not end round " + round);
                return;
            }
            if (state == EnemyState.SPAWNING || state == EnemyState.BREAKING || state == EnemyState.YANKED) return;
            if (helper.getTick() % 10 != 0 || HookEntity.live(s.player) != null) return;
            float before = boss.getHealth();
            s.hit(boss, 50);
            s.check(boss.getHealth() == before, "hurt while shut");
            // First from the wrong place, then from the right one.
            boolean wrong = fired[0] != round;
            boolean open = state == EnemyState.OPEN;
            if (round == 1 && !wrong && !open) return;
            if (round == 1 && wrong && open) return;
            Vec3 front = KcEnemyEntity.dirOfYaw(boss.getYRot());
            double side = round == 1 || round == 2 && wrong ? 5 : round == 2 ? -5 : 4;
            Vec3 at = boss.position().add(front.scale(side));
            double y = round == 3 && !wrong ? boss.getY() + 4 : s.base.getY() + 1;
            s.player.teleportTo(at.x, y, at.z);
            s.player.setOnGround(y == s.base.getY() + 1);
            s.fire(boss.getBoundingBox().getCenter());
            fired[wrong ? 0 : 1] = round;
        });
        helper.runAtTickTime(1590, () -> KillClaude.LOGGER.error("[bosses] stuck in round {}, {}, hook fired in {} and {}; boss {} alive {} player {}", boss.round(), boss.getEnemyState(), fired[0], fired[1],
                boss.position(), boss.isAlive(), s.player.position()));
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isFreed(), "round " + boss.round() + ", " + boss.getEnemyState());
            helper.assertTrue(seen[1] && seen[2] && seen[3], "it skipped a round");
            helper.assertTrue(boss.piecesLost() == 3 && boss.isAlive(), "it should be whole and free");
            float before = boss.getHealth();
            s.hit(boss, 50);
            helper.assertTrue(boss.getHealth() == before, "it can still be hurt");
            boss.discard();
            s.player.getServer().getPlayerList().remove(s.player);
        });
    }

    /** What a wrong hook must not do: this is the rule the test above leans on. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void hookSlipsOffShutBoss(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-20, 94, -10));
        StargazerEntity boss = (StargazerEntity) s.enemy(KcIds.STARGAZER, new Vec3(0, 3, 9));
        s.fire(boss.getBoundingBox().getCenter());
        boolean[] held = {false};
        helper.onEachTick(() -> {
            s.ride();
            held[0] |= HookEntity.holds(s.player, boss);
        });
        helper.runAtTickTime(30, () -> {
            s.check(!held[0], "the hook held on to it");
            s.check(boss.getHealth() == boss.getMaxHealth(), "the hook hurt it");
            boss.discard();
            s.done();
        });
    }

    /** Only a post opens it, and from round 2 a post in between doesn't tempt it. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 2400)
    public static void hallMonitorRunsIntoPosts(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-20, 110, -10));
        HallMonitorEntity boss = EnemyEntities.HALL_MONITOR.get().create(s.level);
        Vec3 centre = Vec3.atBottomCenterOf(s.base.offset(0, 1, 6));
        List<Vec3> posts = java.util.stream.IntStream.range(0, 6).mapToObj(i -> centre.add(Math.cos(i * Math.PI / 3) * 9, 0, Math.sin(i * Math.PI / 3) * 9)).toList();
        boss.setArena(new HallMonitorEntity.Arena() {
            @Override
            public Vec3 centre() {
                return centre;
            }

            @Override
            public double radius() {
                return 13;
            }

            @Override
            public List<Vec3> posts() {
                return posts;
            }

            @Override
            public void setPost(int post, boolean up) {}
        });
        boss.moveTo(centre.x, centre.y, centre.z, 0, 0);
        boss.prepare(1, 1);
        s.level.addFreshEntity(boss);
        boolean[] seen = new boolean[4];
        helper.onEachTick(() -> {
            s.player.setHealth(s.player.getMaxHealth());
            if (boss.isFreed()) return;
            if (boss.isDown()) {
                seen[boss.round()] = true;
                s.hit(boss, 1000);
                s.check(boss.getEnemyState() == EnemyState.BREAKING, "a big hit did not end the round");
                return;
            }
            float before = boss.getHealth();
            if (helper.getTick() % 20 == 0) s.hit(boss, 50);
            s.check(boss.getHealth() == before, "hurt while shut");
            if (boss.getEnemyState() != EnemyState.MOVE) return;
            // Between it and the post that is furthest from it.
            boss.standingPosts().stream().max(java.util.Comparator.comparingDouble(p -> p.distanceTo(boss.position()))).ifPresent(post -> {
                Vec3 at = post.subtract(post.subtract(boss.position()).multiply(1, 0, 1).normalize().scale(3));
                s.player.teleportTo(at.x, centre.y, at.z);
            });
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isFreed(), "round " + boss.round() + ", " + boss.getEnemyState() + " at " + boss.position().subtract(centre));
            helper.assertTrue(seen[1] && seen[2] && seen[3], "it skipped a round");
            helper.assertTrue(boss.piecesLost() == 3 && boss.isAlive(), "it should be whole and free");
            boss.discard();
            s.player.getServer().getPlayerList().remove(s.player);
        });
    }

    /** From the floor or from in front the coupling holds; level with it and behind it, one hit brings it down. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 1600)
    public static void stationmasterIsUncoupledFromBehind(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-20, 126, -10));
        StationmasterEntity boss = EnemyEntities.STATIONMASTER.get().create(s.level);
        Vec3 foot = Vec3.atBottomCenterOf(s.base.offset(0, 1, 6));
        boss.setArena(new StationmasterEntity.Arena() {
            @Override
            public Vec3 foot() {
                return foot;
            }

            @Override
            public double[] stops() {
                return new double[] {5, 7};
            }

            @Override
            public boolean onDeck(Vec3 at) {
                return Math.hypot(at.x - foot.x, at.z - foot.z) < 9;
            }

            @Override
            public void ride(double speed) {}
        });
        boss.moveTo(foot.x, foot.y + 5, foot.z + StationmasterEntity.POLE, 0, 0);
        boss.prepare(1, 1);
        s.level.addFreshEntity(boss);
        boolean[] seen = new boolean[4];
        int[] behind = new int[1];
        helper.onEachTick(() -> {
            s.player.setHealth(s.player.getMaxHealth());
            EnemyState state = boss.getEnemyState();
            if (boss.isFreed() || state == EnemyState.YANKED || state == EnemyState.BREAKING || state == EnemyState.SPAWNING) return;
            if (boss.isDown()) {
                seen[boss.round()] = true;
                s.hit(boss, 1000);
                return;
            }
            float before = boss.getHealth();
            Vec3 front = KcEnemyEntity.dirOfYaw(boss.getYRot());
            for (Vec3 wrong : List.of(foot.add(front.scale(-5)), new Vec3(foot.x, boss.getY(), foot.z).add(front.scale(5)))) {
                s.player.teleportTo(wrong.x, wrong.y, wrong.z);
                s.hit(boss, 50);
                s.check(boss.getEnemyState() != EnemyState.YANKED, "it came loose to a hit from " + wrong.subtract(foot));
            }
            s.check(boss.getHealth() == before, "hurt while shut");
            Vec3 floor = foot.add(front.scale(-5)), deck = new Vec3(foot.x, boss.getY(), foot.z).add(front.scale(-6));
            behind[0] = state == EnemyState.RECOVER ? behind[0] + 1 : 0;
            s.player.teleportTo(deck.x, deck.y, deck.z);
            s.player.setYRot(boss.getYRot());
            if (behind[0] > 11) {
                // From the middle of a deck, with the pole in between.
                s.check(KitTargeting.cone(s.player, KitTuning.BLADE_LIGHT_RANGE, KitTuning.BLADE_LIGHT_ARC).contains(boss), "a sword does not reach the coupling");
                s.hit(boss, 1);
                s.check(boss.getEnemyState() == EnemyState.YANKED, "it held on to a hit from behind");
            } else if (behind[0] == 11) {
                s.player.setOnGround(true);
            } else {
                // As if it had jumped up there from below.
                s.check(!KitTargeting.cone(s.player, KitTuning.BLADE_LIGHT_RANGE, KitTuning.BLADE_LIGHT_ARC).contains(boss), "a sword reaches it in a jump from below");
                s.hit(boss, 50);
                s.check(boss.getEnemyState() != EnemyState.YANKED, "it came loose to a jump from below");
                s.player.teleportTo(floor.x, floor.y, floor.z);
                s.player.setOnGround(true);
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isFreed(), "round " + boss.round() + ", " + boss.getEnemyState() + " at " + boss.position().subtract(foot));
            helper.assertTrue(seen[1] && seen[2] && seen[3], "it skipped a round");
            boss.discard();
            s.player.getServer().getPlayerList().remove(s.player);
        });
    }

    /** Aimed at from a deck with a real pole behind it, the coupling takes one shot, whatever it was shot with. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 1600)
    public static void stationmasterIsUncoupledByAShot(GameTestHelper helper) {
        shootTheCoupling(helper, new BlockPos(-52, 126, -10), List.of(gun(GunKit.starterGun(GunTuning.BLACKPOWDER_REVOLVER)),
                gun(GunKit.starterGun(GunTuning.BLUNDERBUSS)), player -> {
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SpellModule.SPARK_WAND.get()));
                    SpellModule.SPARK_WAND.get().press(player, player.getMainHandItem(), false);
                }));
    }

    static Consumer<ServerPlayer> gun(ItemStack gun) {
        return player -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, gun.copy());
            ArtificeBridge.readyForTest(player);
            if (!ArtificeBridge.fireForTest(player, player.getLookAngle())) throw new GameTestAssertException(gun.getHoverName().getString() + " did not fire");
        };
    }

    /** One shot in each round, with the next of these. */
    static void shootTheCoupling(GameTestHelper helper, BlockPos base, List<Consumer<ServerPlayer>> weapons) {
        Stage s = new Stage(helper, base);
        StationmasterEntity boss = EnemyEntities.STATIONMASTER.get().create(s.level);
        Vec3 foot = Vec3.atBottomCenterOf(base.offset(0, 1, 6));
        // The stage is only cut out seven blocks high, and this goes on above that.
        for (BlockPos at : BlockPos.betweenClosed(base.offset(-8, 8, -3), base.offset(8, 13, 15))) s.level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
        for (int y = 0; y < 12; y++) s.level.setBlockAndUpdate(BlockPos.containing(foot).above(y), Blocks.IRON_BLOCK.defaultBlockState());
        boss.setArena(new StationmasterEntity.Arena() {
            @Override
            public Vec3 foot() {
                return foot;
            }

            @Override
            public double[] stops() {
                return new double[] {5, 7};
            }

            @Override
            public boolean onDeck(Vec3 at) {
                return Math.hypot(at.x - foot.x, at.z - foot.z) < 9;
            }

            @Override
            public void ride(double speed) {}
        });
        boss.moveTo(foot.x, foot.y + 5, foot.z + StationmasterEntity.POLE, 0, 0);
        boss.prepare(1, 1);
        s.level.addFreshEntity(boss);
        boolean[] opened = new boolean[4];
        int[] wait = {0}, shotIn = {0};
        helper.onEachTick(() -> {
            s.player.setHealth(s.player.getMaxHealth());
            EnemyState state = boss.getEnemyState();
            if (state == EnemyState.YANKED) opened[boss.round()] = true;
            if (boss.isFreed() || state == EnemyState.YANKED || state == EnemyState.BREAKING || state == EnemyState.SPAWNING) return;
            if (boss.isDown()) {
                s.hit(boss, 1000);
                return;
            }
            Vec3 deck = new Vec3(foot.x, boss.getY(), foot.z).add(KcEnemyEntity.dirOfYaw(boss.getYRot()).scale(-6));
            s.player.teleportTo(deck.x, deck.y, deck.z);
            s.player.setOnGround(true);
            s.player.lookAt(EntityAnchorArgument.Anchor.EYES, boss.coupling());
            int round = boss.round();
            if (shotIn[0] == round) {
                s.check(--wait[0] > 0, "shot " + round + " went past the coupling");
                return;
            }
            wait[0] = state == EnemyState.RECOVER ? wait[0] + 1 : 0;
            if (wait[0] < 12) return;
            weapons.get(round - 1).accept(s.player);
            shotIn[0] = round;
            wait[0] = 12;
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isFreed(), "round " + boss.round() + ", " + boss.getEnemyState());
            helper.assertTrue(opened[1] && opened[2] && opened[3], "it skipped a round");
            for (int y = 0; y < 12; y++) s.level.setBlockAndUpdate(BlockPos.containing(foot).above(y), Blocks.AIR.defaultBlockState());
            boss.discard();
            s.player.getServer().getPlayerList().remove(s.player);
        });
    }

    /** A crate on a lit plate brings it down; from round 2 one is not enough, and a hit saves a crate from its claw. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 2400)
    public static void dockhandCantLeaveACrateAlone(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-20, 142, -10));
        DockhandEntity boss = EnemyEntities.DOCKHAND.get().create(s.level);
        Vec3 middle = Vec3.atBottomCenterOf(s.base.offset(0, 1, 6));
        List<Vec3> plates = List.of(middle.add(0, 0, -7), middle.add(7, 0, 0), middle.add(0, 0, 7), middle.add(-7, 0, 0));
        Map<String, Vec3> crates = new HashMap<>();
        boss.setArena(new DockhandEntity.Arena() {
            @Override
            public Vec3 middle() {
                return middle;
            }

            @Override
            public double railY() {
                return middle.y + 19;
            }

            @Override
            public double railReach() {
                return 8;
            }

            @Override
            public double floorReach() {
                return 15;
            }

            @Override
            public List<Vec3> plates() {
                return plates;
            }

            @Override
            public void setPlate(int plate, DockhandEntity.Plate look) {}

            @Override
            public Map<String, Vec3> crates() {
                return Map.copyOf(crates);
            }

            @Override
            public String spare() {
                return List.of("a", "b", "c").stream().filter(id -> !crates.containsKey(id)).findFirst().orElse(null);
            }

            @Override
            public void take(String crate) {
                crates.remove(crate);
            }

            @Override
            public boolean put(String crate, Vec3 at) {
                crates.put(crate, at);
                return true;
            }

            @Override
            public void push(String crate, Vec3 velocity) {
                crates.computeIfPresent(crate, (id, at) -> at.add(velocity.scale(0.05)));
            }

            @Override
            public void press() {}
        });
        boss.moveTo(middle.x, middle.y + 6, middle.z, 0, 0);
        boss.prepare(1, 1);
        s.level.addFreshEntity(boss);
        boolean[] seen = new boolean[4];
        int[] saved = {0}, alone = {0};
        helper.onEachTick(() -> {
            s.player.setHealth(s.player.getMaxHealth());
            // Its swings would knock it off the test's small floor.
            s.player.teleportTo(middle.x + 3, middle.y, middle.z - 3);
            EnemyState state = boss.getEnemyState();
            if (boss.isFreed()) return;
            if (boss.isDown()) {
                seen[boss.round()] = true;
                s.hit(boss, 1000);
                return;
            }
            if (boss.isSnatching()) {
                s.hit(boss, 1);
                s.check(boss.getEnemyState() == EnemyState.RECOVER, "it held on to the crate through a hit");
                saved[0]++;
                return;
            }
            if (state != EnemyState.MOVE && state != EnemyState.RECOVER || helper.getTick() % 40 != 0) return;
            float before = boss.getHealth();
            s.hit(boss, 50);
            s.check(boss.getHealth() == before, "hurt while shut");
            if (boss.round() == 3 && saved[0] == 0) {
                crates.putIfAbsent("a", middle.add(10, 0.5, 10));
                return;
            }
            // One plate at a time, with whatever crate is at hand.
            List<Vec3> lit = boss.litPlates();
            if (lit.isEmpty()) return;
            if (boss.round() == 2 && lit.size() == 1) alone[0]++;
            String free = crates.entrySet().stream().filter(c -> plates.stream().noneMatch(p -> p.distanceTo(c.getValue()) < 2)).map(Map.Entry::getKey).findFirst().orElse(null);
            if (free != null) crates.put(free, lit.getFirst().add(0, 0.5, 0));
        });
        helper.runAtTickTime(2390, () -> KillClaude.LOGGER.error("[bosses] stuck in round {}, {} {}, crates {}, lit {}, saved {}, alone {}, player {}", boss.round(), boss.getEnemyState(), boss.attackShown(), crates,
                boss.litPlates(), saved[0], alone[0], s.player.position()));
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isFreed(), "round " + boss.round() + ", " + boss.getEnemyState() + ", crates " + crates);
            helper.assertTrue(seen[1] && seen[2] && seen[3], "it skipped a round");
            helper.assertTrue(alone[0] > 0, "one crate was enough in round 2");
            helper.assertTrue(saved[0] > 0, "it never reached for a crate");
            boss.discard();
            s.player.getServer().getPlayerList().remove(s.player);
        });
    }

    /** Only a long enough fall onto the pad rings the bell, and each round asks for a longer one. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 1600)
    public static void highStrikerRingsForTheBrave(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-20, 158, -10));
        HighStrikerEntity boss = EnemyEntities.HIGH_STRIKER.get().create(s.level);
        Vec3 middle = Vec3.atBottomCenterOf(s.base.offset(0, 1, 6));
        double[] up = {4, 6, 8};
        boss.setArena(new HighStrikerEntity.Arena() {
            @Override
            public Vec3 middle() {
                return middle;
            }

            @Override
            public double reach() {
                return 4;
            }

            @Override
            public List<Vec3> stands() {
                return java.util.Arrays.stream(up).mapToObj(y -> middle.add(0, y, 0)).toList();
            }

            @Override
            public void light(int stand) {}
        });
        boss.moveTo(middle.x, middle.y, middle.z, 0, 0);
        boss.prepare(1, 1);
        s.level.addFreshEntity(boss);
        boolean[] seen = new boolean[4];
        double[] at = {0, 0};
        int[] tried = {0, 0};
        helper.onEachTick(() -> {
            s.player.setHealth(s.player.getMaxHealth());
            EnemyState state = boss.getEnemyState();
            if (boss.isFreed() || state == EnemyState.YANKED || state == EnemyState.BREAKING || state == EnemyState.SPAWNING) {
                at[0] = 0;
                at[1] = 0;
                return;
            }
            if (boss.isDown()) {
                seen[boss.round()] = true;
                s.hit(boss, 1000);
                return;
            }
            float before = boss.getHealth();
            s.hit(boss, 50);
            s.check(boss.getHealth() == before, "hurt while shut");
            // First from the stand below the one it asks for, then from the right one: a fall of half a block a tick.
            int round = boss.round();
            boolean low = tried[0] < round;
            if (at[0] <= 0) {
                if (at[1] != 0) s.check(at[1] < 0, "a fall that was high enough did not ring in round " + round);
                at[0] = low ? up[round - 1] - 2 : up[round - 1];
                at[1] = low ? -1 : 1;
            } else {
                at[0] -= 0.5;
                if (at[0] <= 0 && low) tried[0] = round;
            }
            Vec3 pad = boss.pad();
            s.player.setOnGround(at[0] <= 0);
            s.player.teleportTo(pad.x, pad.y + Math.max(0, at[0]), pad.z);
            tried[1] = low ? 1 : 0;
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isFreed(), "round " + boss.round() + ", " + boss.getEnemyState());
            helper.assertTrue(seen[1] && seen[2] && seen[3] && tried[0] == 3, "it skipped a round, or rang for a fall that was too short");
            boss.discard();
            s.player.getServer().getPlayerList().remove(s.player);
        });
    }

    /** One valve is enough only once, a hit from the floor never is, and roots cost a click. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 2400)
    public static void gardenerIsSwampedFromTheWater(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-20, 174, -10));
        GardenerEntity boss = EnemyEntities.GARDENER.get().create(s.level);
        Vec3 middle = Vec3.atBottomCenterOf(s.base.offset(0, 1, 6));
        boss.setArena(new GardenerEntity.Arena() {
            @Override
            public Vec3 middle() {
                return middle;
            }

            @Override
            public int valves() {
                return 3;
            }

            @Override
            public void showValve(int valve, Waterworks.Valve look) {}

            @Override
            public void water(int layer, boolean in) {}
        });
        boss.moveTo(middle.x, middle.y, middle.z, 0, 0);
        boss.prepare(1, 1);
        s.level.addFreshEntity(boss);
        boolean[] seen = new boolean[4];
        int[] turns = {0}, needed = new int[4], pulled = {0}, busy = {0};
        helper.onEachTick(() -> {
            s.player.setHealth(s.player.getMaxHealth());
            EnemyState state = boss.getEnemyState();
            s.player.teleportTo(middle.x + 3, middle.y + (state == EnemyState.OPEN && busy[0] > 5 ? 3 : 0), middle.z);
            if (boss.isFreed() || state == EnemyState.BREAKING || state == EnemyState.SPAWNING) return;
            int round = boss.round();
            if (boss.isDown()) {
                seen[round] = true;
                needed[round] = turns[0];
                busy[0] = 0;
                s.hit(boss, 1000);
                turns[0] = 0;
                return;
            }
            float before = boss.getHealth();
            s.hit(boss, 50);
            s.check(boss.getHealth() == before, "hurt while shut");
            if (state == EnemyState.OPEN) {
                s.check(boss.waterNow() >= Waterworks.FULL - 1, "it drinks from a bowl that isn't full");
                s.check(busy[0]++ > 5 || !boss.isDown(), "a hit from the floor swamped it");
                return;
            }
            if (helper.getTick() % 30 != 0 || boss.waterNow() == Waterworks.FULL) return;
            for (int i = 0; i < 3; i++) {
                Waterworks.Valve was = boss.valve(i);
                if (was == Waterworks.Valve.RESTING || !boss.turn(i)) continue;
                if (was == Waterworks.Valve.ROOTED) pulled[0]++;
                else turns[0]++;
                break;
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isFreed(), "round " + boss.round() + ", " + boss.getEnemyState() + ", water " + boss.waterNow());
            helper.assertTrue(seen[1] && seen[2] && seen[3], "it skipped a round");
            helper.assertTrue(needed[1] == 1 && needed[2] >= 2 && needed[3] >= 2, "turns needed: " + java.util.Arrays.toString(needed));
            helper.assertTrue(pulled[0] > 0, "its roots never held a valve");
            boss.discard();
            s.player.getServer().getPlayerList().remove(s.player);
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 4000)
    public static void tutorialOrdersAreTrue(GameTestHelper helper) {
        orders(helper, 222, 1);
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 4000)
    public static void tutorialOrdersAreLies(GameTestHelper helper) {
        orders(helper, 238, 2);
    }

    /** Two players at one order: one does what counts and is left alone, the other does the opposite and is hit. In round 2 the first does the opposite of what it says. */
    private static void orders(GameTestHelper helper, int y, int round) {
        Stage s = new Stage(helper, new BlockPos(-20, y, -10));
        net.minecraft.server.level.ServerPlayer wrong = com.killclaude.dev.TestKit.fakePlayer(helper.getLevel());
        Vec3 middle = Vec3.atBottomCenterOf(s.base.offset(0, 1, 6));
        wrong.teleportTo(s.level, middle.x, middle.y, middle.z, java.util.Set.of(), 0, 0);
        wrong.hasChangedDimension();
        wrong.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);
        TutorialEntity boss = EnemyEntities.TUTORIAL.get().create(s.level);
        boss.moveTo(middle.x, middle.y, middle.z, 0, 0);
        boss.prepare(1, round);
        s.level.addFreshEntity(boss);
        java.util.Set<TutorialEntity.Order> seen = java.util.EnumSet.noneOf(TutorialEntity.Order.class);
        TutorialEntity.Order[] last = {null};
        int[] at = {0};
        helper.onEachTick(() -> {
            TutorialEntity.Order order = boss.orderNow();
            if (order != null && last[0] == null) {
                // What was still in the air a moment ago doesn't count.
                for (var player : List.of(s.player, wrong)) player.setHealth(player.getMaxHealth());
                s.check(boss.says() != null && (boss.says() == order) == (round == 1), "it says " + boss.says() + " and means " + order + " in round " + round);
            }
            if (order == null) {
                if (last[0] != null) {
                    s.check(s.player.getHealth() == s.player.getMaxHealth(), "hit for doing right at " + last[0]);
                    s.check(wrong.getHealth() < wrong.getMaxHealth(), "not hit for doing wrong at " + last[0]);
                    seen.add(last[0]);
                }
                last[0] = null;
                for (var player : List.of(s.player, wrong)) player.setHealth(player.getMaxHealth());
                return;
            }
            last[0] = order;
            at[0]++;
            stand(boss, s.player, middle.y, order, true, at[0]);
            stand(boss, wrong, middle.y, order, false, at[0]);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(seen.size() >= 2, "orders seen: " + seen);
            boss.discard();
            for (var player : List.of(s.player, wrong)) s.level.getServer().getPlayerList().remove(player);
        });
    }

    private static void stand(TutorialEntity boss, net.minecraft.server.level.ServerPlayer player, double floor, TutorialEntity.Order order, boolean right, int at) {
        boolean behind = order == TutorialEntity.Order.BEHIND && right || order == TutorialEntity.Order.FRONT && !right;
        boolean up = order == TutorialEntity.Order.JUMP && right || order == TutorialEntity.Order.GROUND && !right;
        boolean moves = order == TutorialEntity.Order.MOVE && right || order == TutorialEntity.Order.STILL && !right;
        Vec3 spot = boss.position().add(KcEnemyEntity.dirOfYaw(boss.aimYaw() + (behind ? 180 : 0)).scale(moves ? 3 + at % 10 * 0.2 : 4));
        player.teleportTo(spot.x, floor + (up ? 1 : 0), spot.z);
        player.setOnGround(!up);
    }

    /** Its light only works with The Tutorial in it; its sign only if that runs into it, and not at the edge. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 4000)
    public static void tutorialWithStargazerAndHallMonitor(GameTestHelper helper) {
        tutorial(helper, 190, List.of(Friend.STARGAZER, Friend.HALL_MONITOR));
    }

    /** The train only does it on the rails, and a crate only the way it was hit. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 4000)
    public static void tutorialWithStationmasterAndDockhand(GameTestHelper helper) {
        tutorial(helper, 206, List.of(Friend.STATIONMASTER, Friend.DOCKHAND));
    }

    /** A fall that starts high enough, and a wheel turned all the way. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 4000)
    public static void tutorialWithHighStrikerAndGardener(GameTestHelper helper) {
        tutorial(helper, 254, List.of(Friend.HIGH_STRIKER, Friend.GARDENER));
    }

    /** A keg sent away from it does nothing, one sent at it knocks it over. In a batch of its own: it needs more room than the stages beside it leave. */
    @GameTest(template = "empty", batch = "bosses_kegs", timeoutTicks = 4000)
    public static void tutorialWithPartyPopper(GameTestHelper helper) {
        tutorial(helper, 222, List.of(Friend.PARTY_POPPER, Friend.PARTY_POPPER));
    }

    /** With each friend first the wrong way, which must do nothing, then the right way; round 3 is three hits from the air. */
    private static void tutorial(GameTestHelper helper, int y, List<Friend> friends) {
        // Kegs fly, so they need the whole floor under them, nothing in their way and a place beside the other stages.
        boolean kegs = friends.contains(Friend.PARTY_POPPER);
        Stage s = new Stage(helper, new BlockPos(kegs ? 16 : -20, y, -10));
        if (kegs) {
            for (BlockPos at : BlockPos.betweenClosed(s.base.offset(-11, 0, -5), s.base.offset(11, 8, 17))) {
                s.level.setBlock(at, (at.getY() == s.base.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 3);
            }
        }
        TutorialEntity boss = EnemyEntities.TUTORIAL.get().create(s.level);
        Vec3 middle = Vec3.atBottomCenterOf(s.base.offset(0, 1, 6));
        java.util.Set<Friend> shown = new java.util.HashSet<>();
        boss.setArena(new TutorialEntity.Arena() {
            @Override
            public Vec3 centre() {
                return middle;
            }

            @Override
            public double radius() {
                return 8;
            }

            @Override
            public List<Vec3> piers() {
                return List.of();
            }

            @Override
            public void show(Friend friend, Vec3 at, boolean there) {
                if (there) shown.add(friend);
                else shown.remove(friend);
            }

            @Override
            public void say(net.minecraft.network.chat.Component line) {}

            @Override
            public Vec3 keeperGoes() {
                return null;
            }
        }, friends);
        boss.moveTo(middle.x, middle.y, middle.z, 0, 0);
        boss.prepare(1, 1);
        s.level.addFreshEntity(boss);
        s.player.teleportTo(middle.x, middle.y, middle.z + 5);
        boolean[] seen = new boolean[4], wrong = new boolean[4];
        int[] step = {0};
        com.killclaude.combat.keg.KegEntity[] sent = {null};
        helper.onEachTick(() -> {
            s.player.setHealth(s.player.getMaxHealth());
            if (boss.isFreed()) return;
            int round = boss.round();
            EnemyState state = boss.getEnemyState();
            if (boss.isDown()) {
                s.check(wrong[round], "round " + round + " was over before anything went wrong");
                seen[round] = true;
                step[0] = 0;
                s.hit(boss, 1000);
                s.check(boss.getEnemyState() == EnemyState.BREAKING, "a big hit did not end the round");
                return;
            }
            if (state == EnemyState.SPAWNING || state == EnemyState.BREAKING || state == EnemyState.YANKED || state == EnemyState.IDLE) return;
            // Its lights go first in every round, and until then nobody comes.
            if (round < 3 && boss.lampsOut() < TutorialEntity.LAMPS) {
                s.check(boss.friend() == null || !boss.friend().isReady(), "a friend helps while its lights burn in round " + round);
                Vec3 beside = boss.position().add(KcEnemyEntity.dirOfYaw(boss.getYRot()).scale(2.9));
                s.player.teleportTo(beside.x, middle.y + 2, beside.z);
                s.player.setOnGround(false);
                if (boss.tickCount % 15 == 0) s.hit(boss, 50);
                return;
            }
            FriendEntity friend = boss.friend();
            s.check(round == 3 || friend == null || friend.who() == friends.get(round - 1), "the wrong friend in round " + round);
            if (round < 3 && (friend == null || !friend.isReady())) {
                if (friend != null) s.hit(friend, 50); // too early: nothing
                return;
            }
            step[0]++;
            boolean right = step[0] > 60, hit = step[0] % 20 == 0;
            Vec3 stand = boss.position().add(KcEnemyEntity.dirOfYaw(boss.getYRot()).scale(2.9));
            Vec3 past = round == 3 ? Vec3.ZERO : friend.position().subtract(boss.position()).multiply(1, 0, 1).normalize();
            double up = 0;
            switch (round == 3 ? null : friend.who()) {
                case null -> {
                    up = right ? 2 : 1.2;
                    hit = step[0] % 15 == 0;
                }
                case STARGAZER -> {
                    Vec3 from = friend.spot().subtract(boss.position()).multiply(1, 0, 1).normalize();
                    stand = right ? friend.spot().add(from.scale(3.2)) : boss.position().add(from.scale(-2.9));
                }
                case HALL_MONITOR -> stand = right ? friend.position().add(past.scale(2)) : boss.position().add(past.scale(-4));
                case STATIONMASTER -> {
                    double off = boss.getZ() - middle.z;
                    if (right) stand = new Vec3(boss.getX(), 0, middle.z - Math.signum(off) * 3);
                    if (right && Math.abs(off) < 1.5) s.hit(friend, 50);
                }
                case DOCKHAND -> {
                    stand = friend.position().add(past.scale(right ? 2 : -2));
                    if (step[0] == 30 || right) {
                        s.player.teleportTo(stand.x, middle.y, stand.z);
                        s.hit(friend, 50);
                        if (step[0] == 30) wrong[round] = true;
                    }
                }
                case HIGH_STRIKER -> {
                    // Ten ticks of falling, first from a double jump's height, then from a pier's.
                    int beat = step[0] % 40;
                    double from = right ? 7 : 3;
                    if (beat < 16) {
                        stand = boss.position();
                        up = Math.max(0, from - beat * 0.3);
                    }
                    hit = false;
                }
                case PARTY_POPPER -> {
                    hit = false;
                    // The wrong one goes off seven blocks away, then the next is sent at it.
                    if (step[0] < 30) wrong[round] = false;
                    if (sent[0] != null && !sent[0].isRemoved()) {
                        if (step[0] <= 60) sent[0].setPos(boss.position().add(past.scale(7.5)));
                    } else if (step[0] == 30 || right && step[0] % 10 == 0 && !friend.kegs().isEmpty()) {
                        sent[0] = friend.kegs().getFirst();
                        Vec3 way = right ? sent[0].position().subtract(boss.position()).multiply(1, 0, 1).normalize() : past.scale(-1);
                        stand = sent[0].position().add(way.scale(1.8));
                        s.player.teleportTo(stand.x, middle.y, stand.z);
                        s.player.setYRot(KcEnemyEntity.yawOf(-way.x, -way.z));
                        s.player.setXRot(0);
                        s.hit(sent[0], 5);
                        s.check(sent[0].isLit(), "a hit does not light its keg");
                    }
                    if (step[0] > 60) wrong[round] = true;
                }
                case GARDENER -> {
                    if (right ? step[0] % 10 == 0 : step[0] == 10 || step[0] == 20 || step[0] == 30) s.hit(friend, 50);
                    s.check(right || friend.turned() <= 3, "it turned by itself");
                }
            }
            s.player.teleportTo(stand.x, middle.y + up, stand.z);
            s.player.setOnGround(up == 0);
            if (step[0] > 50 && !right) wrong[round] = true;
            if (!hit) return;
            float before = boss.getHealth();
            int lamps = boss.lampsOut();
            s.hit(boss, 50);
            s.check(boss.getHealth() == before, "hurt while shut");
            if (!right) s.check(boss.getEnemyState() != EnemyState.YANKED && boss.lampsOut() == lamps, "the wrong way worked in round " + round);
        });
        helper.runAtTickTime(3990, () -> KillClaude.LOGGER.error("[bosses] The Tutorial is stuck in round {}, {}, {}, step {}, lamps out {}, at {}, player {}", boss.round(), boss.helper(), boss.getEnemyState(), step[0],
                boss.lampsOut(), boss.position().subtract(middle), s.player.position().subtract(middle)));
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isDone(), "round " + boss.round() + ", " + boss.getEnemyState());
            helper.assertTrue(seen[1] && seen[2] && seen[3], "it skipped a round");
            helper.assertTrue(shown.isEmpty(), "it left things on the floor: " + shown);
            List<?> keepers = s.level.getEntitiesOfClass(com.killclaude.enemy.boss.KeeperEntity.class, boss.getBoundingBox().inflate(8));
            helper.assertTrue(keepers.size() == 1, "Keepers out: " + keepers.size());
            net.minecraft.world.phys.AABB round = boss.getBoundingBox().inflate(14, 4, 14);
            helper.assertTrue(s.level.getEntitiesOfClass(FriendEntity.class, round).size() == friends.stream().distinct().count(), "everybody who helped should be there at the end");
            boss.discard();
            s.check(s.level.getEntitiesOfClass(com.killclaude.enemy.boss.KeeperEntity.class, boss.getBoundingBox().inflate(8)).isEmpty(), "the Keeper stayed behind");
            s.check(s.level.getEntitiesOfClass(FriendEntity.class, round).isEmpty(), "a friend stayed behind");
            s.player.getServer().getPlayerList().remove(s.player);
        });
    }

    /** Every final boss is one, has its texts, and a run gets the same one each time it is asked. */
    @GameTest(template = "empty", batch = BATCH)
    public static void finalBossesAreComplete(GameTestHelper helper) {
        for (Layer layer : Layers.ALL) for (FinalBoss each : layer.finals()) {
            Entity boss = BuiltInRegistries.ENTITY_TYPE.get(each.entity()).create(helper.getLevel());
            helper.assertTrue(boss instanceof FinalBossEntity, each.id() + " is not a FinalBossEntity");
            for (String key : List.of("entity.killclaude." + each.id(), "killclaude.boss." + each.id() + ".enter", "killclaude.boss." + each.id() + ".round1", "killclaude.boss." + each.id() + ".round2")) {
                helper.assertTrue(Language.getInstance().has(key), "no text for " + key);
            }
            helper.assertTrue(layer.finalBoss(each.id()) == each, "two are called " + each.id());
            boolean met = false;
            for (long seed = 0; seed < 200; seed++) {
                helper.assertTrue(layer.finalBoss(seed) == layer.finalBoss(seed), "seed " + seed + " picks badly");
                met |= layer.finalBoss(seed) == each;
            }
            helper.assertTrue(met, each.id() + " never comes");
        }
        helper.succeed();
    }

    /**
     * Every boss looks at the party it comes in before, wherever they stand, because its film is shot from their side. And only
     * a boss past the first layer has a bullet hell, which fires on its warning and is gone the moment it is down.
     */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void bossesFaceThePartyAndTheDeepOnesFire(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-20, 110, -10));
        Vec3 at = Vec3.atBottomCenterOf(s.base.offset(0, 1, 6));
        // Put down looking north, as a level does it, with the party to the south-east.
        s.player.teleportTo(at.x + 5, at.y, at.z + 5);
        int seen = 0;
        for (var type : BuiltInRegistries.ENTITY_TYPE) {
            if (!BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals(KillClaude.MODID)) continue;
            if (!(type.create(s.level) instanceof com.killclaude.enemy.boss.BossEntity boss)) continue;
            boss.moveTo(at.x, at.y, at.z, 180, 0);
            boss.facePartyFor(List.of(s.player));
            float off = net.minecraft.util.Mth.degreesDifferenceAbs(boss.getYRot(), KcEnemyEntity.yawOf(s.player.getX() - boss.getX(), s.player.getZ() - boss.getZ()));
            // One on a neck turns as far as its neck lets it, and one that is only seen from one side stays.
            boolean bound = boss.filmedFrom() != null || boss instanceof com.killclaude.enemy.boss.PaperDragonEntity;
            helper.assertTrue(bound || off < 25, boss.filmId() + " looks " + off + " degrees past the party");
            boss.discard();
            seen++;
        }
        helper.assertTrue(seen > 30, "only " + seen + " bosses");
        helper.assertTrue(!EnemyEntities.HALL_MONITOR.get().create(s.level).barrageNow(), "a boss of the first layer should have no kit before it ticks");
        com.killclaude.enemy.boss.SweeperEntity boss = EnemyEntities.SWEEPER.get().create(s.level);
        boss.moveTo(at.x, at.y, at.z, 180, 0);
        boss.prepare(1, 1);
        boss.addTag("barrage_test");
        s.level.addFreshEntity(boss);
        int[] step = {0}, fired = {0};
        helper.onEachTick(() -> {
            s.player.setHealth(s.player.getMaxHealth());
            s.player.teleportTo(at.x + 6, at.y + 6, at.z + 6);
            long mine = s.level.getEntitiesOfClass(com.killclaude.enemy.EnemyProjectileEntity.class, boss.getBoundingBox().inflate(40), p -> p.owner() == boss && p.sourceId().getPath().endsWith("_barrage")).size();
            if (step[0] == 0 && boss.getEnemyState() == EnemyState.MOVE && boss.barrageNow()) step[0] = 1;
            else if (step[0] == 1 && boss.barrageRuns()) step[0] = 2;
            else if (step[0] == 2) {
                fired[0] = (int) Math.max(fired[0], mine);
                if (fired[0] >= 6) {
                    boss.forceDown();
                    step[0] = 3;
                }
            } else if (step[0] == 3 && boss.isDown() && mine == 0 && !boss.barrageRuns()) step[0] = 4;
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(step[0] == 4, "its bullet hell got to step " + step[0] + " with " + fired[0] + " shots, " + boss.getEnemyState());
            boss.discard();
            s.player.getServer().getPlayerList().remove(s.player);
        });
    }
}
