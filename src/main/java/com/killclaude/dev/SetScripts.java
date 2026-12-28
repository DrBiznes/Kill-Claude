package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;
import static com.killclaude.dev.RunScripts.until;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.belt.BeltBlock;
import com.killclaude.combat.belt.BeltSwitchEntity;
import com.killclaude.combat.belt.Belts;
import com.killclaude.combat.keg.KegEntity;
import com.killclaude.combat.keg.KegTuning;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.enemy.boss.BitBucketEntity;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.enemy.boss.CatherineWheelEntity;
import com.killclaude.enemy.boss.CoreDumperEntity;
import com.killclaude.playground.BoardLayout.Board;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.rooms.content.sets.firework.FireworkShed;
import com.killclaude.rooms.content.sets.sand.SandWorks;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sets.Layout;
import com.killclaude.rooms.sets.Layouts;
import com.killclaude.rooms.sets.RoomSet;
import com.killclaude.run.RunManager;
import com.killclaude.world.Playground;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** A robot plays layouts of a set one after the other, from the board and from the signs in them, for {@link PlaygroundSelfTest}. */
final class SetScripts {
    private SetScripts() {}

    /** How many layouts, from {@code KC_LAYOUTS}. */
    private static final int COUNT = Integer.parseInt(System.getenv().getOrDefault("KC_LAYOUTS", "3"));
    /** The set being played. */
    private static RoomSet set;

    static void shed(Map<String, PlacedButton> buttons) {
        play(buttons, FireworkShed.SET, "room_sets", "round_yard");
    }

    static void sand(Map<String, PlacedButton> buttons) {
        play(buttons, SandWorks.SET, "sand_works", "unloading_bay");
    }

    private static void play(Map<String, PlacedButton> buttons, RoomSet which, String station, String lastBoss) {
        set = which;
        Board board = PlaygroundBuilder.layout().boards().stream().filter(b -> b.station().id().equals(station)).findFirst().orElseThrow();
        Vec3 at = Vec3.atCenterOf(board.first()).add(Vec3.atLowerCornerOf(board.along().getNormal()).scale(board.columns())).add(Vec3.atLowerCornerOf(board.facing().getNormal()).scale(5));
        view(60, at.x, Playground.STAND_Y, at.z, board.facing().getOpposite().toYRot(), -8, false);
        Layout.Plan[] last = {null};
        // Again when it is played: the steps are written down before any of them runs.
        then(1, player -> set = which);
        press(buttons, station + "/new", 5);
        for (int i = 0; i < COUNT; i++) {
            int number = i;
            inside("layout " + i);
            then(40, player -> {
                Layout.Plan plan = Layouts.held(set);
                KillClaude.LOGGER.info("[selftest] layout {}: {}", plan.seed(), plan.names());
                check("another layout", last[0] == null || !last[0].names().equals(plan.names()), "number " + plan.seed());
                last[0] = plan;
                // The first is for the pictures, the rest to find what breaks.
                player.server.tickRateManager().setTickRate(number == 0 ? 20 : 60);
                Vec3 door = live().site.world(live().site.arrivals.get("in").pos());
                check("it starts at the door", player.position().closerThan(door, 3), player.position().toString());
            });
            if (set == FireworkShed.SET) plug("fuse_room_paper");
            else belts("first_belt");
            for (int f = 0; f < set.strengths().size(); f++) fight(f);
            if (set == FireworkShed.SET) plug("_store");
            boss();
            then(20, SetScripts::toWool);
            then(40, player -> click(player, live().site.world(live().site.wools.get(set.id()))));
            // It floats for a while before it is handed over.
            then(100, player -> {});
            then(5, player -> check("the wool can be taken", player.getInventory().countItem(net.minecraft.world.item.Items.ORANGE_WOOL) + player.getInventory().countItem(net.minecraft.world.item.Items.MAGENTA_WOOL) == 1, "layout " + Layouts.held(set).seed()));
            then(5, player -> sign(player, number == COUNT - 1 ? "Playground" : "New layout"));
        }
        until("the way back", 400, player -> Playground.isPlayground(player.level()) && !RunManager.busy());
        then(40, player -> player.server.tickRateManager().setTickRate(20));
        press(buttons, station + "/" + lastBoss, 5);
        inside("its boss");
        then(60, player -> {
            Vec3 shelf = live().site.world(live().site.arrivals.get("boss").pos());
            check("straight to the boss", player.position().closerThan(shelf, 3), player.position().toString());
            sign(player, "Playground");
        });
        until("the way back", 400, player -> Playground.isPlayground(player.level()) && !RunManager.busy());
    }

