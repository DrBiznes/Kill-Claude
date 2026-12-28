package com.killclaude.rooms.content.cold_storage;

import com.killclaude.physics.slide.Chute;
import com.killclaude.physics.slide.Chute.Point;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Colonial;
import java.util.List;

/** The Lighthouse, Cold Storage's branch on the headland (docs/layers/cold_storage/README.md §4a). */
final class Slide {
    private Slide() {}

    private static final Chute.Kind SEA = Chute.Kind.OPEN_LEFT, LAND = Chute.Kind.WALLED;

    /** From beside the lighthouse north along the face over the harbor, round over the open sea, down the back, and through the hill to the shore. */
    static final Chute CHUTE = new Chute(List.of(
            new Point(122, 118, -30, 5.5), new Point(108, 118, -29, 5.5), new Point(97, 117, -31, 5.5), new Point(88, 113, -39, 5.5, SEA), new Point(84.5, 108, -54, 5.5, SEA), new Point(88, 103, -71, 5.5, LAND),
            new Point(100, 98.5, -85, 6, SEA), new Point(118, 94.5, -91, 6, SEA), new Point(134, 91, -83, 6, LAND), new Point(142, 87, -66, 6), new Point(139, 83.5, -48, 5.5), new Point(145, 79.5, -30, 5.5),
            new Point(141, 76, -11, 5.5), new Point(127, 73, 1, 5.5), new Point(111, 70, 0, 5), new Point(102.5, 67.5, -13, 5), new Point(104, 65, -31, 5), new Point(98, 63, -47, 5), new Point(85, 62, -53, 5),
            new Point(73, 61.3, -47, 5), new Point(66, 61, -36, 5), new Point(64, 61, -26, 5)));
    /** How far along it goes into the hill. */
    static final double INTO_HILL = CHUTE.nearest(new net.minecraft.world.phys.Vec3(111, 70, 0), -1);

    static void build(Site site, Sculpt s) {
        CHUTE.build(2, 9, (pos, state) -> s.set(pos.getX(), pos.getY(), pos.getZ(), state));
        Colonial.lighthouse(s, HarborLand.HEAD_X, HarborLand.HEAD_TOP, HarborLand.HEAD_Z, 21);
    }
}
