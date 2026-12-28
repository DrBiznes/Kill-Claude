package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.KillClaude;
import com.killclaude.physics.PhysicsProps;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.page.Page;
import com.killclaude.physics.page.PagePlot;
import com.killclaude.playground.BoardLayout.Board;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundBuilder;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The turning page, ridden by a real client, for {@link PlaygroundSelfTest}. */
final class PageScript {
    private PageScript() {}

    private static BlockPos corner;

    private static void result(boolean ok, String what) {
        KillClaude.LOGGER.info("[selftest] {} page: {}", ok ? "ok" : "FAIL", what);
    }

    /** Out from the hinge (west is less than 0), up from the paper, along the hinge. */
    private static Vec3 on(Vec3 at) {
        return at.subtract(corner.getX(), corner.getY(), corner.getZ());
    }

    private static String say(Vec3 at) {
        return at == null ? "gone" : String.format(Locale.ROOT, "%.2f %.2f %.2f", at.x, at.y, at.z);
    }

    private static List<UUID> things(ServerLevel level) {
        return PhysicsRegistry.bodies(level, PagePlot.OWNER).stream().filter(id -> Page.of(id) == null).toList();
    }

    private static String where(ServerLevel level) {
        StringBuilder out = new StringBuilder();
        for (UUID id : things(level)) out.append(" [").append(say(on(SableBridge.position(level, id)))).append(']');
        return out.toString();
    }

    private static void at(ServerPlayer player, double out, double up, double along, float yaw, float pitch) {
        player.teleportTo(player.serverLevel(), corner.getX() + out, corner.getY() + up, corner.getZ() + along, yaw, pitch);
    }

    /** Turns it and looks where whoever stands at this place comes down. */
    private static void ride(double out, double along, boolean rides) {
        double[] high = new double[1];
        int[] tick = new int[1];
        then(10, p -> {
            Page page = PagePlot.page(p.serverLevel());
            boolean onLeaf = out > 0 != page.over();
            at(p, out, onLeaf ? 1.1 : 0.1, along, out > 0 ? 90 : -90, 15);
        });
        then(15, p -> {
            high[0] = tick[0] = 0;
            KillClaude.LOGGER.info("[selftest] page: before, me {}, things{}", say(on(p.position())), where(p.serverLevel()));
            PagePlot.page(p.serverLevel()).turn(p.serverLevel());
        });
        for (int i = 0; i < 46; i++) then(1, p -> {
            high[0] = Math.max(high[0], on(p.position()).y);
            if (tick[0]++ % 6 == 0) KillClaude.LOGGER.info("[selftest] page: me {}", say(on(p.position())));
        });
        then(20, p -> {
            Vec3 me = on(p.position());
            double want = rides ? -out : out;
            result(Math.abs(me.x - want) < 1 && Math.abs(me.z - along) < 1 && me.y > 0.9 && me.y < 1.4,
                    "from " + out + " " + along + " came down at " + say(me) + ", wanted " + want + ", highest " + say(new Vec3(0, high[0], 0)) + ", hp " + p.getHealth() + ", things" + where(p.serverLevel()));
        });
    }

    private static void tokens(ServerPlayer player, String when) {
        KillClaude.LOGGER.info("[selftest] page: Tokens {} {}", when, player.serverLevel().getEntitiesOfClass(Mob.class, new AABB(corner).inflate(40)).stream().map(m -> say(on(m.position())) + " hp " + m.getHealth()).toList());
    }

    static void page(Map<String, PlacedButton> buttons) {
        Board board = PlaygroundBuilder.layout().boards().stream().filter(b -> b.station().id().equals("page")).findFirst().orElseThrow();
        corner = PagePlot.corner(board.plot());
        view(20, corner.getX() - 6, corner.getY() + 17, corner.getZ() - 16, -15, 38, true);
        press(buttons, "page/reset", 60);
        then(0, p -> result(PagePlot.page(p.serverLevel()) != null && things(p.serverLevel()).size() == 7, "things on it: " + where(p.serverLevel())));
        // Seen from above, over and back: five pictures a second.
        for (int way = 0; way < 2; way++) {
            then(5, p -> PlaygroundSelfTest.closeUp = true);
            press(buttons, "page/turn", 95);
            then(0, p -> {
                Page page = PagePlot.page(p.serverLevel());
                result(page.lies(), "over " + page.over() + ", pressed " + page.pressedNow() + ", things" + where(p.serverLevel()));
            });
            then(5, p -> PlaygroundSelfTest.closeUp = false);
        }
        press(buttons, "page/ride", 30);
        then(0, p -> PlaygroundSelfTest.closeUp = true);
        ride(6, 6.5, true);
        then(0, p -> PlaygroundSelfTest.closeUp = false);
        ride(-13, 8, true);
        ride(13, 1, true);
        ride(-3, 14, true);
        // Under it where it comes down, and on the fold.
        ride(-8, 7.5, false);
        ride(0, 4, false);
        // The puzzle: the crate where the gold will be.
        press(buttons, "page/reset", 40);
        then(0, p -> {
            Page page = PagePlot.page(p.serverLevel());
            SableBridge.remove(p.serverLevel(), things(p.serverLevel()));
            page.put(p.serverLevel(), PagePlot.prop(PhysicsProps.CRATE), Vec3.atLowerCornerOf(corner).add(9.5, 1.2, 11.5));
        });
        view(10, corner.getX() + 4, corner.getY() + 13, corner.getZ() - 10, 30, 35, true);
        press(buttons, "page/turn", 170);
        then(0, p -> result(PagePlot.page(p.serverLevel()).won(), "the crate on the gold: " + where(p.serverLevel())));
        // On enemies, from the tab.
        press(buttons, "page/reset", 40);
        press(buttons, "page/guests", 30);
        then(0, p -> tokens(p, "before"));
        view(1, corner.getX() + 2, corner.getY() + 9, corner.getZ() - 11, 0, 30, true);
        then(0, p -> PlaygroundSelfTest.closeUp = true);
        press(buttons, "page/turn", 62);
        then(0, p -> tokens(p, "after"));
        then(0, p -> PlaygroundSelfTest.closeUp = false);
    }
}
