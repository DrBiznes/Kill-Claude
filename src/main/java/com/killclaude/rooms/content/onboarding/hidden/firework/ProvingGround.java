package com.killclaude.rooms.content.onboarding.hidden.firework;

import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.KcIds;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.enemy.boss.PartyPopperEntity;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.sets.Piece;
import com.killclaude.rooms.style.Space;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** The Party Popper's room: a round floor with nine kegs that come back, and nothing to hide behind. */
final class ProvingGround {
    private ProvingGround() {}

    private static final Vec3 CENTRE = new Vec3(0.5, 1, -25.5);
    private static final double RADIUS = 18;

    static void build(Piece p) {
        Sculpt s = p.s;
        double cx = CENTRE.x, cz = CENTRE.z;
        Space.build(s, Sdf.cylinder(cx, cz, 21.3, 1, 18), Space.dome(cx, cz, 21.3, 9, 9), 1, Space.Bays.round(cx, cz, 12));
        // A burst drawn on the floor, faint enough to read circles on.
        s.fill(Sdf.cylinder(cx, cz, 14, 0, 0).cut(Sdf.cylinder(cx, cz, 13, 0, 0)), FireworkShed.LOOK.border);
        s.fill(Sdf.cylinder(cx, cz, 3, 0, 0), FireworkShed.LOOK.border);
        p.enter(true);
        p.exit(0, 1, -46, Direction.NORTH);
        for (int i = 0; i < 9; i++) {
            double a = (i + 0.5) / 9 * Math.PI * 2;
            p.keg((int) Math.floor(cx + Math.cos(a) * (i % 3 == 1 ? 8.5 : 13.5)), 1, (int) Math.floor(cz + Math.sin(a) * (i % 3 == 1 ? 8.5 : 13.5)));
        }
        p.site.fights.add(new Site.Fight(p.id, box(-18, 1, -43, 18, 8, -9), List.of(p.id + "_in"), List.of(p.id + "_out"), List.of(ground(-15, 1, -26), ground(15, 1, -26), ground(0, 1, -41), ground(-10, 1, -36), ground(10, 1, -36)),
                0, BossEntity.ROUNDS, false, null, live -> live.run.say(Component.translatable("killclaude.boss.party_popper.free"))));
        p.site.bosses.put(p.id, new Site.Boss(EnemyEntities.PARTY_POPPER.id(), new Vec3(0.5, 1, -31.5), (live, boss) -> enter(p, live, boss),
                (live, round) -> live.run.say(Component.translatable("killclaude.boss.party_popper.round" + round)), player -> {},
                // Something to do between the kegs, a little more each round.
                List.of(List.of(KcIds.TOKEN, KcIds.TOKEN, KcIds.TOKEN, KcIds.TOKEN), List.of(KcIds.TOKEN, KcIds.TOKEN, KcIds.TOKEN, KcIds.TOKEN, KcIds.CURSOR), List.of(KcIds.TOKEN, KcIds.TOKEN, KcIds.TOKEN, KcIds.CURSOR, KcIds.CURSOR))));
        p.site.camera("", 11, 8, -13, -3, 2, -30);
    }

    private static void enter(Piece p, LiveSite live, BossEntity boss) {
        boss.setPerch(live.site.world(p.at(new Vec3(6.5, 1, -42.5))));
        ((PartyPopperEntity) boss).setArena(new PartyPopperEntity.Arena() {
            @Override
            public Vec3 centre() {
                return live.site.world(p.at(CENTRE));
            }

            @Override
            public double radius() {
                return RADIUS;
            }

            @Override
            public void dud(Vec3 at) {
                Piece.extraKeg(live, at);
            }

            @Override
            public void noMoreKegs() {
                Piece.noMoreKegs(live, p.id);
            }
        });
    }
}
