package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.boss.MailHookEntity;
import com.killclaude.items.ItemModule;
import com.killclaude.items.tool.HookEntity;
import com.killclaude.items.tool.HookshotItem;
import com.killclaude.rooms.content.frontier.hidden.heist.MailSackEntity;
import com.killclaude.rooms.content.frontier.hidden.heist.Passer;
import com.killclaude.rooms.level.Site;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Heist (The Frontier's README §5e): its mail sacks, what goes by the train, and The Mail Hook. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class HeistGameTests {
    private HeistGameTests() {}

    private static final String BATCH = "heist";

    private static List<MailSackEntity> sacks(Stage s) {
        return MailSackEntity.in(s.level, new AABB(s.base).inflate(40, 20, 40));
    }

    private static MailSackEntity carried(Stage s) {
        return sacks(s).stream().filter(sack -> sack.holder() == s.player && sack.mode() == MailSackEntity.Mode.HELD).findFirst().orElse(null);
    }

    private static void press(Stage s, Vec3 at) {
        press(s.player, at, false);
    }

    private static void press(ServerPlayer player, Vec3 at, boolean secondary) {
        ItemModule.HOOKSHOT.get().release(player, player.getMainHandItem(), true, 30);
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, at);
        ItemModule.HOOKSHOT.get().press(player, player.getMainHandItem(), secondary);
    }

    private static void fire(Stage s, Vec3 at) {
        ItemModule.HOOKSHOT.get().release(s.player, s.player.getMainHandItem(), true, 30);
        s.fire(at);
    }

    /** Hooked off its rack it is in front of the player, thrown it flies and hits, and with another thing in hand it is put down. The line holds one. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 300)
    public static void aSackIsHookedCarriedAndThrown(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-700, 246, -10));
        double floor = s.base.getY() + 1;
        MailSackEntity sack = MailSackEntity.hang(s.level, Vec3.atCenterOf(s.base.offset(2, 5, 10)), Vec3.ZERO, -1, floor - 3);
        MailSackEntity other = MailSackEntity.hang(s.level, Vec3.atCenterOf(s.base.offset(-3, 5, 10)), Vec3.ZERO, -1, floor - 3);
        LivingEntity husk = EntityType.HUSK.create(s.level);
        husk.moveTo(s.base.getX() + 0.5, floor, s.base.getZ() + 7.5, 180, 0);
        ((net.minecraft.world.entity.Mob) husk).setNoAi(true);
        s.level.addFreshEntity(husk);
        float whole = husk.getHealth();
        helper.onEachTick(s::ride);
        helper.runAtTickTime(20, () -> s.check(sack.position().distanceTo(Vec3.atCenterOf(s.base.offset(2, 5, 10)).subtract(0, MailSackEntity.LOOP, 0)) < 0.01, "it does not hang still"));
        helper.runAtTickTime(25, () -> fire(s, sack.aimPoint()));
        helper.runAtTickTime(55, () -> {
            s.check(sack.mode() == MailSackEntity.Mode.HELD && sack.holder() == s.player, "hooked, it is " + sack.mode());
            s.check(sack.position().distanceTo(s.player.position()) < 2.2, "carried, it is far from the player");
            s.check(!other.canHook(s.player), "one line holds two sacks");
            press(s, husk.getEyePosition().add(0, 0.3, 0));
            s.check(sack.holder() == null, "thrown, the player still has it");
        });
        helper.runAtTickTime(100, () -> {
            s.check(husk.getHealth() < whole || !husk.isAlive(), "a thrown sack did not hurt an enemy");
            s.check(!sack.isRemoved() && sack.onGround() && sack.mode() == MailSackEntity.Mode.LOOSE, "a thrown sack does not lie there: " + sack.mode() + " at " + sack.position());
            husk.discard();
            fire(s, sack.aimPoint());
        });
        helper.runAtTickTime(130, () -> {
            s.check(sack.mode() == MailSackEntity.Mode.HELD, "it can't be hooked again from the floor: " + sack.mode());
            s.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        });
        helper.runAtTickTime(150, () -> {
            s.check(sack.mode() == MailSackEntity.Mode.LOOSE && sack.holder() == null, "with empty hands it is still carried");
            s.check(other.canHook(s.player), "a free line can't hook the other");
            sack.setPos(s.base.getX() + 0.5, floor, s.base.getZ() + 30);
        });
        helper.runAtTickTime(190, () -> {
            s.check(sack.isRemoved(), "a sack that fell off is still there");
            other.discard();
            s.done();
        });
    }

    private static MailSackEntity rack(Stage s, int x) {
        return MailSackEntity.hang(s.level, Vec3.atCenterOf(s.base.offset(x, 5, 9)), Vec3.ZERO, -1, s.base.getY() - 2);
    }

    /** Whoever had a sack and lost it can hook the next one, and nothing of the old one is left on their line. */
    private static void freeAgain(Stage s, String after) {
        s.check(!HookshotItem.loaded(s.player), after + ": the line still holds it");
        s.check(sacks(s).stream().noneMatch(sack -> sack.holder() != null), after + ": a sack still has a holder");
    }

    /**
     * Every way to lose a sack that is not a throw: dying, another thing in hand, going far away, the run's end, and leaving the game. Each
     * time the next sack is hooked as if nothing had been, which is what a stuck line would prevent.
     */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 700)
    public static void noLineStaysLoaded(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-800, 246, -10));
        Vec3 stand = Vec3.atBottomCenterOf(s.base.offset(0, 1, 0));
        String[] ways = {"dead", "swapped", "far away", "run over", "taken in flight", "nothing"};
        MailSackEntity[] sack = {null};
        boolean[] here = {true};
        helper.onEachTick(() -> {
            if (here[0]) s.ride();
        });
        for (int i = 0; i < ways.length; i++) {
            int way = i, at = 20 + i * 80;
            helper.runAtTickTime(at, () -> {
                s.player.teleportTo(stand.x, stand.y, stand.z);
                sack[0] = rack(s, 0);
            });
            helper.runAtTickTime(at + 5, () -> fire(s, sack[0].aimPoint()));
            // Still on its way in one of them, in the player's hands in the others.
            helper.runAtTickTime(at + (way == 4 ? 10 : 35), () -> {
                String before = way == 0 ? "at first" : "after " + ways[way - 1];
                s.check(sack[0].holder() == s.player && HookshotItem.loaded(s.player), before + ": the Hookshot brings no sack, it is " + sack[0].mode());
                s.check(sack[0].mode() == (way == 4 ? MailSackEntity.Mode.LINE : MailSackEntity.Mode.HELD), before + ": the sack is " + sack[0].mode());
                switch (way) {
                    case 0 -> {
                        here[0] = false;
                        s.player.setHealth(0);
                    }
                    case 1 -> s.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.STICK));
                    case 2 -> s.player.teleportTo(stand.x, stand.y, stand.z + 60);
                    // What the end of a run does to everything that carries its tag.
                    case 3, 4 -> {
                        s.check(sack[0].getTags().contains(Site.RUN_TAG) && !sack[0].getType().canSerialize(), "a run's end would leave it");
                        sack[0].discard();
                    }
                    default -> {}
                }
            });
            helper.runAtTickTime(at + 50, () -> {
                if (way == 5) {
                    ServerPlayer gone = s.player;
                    gone.getServer().getPlayerList().remove(gone);
                    return;
                }
                freeAgain(s, ways[way]);
                s.check(way > 1 == sack[0].isRemoved(), ways[way] + ": the sack is " + (sack[0].isRemoved() ? "gone" : "still there"));
                if (way < 2) s.check(sack[0].mode() == MailSackEntity.Mode.LOOSE && sack[0].position().distanceTo(stand) < 4, ways[way] + ": it does not lie where it was let go");
                sack[0].discard();
                s.player.setHealth(s.player.getMaxHealth());
                here[0] = true;
            });
        }
        helper.runAtTickTime(520, () -> {
            freeAgain(s, "left the game");
            s.check(!sack[0].isRemoved() && sack[0].mode() == MailSackEntity.Mode.LOOSE, "left the game: nobody else can have the sack");
            sack[0].discard();
            s.done();
        });
    }

    /** A sack that is lost where nobody ticks it, as in a chunk that sleeps: the next press fires all the same. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void aLostSackBlocksNobody(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-900, 246, -10));
        MailSackEntity[] sack = {rack(s, 0), null};
        helper.onEachTick(s::ride);
        helper.runAtTickTime(20, () -> fire(s, sack[0].aimPoint()));
        helper.runAtTickTime(50, () -> {
            s.check(sack[0].holder() == s.player, "not hooked");
            sack[1] = rack(s, 1);
            // Moved within this tick, before it can see that it is far off.
            sack[0].setPos(s.player.getX(), s.player.getY(), s.player.getZ() + 60);
            fire(s, sack[1].aimPoint());
            s.check(HookEntity.live(s.player) != null, "the Hookshot does not fire");
        });
        helper.runAtTickTime(80, () -> {
            s.check(sack[1].holder() == s.player && sack[1].mode() == MailSackEntity.Mode.HELD, "the second sack did not come: " + sack[1].mode());
            s.check(sack[0].isRemoved(), "the lost one is still somewhere: " + sack[0].mode());
            sack[1].discard();
            s.done();
        });
    }

    /** Two players, a sack each: nobody hooks the other's, a throw is one's own, and one who leaves takes nothing from the other. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 300)
    public static void twoPlayersTwoSacks(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-1000, 246, -10));
        ServerPlayer one = s.player, two = TestKit.fakePlayer(helper.getLevel());
        two.teleportTo(s.level, s.base.getX() + 3.5, s.base.getY() + 1, s.base.getZ() + 0.5, java.util.Set.of(), 0, 0);
        two.hasChangedDimension();
        two.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);
        two.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemModule.HOOKSHOT.get()));
        MailSackEntity a = rack(s, 0), b = rack(s, 3);
        boolean[] left = {false};
        helper.onEachTick(() -> {
            s.ride();
            if (left[0]) return;
            two.doTick();
            // The arena takes whoever stands outside its walls back to its spawn.
            two.teleportTo(s.base.getX() + 3.5, s.base.getY() + 1, s.base.getZ() + 0.5);
        });
        helper.runAtTickTime(20, () -> {
            fire(s, a.aimPoint());
            press(two, b.aimPoint(), true);
        });
        helper.runAtTickTime(50, () -> {
            s.check(a.holder() == one && b.holder() == two, "the sacks went to the wrong players");
            s.check(!a.canHook(two) && !b.canHook(one), "one can hook what the other holds");
            s.check(b.hooked(one, true) == com.killclaude.items.tool.HookTarget.Answer.SLIP && b.holder() == two, "one took the other's sack");
            press(one, one.getEyePosition().add(0, 0.5, 5), false);
            s.check(a.holder() == null && a.mode() == MailSackEntity.Mode.LOOSE, "the first did not throw");
            s.check(b.holder() == two && HookshotItem.loaded(two) && !HookshotItem.loaded(one), "one's throw took the other's sack");
            press(two, two.getEyePosition().add(0, 0.5, 5), false);
            s.check(b.holder() == null && !HookshotItem.loaded(two), "the second did not throw");
        });
        // Each gets the sack the other threw.
        helper.runAtTickTime(100, () -> {
            fire(s, b.aimPoint());
            press(two, a.aimPoint(), true);
        });
        helper.runAtTickTime(130, () -> {
            s.check(b.holder() == one && a.holder() == two, "they can't swap: " + a.mode() + ", " + b.mode());
            left[0] = true;
            two.getServer().getPlayerList().remove(two);
        });
        helper.runAtTickTime(140, () -> {
            s.check(b.holder() == one && b.mode() == MailSackEntity.Mode.HELD && HookshotItem.loaded(one), "one left, and the other lost a sack");
            s.check(a.holder() == null && a.mode() == MailSackEntity.Mode.LOOSE && !HookshotItem.loaded(two), "the one who left still has a sack");
            a.discard();
            b.discard();
            s.done();
        });
    }

    /** The claw takes the sack out of somebody's hands, and hangs out somebody else while a sack is on its way to them: both can fire afterwards. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 900)
    public static void theClawLeavesNoLineLoaded(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-1100, 246, -10));
        s.cannotDie();
        MailHookEntity boss = hook(s, 1);
        Vec3 stand = Vec3.atBottomCenterOf(s.base.offset(0, 1, 5));
        MailSackEntity[] sack = {null, null};
        int[] since = {0};
        boolean[] caught = {false};
        helper.onEachTick(() -> {
            s.tick();
            s.player.setHealth(s.player.getMaxHealth());
            since[0]++;
            if (boss.held() == 0) {
                s.player.teleportTo(stand.x, stand.y, stand.z);
                return;
            }
            if (!caught[0]) {
                // Hooked while it hangs over the side.
                caught[0] = true;
                since[0] = 0;
                sack[0] = MailSackEntity.hang(s.level, s.player.position().add(0, 2, -5), Vec3.ZERO, -1, s.base.getY() - 2);
                fire(s, sack[0].aimPoint());
                return;
            }
            if (boss.fed() == 0) {
                if (since[0] < 60) return;
                s.check(sack[0].holder() == s.player && sack[0].mode() == MailSackEntity.Mode.HELD, "hooked over the side, the sack is " + sack[0].mode());
                Vec3 at = boss.warnsOfGrab() ? boss.grabsAt() : stand;
                s.player.teleportTo(at.x, at.y, at.z);
                since[0] = 60;
                return;
            }
            if (sack[1] == null) {
                s.check(sack[0].isRemoved() && !HookshotItem.loaded(s.player), "the claw has the sack and the line is still loaded");
                s.player.teleportTo(stand.x, stand.y, stand.z);
                sack[1] = MailSackEntity.hang(s.level, stand.add(0, 4, -6), Vec3.ZERO, -1, s.base.getY() - 2);
                since[0] = 0;
            } else if (since[0] == 5) {
                fire(s, sack[1].aimPoint());
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(sack[1] != null && sack[1].holder() == s.player && HookshotItem.loaded(s.player), "after the claw no sack was hooked, held " + boss.held() + ", fed " + boss.fed());
            helper.assertTrue(boss.held() == 1, "somebody with a sack was held");
            boss.discard();
            helper.assertTrue(sack[1].isRemoved() && !HookshotItem.loaded(s.player), "the boss is gone and a sack is still on a line");
            s.done();
        });
    }

    /** A sack is snatched off a post that goes by at the land's pace. A green hook pulls the player along, and lets go when its lamps go out. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 340)
    public static void postsAndHooksGoBy(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-1200, 246, -10));
        Vec3 goes = new Vec3(0, 0, -0.8), from = Vec3.atBottomCenterOf(s.base.offset(0, 1, 40));
        MailSackEntity[] sack = {null};
        Passer[] hook = {null};
        double[] far = {0};
        helper.onEachTick(() -> {
            s.ride();
            if (hook[0] != null) far[0] = Math.max(far[0], s.player.getZ() - s.base.getZ());
        });
        helper.runAtTickTime(60, () -> sack[0] = Passer.mail(s.level, from.add(-6.3, 3.6, 0), goes, -1, 9.6, 90, s.base.getY() - 2));
        // Thirty ticks on it is twenty-four nearer.
        helper.runAtTickTime(90, () -> {
            s.check(Math.abs(from.z - 24 - sack[0].getZ()) < 2.5, "a post goes by at another pace: " + (from.z - sack[0].getZ()));
            fire(s, sack[0].aimPoint());
        });
        helper.runAtTickTime(115, () -> {
            s.check(sack[0].mode() == MailSackEntity.Mode.HELD && sack[0].holder() == s.player, "not snatched from a post that goes by: " + sack[0].mode());
            sack[0].discard();
            hook[0] = Passer.send(s.level, Passer.Kind.HOOKS, from.add(0, 8, -10), goes, 1, 14, 45);
        });
        helper.runAtTickTime(128, () -> fire(s, hook[0].hookPoint()));
        helper.runAtTickTime(133, () -> {
            HookEntity line = HookEntity.live(s.player);
            s.check(line != null && line.mode() == HookEntity.Mode.REEL_PLAYER, "a green hook does not take the player along");
        });
        helper.runAtTickTime(137, () -> hook[0].light(false));
        helper.runAtTickTime(141, () -> {
            HookEntity line = HookEntity.live(s.player);
            s.check(line == null || line.mode() != HookEntity.Mode.REEL_PLAYER, "with its lamps out it still holds");
            s.check(!hook[0].canHook(s.player), "with its lamps out it can be hooked");
            s.check(far[0] > 3, "it pulled the player only to " + far[0]);
        });
        helper.runAtTickTime(240, () -> {
            s.check(hook[0].isRemoved(), "what went by is still there");
            s.done();
        });
    }

    /** One arm, one half: the other half is safe, and so is whoever ducks. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 260)
    public static void theSignalArmLeavesAWayOut(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-1300, 246, -10));
        Vec3 goes = new Vec3(0, 0, -0.8), from = Vec3.atBottomCenterOf(s.base.offset(0, 1, 24)).add(0, Passer.ARM_HIGH, 0), stand = Vec3.atBottomCenterOf(s.base.offset(0, 1, 5));
        int[] hurt = {0, 0, 0};
        int[] at = {0};
        boolean[] ducks = {false};
        double[] side = {2};
        helper.onEachTick(() -> {
            s.tick();
            s.player.setPose(ducks[0] ? net.minecraft.world.entity.Pose.CROUCHING : net.minecraft.world.entity.Pose.STANDING);
            s.player.refreshDimensions();
            if (s.player.getHealth() < s.player.getMaxHealth()) hurt[at[0]]++;
            s.player.setHealth(s.player.getMaxHealth());
            s.player.teleportTo(stand.x + side[0], stand.y, stand.z);
        });
        helper.runAtTickTime(40, () -> Passer.send(s.level, Passer.Kind.ARM, from, goes, 1, 8, 50));
        helper.runAtTickTime(90, () -> {
            at[0] = 1;
            side[0] = -1.5;
            Passer.send(s.level, Passer.Kind.ARM, from, goes, 1, 8, 50);
        });
        helper.runAtTickTime(160, () -> {
            at[0] = 2;
            side[0] = 2;
            ducks[0] = true;
            Passer.send(s.level, Passer.Kind.ARM, from, goes, 1, 8, 50);
        });
        helper.runAtTickTime(230, () -> {
            s.check(hurt[0] == 1, "it hit somebody in its way " + hurt[0] + " times");
            s.check(hurt[1] == 0, "it hit somebody on the other half");
            s.check(hurt[2] == 0, "it hit somebody who ducked");
            s.done();
        });
    }

    private static MailHookEntity hook(Stage s, int round) {
        Vec3 at = Vec3.atBottomCenterOf(s.base.offset(0, 1, 16)), middle = Vec3.atBottomCenterOf(s.base.offset(0, 1, 6));
        MailHookEntity boss = EnemyEntities.MAIL_HOOK.get().create(s.level);
        boss.moveTo(at.x, at.y, at.z, 180, 0);
        boss.prepare(1, 1);
        if (round > 1) boss.comesInAt(round);
        boss.withoutBarrage();
        boss.setRoof(new MailHookEntity.Roof() {
            @Override
            public Vec3 centre() {
                return middle;
            }

            @Override
            public double halfWide() {
                return 3.5;
            }

            @Override
            public double halfLong() {
                return 11;
            }
        });
        s.level.addFreshEntity(boss);
        return boss;
    }

    /**
     * All three rounds: caught once with empty hands; round 1 it takes a sack that is thrown at it; round 2 it knocks one back, and takes the one
     * left in its circle; round 3 there are no posts, and it is fed the mail it threw. Whoever keeps to what is shown is never hurt.
     */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 6000)
    public static void mailHookTakesTheSack(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-1400, 246, -10));
        s.cannotDie();
        MailHookEntity boss = hook(s, 1);
        Vec3 middle = Vec3.atBottomCenterOf(s.base.offset(0, 1, 5));
        int[] opened = new int[4], down = {0}, hurt = new int[4], since = {0}, posts = new int[4], signals = {0};
        boolean[] was = {false}, warned = {false}, signalled = {false};
        Vec3[] stays = {middle};
        helper.onEachTick(() -> {
            s.tick();
            int round = boss.round();
            if (s.player.getHealth() < s.player.getMaxHealth() - 0.01f) hurt[round]++;
            s.player.setHealth(s.player.getMaxHealth());
            EnemyState state = boss.getEnemyState();
            if (boss.isFreed() || state == EnemyState.SPAWNING || state == EnemyState.BREAKING || state == EnemyState.YANKED) return;
            posts[round] = Math.max(posts[round], (int) sacks(s).stream().filter(sack -> sack.mode() == MailSackEntity.Mode.HUNG).count());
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
            s.check(boss.getHealth() == health, "hurt with an empty claw");
            if (boss.held() == 0) {
                s.player.teleportTo(middle.x, middle.y, middle.z);
                return;
            }
            if (state == EnemyState.ATTACK && boss.held() == 1 && round == 1 && hurt[1] == 0) return; // out over the side
            boolean warns = boss.warnsOfGrab() || boss.warnsOfMail();
            if (boss.warnsOfSignal()) {
                if (!signalled[0]) signals[0]++;
                stays[0] = new Vec3(boss.freeSide().x, middle.y, middle.z);
            }
            signalled[0] = boss.warnsOfSignal();
            MailSackEntity has = carried(s);
            // Out of the circle with empty hands. With a sack in hand, into it: from round 2 on that is the way.
            if (warns && has != null && round > 1 && boss.warnsOfGrab() && (round == 3 || boss.batted() > 0)) stays[0] = boss.grabsAt();
            else if (warns && !warned[0]) stays[0] = boss.grabsAt().z > middle.z - 1 ? middle.add(0, 0, -5) : middle.add(0, 0, 1);
            warned[0] = warns;
            s.player.teleportTo(stays[0].x, stays[0].y, stays[0].z);
            if (++since[0] < 12) return;
            if (has == null) {
                MailSackEntity next = sacks(s).stream().filter(sack -> sack.canHook(s.player) && sack.mode() != MailSackEntity.Mode.CLAW && sack.mode() != MailSackEntity.Mode.ARC && sack.position().distanceTo(s.player.position()) < 16)
                        .min(Comparator.comparingDouble(sack -> sack.distanceTo(s.player))).orElse(null);
                if (next == null) return;
                since[0] = 0;
                fire(s, next.aimPoint());
            } else if (round == 1 || round == 2 && boss.batted() == 0 && state == EnemyState.RECOVER) {
                since[0] = 0;
                press(s, boss.position().add(0, 2.6, 0));
            }
        });
        helper.runAtTickTime(5990, () -> KillClaude.LOGGER.error("[bosses] mail hook in round {}, {}, opened {}, held {}, fed {}, batted {}, hurt {}, posts {}, signals {}, sacks {}", boss.round(), boss.getEnemyState(), Arrays.toString(opened),
                boss.held(), boss.fed(), boss.batted(), Arrays.toString(hurt), Arrays.toString(posts), signals[0], sacks(s).stream().map(MailSackEntity::mode).toList()));
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isFreed(), "round " + boss.round() + ", " + boss.getEnemyState());
            helper.assertTrue(opened[1] == 1 && opened[2] == 1 && opened[3] == 1 && boss.fed() == 3, "opened " + Arrays.toString(opened) + ", fed " + boss.fed());
            helper.assertTrue(boss.held() == 1 && hurt[1] == 1, "held somebody " + boss.held() + " times and hurt them " + hurt[1] + " times");
            helper.assertTrue(hurt[2] == 0 && hurt[3] == 0, "hurt somebody who kept out of the way: " + Arrays.toString(hurt));
            helper.assertTrue(signals[0] >= 1, "round 2 sent no signal arm");
            helper.assertTrue(boss.batted() >= 1, "a shut claw knocked no sack back");
            helper.assertTrue(posts[1] > 0 && posts[2] > 0 && posts[3] == 0, "posts by round: " + Arrays.toString(posts));
            helper.assertTrue(sacks(s).isEmpty(), "sacks are left behind");
            helper.assertTrue(s.level.getEntitiesOfClass(Passer.class, new AABB(s.base).inflate(40, 20, 40)).isEmpty(), "posts are left behind");
            boss.discard();
            s.player.getServer().getPlayerList().remove(s.player);
        });
    }

    /** Round 3, as the playground starts it: the sack it holds up to throw is hooked out of its claw, and it throws nothing. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 500)
    public static void theThrowIsSnatched(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-1500, 246, -10));
        s.cannotDie();
        MailHookEntity boss = hook(s, 3);
        s.check(boss.round() == 3 && boss.getHealth() < boss.getMaxHealth() * 0.4, "it does not come in in round 3");
        Vec3 stand = Vec3.atBottomCenterOf(s.base.offset(0, 1, 5));
        boolean[] fired = {false};
        helper.onEachTick(() -> {
            s.tick();
            s.player.setHealth(s.player.getMaxHealth());
            s.player.teleportTo(stand.x, stand.y, stand.z);
            MailSackEntity sack = boss.throwing();
            if (sack == null || fired[0] || sack.since() < 8) return;
            fired[0] = true;
            fire(s, sack.aimPoint());
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.snatched() == 1, "nobody snatched it");
            helper.assertTrue(carried(s) != null, "the player does not have it");
            boss.discard();
            helper.assertTrue(sacks(s).stream().allMatch(net.minecraft.world.entity.Entity::isRemoved), "it left sacks behind");
            s.player.getServer().getPlayerList().remove(s.player);
        });
    }
}
