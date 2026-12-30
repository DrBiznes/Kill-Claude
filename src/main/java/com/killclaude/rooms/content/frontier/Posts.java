package com.killclaude.rooms.content.frontier;

import com.killclaude.rooms.content.frontier.built.derby.Derby;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.phys.Vec3;

/**
 * The hitching posts (README §3): one at every place. Get off anywhere and your horse walks to the nearest one by itself, and at
 * whichever post you come to next, it is the one tied up there.
 */
final class Posts {
    private Posts() {}

    /** {x, z, 0 if the rail runs along z and 1 if along x}. The first is the stage stop's, which {@link Town} builds. */
    static final int[][] ALL = {{-9, 156, 0}, {-4, 112, 0}, {4, 139, 0}, {4, 96, 0}, {-4, 99, 0}, {-4, 66, 0}, {4, 54, 0}, {9, 40, 1}, {74, 56, 0}, {-96, 118, 1}, {-144, 56, 1},
            {-116, -100, 1}, {-86, 18, 1}, {-60, 48, 1}, {12, -88, 1}, {26, -164, 0}, {92, 160, 0}, {104, 122, 1}, {160, -40, 1}};
    /** A horse left alone this long goes to a post, if one is this near. */
    private static final int PATIENCE = 100;
    private static final double NEAR = 48, AT = 3.5, FETCH = 10, OUT_OF_SIGHT = 28;

    static void build(Sculpt s, Land land) {
        for (int i = 1; i < ALL.length; i++) {
            int x = ALL[i][0], z = ALL[i][1], dx = ALL[i][2], dz = 1 - dx, g = land.top(x, z);
            if (g == Land.NONE) continue;
            for (int k = -1; k <= 1; k++) {
                int px = x + dx * k, pz = z + dz * k;
                s.box(px, g - 2, pz, px, g, pz, Mesa.EARTH);
                s.clear(px, g + 1, pz, px, g + 3, pz);
                s.set(px, g + 1, pz, Blocks.SPRUCE_FENCE);
            }
            int tx = x + dx * 2, tz = z + dz * 2;
            s.box(tx, g - 2, tz, tx, g, tz, Mesa.EARTH);
            s.clear(tx, g + 1, tz, tx, g + 3, tz);
            s.set(tx, g + 1, tz, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        }
    }

    /** Where a horse stands at this post, in the land: beside the rail, on the side away from the middle of the street. */
    private static Vec3 beside(int[] post, Land land) {
        int side = post[2] == 0 ? (post[0] < 0 ? -1 : 1) : 0, back = post[2] == 1 ? 1 : 0;
        int x = post[0] + side * (Math.abs(post[0]) <= 5 ? -2 : 2), z = post[1] + back * 2;
        return new Vec3(x + 0.5, land.top(x, z) + 1, z + 0.5);
    }

    private static Land land;

    private static int[] nearest(Vec3 local, double within) {
        int[] best = null;
        double least = within;
        for (int[] post : ALL) {
            double d = Math.hypot(post[0] + 0.5 - local.x, post[1] + 0.5 - local.z);
            if (d < least) {
                least = d;
                best = post;
            }
        }
        return best;
    }

    /** Every tick, for everybody on the land who has a horse. */
    static void tick(ServerLevel level, List<ServerPlayer> here) {
        if (land == null) land = Frontier.shape();
        for (ServerPlayer player : here) {
            FrontierHorse horse = FrontierWalk.horseOrNull(player);
            if (horse == null || horse.isVehicle() || Derby.phase() != Derby.Phase.IDLE && Derby.phase() != Derby.Phase.OVER) {
                if (horse != null) horse.alone = 0;
                continue;
            }
            Vec3 rider = FrontierWalk.local(player.position()), at = FrontierWalk.local(horse.position());
            // The one at the post you walk up to is yours, if yours is out of sight.
            int[] wanted = nearest(rider, FETCH);
            if (wanted != null && at.distanceTo(rider) > OUT_OF_SIGHT) {
                tie(horse, wanted);
                continue;
            }
            if (++horse.alone != PATIENCE) continue;
            int[] post = nearest(at, NEAR);
            if (post == null) continue;
            Vec3 to = FrontierWalk.world(beside(post, land).x, beside(post, land).y, beside(post, land).z);
            if (at.distanceTo(beside(post, land)) > AT) horse.getNavigation().moveTo(to.x, to.y, to.z, 1.3);
        }
    }

    private static void tie(FrontierHorse horse, int[] post) {
        Vec3 to = beside(post, land);
        Vec3 world = FrontierWalk.world(to.x, to.y, to.z);
        horse.getNavigation().stop();
        horse.moveTo(world.x, world.y, world.z, post[2] == 0 ? 90 : 0, 0);
        horse.alone = 0;
    }
}