    private static LiveSite live() {
        return RunManager.current().sites().stream().filter(s -> s.site.id.equals(set.id())).findFirst().orElseThrow();
    }

    private static void inside(String what) {
        until(what, 1200, player -> player.level().dimension() == KcIds.RUN && RunManager.current() != null && RunManager.current().siteOf(player) != null && RunManager.current().siteOf(player).site.id.equals(set.id()));
    }

    private static void fight(int index) {
        int[] ticks = {0};
        until("fight " + index, 2400, player -> {
            LiveSite live = live();
            Site.Fight fight = live.site.fights.get(index);
            player.setHealth(player.getMaxHealth());
            if (ticks[0]++ == 0) {
                Vec3 stand = live.site.world(fight.spawns().stream().filter(s -> s.mode() == Site.Mode.GROUND).findFirst().orElseThrow().pos());
                live.run.teleport(player, stand, player.getYRot());
            }
            if (ticks[0] == 100) {
                check(fight.id() + " runs", live.fighting(fight.id()), "after five seconds");
                if (set == FireworkShed.SET) {
                    List<KegEntity> kegs = kegs(live, live.site.world(fight.trigger()).inflate(3));
                    check(fight.id() + " has its kegs", kegs.size() >= 5, kegs.size() + " kegs");
                    kegs.getFirst().light(player, Vec3.ZERO);
                }
            }
            if (set == SandWorks.SET && (ticks[0] == 60 || ticks[0] == 120)) turn(player, fight.id(), live.site.world(fight.trigger()));
            // Ten seconds of belts by themselves: how many enemies they end is worth knowing.
            if (set == SandWorks.SET && ticks[0] == 200) {
                KillClaude.LOGGER.info("[selftest] {}: {} enemies left after ten seconds of belts", fight.id(), live.level.getEntitiesOfClass(KcEnemyEntity.class, live.site.world(fight.trigger()).inflate(12)).size());
            }
            // Long enough to see the fight in the pictures.
            if (ticks[0] > (set == SandWorks.SET ? 220 : 160) && ticks[0] % 10 == 0) {
                for (KcEnemyEntity enemy : live.level.getEntitiesOfClass(KcEnemyEntity.class, live.site.world(fight.trigger()).inflate(12))) hit(player, enemy, 1000);
            }
            if (!live.isCleared(fight.id())) return false;
            Site.Door out = live.site.doors.get(fight.id() + "_out");
            check(fight.id() + " lets you out", live.level.getBlockState(live.site.world(out.cells().getFirst())).isAir(), "in " + ticks[0] + " ticks");
            return true;
        });
    }

    /** Knocks a keg to a paper wall with one blow, as a player does: from behind it, and 20 degrees off. In the store the further of its two. */
    private static void plug(String door) {
        int[] ticks = {0};
        Vec3[] keg = {null};
        until("the paper wall " + door, 600, player -> {
            LiveSite live = live();
            player.setHealth(player.getMaxHealth());
            // Whichever breather this layout has.
            Site.Door wall = live.site.doors.values().stream().filter(d -> d.id().endsWith(door)).findFirst().orElseThrow();
            List<BlockPos> cells = wall.cells();
            Vec3 middle = Vec3.atBottomCenterOf(live.site.world(cells.get(cells.size() / 2)));
            if (ticks[0]++ == 0) {
                check(door + " is shut", !live.level.getBlockState(live.site.world(cells.getFirst())).isAir(), "before the keg");
                // By the room's supplies, which are on this side of the wall. The first room has none, and is close to the way in.
                Vec3 stand = live.site.supplies.stream().filter(p -> wall.id().startsWith(p.id())).map(p -> Vec3.atBottomCenterOf(p.pos().relative(p.facing(), 2))).findFirst()
                        .orElse(live.site.arrivals.get("in").pos());
                live.run.teleport(player, live.site.world(stand).add(0, 0.5, 0), 0);
                return false;
            }
            if (ticks[0] < 60) return false;
            if (keg[0] == null) {
                List<KegEntity> kegs = kegs(live, new AABB(middle, middle).inflate(26, 6, 26)).stream().sorted(Comparator.comparingDouble(k -> k.distanceToSqr(middle))).toList();
                if (kegs.isEmpty()) return false;
                KegEntity one = kegs.get(door.endsWith("_store") && kegs.size() > 1 ? 1 : 0);
                keg[0] = one.position();
                Vec3 back = keg[0].subtract(middle).multiply(1, 0, 1).normalize().scale(1.5);
                player.teleportTo(keg[0].x + back.x, keg[0].y, keg[0].z + back.z);
                PlaygroundSelfTest.look(player, middle);
                player.setYRot(player.getYRot() + 20);
                Combat.api().damage(DamageEvent.of(player, one, KcIds.id("test"), DamageEvent.Kind.MELEE, 1).hitStop(0));
            }
            if (cells.stream().anyMatch(c -> !live.level.getBlockState(live.site.world(c)).isAir())) return false;
            check(door + " opens to a keg", true, "in " + ticks[0] + " ticks");
            return true;
        });
    }

