package com.killclaude.enemy.boss;

import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The way across a round floor with posts on it: for bosses that walk round them and run into them. */
final class Posts {
    private Posts() {}

    /** @param post what ends a run, or null for the edge */
    record End(@Nullable Vec3 post, double distance) {}

    /**
     * How far a run along {@code dir} goes.
     *
     * @param stop    centre to centre, when it stops against a post
     * @param passing how far off a post's middle it can pass and still hit it
     */
    static End ahead(Vec3 from, Vec3 dir, Vec3 centre, double radius, List<Vec3> posts, double stop, double passing) {
        Vec3 out = from.subtract(centre);
        double along = out.x * dir.x + out.z * dir.z;
        double best = Math.max(0, -along + Math.sqrt(Math.max(0, along * along - (out.x * out.x + out.z * out.z) + radius * radius)));
        Vec3 hit = null;
        for (Vec3 post : posts) {
            Vec3 to = post.subtract(from);
            double ahead = to.x * dir.x + to.z * dir.z, aside = Math.abs(to.x * dir.z - to.z * dir.x);
            if (ahead <= 0 || aside > passing || ahead - stop > best) continue;
            best = Math.max(0, ahead - stop);
            hit = post;
        }
        return new End(hit, best);
    }

    /** {@code dir}, bent round whatever post is right in front. */
    static Vec3 skirt(Vec3 from, Vec3 dir, List<Vec3> posts, double stop) {
        for (Vec3 at : posts) {
            Vec3 post = at.subtract(from).multiply(1, 0, 1);
            double near = post.length();
            if (near > stop + 0.7 || near < 0.01 || post.dot(dir) <= 0) continue;
            Vec3 away = post.scale(-1 / near);
            Vec3 round = new Vec3(-away.z, 0, away.x);
            if (round.dot(dir) < 0) round = round.scale(-1);
            dir = (near < stop + 0.2 ? round.add(away.scale(0.5)) : round).normalize();
        }
        return dir;
    }
}
