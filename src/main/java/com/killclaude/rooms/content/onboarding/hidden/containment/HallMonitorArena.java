package com.killclaude.rooms.content.onboarding.hidden.containment;

import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.KcIds;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.enemy.boss.HallMonitorEntity;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Props;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What the Hall Monitor's fight needs of Containment's test chamber (docs/BOSSES.md §5): an open round floor and
 * six posts that slide in and out of it. The room round it belongs to {@link Containment}.
 */
final class HallMonitorArena {
    private HallMonitorArena() {}

    private static final int FLOOR = 13, CX = 10, CZ = -22, HEIGHT = 7;
    private static final Vec3 CENTRE = new Vec3(CX + 0.5, FLOOR, CZ + 0.5);
    private static final double RADIUS = 18;

    static void build(Site site, Sculpt s) {
        for (int i = 0; i < Containment.POSTS.size(); i++) {
            BlockPos p = Containment.POSTS.get(i);
            Props.toyPost(s, p.getX(), FLOOR, p.getZ(), HEIGHT, i);
            // Its cap stays behind, flush with the floor.
            BlockState cap = s.v.get(p.getX(), FLOOR + HEIGHT - 1, p.getZ());
            s.box(p.getX(), FLOOR - 1, p.getZ(), p.getX() + 1, FLOOR - 1, p.getZ() + 1, cap);
            site.stage("post_down_" + i, o -> o.box(p.getX(), FLOOR, p.getZ(), p.getX() + 1, FLOOR + HEIGHT, p.getZ() + 1, Sculpt.AIR));
        }
        site.arrival("boss", 33.5, FLOOR, CZ + 0.5, 90);
        site.fights.add(new Site.Fight("chamber", box(-7, FLOOR, -39, 27, FLOOR + 7, -5), Halls.ids("chamber_in"), Halls.ids("chamber_out"),
                List.of(ground(CX, FLOOR, -36), ground(CX, FLOOR, -7), ground(-3, FLOOR, -10), ground(22, FLOOR, -12), ground(CX, FLOOR, CZ)),
                0, BossEntity.ROUNDS, false, null, live -> live.run.say(Component.translatable("killclaude.boss.hall_monitor.free"))));
        site.bosses.put("chamber", new Site.Boss(KcIds.HALL_MONITOR, new Vec3(1.5, FLOOR, CZ + 0.5), HallMonitorArena::enter,
                (live, round) -> live.run.say(Component.translatable("killclaude.boss.hall_monitor.round" + round)), player -> {}));
    }

    private static void enter(LiveSite live, BossEntity boss) {
        // Beside the way out, so it can wave you through.
        boss.setPerch(live.site.world(new Vec3(-6.5, FLOOR, CZ + 5.5)));
        List<Vec3> posts = Containment.POSTS.stream().map(p -> live.site.world(new Vec3(p.getX() + 1, FLOOR, p.getZ() + 1))).toList();
        for (int i = 0; i < posts.size(); i++) live.unstage("post_down_" + i);
        ((HallMonitorEntity) boss).setArena(new HallMonitorEntity.Arena() {
            @Override
            public Vec3 centre() {
                return live.site.world(CENTRE);
            }

            @Override
            public double radius() {
                return RADIUS;
            }

            @Override
            public List<Vec3> posts() {
                return posts;
            }

            @Override
            public void setPost(int post, boolean up) {
                if (up) live.unstage("post_down_" + post);
                else live.stage("post_down_" + post);
                live.sound(Containment.POSTS.get(post), up ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT, 1.6f, 0.6f);
            }
        });
    }
}