    private static void boss() {
        int[] ticks = {0}, used = {0, 0, 0, 0};
        KegEntity[] lit = {null};
        until("the boss", 6000, player -> {
            LiveSite live = live();
            Site.Fight fight = live.site.fights.getLast();
            player.setHealth(player.getMaxHealth());
            if (ticks[0]++ == 0) live.run.teleport(player, live.site.world(fight.spawns().getFirst().pos()), 0);
            if (live.isCleared(fight.id())) {
                check("the boss is beaten", true, "in " + ticks[0] + " ticks, turns by round " + used[1] + ", " + used[2] + ", " + used[3]);
                return true;
            }
            BossEntity boss = live.level.getEntitiesOfClass(BossEntity.class, live.site.world(fight.trigger()).inflate(8)).stream().findFirst().orElse(null);
            if (boss == null || boss.isFreed() || boss.getEnemyState() == EnemyState.BREAKING) return false;
            PlaygroundSelfTest.look(player, boss.getBoundingBox().getCenter());
            if (boss.isDown()) {
                if (ticks[0] % 5 == 0) hit(player, boss, 14);
                return false;
            }
            if (boss instanceof CoreDumperEntity) {
                park(player, live, fight, boss, used);
                return false;
            }
            if (boss instanceof BitBucketEntity bucket) {
                feed(player, live, fight, bucket, used);
                return false;
            }
            // Time to see what it does.
            if (ticks[0] % 100 < 60 || lit[0] != null && !lit[0].isRemoved()) return false;
            KegEntity keg = kegs(live, live.site.world(fight.trigger()).inflate(4)).stream().filter(k -> !k.isLit()).findFirst().orElse(null);
            if (keg == null) return false;
            if (boss instanceof CatherineWheelEntity) {
                // It keeps rolling, so the robot waits for one it will pass just when the fuse has burnt down.
                Vec3 ahead = wheelIn(boss, live.site.world(fight.trigger()).getCenter());
                keg = kegs(live, live.site.world(fight.trigger()).inflate(4)).stream().filter(k -> !k.isLit() && Math.hypot(k.getX() - ahead.x, k.getZ() - ahead.z) < 4).findFirst().orElse(null);
                if (keg == null || boss.getEnemyState() != EnemyState.MOVE) return false;
            } else {
                keg.setPos(boss.getX() + 1.8, boss.getY(), boss.getZ());
            }
            used[boss.round()]++;
            keg.light(player, Vec3.ZERO);
            lit[0] = keg;
            return false;
        });
    }

    /** Stands on a belt until the truck has parked there, steps off, and hits the target, as a player would. */
    private static void park(ServerPlayer player, LiveSite live, Site.Fight fight, BossEntity boss, int[] used) {
        AABB room = live.site.world(fight.trigger());
        if (boss.getEnemyState() != EnemyState.RECOVER) {
            // The middle of a belt, some way from its press.
            Vec3 press = presses(live).stream().min(Comparator.comparingDouble(p -> p.distanceToSqr(boss.position()))).orElseThrow();
            BlockPos start = BlockPos.containing(press.x, press.y - 1.5, press.z);
            Direction away = live.level.getBlockState(start).getValue(BeltBlock.FACING);
            Vec3 way = Vec3.atLowerCornerOf(away.getNormal());
            // Only the way it was built leads off from the press.
            if (!live.level.getBlockState(BlockPos.containing(Vec3.atCenterOf(start).add(way.scale(10)))).is(Belts.BELT.get())) way = way.scale(-1);
            Vec3 stand = new Vec3(press.x, press.y - 1, press.z).add(way.scale(11));
            if (player.position().distanceTo(stand) > 2.5) live.run.teleport(player, stand, player.getYRot());
            return;
        }
        if (BeltBlock.carries(live.level, boss.position()) == Vec3.ZERO) return;
        Vec3 press = presses(live).stream().min(Comparator.comparingDouble(p -> p.distanceToSqr(boss.position()))).orElseThrow();
        Vec3 to = press.subtract(boss.position()).multiply(1, 0, 1);
        if (BeltBlock.carries(live.level, boss.position()).dot(to) < 0) {
            turn(player, fight.id(), room);
            used[boss.round()]++;
            Vec3 side = live.site.world(fight.spawns().getFirst().pos());
            live.run.teleport(player, side, player.getYRot());
        }
    }

