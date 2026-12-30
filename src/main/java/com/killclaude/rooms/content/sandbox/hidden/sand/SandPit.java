package com.killclaude.rooms.content.sandbox.hidden.sand;

import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.boss.BitBucketEntity;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.sets.Piece;
import com.killclaude.rooms.style.Space;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** The Bit Bucket's room: it stands in the middle, and four belts lead to it from the walls. */
final class SandPit {
    private SandPit() {}

    /** Its middle, in the room's own coordinates. */
    private static final Vec3 CENTRE = new Vec3(0.5, 1, -25.5);
    /** How far from the middle a load comes down. */
    private static final double DROP = 11;

    static void build(Piece p) {
        Sculpt s = p.s;
        double cx = CENTRE.x, cz = CENTRE.z;
        Space.build(s, Sdf.cylinder(cx, cz, 21.3, 1, 14), null, 1, Space.Bays.round(cx, cz, 16));
        // Built to run away from it.
        p.belt(-2, -42, 2, -29, 1, Direction.NORTH);
        p.belt(-2, -23, 2, -10, 1, Direction.SOUTH);
        p.belt(3, -28, 16, -24, 1, Direction.EAST);
        p.belt(-16, -28, -3, -24, 1, Direction.WEST);
        p.enter(true);
        p.exit(0, 1, -47, Direction.NORTH);
        p.turner(9, 1, -35);
        p.turner(-9, 1, -17);
        p.site.fights.add(new Site.Fight(p.id, box(-18, 1, -44, 18, 8, -9), List.of(p.id + "_in"), List.of(p.id + "_out"),
                List.of(ground(0, 1, -26), ground(9, 1, -16), ground(-9, 1, -36), ground(12, 1, -32), ground(-12, 1, -20)),
                0, BossEntity.ROUNDS, false, null, live -> live.run.say(Component.translatable("killclaude.boss.bit_bucket.free"))));
        p.site.bosses.put(p.id, new Site.Boss(EnemyEntities.BIT_BUCKET.id(), CENTRE, (live, boss) -> enter(p, live, boss),
                (live, round) -> live.run.say(Component.translatable("killclaude.boss.bit_bucket.round" + round)), player -> {}));
        p.site.camera("", 13, 9, -11, -3, 1, -29);
        p.site.camera("belt", 6, 4, -14, 0, 1, -26);
    }

    private static void enter(Piece p, LiveSite live, BossEntity boss) {
        List<Vec3> drops = Stream.of(new Vec3(0, 0, -DROP), new Vec3(0, 0, DROP), new Vec3(DROP, 0, 0), new Vec3(-DROP, 0, 0)).map(d -> live.site.world(p.at(CENTRE.add(d)))).toList();
        ((BitBucketEntity) boss).setArena(new BitBucketEntity.Arena(live.site.world(p.at(CENTRE)), drops, inward -> Piece.turnBelts(live, p.id, inward)));
    }
}
