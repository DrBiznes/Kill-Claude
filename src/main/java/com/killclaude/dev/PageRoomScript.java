package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.KillClaude;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.page.PageRoom;
import com.killclaude.physics.page.PageRoomPlot;
import com.killclaude.physics.page.Puzzle;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundBuilder;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** The page rooms, solved by a real client with real clicks, for {@link PlaygroundSelfTest}. The steps come from {@link Puzzle#solve}. */
final class PageRoomScript {
    private PageRoomScript() {}

    private static final int TRIES = 28;

    private static void result(boolean ok, String what) {
        KillClaude.LOGGER.info("[selftest] {} page rooms: {}", ok ? "ok" : "FAIL", what);
    }

    private static void stand(ServerPlayer player, Vec3 at, Vec3 look) {
        Vec3 way = look.subtract(at.add(0, player.getEyeHeight(), 0));
        player.teleportTo(player.serverLevel(), at.x, at.y + 0.05, at.z, (float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) Math.toDegrees(-Math.atan2(way.y, way.horizontalDistance())));
    }

    private static boolean done(ServerPlayer player, PageRoom room) {
        List<Puzzle.Step> way = room.puzzle().solve(room.state(), room.spot(player.position()));
        return way != null && way.isEmpty();
    }

    /** Something red from here: the ribbon, the edge, the fold, or the strip along the rim. */
    private static Vec3 red(PageRoom room, Vec3 at, Puzzle.Spot spot, int which) {
        double hinge = room.feet(new Puzzle.Spot(Puzzle.FRONT, 0, 0)).x - 3, side = at.x > hinge ? 1 : -1;
        if (spot.out() == Puzzle.SIZE) return new Vec3(hinge + side * 16.1, at.y + 1.5, at.z - 0.8);
        boolean first = Math.abs(at.x - hinge) < 5;
        return switch ((which + (first ? 1 : 0)) % 3) {
            case 0 -> new Vec3(hinge + side * 8.5, at.y - 0.05, at.z);
            case 1 -> new Vec3(hinge + side * 0.9, at.y + 1, at.z);
            default -> new Vec3(hinge + side * 13.5, at.y - 0.05, at.z);
        };
    }

    static void rooms(Map<String, PlacedButton> buttons) {
        BlockPos corner = PageRoomPlot.corner(PlaygroundBuilder.layout().boards().stream().filter(b -> b.station() instanceof PageRoomPlot).findFirst().orElseThrow().plot());
        for (int i = 0; i < Puzzle.ALL.size(); i++) {
            // The last one with a weapon in hand, which takes both mouse buttons for itself.
            if (i == Puzzle.ALL.size() - 1) press(buttons, buttons.keySet().stream().filter(key -> key.startsWith("guns/")).sorted().findFirst().orElse("guns"), 10);
            press(buttons, "page_rooms/room" + (i + 1), 60);
            // The whole room from above, then back into it.
            view(1, corner.getX(), corner.getY() + 19, corner.getZ() + 23, 180, 58, true);
            then(5, p -> PlaygroundSelfTest.closeUp = true);
            then(15, p -> PlaygroundSelfTest.closeUp = false);
            press(buttons, "page_rooms/room" + (i + 1), 60);
            solve(i + 1);
        }
    }

    private static void solve(int number) {
        int[] same = new int[1], steps = new int[1];
        Puzzle.State[] last = new Puzzle.State[1];
        double[] off = new double[1];
        for (int i = 0; i < TRIES; i++) {
            then(4, p -> {
                PlaygroundSelfTest.walk = "";
                PageRoom room = PageRoomPlot.room();
                if (room == null || !room.still() || done(p, room)) return;
                Puzzle.State state = room.state();
                if (!state.equals(last[0])) {
                    same[0] = 0;
                    steps[0]++;
                } else {
                    same[0]++;
                }
                last[0] = state;
                List<Puzzle.Step> way = room.puzzle().solve(state, room.spot(p.position()));
                if (way == null) {
                    result(false, number + ": no way on from " + state + ", standing in " + room.spot(p.position()));
                    return;
                }
                Puzzle.Step step = way.getFirst();
                KillClaude.LOGGER.info("[selftest] page rooms {}: {} to go, {}, at {}, parcels off by {}", number, way.size(), step, room.spot(p.position()), room.off());
                if (step.kind() == Puzzle.Kind.SHOVE) {
                    Vec3 at = room.feet(new Puzzle.Spot(step.at().side(), step.at().out() - step.out(), step.at().along() - step.along()));
                    stand(p, at, SableBridge.position(p.serverLevel(), room.body(step.at())));
                } else {
                    Vec3 at = room.feet(step.at());
                    stand(p, at, red(room, at, step.at(), same[0]));
                }
            });
            then(4, p -> {
                PageRoom room = PageRoomPlot.room();
                if (room == null || !room.still()) return;
                off[0] = Math.max(off[0], room.off());
                if (!done(p, room)) PlaygroundSelfTest.walk = "k";
            });
            then(12, p -> PlaygroundSelfTest.walk = "");
        }
        then(5, p -> {
            PageRoom room = PageRoomPlot.room();
            if (room == null) return;
            Puzzle.Spot rim = new Puzzle.Spot(Puzzle.up(room.state().over(), room.puzzle().eastDoor()), Puzzle.SIZE, 2);
            stand(p, room.feet(rim).add(0, 0, 1), room.feet(rim).add(room.puzzle().eastDoor() ? 9 : -9, 1.6, 1));
        });
        then(25, p -> PlaygroundSelfTest.walk = "w");
        then(5, p -> PlaygroundSelfTest.walk = "");
        then(10, p -> {
            PageRoom room = PageRoomPlot.room();
            result(room != null && room.open() && room.left(p) && off[0] < 0.2, number + ": " + (room != null && room.open() ? "open" : "shut") + " after " + (steps[0]) + " steps, parcels never further than " + off[0] + " from their cells, holding " + p.getMainHandItem());
        });
    }
}
