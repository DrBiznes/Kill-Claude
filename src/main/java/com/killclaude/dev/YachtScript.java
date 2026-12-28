package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.KillClaude;
import com.killclaude.combat.arsenal.ActionItem;
import com.killclaude.combat.melee.MeleeItem;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.yacht.Jetty;
import com.killclaude.physics.yacht.Sailing;
import com.killclaude.physics.yacht.Yacht;
import com.killclaude.physics.yacht.YachtPlot;
import com.killclaude.playground.BoardLayout.Board;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundBuilder;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The sand yacht, ridden by a real client, for {@link PlaygroundSelfTest}. */
final class YachtScript {
    private YachtScript() {}

    private static void result(boolean ok, String what) {
        KillClaude.LOGGER.info("[selftest] {} yacht: {}", ok ? "ok" : "FAIL", what);
    }

    private static String state(ServerPlayer player) {
        Sailing at = YachtPlot.yacht(player.serverLevel()).sailing();
        return "along " + at.along() + ", speed " + at.speed() + ", sail " + at.sail() + ", sent " + at.sent();
    }

    /** At the winch, from a step behind it, without moving on the deck. */
    private static void look(ServerPlayer player) {
        Yacht yacht = YachtPlot.yacht(player.serverLevel());
        Vec3 way = com.killclaude.physics.SableBridge.toWorld(player.serverLevel(), yacht.winch().getCenter()).subtract(player.getEyePosition());
        player.teleportTo(player.serverLevel(), player.getX(), player.getY(), player.getZ(), (float) Math.toDegrees(Math.atan2(-way.x, way.z)),
                (float) Math.toDegrees(-Math.atan2(way.y, way.horizontalDistance())));
    }

