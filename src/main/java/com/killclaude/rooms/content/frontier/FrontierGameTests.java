package com.killclaude.rooms.content.frontier;

import com.killclaude.KillClaude;
import com.killclaude.rooms.content.frontier.built.derby.Course;
import com.killclaude.rooms.content.frontier.built.derby.Hoops;
import com.killclaude.rooms.content.frontier.built.derby.Derby;
import com.killclaude.rooms.content.frontier.built.derby.Ranch;
import com.killclaude.rooms.content.frontier.built.few_shot.FewShot;
import com.killclaude.rooms.content.frontier.built.few_shot.Gallery;
import net.minecraft.server.level.ServerPlayer;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Frontier's land and its games, as far as they can be checked without anybody riding. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class FrontierGameTests {
    private FrontierGameTests() {}

    /** Every heat's line lies on ground a horse can take: nothing in the way but the fences meant to be jumped, and never a step of more than one block. */
    @GameTest(template = "empty", batch = "frontier")
    public static void everyHeatCanBeRidden(GameTestHelper helper) {
        Site site = Levels.get(Frontier.ID).join();
        List<String> wrong = new ArrayList<>();
        for (int heat = 1; heat <= 3; heat++) {
            Course course = Course.heat(heat);
            int last = Integer.MIN_VALUE, fences = 0;
            boolean onFence = false;
            for (double s = 0; s <= course.length(); s += 0.5) {
                double[] at = course.at(s);
                int x = (int) Math.floor(at[0]), z = (int) Math.floor(at[1]), y = Frontier.FLOOR + 4;
                while (y > Frontier.FLOOR - 6 && site.volume.at(x, y, z).getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, net.minecraft.core.BlockPos.ZERO).isEmpty()) y--;
                BlockState top = site.volume.at(x, y, z);
                boolean fence = top.getBlock() instanceof FenceBlock;
                if (fence && !onFence) fences++;
                onFence = fence;
                if (fence) y--;
                if (last != Integer.MIN_VALUE && Math.abs(y - last) > 1 && wrong.size() < 12) wrong.add("heat " + heat + ": a step of " + (y - last) + " at " + x + ", " + z);
                for (int up = fence ? 2 : 1; up <= 3; up++) {
                    if (!site.volume.at(x, y + up, z).getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, net.minecraft.core.BlockPos.ZERO).isEmpty() && wrong.size() < 12) {
                        wrong.add("heat " + heat + ": " + site.volume.at(x, y + up, z).getBlock() + " in the way at " + x + ", " + (y + up) + ", " + z);
                    }
                }
                if (top.is(Blocks.CACTUS) && wrong.size() < 12) wrong.add("heat " + heat + ": a cactus at " + x + ", " + z);
                last = y;
            }
            KillClaude.LOGGER.info("[frontier] heat {}: {} blocks, {} fences on the line, about {} s at a gallop", heat, Math.round(course.length()), fences, Math.round(course.length() / 11.9));
            // Two in the infield each lap. The two across the track go up with the heat (Course.TRACK_FENCES).
            int want = heat == 2 ? 4 : 0;
            if (fences != want) wrong.add("heat " + heat + " has " + fences + " fences on its line, not " + want);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * Every hoop stands across the line where it is. In the last heat one stands in the ranch's gate each time through, and a rider
     * near the gate sees no ring of the other pass: none of the way home while going out, none of the first time round while
     * coming home.
     */
    @GameTest(template = "empty", batch = "frontier")
    public static void hoopsPointTheWayAtTheGate(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (int heat = 1; heat <= 3; heat++) {
            Course course = Course.heat(heat);
            List<Hoops.Hoop> hoops = Hoops.plan(course);
            for (Hoops.Hoop hoop : hoops) {
                double[] before = course.at(hoop.along() - 1.5), after = course.at(hoop.along() + 1.5);
                double len = Math.hypot(after[0] - before[0], after[1] - before[1]);
                double turned = Math.toDegrees(Math.acos(Math.min(1, (hoop.hx() * (after[0] - before[0]) + hoop.hz() * (after[1] - before[1])) / len)));
                // Out in the country a hoop may stand at a corner of the line, as it always has. Round the gate none does.
                if (turned > (hoop.comes() ? 12 : 45)) wrong.add("heat " + heat + ": the hoop " + Math.round(hoop.along()) + " along is turned " + Math.round(turned) + " degrees from the line");
            }
            if (heat < 3) {
                if (course.crossing() != null || hoops.stream().anyMatch(Hoops.Hoop::comes)) wrong.add("heat " + heat + " has hoops that come and go");
                continue;
            }
            double[] gate = course.crossing();
            double out = gate[2], back = gate[3];
            for (double pass : new double[] {out, back}) {
                if (hoops.stream().noneMatch(hoop -> Math.abs(hoop.along() - pass) < 0.01 && Math.hypot(hoop.middle().x - gate[0], hoop.middle().z - gate[1]) < 1 && Math.abs(hoop.hx()) > 0.99)) {
                    wrong.add("no hoop stands across the gate " + Math.round(pass) + " along");
                }
            }
            for (double s = 0; s <= course.length(); s += 0.5) {
                double rider = s;
                double[] at = course.at(s);
                Hoops.Hoop next = hoops.stream().filter(hoop -> hoop.along() > rider).findFirst().orElse(null);
                if (next != null && !next.standsFor(rider) && wrong.size() < 12) wrong.add("the next hoop is down for a rider " + rider + " along");
                boolean goingOut = s > out - 60 && s < out + 25, comingHome = s > back - 25 && s < back + 30;
                if (!goingOut && !comingHome) continue;
                for (Hoops.Hoop hoop : hoops) {
                    boolean stands = hoops.stream().anyMatch(same -> same.ring() == hoop.ring() && same.standsFor(rider));
                    if (!stands || Math.hypot(hoop.middle().x - at[0], hoop.middle().z - at[1]) > 45) continue;
                    boolean ofThisPass = hoops.stream().anyMatch(same -> same.ring() == hoop.ring() && Math.abs(same.along() - rider) < 150);
                    if (!ofThisPass && wrong.size() < 12) {
                        wrong.add("a rider " + rider + " along sees the hoop that is " + Math.round(hoop.along()) + " along, at " + Math.round(hoop.middle().x) + ", " + Math.round(hoop.middle().z));
                    }
                }
            }
            for (Hoops.Hoop hoop : hoops) {
                KillClaude.LOGGER.info("[frontier] heat 3 hoop {} along at {}, {} facing {}, {}{}", Math.round(hoop.along()), Math.round(hoop.middle().x), Math.round(hoop.middle().z),
                        Math.round(hoop.hx() * 100) / 100.0, Math.round(hoop.hz() * 100) / 100.0, hoop.comes() ? " (stands while somebody comes up to it)" : "");
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Somebody who rides the line is counted along it, and somebody who cuts across the infield gains nothing by it. */
    @GameTest(template = "empty", batch = "frontier")
    public static void aShortCutGainsNothing(GameTestHelper helper) {
        Course course = Course.twiceRound();
        double along = 0;
        for (double s = 0; s <= course.length(); s += 0.7) {
            double[] at = course.at(s);
            along = course.follow(along, at[0] + at[3] * 3, at[1] - at[2] * 3);
        }
        helper.assertTrue(along > course.length() - 1, "riding the whole line, three blocks off its middle, only counted " + along + " of " + course.length());
        // From the line straight across the infield to the far straight, and back to the line.
        double cut = 0;
        for (int z = (int) (Ranch.MID_Z + Ranch.BEND); z >= Ranch.MID_Z - Ranch.BEND; z--) cut = course.follow(cut, Ranch.LINE_X, z);
        for (int z = (int) (Ranch.MID_Z - Ranch.BEND); z <= Ranch.MID_Z + Ranch.BEND; z++) cut = course.follow(cut, Ranch.LINE_X, z);
        helper.assertTrue(cut < 8, "crossing the infield and back counted as " + cut + " blocks of the course");
        helper.succeed();
    }

    /** Odds-On's pace is beatable by a gallop with carrots and not by one without, on every heat. */
    @GameTest(template = "empty", batch = "frontier")
    public static void oddsOnIsCloseToAGallop(GameTestHelper helper) {
        for (int heat = 1; heat <= 3; heat++) {
            Course course = Course.heat(heat);
            double along = 0;
            int ticks = 0, burn = 0, rest = 30;
            while (along < course.length()) {
                Course.Stretch kind = course.kind(along);
                if (burn > 0) burn--;
                else if (rest > 0) rest--;
                if (kind == Course.Stretch.ROCKET && burn == 0 && rest == 0) {
                    burn = Derby.BURN;
                    rest = Derby.REST;
                }
                if (kind != Course.Stretch.ROCKET) burn = 0;
                along += (burn > 0 ? Derby.ROCKET : kind == Course.Stretch.SLOW ? Derby.SLOW : Derby.PACE) / 20;
                ticks++;
            }
            double gallop = course.length() / (FrontierHorse.TROT + FrontierHorse.GALLOP) / 43.17 * 20;
            // Six carrots and what grows back: a burst for about a third of the time.
            double carrots = course.length() / ((FrontierHorse.TROT + FrontierHorse.GALLOP + FrontierHorse.BURST / 3) * 43.17) * 20;
            KillClaude.LOGGER.info("[frontier] heat {}: Odds-On {} s, a plain gallop {} s, with carrots {} s", heat, ticks / 20.0, Math.round(gallop) / 20.0, Math.round(carrots) / 20.0);
            helper.assertTrue(ticks < gallop, "heat " + heat + ": a gallop without carrots beats him");
            helper.assertTrue(ticks > carrots, "heat " + heat + ": carrots are not enough to beat him");
        }
        helper.succeed();
    }

    /**
     * Few-Shot's three marks can be reached by somebody who hits what they aim at: thirty shots at whatever is worth most,
     * one every eight ticks. And hitting one of the townsfolk costs a hundred.
     */
    @GameTest(template = "empty", batch = "frontier")
    public static void everyMarkCanBeShot(GameTestHelper helper) {
        net.minecraft.server.level.ServerPlayer player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(helper.getLevel());
        List<String> wrong = new ArrayList<>();
        for (int round = 1; round <= 3; round++) {
            FewShot.forget();
            FewShot.start(helper.getLevel(), round, List.of(player), false);
            for (int tick = 0; tick < 20 * 120 && FewShot.phase() != FewShot.Phase.OVER; tick++) {
                FewShot.tick(helper.getLevel(), List.of(player));
                net.minecraft.world.phys.Vec3 from = FrontierWalk.world(Gallery.COUNTER - 1.5, Frontier.FLOOR + 2.6, 88.5);
                net.minecraft.world.phys.Vec3 to = FewShot.best(from);
                if (to == null || tick % 8 != 0 || FewShot.phase() != FewShot.Phase.ROUND) continue;
                FewShot.shot(helper.getLevel(), player, from, to.subtract(from).normalize());
            }
            KillClaude.LOGGER.info("[frontier] round {}: a sure shot makes {} against a mark of {}, with {} shots left", round, FewShot.score(player), FewShot.mark(), FewShot.shotsLeft(player));
            if (FewShot.phase() != FewShot.Phase.OVER) wrong.add("round " + round + " never ended");
            else if (!FewShot.lastPassed()) wrong.add("round " + round + ": a sure shot made " + FewShot.score(player) + " of " + FewShot.mark());
        }
        FewShot.forget();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.assertTrue(FewShot.times(2) == 1 && FewShot.times(3) == 2 && FewShot.times(6) == 3 && FewShot.times(10) == 4, "the streak's steps");
        helper.succeed();
    }

    /**
     * Two shoot at once (james: "track scores between players in coop to so they can compete"): each has a score of their own,
     * the board lists both with the better first, and each screen names the other.
     */
    @GameTest(template = "empty", batch = "frontier")
    public static void twoShootersHaveAScoreEach(GameTestHelper helper) {
        net.minecraft.server.level.ServerPlayer ann = net.neoforged.neoforge.common.util.FakePlayerFactory.get(helper.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("ann".getBytes()), "Ann"));
        net.minecraft.server.level.ServerPlayer bob = net.neoforged.neoforge.common.util.FakePlayerFactory.get(helper.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("bob".getBytes()), "Bob"));
        List<net.minecraft.server.level.ServerPlayer> both = List.of(ann, bob);
        FewShot.forget();
        FewShot.start(helper.getLevel(), 1, both, false);
        net.minecraft.world.phys.Vec3 from = FrontierWalk.world(Gallery.COUNTER - 1.5, Frontier.FLOOR + 2.6, 88.5);
        for (int tick = 0; tick < 20 * 30; tick++) {
            FewShot.tick(helper.getLevel(), both);
            net.minecraft.world.phys.Vec3 to = FewShot.best(from);
            if (to == null || tick % 8 != 0 || FewShot.phase() != FewShot.Phase.ROUND) continue;
            // Ann shoots every time, Bob every third time, at whatever is best once she has shot.
            FewShot.shot(helper.getLevel(), ann, from, to.subtract(from).normalize());
            net.minecraft.world.phys.Vec3 next = FewShot.best(from);
            if (tick % 24 == 0 && next != null) FewShot.shot(helper.getLevel(), bob, from, next.subtract(from).normalize());
        }
        int a = FewShot.score(ann), b = FewShot.score(bob);
        List<String> board = FewShot.boardLines();
        KillClaude.LOGGER.info("[frontier] two shooters: Ann {}, Bob {}; board {}; Bob's screen \"{}\"", a, b, board, FewShot.hudOf(bob));
        helper.assertTrue(a > b && b > 0, "Ann shot three times as often and has " + a + " against Bob's " + b);
        helper.assertTrue(board.size() >= 3 && board.get(1).startsWith("Ann") && board.get(2).startsWith("Bob"), "the board does not list both, the better first: " + board);
        helper.assertTrue(FewShot.hudOf(bob).contains("Ann " + a) && FewShot.hudOf(ann).contains("Bob " + b), "a screen does not show the other's score: " + FewShot.hudOf(bob) + " / " + FewShot.hudOf(ann));
        FewShot.forget();
        helper.succeed();
    }

    /**
     * Few-Shot's three sets: each writes the whole stage, so that nothing of one is left in the next, and in none of them does
     * anything built stand between somebody at the counter and a place where a target comes up.
     */
    @GameTest(template = "empty", batch = "frontier", timeoutTicks = 1200)
    public static void everySetShowsItsTargets(GameTestHelper helper) {
        com.killclaude.rooms.level.Site site = com.killclaude.rooms.level.Levels.get(Frontier.ID).join();
        List<String> wrong = new java.util.ArrayList<>();
        java.util.Set<net.minecraft.core.BlockPos> first = null;
        for (int round = 1; round <= 3; round++) {
            var stage = site.stages.get("few_shot_set_" + round).blocks();
            if (first == null) first = stage.keySet();
            else if (!first.equals(stage.keySet())) wrong.add("set " + round + " does not write the same places as set 1");
            int hidden = 0;
            String where = "";
            for (net.minecraft.world.phys.Vec3 to : FewShot.sightsForTest(round)) {
                for (int place = 0; place < 4; place++) {
                    net.minecraft.world.phys.Vec3 eye = new net.minecraft.world.phys.Vec3(Gallery.COUNTER - 1.5, Frontier.FLOOR + 2.62, FewShot.STANDS[place]);
                    net.minecraft.core.BlockPos last = null;
                    for (double t = 0; t < 1; t += 0.002) {
                        net.minecraft.core.BlockPos at = net.minecraft.core.BlockPos.containing(eye.lerp(to, t));
                        if (at.equals(last)) continue;
                        last = at;
                        var state = stage.containsKey(at) ? stage.get(at) : site.authored(at);
                        if (state == null || state.isAir()) continue;
                        var shape = state.getShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, at);
                        if (shape.isEmpty() || shape.clip(eye, to, at) == null) continue;
                        hidden++;
                        where = String.format("%.1f %.1f %.1f from place %d behind %s at %s", to.x, to.y, to.z, place, state.getBlock().getDescriptionId(), at.toShortString());
                        break;
                    }
                }
            }
            int lines = FewShot.sightsForTest(round).size() * 4;
            KillClaude.LOGGER.info("[frontier] set {}: {} of {} sight lines are blocked {}", round, hidden, lines, where);
            // A post or a rope may cross a line or two; a shooter a step along sees past it.
            if (hidden > lines / 20) wrong.add("set " + round + ": " + hidden + " of " + lines + " sight lines blocked, such as " + where);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** What each round's own targets do: a can is worth three in the air, the dynamite takes whoever rides, the camp has its lanterns. */
    @GameTest(template = "empty", batch = "frontier", timeoutTicks = 1200)
    public static void eachRoundHasItsOwnTargets(GameTestHelper helper) {
        ServerPlayer player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(helper.getLevel());
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        try {
            FewShot.forget();
            FewShot.start(level, 1, List.of(player), false);
            until(level, player, () -> FewShot.whereForTest("CAN") != null);
            helper.assertTrue(FewShot.countForTest("SHELF") == 17, "bottles on the shelves: " + FewShot.countForTest("SHELF"));
            int before = FewShot.score(player);
            hit(level, player, "CAN");
            helper.assertTrue(FewShot.score(player) - before == 10, "a can on the bar made " + (FewShot.score(player) - before));
            before = FewShot.score(player);
            hit(level, player, "CAN");
            helper.assertTrue(FewShot.score(player) - before == 30, "a can in the air made " + (FewShot.score(player) - before));
            until(level, player, () -> FewShot.whereForTest("GOLD") != null);

            FewShot.start(level, 2, List.of(player), false);
            until(level, player, () -> FewShot.whereForTest("DYNAMITE") != null && FewShot.ridersForTest() > 0);
            int riders = FewShot.ridersForTest();
            before = FewShot.score(player);
            hit(level, player, "DYNAMITE");
            helper.assertTrue(FewShot.score(player) - before == riders && FewShot.ridersForTest() == 0, "the dynamite made " + (FewShot.score(player) - before) + " of " + riders);

            FewShot.start(level, 3, List.of(player), false);
            until(level, player, () -> FewShot.phase() == FewShot.Phase.ROUND && FewShot.countForTest("LANTERN") > 0);
            helper.assertTrue(FewShot.countForTest("LANTERN") == 6, "lanterns: " + FewShot.countForTest("LANTERN"));
        } finally {
            FewShot.forget();
        }
        helper.succeed();
    }

    private static void until(net.minecraft.server.level.ServerLevel level, ServerPlayer player, java.util.function.BooleanSupplier done) {
        for (int tick = 0; tick < 20 * 60 && !done.getAsBoolean(); tick++) FewShot.tick(level, List.of(player));
        if (!done.getAsBoolean()) throw new IllegalStateException("never came");
    }

    /** From just in front of it, so that nothing else is in the way. */
    private static void hit(net.minecraft.server.level.ServerLevel level, ServerPlayer player, String kind) {
        FewShot.shot(level, player, FewShot.whereForTest(kind).add(-0.6, 0, 0), new net.minecraft.world.phys.Vec3(1, 0, 0));
    }

    /** A record only gets better: a heat's time only shorter, a round's score only higher, and a file's nonsense is dropped. */
    @GameTest(template = "empty", batch = "frontier")
    public static void aRecordOnlyGetsBetter(GameTestHelper helper) {
        String heat = GameRecords.heat(2), round = GameRecords.round(3);
        GameRecords records = GameRecords.NONE.with(heat, 1100).with(heat, 1200).with(heat, 1000).with(round, 4000).with(round, 3000).with(round, 5000);
        helper.assertTrue(records.best().get(heat) == 1000 && records.best().get(round) == 5000, "kept " + records);
        helper.assertTrue(records.with(heat, 1000) == records, "the same time made a new record");
        GameRecords read = new GameRecords(java.util.Map.of("Not An Id!", 5, heat, -7));
        helper.assertTrue(read.best().size() == 1 && read.best().get(heat) == 0, "read from a file: " + read);
        helper.succeed();
    }

    /** With every slot full the Pea Shooter still takes nothing away: what was in the hand is back in its slot afterwards, twice over. */
    @GameTest(template = "empty", batch = "frontier")
    public static void theLentGunCostsNoWeapon(GameTestHelper helper) {
        net.minecraft.server.level.ServerPlayer cal = net.neoforged.neoforge.common.util.FakePlayerFactory.get(helper.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("cal".getBytes()), "Cal"));
        var bag = cal.getInventory();
        bag.clearContent();
        for (int slot = 0; slot < 36; slot++) bag.setItem(slot, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK, 64));
        bag.selected = 4;
        bag.setItem(4, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD));
        for (int time = 1; time <= 2; time++) {
            FewShot.lend(cal);
            helper.assertTrue(cal.getMainHandItem().is(FrontierModule.PEA_SHOOTER.get()), "time " + time + ": the gun is not in the hand but " + cal.getMainHandItem());
            helper.assertTrue(bag.countItem(net.minecraft.world.item.Items.DIAMOND_SWORD) == 0, "time " + time + ": the sword is still in the bag while the gun is lent");
            // A round that is started again before the last was handed back, as a restart does.
            if (time == 2) FewShot.lend(cal);
            FewShot.handBack(cal);
            helper.assertTrue(bag.getItem(4).is(net.minecraft.world.item.Items.DIAMOND_SWORD), "time " + time + ": slot 4 holds " + bag.getItem(4) + ", not the sword");
            helper.assertTrue(bag.countItem(FrontierModule.PEA_SHOOTER.get()) == 0 && bag.countItem(net.minecraft.world.item.Items.STICK) == 35 * 64, "time " + time + ": the bag changed: " + bag.countItem(net.minecraft.world.item.Items.STICK) + " sticks");
        }
        FewShot.handBack(cal);
        helper.assertTrue(bag.countItem(net.minecraft.world.item.Items.DIAMOND_SWORD) == 1, "handing back twice made " + bag.countItem(net.minecraft.world.item.Items.DIAMOND_SWORD) + " swords");
        // Somebody who left the run mid round: what was put by there stays there.
        FewShot.lend(cal);
        bag.clearContent();
        FewShot.leftBehind(cal);
        FewShot.handBack(cal);
        helper.assertTrue(bag.isEmpty(), "something from the run came out with them");
        helper.succeed();
    }
}
