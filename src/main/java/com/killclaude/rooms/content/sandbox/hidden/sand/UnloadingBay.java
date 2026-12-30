package com.killclaude.rooms.content.sandbox.hidden.sand;

import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.enemy.boss.CoreDumperEntity;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.sets.Piece;
import com.killclaude.rooms.style.Space;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The Core Dumper's room: two long belts, each with a press at its far end, and a switch between them at either end. */
final class UnloadingBay {
    private UnloadingBay() {}

    static void build(Piece p) {
        Sculpt s = p.s;
        Space.build(s, Sdf.box(-18, 1, -47, 18, 14, -5), null, 1, Space.Bays.STRAIGHT);
        for (int x : new int[] {-13, 7}) {
            // Built to run away from the press. Only a player turns them toward it.
            p.belt(x, -44, x + 6, -13, 1, Direction.SOUTH);
            p.press(x, -44, x + 6, -38, 1, 14, 0, true);
        }
        p.enter(true);
        p.exit(0, 1, -47, Direction.NORTH);
        p.turner(0, 1, -17);
        p.turner(0, 1, -34);
        p.site.fights.add(new Site.Fight(p.id, box(-16, 1, -45, 16, 8, -9), List.of(p.id + "_in"), List.of(p.id + "_out"),
                List.of(ground(0, 1, -26), ground(-10, 1, -20), ground(10, 1, -20), ground(-4, 1, -40), ground(4, 1, -40)),
                0, BossEntity.ROUNDS, false, null, live -> live.run.say(Component.translatable("killclaude.boss.core_dumper.free"))));
        p.site.bosses.put(p.id, new Site.Boss(EnemyEntities.CORE_DUMPER.id(), new Vec3(0.5, 1, -28.5), (live, boss) -> enter(p, live, boss),
                (live, round) -> live.run.say(Component.translatable("killclaude.boss.core_dumper.round" + round)), player -> {}));
        p.site.camera("", 14, 9, -8, -5, 1, -32);
        p.site.camera("press", 2, 5, -28, -11, 3, -42);
    }

    private static void enter(Piece p, LiveSite live, BossEntity boss) {
        boss.setPerch(live.site.world(p.at(new Vec3(4.5, 1, -43.5))));
        AABB floor = live.site.world(p.at(new AABB(-16, 1, -45, 17, 1, -7)));
        ((CoreDumperEntity) boss).setArena(new CoreDumperEntity.Arena(floor, () -> Piece.turnBelts(live, p.id, false)));
    }
}
