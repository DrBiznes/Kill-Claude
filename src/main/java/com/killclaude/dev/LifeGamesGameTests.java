package com.killclaude.dev;

import static com.killclaude.dev.LifeGameTests.check;
import static com.killclaude.dev.LifeGameTests.until;

import com.killclaude.KillClaude;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.toys.Toys;
import com.killclaude.ranch.life.HomePet;
import com.killclaude.ranch.life.Meadow;
import com.killclaude.ranch.life.Swing;
import com.killclaude.ranch.life.Toy;
import com.killclaude.rooms.content.hub.HubRanch;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What the pets play with people, each to its end, and what its loose bodies cost (docs/RANCH.md §9). */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class LifeGamesGameTests {
    private LifeGamesGameTests() {}

    private static final String BODIES = "ranch_life";

    private static List<Toy> toys(Meadow meadow, Toy.Kind kind) {
        return meadow.level.getEntitiesOfClass(Toy.class, AABB.ofSize(meadow.world(HubRanch.MIDDLE), 120, 80, 120), toy -> toy.kind() == kind && !toy.isRemoved());
    }

    private static void click(Meadow meadow, ServerPlayer player, Toy.Kind kind) {
        player.interactOn(toys(meadow, kind).getFirst(), InteractionHand.MAIN_HAND);
    }

    private static boolean on(Meadow meadow, String idea) {
        return meadow.going().stream().anyMatch(one -> one.id().equals(idea));
    }

    /** Stands there and looks that way. */
    private static void stand(Meadow meadow, ServerPlayer player, Vec3 at, float yaw, float pitch) {
        Vec3 to = meadow.world(at);
        player.teleportTo(meadow.level, to.x, to.y, to.z, Set.of(), yaw, pitch);
        player.setDeltaMovement(Vec3.ZERO);
    }

    private static void over(GameTestHelper helper, Meadow meadow, ServerPlayer... players) {
        meadow.close();
        check(helper, LifeGameTests.left(meadow.level) == 0, LifeGameTests.left(meadow.level) + " are left after the ranch closed");
        check(helper, PhysicsRegistry.bodies(meadow.level, BODIES).isEmpty(), "bodies are left after the ranch closed");
        for (ServerPlayer player : players) TestKit.leave(player);
    }

    // ---- The ball ------------------------------------------------------------------------------------------

    /** Kicked it rolls a good way and lies still in the end, and the hardest throw doesn't get it over the fence. */
    @GameTest(template = "empty", timeoutTicks = 1500, batch = "ranch_games_ball")
    public static void gamesBallRolls(GameTestHelper helper) {
        ServerLevel level = LifeGameTests.ranch(helper);
        ServerPlayer a = LifeGameTests.player(level, 0);
        Meadow meadow = LifeGameTests.meadow(level, 0);
        List<ServerPlayer> here = List.of(a);
        stand(meadow, a, HubRanch.MIDDLE.add(6, 0, 6), -90, -10);
        until(helper, meadow, here, 60, () -> meadow.ticks() > 40 && meadow.ball.body() != null, "there is no ball", () -> {
            Vec3 from = meadow.ball.at();
            // Somebody walks into it.
            stand(meadow, a, meadow.local(from).add(0.5, -0.36, 0), 0, 0);
            meadow.tick(here);
            stand(meadow, a, HubRanch.MIDDLE.add(6, 0, 6), -90, -10);
            Vec3[] last = {from};
            int[] still = {0};
            until(helper, meadow, here, 400, () -> {
                still[0] = meadow.ball.at().distanceTo(last[0]) < 0.004 ? still[0] + 1 : 0;
                last[0] = meadow.ball.at();
                return still[0] > 20;
            }, "it never lies still", () -> {
                double far = meadow.ball.at().distanceTo(from);
                KillClaude.LOGGER.info("[ranch] a kick brings the ball {} blocks", far);
                check(helper, far > 3 && far < 16, "a kick brought it " + far + " blocks");
                throwAtFence(helper, meadow, a, 0);
            });
        });
    }

    private static void throwAtFence(GameTestHelper helper, Meadow meadow, ServerPlayer a, int n) {
        if (n == 4) {
            over(helper, meadow, a);
            helper.succeed();
            return;
        }
        stand(meadow, a, HubRanch.MIDDLE.add(6, 0, 6), n * 90 - 60, n * -15);
        click(meadow, a, Toy.Kind.BALL);
        check(helper, meadow.ball.holder() == a && meadow.ball.body() == null, "it wasn't picked up");
        meadow.tick(List.of(a));
        click(meadow, a, Toy.Kind.BALL);
        double[] most = {0};
        int until = meadow.ticks() + 80;
        until(helper, meadow, List.of(a), 100, () -> {
            most[0] = Math.max(most[0], meadow.ball.at().subtract(meadow.world(HubRanch.MIDDLE)).horizontalDistance());
            return meadow.ticks() > until;
        }, "", () -> {
            check(helper, most[0] < HubRanch.RUN + 1 && meadow.ball.at().subtract(meadow.world(HubRanch.MIDDLE)).horizontalDistance() < HubRanch.RUN, "it went " + most[0] + " far");
            check(helper, Math.abs(meadow.local(meadow.ball.at()).y - HubRanch.MIDDLE.y) < 1.5, "it lies at " + meadow.local(meadow.ball.at()));
            throwAtFence(helper, meadow, a, n + 1);
        });
    }

    // ---- Fetch ------------------------------------------------------------------------------------------------

    /** Somebody without a pet throws three times and gets it back three times. Whoever logs out with it leaves it there. */
    @GameTest(template = "empty", timeoutTicks = 6000, batch = "ranch_games_fetch")
    public static void gamesFetch(GameTestHelper helper) {
        ServerLevel level = LifeGameTests.ranch(helper);
        ServerPlayer a = LifeGameTests.player(level, 5), b = LifeGameTests.player(level, 0);
        Meadow meadow = LifeGameTests.meadow(level, 0);
        stand(meadow, a, HubRanch.MIDDLE.add(-14, 0, 8), 0, 0);
        stand(meadow, b, HubRanch.MIDDLE.add(-3, 0, 3), -90, -12);
        List<ServerPlayer> both = List.of(a, b);
        until(helper, meadow, both, 60, () -> meadow.ticks() > 30, "", () -> {
            meadow.stopAll();
            click(meadow, b, Toy.Kind.BALL);
            until(helper, meadow, both, 200, () -> on(meadow, "fetch"), "nobody came to play", () -> fetch(helper, meadow, a, b, 0));
        });
    }

    private static void fetch(GameTestHelper helper, Meadow meadow, ServerPlayer a, ServerPlayer b, int n) {
        List<ServerPlayer> both = List.of(a, b);
        if (n > 0) click(meadow, b, Toy.Kind.BALL);
        check(helper, meadow.ball.holder() == b, "it isn't in their hands before throw " + n);
        stand(meadow, b, HubRanch.MIDDLE.add(-3, 0, 3), n * 70 - 130, -12);
        int until = meadow.ticks() + 20;
        until(helper, meadow, both, 40, () -> meadow.ticks() > until, "", () -> {
            click(meadow, b, Toy.Kind.BALL);
            check(helper, meadow.ball.holder() == null, "throw " + n + " didn't leave their hands");
            double[] far = {0};
            until(helper, meadow, both, 900, () -> {
                far[0] = Math.max(far[0], meadow.ball.at().distanceTo(b.position()));
                return meadow.ball.holder() instanceof HomePet;
            }, "nobody got it after throw " + n, () -> until(helper, meadow, both, 600, () -> meadow.ball.holder() == null, "it was never laid down", () -> {
                double off = meadow.ball.at().subtract(b.position()).horizontalDistance();
                check(helper, far[0] > 4 && off < 2.6, "throw " + n + " went " + far[0] + " and it came back to " + off);
                if (n < 2) {
                    fetch(helper, meadow, a, b, n + 1);
                    return;
                }
                until(helper, meadow, both, 200, () -> !on(meadow, "fetch"), "they never have enough", () -> {
                    click(meadow, b, Toy.Kind.BALL);
                    check(helper, meadow.ball.holder() == b, "it can't be picked up after the game");
                    meadow.tick(both);
                    TestKit.leave(b);
                    int later = meadow.ticks() + 3;
                    until(helper, meadow, List.of(a), 5, () -> meadow.ticks() > later, "", () -> {
                        check(helper, meadow.ball.holder() == null && meadow.ball.body() != null, "somebody who left still has the ball");
                        over(helper, meadow, a);
                        helper.succeed();
                    });
                });
            }));
        });
    }

    // ---- Toss --------------------------------------------------------------------------------------------------

    /** Two pats by its owner pick one up, a click tosses it, and it comes down on the meadow however hard they aim at the fence. */
    @GameTest(template = "empty", timeoutTicks = 6000, batch = "ranch_games_toss")
    public static void gamesToss(GameTestHelper helper) {
        ServerLevel level = LifeGameTests.ranch(helper);
        ServerPlayer a = LifeGameTests.player(level, 6), b = LifeGameTests.player(level, 0);
        Meadow meadow = LifeGameTests.meadow(level, 0);
        List<ServerPlayer> both = List.of(a, b);
        stand(meadow, b, HubRanch.MIDDLE.add(-8, 0, 8), 0, 0);
        stand(meadow, a, HubRanch.MIDDLE.add(6, 0, 3), 0, 0);
        until(helper, meadow, both, 60, () -> meadow.ticks() > 30, "", () -> {
            meadow.stopAll();
            HomePet pet = LifeGameTests.of(meadow, a).stream().filter(one -> one.seen() != HomePet.Seen.NAP && !one.wrapped()).findFirst().orElseThrow();
            b.setShiftKeyDown(true);
            a.setShiftKeyDown(true);
            for (int i = 0; i < 3; i++) b.interactOn(pet, InteractionHand.MAIN_HAND);
            check(helper, !pet.isPassenger(), "somebody else picked it up");
            a.interactOn(pet, InteractionHand.MAIN_HAND);
            check(helper, !pet.isPassenger(), "one pat picked it up");
            a.interactOn(pet, InteractionHand.MAIN_HAND);
            check(helper, pet.isPassenger() && toys(meadow, Toy.Kind.HAND).size() == 1, "two pats didn't pick it up");
            a.setShiftKeyDown(false);
            toss(helper, meadow, a, b, pet, 0);
        });
    }

    private static void toss(GameTestHelper helper, Meadow meadow, ServerPlayer a, ServerPlayer b, HomePet pet, int n) {
        List<ServerPlayer> both = List.of(a, b);
        stand(meadow, a, HubRanch.MIDDLE.add(6, 0, 3), new float[] {90, -90, -30}[n], new float[] {-10, -50, 60}[n]);
        int until = meadow.ticks() + 10;
        until(helper, meadow, both, 20, () -> meadow.ticks() > until, "", () -> {
            Vec3 head = a.position().add(0, a.getBbHeight(), 0);
            check(helper, pet.position().distanceTo(head) < 0.9, "it rides at " + pet.position().subtract(head));
            click(meadow, a, Toy.Kind.HAND);
            check(helper, !pet.isPassenger() && pet.leaping(), "it wasn't tossed");
            double[] high = {0};
            until(helper, meadow, both, 200, () -> {
                high[0] = Math.max(high[0], pet.getY() - a.getY());
                return !pet.leaping();
            }, "it never came down", () -> {
                check(helper, high[0] > 3 && meadow.free(pet.position()) && Math.abs(meadow.local(pet.position()).y - HubRanch.MIDDLE.y) < 0.6, "up to " + high[0] + ", down at " + meadow.local(pet.position()));
                until(helper, meadow, both, 400, () -> pet.from(a.position()) < 2.3 && pet.loop().equals("cheer"), "it never came back for more", () -> {
                    a.setShiftKeyDown(true);
                    a.interactOn(pet, InteractionHand.MAIN_HAND);
                    a.interactOn(pet, InteractionHand.MAIN_HAND);
                    a.setShiftKeyDown(false);
                    check(helper, pet.isPassenger(), "it wasn't picked up again");
                    if (n < 2) {
                        toss(helper, meadow, a, b, pet, n + 1);
                        return;
                    }
                    // Carried off the ranch.
                    stand(meadow, a, HubRanch.MIDDLE.add(HubRanch.RUN + 12, 0, 0), 0, 0);
                    int later = meadow.ticks() + 3;
                    until(helper, meadow, both, 5, () -> meadow.ticks() > later, "", () -> {
                        check(helper, !pet.isPassenger() && meadow.free(pet.position()) && toys(meadow, Toy.Kind.HAND).isEmpty(), "it was carried off to " + meadow.local(pet.position()));
                        over(helper, meadow, a, b);
                        helper.succeed();
                    });
                });
            });
        });
    }

    // ---- The seesaw ----------------------------------------------------------------------------------------------

    /** Whoever stands on one end long enough gets three on the other, and goes up 5 to 9 blocks. */
    @GameTest(template = "empty", timeoutTicks = 3000, batch = "ranch_games_fling")
    public static void gamesFling(GameTestHelper helper) {
        ServerLevel level = LifeGameTests.ranch(helper);
        ServerPlayer a = LifeGameTests.player(level, 8);
        Meadow meadow = LifeGameTests.meadow(level, 0);
        List<ServerPlayer> here = List.of(a);
        stand(meadow, a, HubRanch.SEESAW.add(-2, 0.3, 0), 0, 0);
        double[] up = {0};
        until(helper, meadow, here, 1500, () -> {
            up[0] = a.getDeltaMovement().y;
            if (up[0] > 0.5) return true;
            // Nobody moves one of these: it stays where it is put.
            stand(meadow, a, HubRanch.SEESAW.add(-2, 0.3, 0), 0, 0);
            return false;
        }, "nobody flung them", () -> {
            double y = 0, now = up[0];
            while (now > 0) {
                y += now;
                now = (now - 0.08) * 0.98;
            }
            KillClaude.LOGGER.info("[ranch] three on the seesaw fling a player {} blocks up", y);
            check(helper, y > 5 && y < 9, "they go up " + y);
            over(helper, meadow, a);
            helper.succeed();
        });
    }

    // ---- The swing ------------------------------------------------------------------------------------------------

    /** One sits on it, is pushed until it swings well, and they change places. Not a block of the land is changed by it. */
    @GameTest(template = "empty", timeoutTicks = 4000, batch = "ranch_games_swing")
    public static void gamesSwing(GameTestHelper helper) {
        ServerLevel level = LifeGameTests.ranch(helper);
        ServerPlayer a = LifeGameTests.player(level, 6);
        List<BlockPos> around = new ArrayList<>();
        BlockPos middle = BlockPos.containing(LifeGameTests.land().world(Swing.SPOT));
        BlockPos.betweenClosed(middle.offset(-3, -1, -3), middle.offset(3, 5, 3)).forEach(pos -> around.add(pos.immutable()));
        var before = around.stream().map(level::getBlockState).toList();
        Meadow meadow = LifeGameTests.meadow(level, 0);
        List<ServerPlayer> here = List.of(a);
        until(helper, meadow, here, 60, () -> meadow.ticks() > 30, "", () -> {
            check(helper, meadow.swing.body() != null, "there is no swing");
            check(helper, around.stream().map(level::getBlockState).toList().equals(before), "the swing has changed the land");
            meadow.stopAll();
            check(helper, meadow.force("swing"), "it doesn't begin");
            double[] wide = {0, 0};
            Set<UUID> rode = new java.util.HashSet<>();
            until(helper, meadow, here, 1800, () -> {
                for (Toy seat : toys(meadow, Toy.Kind.SEAT)) {
                    Vec3 at = seat.position().subtract(meadow.world(Swing.SPOT));
                    wide[0] = Math.min(wide[0], at.z);
                    wide[1] = Math.max(wide[1], at.z);
                    if (!seat.getPassengers().isEmpty()) rode.add(seat.getPassengers().getFirst().getUUID());
                }
                return !on(meadow, "swing");
            }, "it never ends", () -> {
                KillClaude.LOGGER.info("[ranch] the swing goes from {} to {}, {} had a turn", wide[0], wide[1], rode.size());
                check(helper, rode.size() == 2 && wide[0] < -0.7 && wide[1] > 0.7, rode.size() + " rode from " + wide[0] + " to " + wide[1]);
                over(helper, meadow, a);
                check(helper, around.stream().map(level::getBlockState).toList().equals(before), "the land has changed");
                helper.succeed();
            });
        });
    }

    // ---- The tower ------------------------------------------------------------------------------------------------

    /** Four crates stand on each other and then lie about, three times over, and then they are gone. A thrown ball does it too. */
    @GameTest(template = "empty", timeoutTicks = 12000, batch = "ranch_games_tower")
    public static void gamesTower(GameTestHelper helper) {
        ServerLevel level = LifeGameTests.ranch(helper);
        ServerPlayer a = LifeGameTests.player(level, 8);
        Meadow meadow = LifeGameTests.meadow(level, 0);
        stand(meadow, a, HubRanch.MIDDLE.add(-10, 0, 8), 0, 0);
        until(helper, meadow, List.of(a), 60, () -> meadow.ticks() > 30, "", () -> tower(helper, meadow, a, 0));
    }

    private static List<Double> heights(Meadow meadow) {
        return PhysicsRegistry.bodies(meadow.level, BODIES + "/crates").stream().map(id -> SableBridge.position(meadow.level, id)).map(at -> at == null ? 0 : meadow.local(at).y - HubRanch.MIDDLE.y).sorted().toList();
    }

    private static void tower(GameTestHelper helper, Meadow meadow, ServerPlayer a, int n) {
        List<ServerPlayer> here = List.of(a);
        meadow.stopAll();
        check(helper, meadow.force("crate_tower"), "it doesn't begin");
        int[] all = {0};
        int from = meadow.ticks();
        until(helper, meadow, here, 1500, () -> {
            all[0] = Math.max(all[0], PhysicsRegistry.bodies(meadow.level, BODIES).size());
            List<Double> high = heights(meadow);
            // Nobody carries one that high.
            return high.size() == 4 && high.get(3) > 3.4 && high.get(2) > 2.4 && high.get(1) > 1.4;
        }, "the tower never stood: " + n, () -> {
            int stood = meadow.ticks();
            // The third time a person throws the ball at it.
            if (n == 2) until(helper, meadow, here, 300, () -> meadow.pets().stream().anyMatch(pet -> pet.getY() > a.getY() + 3.8 && !pet.leaping()), "nobody climbed it", () -> {
                stand(meadow, a, HubRanch.MIDDLE.add(3, 0, 1), -90, 2);
                click(meadow, a, Toy.Kind.BALL);
                meadow.tick(here);
                click(meadow, a, Toy.Kind.BALL);
                until(helper, meadow, here, 40, () -> heights(meadow).stream().noneMatch(y -> y > 3.2), "the ball didn't bring it down: " + heights(meadow), () -> fallen(helper, meadow, a, n, all[0], from, stood));
            });
            else until(helper, meadow, here, 800, () -> heights(meadow).stream().noneMatch(y -> y > 3.2), "it never came down", () -> fallen(helper, meadow, a, n, all[0], from, stood));
        });
    }

    private static void fallen(GameTestHelper helper, Meadow meadow, ServerPlayer a, int n, int bodies, int from, int stood) {
        KillClaude.LOGGER.info("[ranch] the tower stood after {} ticks and fell after {}, with {} bodies", stood - from, meadow.ticks() - from, bodies);
        check(helper, bodies <= 8, bodies + " bodies at once");
        until(helper, meadow, List.of(a), 300, () -> !on(meadow, "crate_tower"), "it never ends", () -> {
            check(helper, PhysicsRegistry.bodies(meadow.level, BODIES + "/crates").isEmpty(), "crates are left");
            if (n < 2) tower(helper, meadow, a, n + 1);
            else {
                over(helper, meadow, a);
                helper.succeed();
            }
        });
    }

    // ---- What is left, and what it costs ---------------------------------------------------------------------------

    /** What a crash left in the world goes when somebody comes. Then: a tick of the server with none, with two and with six bodies. */
    @GameTest(template = "empty", timeoutTicks = 3000, batch = "ranch_games_cost")
    public static void gamesBodiesCost(GameTestHelper helper) {
        ServerLevel level = LifeGameTests.ranch(helper);
        ServerPlayer a = LifeGameTests.player(level, 0);
        // Nobody has written down whose it is, as after a crash.
        BlockPos at = BlockPos.containing(LifeGameTests.land().world(HubRanch.MIDDLE.add(0, 4, 0)));
        level.setBlock(at, Blocks.OAK_PLANKS.defaultBlockState(), 3);
        UUID stray = SableBridge.assemble(level, at, at, at, Toys.name("ranch_life/crates"));
        Meadow meadow = LifeGameTests.meadow(level, 0);
        meadow.tick(List.of(a));
        check(helper, !SableBridge.exists(level, stray), "what a crash left is still there");
        meadow.close();
        // Without the meadow's own work, bodies alone.
        List<UUID> made = new ArrayList<>();
        List<Double> cost = new ArrayList<>();
        cost(helper, 130, cost, () -> {
            Meadow two = LifeGameTests.meadow(level, 0);
            two.tick(List.of(a));
            cost(helper, 130, cost, () -> {
                for (int i = 0; i < 4; i++) made.add(Toys.crate(level, BlockPos.containing(LifeGameTests.land().world(HubRanch.MIDDLE.add(4 + i % 2 * 2, 2, i))), "games_cost"));
                cost(helper, 130, cost, () -> {
                    KillClaude.LOGGER.info("[ranch] a tick of the server: {} ms without bodies, {} with ball and swing, {} with four crates too", cost.get(0), cost.get(1), cost.get(2));
                    SableBridge.remove(level, made);
                    over(helper, two, a);
                    helper.succeed();
                });
            });
        });
    }

    /** Lets that many ticks go by and adds what one of the last hundred took in the middle, in milliseconds. */
    private static void cost(GameTestHelper helper, int ticks, List<Double> to, Runnable then) {
        helper.runAfterDelay(ticks, () -> {
            long[] all = helper.getLevel().getServer().getTickTimesNanos().clone();
            java.util.Arrays.sort(all);
            to.add(all[all.length / 2] / 1.0e6);
            then.run();
        });
    }
}
