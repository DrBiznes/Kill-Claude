package com.killclaude.rooms.content.onboarding;

import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.KcIds;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.enemy.boss.HallMonitorEntity;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Onb;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What the Hall Monitor's fight needs of Containment's test chamber (docs/BOSSES.md §5): an open round floor and
 * six posts that slide in and out of it. The room round it belongs to {@link Containment}.
 */
final class HallMonitorArena {
    private HallMonitorArena() {}

    private static final int FLOOR = 13, CX = 10, CZ = -22, HEIGHT = 4;
    private static final Vec3 CENTRE = new Vec3(CX + 0.5, FLOOR, CZ + 0.5);
    private static final double RADIUS = 18.5;
    /** The middle block of each post, in order round the room. */
    private static final List<BlockPos> POSTS = IntStream.range(0, 6).mapToObj(i -> {
        double a = (i + 0.5) / 6 * Math.PI * 2;
        return new BlockPos((int) Math.round(CX + Math.cos(a) * 12), FLOOR, (int) Math.round(CZ + Math.sin(a) * 12));
    }).toList();

    static void build(Site site, Sculpt s) {
        // A copper plate shows where each one comes up.
        for (BlockPos p : POSTS) s.box(p.getX() - 1, FLOOR - 1, p.getZ() - 1, p.getX() + 1, FLOOR - 1, p.getZ() + 1, Onb.METAL);
        site.arrival("boss", 33.5, FLOOR, CZ + 0.5, 90);
        site.fights.add(new Site.Fight("chamber", box(-7, FLOOR, -39, 27, FLOOR + 7, -5), Halls.ids("chamber_in"), Halls.ids("chamber_out"),
                List.of(ground(CX, FLOOR, -38), ground(CX, FLOOR, -6), ground(-5, FLOOR, CZ), ground(24, FLOOR, CZ), ground(CX, FLOOR, CZ)),
                0, BossEntity.ROUNDS, false, null, live -> live.run.say(Component.translatable("killclaude.boss.hall_monitor.free"))));
        site.bosses.put("chamber", new Site.Boss(KcIds.HALL_MONITOR, new Vec3(1.5, FLOOR, CZ + 0.5), HallMonitorArena::enter,
                (live, round) -> live.run.say(Component.translatable("killclaude.boss.hall_monitor.round" + round)), player -> {}));
    }

    private static void enter(LiveSite live, BossEntity boss) {
        // Beside the way out, so it can wave you through.
        boss.setPerch(live.site.world(new Vec3(-6.5, FLOOR, CZ + 5.5)));
        List<Vec3> posts = POSTS.stream().map(p -> live.site.world(Vec3.atBottomCenterOf(p))).toList();
        for (int i = 0; i < POSTS.size(); i++) post(live, i, false);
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
                post(live, post, up);
                live.sound(POSTS.get(post), up ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT, 1.6f, 0.6f);
            }
        });
    }

    private static void post(LiveSite live, int post, boolean up) {
        BlockPos at = POSTS.get(post);
        for (int y = 0; y < HEIGHT; y++) {
            BlockState state = !up ? Sculpt.AIR : y == HEIGHT - 1 ? Blocks.WAXED_CUT_COPPER.defaultBlockState() : y == 1 ? Onb.LIGHT : Blocks.GRAY_CONCRETE.defaultBlockState();
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-1, y, -1), at.offset(1, y, 1))) live.set(p.immutable(), state);
        }
    }
}