    /** Turns the belts whenever they run the wrong way for what is on them, but only every ten ticks, as a player would. */
    private static void feed(ServerPlayer player, LiveSite live, Site.Fight fight, BitBucketEntity bucket, int[] used) {
        if (bucket.coming() == null || bucket.tickCount % 10 != 0) return;
        AABB room = live.site.world(fight.trigger());
        Vec3 belt = bucket.position().add(6, 0, 0);
        if (BeltBlock.carries(live.level, belt).x < 0 == bucket.coming()) return;
        BeltSwitchEntity post = live.level.getEntitiesOfClass(BeltSwitchEntity.class, room.inflate(4)).stream().findFirst().orElseThrow();
        if (!player.position().closerThan(post.position(), 4)) live.run.teleport(player, post.position().add(1.5, -1, 0), player.getYRot());
        hit(player, post, 5);
        used[bucket.round()]++;
    }

    /** The middles of what is under this layout's presses. */
    private static List<Vec3> presses(LiveSite live) {
        return ((Layout) live.memory().get("layout")).pressed().stream().map(live.site::world).toList();
    }

    private static void turn(ServerPlayer player, String room, AABB where) {
        List<BeltSwitchEntity> targets = player.serverLevel().getEntitiesOfClass(BeltSwitchEntity.class, where.inflate(4));
        check(room + " has its switches", targets.size() == 2, targets.size() + " of them");
        if (!targets.isEmpty()) hit(player, targets.getFirst(), 5);
    }

    /** The first room: the belt runs against you, and after a hit with you. */
    private static void belts(String room) {
        int[] ticks = {0};
        until(room, 400, player -> {
            LiveSite live = live();
            player.setHealth(player.getMaxHealth());
            BeltSwitchEntity target = live.level.getEntitiesOfClass(BeltSwitchEntity.class, player.getBoundingBox().inflate(40)).stream().min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
            if (target == null) return false;
            if (ticks[0]++ == 0) live.run.teleport(player, target.position().add(0, 0.2, 1.5), 0);
            if (ticks[0] == 30) hit(player, target, 5);
            if (ticks[0] < 60) return false;
            check(room + " turns", target.turns() == 1, target.turns() + " turns");
            return true;
        });
    }

    /** Where the wheel will be when a keg lit now goes off. */
    private static Vec3 wheelIn(BossEntity wheel, Vec3 centre) {
        Vec3 out = wheel.position().subtract(centre).multiply(1, 0, 1), facing = Vec3.directionFromRotation(0, wheel.getYRot());
        double turn = Math.signum(out.x * facing.z - out.z * facing.x) * new double[] {0.30, 0.36, 0.40}[wheel.round() - 1] * KegTuning.FUSE / out.length();
        return centre.add(out.x * Math.cos(turn) - out.z * Math.sin(turn), 0, out.x * Math.sin(turn) + out.z * Math.cos(turn));
    }

    private static void toWool(ServerPlayer player) {
        LiveSite live = live();
        Site.Stand stand = live.site.stands.get(set.id());
        Vec3 front = Vec3.atBottomCenterOf(live.site.world(live.site.wools.get(set.id()))).add(Vec3.atLowerCornerOf(stand.front().getNormal()).scale(3));
        live.run.teleport(player, front, stand.front().getOpposite().toYRot());
    }

    /** Clicks the nearest sign that says this, as a player would. */
    private static void sign(ServerPlayer player, String label) {
        BlockPos best = null;
        for (BlockPos p : BlockPos.withinManhattan(player.blockPosition(), 160, 24, 160)) {
            if (player.level().getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.SignBlockEntity sign && sign.getFrontText().getMessage(1, false).getString().equals(label)) {
                best = p.immutable();
                break;
            }
        }
        check("a sign says " + label, best != null, String.valueOf(best));
        if (best == null) {
            RunManager.quit();
            return;
        }
        player.teleportTo(best.getX() + 0.5, best.getY(), best.getZ() + 1.5);
        click(player, best);
    }

    private static void click(ServerPlayer player, BlockPos at) {
        player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }

    private static void hit(ServerPlayer player, net.minecraft.world.entity.LivingEntity target, double amount) {
        Combat.api().damage(DamageEvent.of(player, target, KcIds.id("selftest"), DamageEvent.Kind.MELEE, amount).noCrit().hitStop(0));
    }

    private static List<KegEntity> kegs(LiveSite live, AABB where) {
        return live.level.getEntitiesOfClass(KegEntity.class, where);
    }
}
