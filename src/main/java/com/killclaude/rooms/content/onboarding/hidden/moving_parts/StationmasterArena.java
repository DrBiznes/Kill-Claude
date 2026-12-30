package com.killclaude.rooms.content.onboarding.hidden.moving_parts;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;

import com.killclaude.KcIds;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.enemy.boss.StationmasterEntity;
import com.killclaude.physics.KinematicMover;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * What the Stationmaster's fight needs of the engine shed (docs/BOSSES.md §7): a pole in the middle of the turntable,
 * and two round decks that circle it at each of the two lower ledges. The rest of the room belongs to {@link MovingParts}.
 */
final class StationmasterArena {
    private StationmasterArena() {}

    /** Ledge heights above the shed's floor that it stops at. */
    private static final int[] STOPS = {8, 14};
    private static final int ORBIT = 6, DECK = 3;
    private static final double DECK_MASS = 100, START_SPEED = 0.35;

    static void build(Site site, Sculpt s, int cx, int cz, int feet) {
        // From just over the turntable to the roof.
        for (int y = feet + 2; y < feet + 40 && s.v.isOpen(cx, y, cz); y++) {
            s.set(cx, y, cz, y % 6 == 0 ? Blocks.WAXED_CUT_COPPER.defaultBlockState() : Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        }
        for (int stop = 0; stop < STOPS.length; stop++) {
            for (int side = -1; side <= 1; side += 2) {
                // The pairs start a quarter turn apart.
                int x = stop == 0 ? cx + side * ORBIT : cx, z = stop == 0 ? cz : cz + side * ORBIT;
                deck(site, s, id(stop, side), x, z, feet + STOPS[stop], new Vec3(x - cx, 0, z - cz));
            }
        }
        site.arrival("boss", cx + 19.5, feet, cz + 0.5, 90);
        // Its helpers fly: Tokens got stuck under the turntable and the decks.
        // Anywhere past the door, the pit under the turntable and the ledges included.
        site.fights.add(new Site.Fight("shed", box(cx - 14, feet - 1, cz - 14, cx + 14, feet + 22, cz + 14), List.of("shed_in"), List.of("shed_out"),
                List.of(air(cx - 10, feet + 5, cz + 6), air(cx + 10, feet + 11, cz - 6), air(cx - 6, feet + 16, cz - 10)), 0, BossEntity.ROUNDS, false, null,
                live -> live.run.say(Component.translatable("killclaude.boss.stationmaster.free"))));
        site.bosses.put("shed", new Site.Boss(KcIds.STATIONMASTER, new Vec3(cx + 0.5, feet + 1 + STOPS[0], cz + 0.5 - StationmasterEntity.POLE),
                (live, boss) -> enter(live, boss, new Vec3(cx + 0.5, feet + 1, cz + 0.5)),
                (live, round) -> live.run.say(Component.translatable("killclaude.boss.stationmaster.round" + round)), player -> {}));
    }

    private static String id(int stop, int side) {
        return "shed_ride_" + stop + (side < 0 ? "a" : "b");
    }

    private static void deck(Site site, Sculpt s, String id, int x, int z, int feet, Vec3 from) {
        for (int dx = -DECK; dx <= DECK; dx++) {
            for (int dz = -DECK; dz <= DECK; dz++) {
                double r = Math.hypot(dx, dz);
                if (r > DECK + 0.3) continue;
                boolean rim = r > DECK - 0.8;
                s.set(x + dx, feet - 1, z + dz, (rim ? s.look.deckRim : s.look.deck).at(x + dx, feet - 1, z + dz, s.seed, s.depth));
            }
        }
        s.set(x, feet - 1, z, s.look.light);
        site.body(new Site.Body(id, new BlockPos(x - DECK, feet - 1, z - DECK), new BlockPos(x + DECK, feet - 1, z + DECK), DECK_MASS, orbit(from, START_SPEED), null, null));
    }

    /** Round the pole for ever. @param from where it is now, seen from the pole */
    private static KinematicMover.Path orbit(Vec3 from, double speed) {
        double r = Math.hypot(from.x, from.z), start = Math.atan2(from.z, from.x);
        return new KinematicMover.Path() {
            @Override
            public Vec3 offset(double seconds) {
                double a = start + speed * seconds;
                return new Vec3(Math.cos(a) * r - from.x, 0, Math.sin(a) * r - from.z);
            }

            @Override
            public double topSpeed() {
                return Math.abs(speed) * r;
            }
        };
    }

    private static void enter(LiveSite live, BossEntity boss, Vec3 foot) {
        // By the way out, on the floor that doesn't turn.
        boss.setPerch(live.site.world(foot.add(-13, -1, 5)));
        Vec3 pole = live.site.world(foot);
        ((StationmasterEntity) boss).setArena(new StationmasterEntity.Arena() {
            @Override
            public Vec3 foot() {
                return pole;
            }

            @Override
            public double[] stops() {
                // The foot is on the turntable, one step up from the floor the ledges are measured from.
                return new double[] {STOPS[0] - 1, STOPS[1] - 1};
            }

            @Override
            public boolean onDeck(Vec3 at) {
                double out = Math.hypot(at.x - pole.x, at.z - pole.z);
                return Math.abs(out - ORBIT) < DECK + 1;
            }

            @Override
            public void ride(double speed) {
                for (int stop = 0; stop < STOPS.length; stop++) {
                    for (int side = -1; side <= 1; side += 2) {
                        UUID body = live.bodyId(id(stop, side));
                        Vec3 at = body == null ? null : SableBridge.position(live.level, body);
                        if (at == null) continue;
                        // Back onto its circle, whatever knocked it off.
                        Vec3 from = new Vec3(at.x - pole.x, 0, at.z - pole.z).normalize().scale(ORBIT);
                        live.drive(id(stop, side), orbit(from, speed));
                    }
                }
            }
        });
    }
}
