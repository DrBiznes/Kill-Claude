package com.killclaude.rooms.content.onboarding.hidden.load_test;

import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.KcIds;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.enemy.boss.DockhandEntity;
import com.killclaude.physics.KinematicMover;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * What the Dockhand's fight needs of Load Test's yard (docs/BOSSES.md §9): a floor plate on each side of the press
 * spot, and the press over it. The hall, its rail and its crates belong to {@link LoadTest}.
 */
final class DockhandArena {
    private DockhandArena() {}

    /** From the middle to the middle of a plate: clear of the painted square. */
    private static final int PLATE = 7;
    private static final int[][] SIDES = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
    /** Above the floor: the underside of the press at rest, and how far it comes down. It stops well over a player's head. */
    private static final int PRESS = 11;
    private static final double STROKE = 6.4;
    private static final double PRESS_MASS = 200;

    static void build(Site site, Sculpt s, int cx, int cz, int feet, int rail, String crates) {
        for (int i = 0; i < SIDES.length; i++) {
            int x = cx + SIDES[i][0] * PLATE, z = cz + SIDES[i][1] * PLATE;
            s.box(x - 2, feet - 1, z - 2, x + 2, feet - 1, z + 2, s.look.dark);
            s.box(x - 1, feet - 1, z - 1, x + 1, feet - 1, z + 1, Blocks.CHISELED_COPPER);
            site.catchPlate(x, feet, z);
            stage(site, "yard_lit_" + i, x, feet, z, s.look.light.getBlock());
            stage(site, "yard_held_" + i, x, feet, z, Blocks.VERDANT_FROGLIGHT);
        }
        // Two halves: the chain it hangs on runs through the gap.
        for (int side = -1; side <= 1; side += 2) {
            int from = Math.min(cx + side, cx + side * 3), to = Math.max(cx + side, cx + side * 3);
            s.box(from, feet + PRESS, cz - 3, to, feet + PRESS, cz + 3, Blocks.WAXED_COPPER_BLOCK);
            s.box(from, feet + PRESS + 1, cz - 3, to, feet + PRESS + 1, cz + 3, Blocks.POLISHED_DEEPSLATE);
            s.box(cx + side * 2, feet + PRESS + 2, cz, cx + side * 2, feet + PRESS + 7, cz, Blocks.POLISHED_DEEPSLATE);
            site.body(new Site.Body(press(side), new BlockPos(from, feet + PRESS, cz - 3), new BlockPos(to, feet + PRESS + 7, cz + 3), PRESS_MASS, KinematicMover.hold(), null, null));
        }
        site.arrival("boss", cx + 0.5, feet, cz - 15.5, 0);
        site.fights.add(new Site.Fight("yard", box(cx - 17, feet, cz - 13, cx + 17, feet + 6, cz + 17), List.of("yard_in"), List.of("yard_out"),
                List.of(ground(cx - 10, feet, cz + 12), ground(cx + 10, feet, cz + 12)), 0, BossEntity.ROUNDS, false, null,
                live -> live.run.say(Component.translatable("killclaude.boss.dockhand.free"))));
        site.bosses.put("yard", new Site.Boss(KcIds.DOCKHAND, new Vec3(cx + 0.5, feet + 6, cz + 6.5),
                (live, boss) -> enter(live, boss, new Vec3(cx + 0.5, feet, cz + 0.5), rail - feet, crates),
                (live, round) -> live.run.say(Component.translatable("killclaude.boss.dockhand.round" + round)), player -> {}));
    }

    private static void stage(Site site, String id, int x, int feet, int z, Block block) {
        site.stage(id, o -> o.box(x - 1, feet - 1, z - 1, x + 1, feet - 1, z + 1, block));
    }

    private static String press(int side) {
        return "yard_press_" + (side < 0 ? "a" : "b");
    }

    /** Down hard, a moment there, and slowly up again. */
    private static final KinematicMover.Path STAMP = new KinematicMover.Path() {
        private static final double DOWN = 0.35, REST = 1.2, UP = 2.8;

        @Override
        public Vec3 offset(double seconds) {
            double t = seconds < DOWN ? seconds / DOWN : seconds < REST ? 1 : Math.max(0, 1 - (seconds - REST) / (UP - REST));
            return new Vec3(0, -STROKE * t, 0);
        }

        @Override
        public double topSpeed() {
            return STROKE / DOWN;
        }
    };

    private static void enter(LiveSite live, BossEntity boss, Vec3 local, int rail, String prefix) {
        Vec3 middle = live.site.world(local);
        // On its rail by the way out, high enough to walk under.
        boss.setPerch(middle.add(0, 4, 12));
        List<Vec3> plates = java.util.Arrays.stream(SIDES).map(side -> middle.add(side[0] * PLATE, 0, side[1] * PLATE)).toList();
        List<String> ids = live.site.bodies.keySet().stream().filter(id -> id.startsWith(prefix)).toList();
        ((DockhandEntity) boss).setArena(new DockhandEntity.Arena() {
            @Override
            public Vec3 middle() {
                return middle;
            }

            @Override
            public double railY() {
                return middle.y + rail;
            }

            @Override
            public double railReach() {
                return 11;
            }

            @Override
            public double floorReach() {
                return 17;
            }

            @Override
            public List<Vec3> plates() {
                return plates;
            }

            @Override
            public void setPlate(int plate, DockhandEntity.Plate look) {
                switch (look) {
                    case OFF -> live.unstage("yard_lit_" + plate);
                    case LIT -> live.stage("yard_lit_" + plate);
                    case HELD -> live.stage("yard_held_" + plate);
                }
            }

            @Override
            public Map<String, Vec3> crates() {
                Map<String, Vec3> out = new LinkedHashMap<>();
                for (String id : ids) {
                    SableBridge.Body body = SableBridge.info(live.level, live.bodyId(id));
                    if (body != null) out.put(id, body.box().getCenter());
                }
                return out;
            }

            @Override
            public @Nullable String spare() {
                return ids.stream().filter(id -> SableBridge.info(live.level, live.bodyId(id)) == null).findFirst().orElse(null);
            }

            @Override
            public void take(String crate) {
                live.dropBody(crate);
            }

            @Override
            public boolean put(String crate, Vec3 at) {
                return live.putBody(crate, BlockPos.containing(at));
            }

            @Override
            public void push(String crate, Vec3 velocity) {
                if (live.bodyId(crate) != null) SableBridge.steer(live.level, live.bodyId(crate), velocity, 1, true, 0.6);
            }

            @Override
            public void press() {
                for (int side = -1; side <= 1; side += 2) live.drive(DockhandArena.press(side), STAMP);
            }
        });
    }
}