    private static void click(ServerPlayer player, BlockPos pos) {
        player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(pos.getCenter(), Direction.UP, pos, false));
    }

    static void yacht(Map<String, PlacedButton> buttons) {
        Board board = PlaygroundBuilder.layout().boards().stream().filter(b -> b.station().id().equals("yacht")).findFirst().orElseThrow();
        BlockPos above = board.plot().at(-6, 26, -8);
        view(120, above.getX(), above.getY(), above.getZ(), -40, 32, true);
        then(0, p -> {
            var way = YachtPlot.rut(board.plot()).inTheWay(p.serverLevel());
            result(way.isEmpty(), "in the way: " + way + ", the plot starts at " + board.plot().origin().toShortString());
        });
        press(buttons, "yacht/ride", 40);
        then(0, p -> result(YachtPlot.yacht(p.serverLevel()) != null && YachtPlot.yacht(p.serverLevel()).crew(p.serverLevel()).contains(p), "on the deck at the start"));
        // The real mouse button on the winch, with whatever is in hand: once lying still, once under way.
        for (int click = 1; click <= 2; click++) {
            int want = click;
            then(5, p -> look(p));
            then(3, p -> PlaygroundSelfTest.walk = "u");
            then(20, p -> PlaygroundSelfTest.walk = "");
            then(0, p -> {
                int sail = YachtPlot.yacht(p.serverLevel()).sailing().sail();
                result(sail == want, "right click " + want + " on the winch, holding " + p.getMainHandItem().getItem() + ": sail " + sail);
            });
        }
        // Each sail for 26 seconds, without a key: whoever stands on the deck stays there.
        int[] off = new int[1];
        double[] fastest = new double[1];
        for (int sail = 1; sail <= Sailing.FULL; sail++) {
            int step = sail;
            press(buttons, "yacht/ride", 40);
            then(5, p -> p.teleportTo(p.serverLevel(), p.getX() - 1, p.getY(), p.getZ() + 1, 0, 8));
            then(5, p -> {
                off[0] = 0;
                fastest[0] = 0;
                });
            for (int i = 0; i < step; i++) then(10, p -> click(p, YachtPlot.yacht(p.serverLevel()).winch()));
            for (int i = 0; i < 26; i++) {
                then(20, p -> {
                    Yacht yacht = YachtPlot.yacht(p.serverLevel());
                    if (!yacht.crew(p.serverLevel()).contains(p)) off[0]++;
                    KillClaude.LOGGER.info("[selftest] yacht: on deck {}, along {}, speed {}, flies {}, tracked {}", yacht.onDeck(p.serverLevel(), p.position()), yacht.sailing().along(),
                            yacht.sailing().speed(), yacht.sailing().flies(), com.killclaude.physics.SableBridge.bodyUnder(p) != null);
                    fastest[0] = Math.max(fastest[0], yacht.sailing().speed());
                });
            }
            then(0, p -> result(off[0] == 0 && YachtPlot.yacht(p.serverLevel()).sailing().sail() == step,
                    "sail " + step + ": off the deck in " + off[0] + " of 26 looks, fastest " + fastest[0]));
        }
        // Gone overboard: it sails home alone.
        then(5, p -> {
            Vec3 spot = Vec3.atBottomCenterOf(board.plot().at(30, 15, 37));
            p.teleportTo(p.serverLevel(), spot.x, spot.y, spot.z, 90, 22);
        });
        for (int i = 0; i < 7; i++) then(100, p -> KillClaude.LOGGER.info("[selftest] yacht alone: {}", state(p)));
        then(0, p -> result(YachtPlot.yacht(p.serverLevel()).sailing().liesAt(0), "home by itself: " + state(p)));
        press(buttons, "yacht/second", 20);
        then(0, p -> click(p, com.killclaude.physics.yacht.Jetty.bell(YachtPlot.rut(board.plot()), 1)));
        then(400, p -> {});
        then(0, p -> result(YachtPlot.yacht(p.serverLevel()).sailing().liesAt(1), "comes when the bell is rung: " + state(p)));
        press(buttons, "yacht/reset", 40);
        then(0, p -> result(YachtPlot.yacht(p.serverLevel()).sailing().liesAt(0), "reset"));
    }

    /** Full sail round the loop until all three crates are on the rope, a look back at them, and to a landing with them. */
    static void tow(Map<String, PlacedButton> buttons) {
        view(60, PlaygroundBuilder.layout().boards().stream().filter(b -> b.station().id().equals("yacht")).findFirst().orElseThrow().plot().at(47, 20, 37).getX(), 90, 400, 0, 20, true);
        press(buttons, "yacht/ride", 60);
        for (int i = 0; i < Sailing.FULL; i++) then(10, p -> click(p, YachtPlot.yacht(p.serverLevel()).winch()));
        int[] far = new int[2];
        for (int i = 0; i < 50; i++) {
            then(10, p -> {
                Yacht yacht = YachtPlot.yacht(p.serverLevel());
                List<Vec3> crates = yacht.towedAt(p.serverLevel());
                Vec3 last = SableBridge.toWorld(p.serverLevel(), yacht.winch().getCenter());
                StringBuilder gaps = new StringBuilder();
                for (Vec3 at : crates) {
                    gaps.append(String.format(java.util.Locale.ROOT, " %.1f", at.distanceTo(last)));
                    if (at.distanceTo(last) > 20) far[0]++;
                    last = at;
                }
                if (!yacht.crew(p.serverLevel()).contains(p)) far[1]++;
                KillClaude.LOGGER.info("[selftest] yacht: along {}, speed {}, crates{}, on deck {}, health {}", yacht.sailing().along(), yacht.sailing().speed(), gaps, yacht.onDeck(p.serverLevel(), p.position()), p.getHealth());
                if (!crates.isEmpty()) PlaygroundSelfTest.aimAt = crates::getFirst;
            });
        }
        then(0, p -> result(YachtPlot.yacht(p.serverLevel()).towed().size() == 3 && far[0] < 5 && far[1] == 0,
                "on the rope: " + YachtPlot.yacht(p.serverLevel()).towed() + ", too far behind in " + far[0] + " looks, off the deck in " + far[1]));
        then(0, p -> click(p, YachtPlot.yacht(p.serverLevel()).winch()));
        for (int i = 0; i < 12; i++) then(20, p -> KillClaude.LOGGER.info("[selftest] yacht stops: {}, towed {}, health {}", state(p), YachtPlot.yacht(p.serverLevel()).towed(), p.getHealth()));
        then(0, p -> {
            PlaygroundSelfTest.aimAt = null;
            Yacht yacht = YachtPlot.yacht(p.serverLevel());
            result(yacht.towed().isEmpty() && yacht.crew(p.serverLevel()).contains(p) && p.getHealth() >= p.getMaxHealth() - 1, "the crates break open at a landing, health " + p.getHealth());
        });
    }

    /** The winch and a landing's bell with the real mouse button and each kind of weapon in hand, which take that button for themselves. */
    static void armed(Map<String, PlacedButton> buttons) {
        Board board = PlaygroundBuilder.layout().boards().stream().filter(b -> b.station().id().equals("yacht")).findFirst().orElseThrow();
        view(60, board.plot().at(-6, 26, -8).getX(), 90, 400, 0, 20, true);
        press(buttons, buttons.keySet().stream().filter(key -> key.startsWith("guns/")).sorted().findFirst().orElseThrow(), 20);
        for (Predicate<Item> kind : List.<Predicate<Item>>of(item -> item == null, item -> item instanceof MeleeItem, item -> item instanceof ActionItem action && !(item instanceof MeleeItem) && action.hasSecondary())) {
            then(0, p -> BuiltInRegistries.ITEM.stream().filter(kind).findFirst().ifPresent(item -> p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item))));
            press(buttons, "yacht/ride", 60);
            then(5, p -> look(p));
            then(5, p -> PlaygroundSelfTest.walk = "u");
            then(40, p -> PlaygroundSelfTest.walk = "");
            then(0, p -> {
                int sail = YachtPlot.yacht(p.serverLevel()).sailing().sail();
                result(sail == 1, "the winch, held for two seconds with " + p.getMainHandItem().getItem() + ": sail " + sail);
            });
            press(buttons, "yacht/reset", 60);
            press(buttons, "yacht/second", 20);
            then(10, p -> {
                Vec3 bell = Jetty.bell(YachtPlot.rut(board.plot()), 1).getCenter(), way = bell.subtract(p.getEyePosition());
                Vec3 at = bell.subtract(new Vec3(way.x, 0, way.z).normalize().scale(2));
                p.teleportTo(p.serverLevel(), at.x, p.getY(), at.z, (float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) Math.toDegrees(-Math.atan2(bell.y - p.getEyeY(), 2)));
            });
            then(10, p -> PlaygroundSelfTest.walk = "u");
            then(4, p -> PlaygroundSelfTest.walk = "");
            then(20, p -> result(YachtPlot.yacht(p.serverLevel()).sailing().sent(), "the bell, clicked with " + p.getMainHandItem().getItem() + ": " + state(p)));
        }
        press(buttons, "yacht/reset", 20);
    }
}
