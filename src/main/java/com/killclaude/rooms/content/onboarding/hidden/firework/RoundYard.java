package com.killclaude.rooms.content.onboarding.hidden.firework;

import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.enemy.boss.CatherineWheelEntity;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.sets.Piece;
import com.killclaude.rooms.style.Space;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** The Catherine Wheel's room: its track runs round four pillars, and the kegs stand just inside it. */
final class RoundYard {
    private RoundYard() {}

    private static final Vec3 CENTRE = new Vec3(0.5, 1, -25.5);
    private static final double TRACK = 15;
    private static final List<Vec3> PILLARS = List.of(new Vec3(6.5, 1, -19.5), new Vec3(-5.5, 1, -19.5), new Vec3(6.5, 1, -31.5), new Vec3(-5.5, 1, -31.5));

    static void build(Piece p) {
        Sculpt s = p.s;
        double cx = CENTRE.x, cz = CENTRE.z;
        Space.build(s, Sdf.cylinder(cx, cz, 20.3, 1, 11), null, 1, Space.Bays.round(cx, cz, 12));
        s.fill(ring(TRACK - 1.6, TRACK + 1.6), FireworkShed.LOOK.border);
        s.fill(ring(TRACK - 2.3, TRACK - 1.6), FireworkShed.LOOK.rim);
        s.fill(ring(TRACK + 1.6, TRACK + 2.3), FireworkShed.LOOK.rim);
        for (Vec3 pillar : PILLARS) {
            int x = (int) Math.floor(pillar.x), z = (int) Math.floor(pillar.z);
            s.box(x - 1, 1, z - 1, x + 1, 1, z + 1, FireworkShed.LOOK.base);
            s.box(x - 1, 2, z - 1, x + 1, 12, z + 1, FireworkShed.LOOK.cover);
            s.box(x - 1, 6, z - 1, x + 1, 6, z + 1, FireworkShed.LOOK.light);
        }
        p.enter(true);
        p.exit(0, 1, -45, Direction.NORTH);
        for (int i = 0; i < 8; i++) {
            double a = (i + 0.5) / 8 * Math.PI * 2;
            p.keg((int) Math.floor(cx + Math.cos(a) * 11.4), 1, (int) Math.floor(cz + Math.sin(a) * 11.4));
        }
        p.site.fights.add(new Site.Fight(p.id, box(-15, 1, -41, 15, 8, -12), List.of(p.id + "_in"), List.of(p.id + "_out"), List.of(ground(0, 1, -25), ground(-3, 1, -22), ground(3, 1, -28), ground(-9, 1, -25), ground(9, 1, -25)),
                0, BossEntity.ROUNDS, false, null, live -> live.run.say(Component.translatable("killclaude.boss.catherine_wheel.free"))));
        p.site.bosses.put(p.id, new Site.Boss(EnemyEntities.CATHERINE_WHEEL.id(), new Vec3(cx, 1, cz - TRACK), (live, boss) -> {
            boss.setPerch(live.site.world(p.at(new Vec3(7.5, 1, -41.5))));
            ((CatherineWheelEntity) boss).setArena(new CatherineWheelEntity.Arena(live.site.world(p.at(CENTRE)), TRACK, PILLARS.stream().map(v -> live.site.world(p.at(v))).toList()));
        }, (live, round) -> live.run.say(Component.translatable("killclaude.boss.catherine_wheel.round" + round)), player -> {}));
        p.site.camera("", 10, 8, -11, -4, 1, -31);
    }

    private static Sdf ring(double from, double to) {
        return Sdf.cylinder(CENTRE.x, CENTRE.z, to, 0, 0).cut(Sdf.cylinder(CENTRE.x, CENTRE.z, from, 0, 0));
    }
}
