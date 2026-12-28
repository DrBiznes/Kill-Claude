package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.arsenal.ActionServer;
import com.killclaude.combat.arsenal.ArsenalInputPayload;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.physics.GrabController;
import com.killclaude.physics.PhysicsModule;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.PhysicsTuning;
import com.killclaude.physics.SableBridge;
import com.killclaude.playground.BoardLayout.Board;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.Yards;
import com.killclaude.rooms.content.onboarding.Terraces;
import com.killclaude.world.Playground;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Physics objects, platforms that carry the player, the chairlift and Tool Use, for {@link PlaygroundSelfTest}. */
final class PhysicsScripts {
    private PhysicsScripts() {}

    /** Lets the lift of the playground carry the player to the top and back, then goes to the ones on The Terraces. */
    static void chairlift(Map<String, PlacedButton> buttons) {
        Board board = PlaygroundBuilder.layout().boards().stream().filter(b -> b.station().id().equals("chairlift")).findFirst().orElseThrow();
        BlockPos front = buttons.get("chairlift/ride").buttonPos().relative(board.facing(), 6);
        view(80, front.getX() + 0.5, Playground.STAND_Y, front.getZ() + 0.5, board.facing().getOpposite().toYRot(), -15, false);
        BlockPos side = board.plot().at(-14, 8, 14);
        view(80, side.getX(), side.getY(), side.getZ(), -70, 5, true);
        // Close to the lower station, for the chairs themselves.
        BlockPos near = board.plot().at(11, 0, 12);
        view(100, near.getX(), near.getY(), near.getZ(), 145, 5, true);
        double[] from = new double[1];
        for (String ride : new String[] {"ride", "down"}) {
            press(buttons, "chairlift/" + ride, 5);
            then(320, player -> from[0] = player.getY());
            then(5, player -> {
                double rise = player.getY() - from[0];
                boolean there = !player.isPassenger() && Math.abs(Math.abs(rise) - 10) < 1.5 && rise > 0 == ride.equals("ride");
                int lifts = player.serverLevel().getEntities(com.killclaude.rooms.lift.LiftModule.CHAIRLIFT.get(), e -> true).size();
                KillClaude.LOGGER.info("[selftest] {} chairlift {}: rose {}, {} lift(s)", there && lifts == 1 ? "ok" : "FAIL", ride, rise, lifts);
            });
        }
        press(buttons, "chairlift/terraces", 400);
        then(5, player -> KillClaude.LOGGER.info("[selftest] {} the button leads to {} {}", player.level().dimension() == KcIds.RUN ? "ok" : "FAIL",
                player.level().dimension().location(), player.position()));
    }

    /**
     * Tool Use as a real player (M1c slices 1 and 2): the button hands over the item, then the same
     * input edges the client sends grab a crate, hold it, throw it at the yard's Tokens, and shove a
     * second crate. Positions are in the physics yard, east of where loose props land.
     */
    static void toolUse(Map<String, PlacedButton> buttons) {
        double y = Playground.STAND_Y;
        double dropX = Yards.PROP_DROP.getX() + 0.5, dropZ = Yards.PROP_DROP.getZ() + 0.5;
        press(buttons, "physics/clear_bodies", 10);
        press(buttons, "physics/tool_use", 10);
        then(0, player -> {
            boolean held = player.getMainHandItem().is(PhysicsModule.TOOL_USE.get());
            if (held) KillClaude.LOGGER.info("[selftest] PASS physics/tool_use: Tool Use is in the main hand");
            else KillClaude.LOGGER.error("[selftest] FAIL physics/tool_use: main hand holds {}", player.getMainHandItem());
        });
        press(buttons, "physics/crate", 40);
        // Five blocks east of the crate, looking down at it.
        view(20, dropX + 5.0, y, dropZ, 90, 12.5f, false);
        UUID[] crate = {null};
        then(10, player -> {
            ActionServer.onInput(new ArsenalInputPayload(true, true), player);
            crate[0] = GrabController.held(player);
            if (crate[0] != null) KillClaude.LOGGER.info("[selftest] PASS tool use grab: holding a crate of mass {}", SableBridge.mass(player.serverLevel(), crate[0]));
            else KillClaude.LOGGER.error("[selftest] FAIL tool use grab: nothing grabbed; bodies: {}", SableBridge.describe(player.serverLevel()));
        });
        then(40, player -> player.teleportTo(player.serverLevel(), player.getX(), player.getY(), player.getZ(), Set.of(), 90f, 0f));
        then(0, player -> {
            if (crate[0] == null) return;
            Vec3 at = SableBridge.position(player.serverLevel(), crate[0]);
            Vec3 point = player.getEyePosition().add(player.getLookAngle().scale(PhysicsTuning.HOLD_DISTANCE));
            double gap = at == null ? -1 : at.distanceTo(point);
            if (at != null && gap < 0.8) KillClaude.LOGGER.info("[selftest] PASS tool use hold: crate {} from the hold point", String.format("%.2f", gap));
            else KillClaude.LOGGER.error("[selftest] FAIL tool use hold: crate at {}, hold point {}, gap {}", at, point, gap);
        });
        press(buttons, "physics/targets", 30);
        Vec3[] before = {null};
        then(15, player -> {
            if (crate[0] == null) return;
            before[0] = SableBridge.position(player.serverLevel(), crate[0]);
            ActionServer.onInput(new ArsenalInputPayload(false, true), player);
            ActionServer.onInput(new ArsenalInputPayload(false, false), player);
            ActionServer.onInput(new ArsenalInputPayload(true, false), player);
        });
        then(25, player -> {
            if (crate[0] == null || before[0] == null) return;
            Vec3 at = SableBridge.position(player.serverLevel(), crate[0]);
            double flown = at == null ? -1 : before[0].x - at.x;
            boolean released = GrabController.held(player) == null;
            if (released && flown > 3.0) KillClaude.LOGGER.info("[selftest] PASS tool use throw: the crate flew {} blocks west", String.format("%.1f", flown));
            else KillClaude.LOGGER.error("[selftest] FAIL tool use throw: released {}, flew {} (now at {})", released, flown, at);
        });
        press(buttons, "fight/clear", 10);
        press(buttons, "physics/clear_bodies", 10);

        // Shove: a fresh crate two blocks ahead, nothing held.
        press(buttons, "physics/crate", 40);
        view(20, dropX + 2.2, y, dropZ, 90, 25f, false);
        UUID[] second = {null};
        then(15, player -> {
            var bodies = PhysicsRegistry.bodies(player.serverLevel(), PlaygroundBuilder.OWNER_PROPS);
            second[0] = bodies.isEmpty() ? null : bodies.get(0);
            before[0] = second[0] == null ? null : SableBridge.position(player.serverLevel(), second[0]);
            ActionServer.onInput(new ArsenalInputPayload(false, true), player);
            ActionServer.onInput(new ArsenalInputPayload(false, false), player);
        });
        then(10, player -> {
            Vec3 at = second[0] == null ? null : SableBridge.position(player.serverLevel(), second[0]);
            double slid = at == null || before[0] == null ? -1 : before[0].x - at.x;
            if (slid > 0.5) KillClaude.LOGGER.info("[selftest] PASS tool use shove: the crate went {} blocks west", String.format("%.1f", slid));
            else KillClaude.LOGGER.error("[selftest] FAIL tool use shove: the crate moved {} (now at {})", slid, at);
        });
        press(buttons, "physics/clear_bodies", 10);
    }

    static UUID platform(ServerLevel level, String id) {
        var bodies = PhysicsRegistry.bodies(level, PlaygroundBuilder.OWNER_PLATFORMS + "/" + id);
        return bodies.isEmpty() ? null : bodies.get(0);
    }

    /** Puts the player on a platform's deck, on foot, {@code dx}/{@code dz} from its centre. */
    static boolean standOn(ServerPlayer player, String id, double dx, double dz) {
        ServerLevel level = player.serverLevel();
        UUID deck = platform(level, id);
        Vec3 at = deck == null ? null : SableBridge.position(level, deck);
        if (at == null) {
            KillClaude.LOGGER.error("[selftest] FAIL no {} platform to stand on", id);
            return false;
        }
        player.setGameMode(GameType.ADVENTURE);
        player.teleportTo(level, at.x + dx, at.y + 0.55, at.z + dz, Set.of(), 0f, 20f);
        return true;
    }

    /**
     * Rides a platform for five seconds as the real client player and reports how far the deck went,
     * how far the player went, and how much the player slipped on the deck. This is the coarse answer
     * to "do players ride platforms"; how it feels still needs a person.
     */
    static void ride(String id, double dx, double dz) {
        Vec3[] start = new Vec3[2];
        then(30, player -> standOn(player, id, dx, dz));
        then(100, player -> {
            UUID deck = platform(player.serverLevel(), id);
            start[0] = deck == null ? null : SableBridge.position(player.serverLevel(), deck);
            start[1] = player.position();
        });
        then(5, player -> {
            ServerLevel level = player.serverLevel();
            UUID deck = platform(level, id);
            Vec3 deckNow = deck == null ? null : SableBridge.position(level, deck);
            if (deckNow == null || start[0] == null) {
                KillClaude.LOGGER.error("[selftest] FAIL ride {}: the platform is gone", id);
                return;
            }
            Vec3 before = start[1].subtract(start[0]);
            Vec3 after = player.position().subtract(deckNow);
            // On a turntable the offset turns with the deck: compare its length, not its direction.
            double slip = Math.abs(after.horizontalDistance() - before.horizontalDistance()) + Math.abs(after.y - before.y);
            double carried = player.position().distanceTo(start[1]);
            boolean tracking = deck.equals(SableBridge.bodyUnder(player));
            boolean ok = slip < 0.75 && carried > 0.75;
            String line = String.format(java.util.Locale.ROOT, "ride %s: deck moved %.2f, player carried %.2f, slip %.2f, on ground %s, tracking body %s",
                    id, deckNow.distanceTo(start[0]), carried, slip, player.onGround(), tracking);
            if (ok) KillClaude.LOGGER.info("[selftest] PASS {}", line);
            else KillClaude.LOGGER.error("[selftest] FAIL {}", line);
        });
    }

    static void logCargo(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        UUID deck = platform(level, "shuttle");
        Vec3 deckAt = deck == null ? null : SableBridge.position(level, deck);
        int on = 0, total = 0;
        for (UUID crate : PhysicsRegistry.bodies(level, PlaygroundBuilder.OWNER_PLATFORMS + "/cargo")) {
            Vec3 at = SableBridge.position(level, crate);
            total++;
            if (deckAt != null && at != null && Math.abs(at.x - deckAt.x) < 2.6 && Math.abs(at.z - deckAt.z) < 2.6 && at.y > deckAt.y) on++;
        }
        KillClaude.LOGGER.info("[selftest] cargo: {} of {} crates still on the shuttle after 8 s (deck at {}, tilt {})", on, total, deckAt,
                deck == null ? 0 : SableBridge.tilt(level, deck));
    }

    static void logFight(ServerPlayer player, float healthBefore) {
        ServerLevel level = player.serverLevel();
        UUID deck = platform(level, "shuttle");
        Vec3 deckAt = deck == null ? null : SableBridge.position(level, deck);
        int alive = 0, onDeck = 0;
        double nearest = Double.MAX_VALUE;
        for (Entity entity : level.getAllEntities()) {
            if (!(entity instanceof KcEnemy) || !entity.isAlive()) continue;
            alive++;
            nearest = Math.min(nearest, entity.distanceTo(player));
            if (deckAt != null && Math.abs(entity.getX() - deckAt.x) < 2.8 && Math.abs(entity.getZ() - deckAt.z) < 2.8
                    && Math.abs(entity.getY() - (deckAt.y + 0.5)) < 0.6) onDeck++;
        }
        boolean playerOnDeck = deckAt != null && Math.abs(player.getX() - deckAt.x) < 2.8 && Math.abs(player.getZ() - deckAt.z) < 2.8
                && Math.abs(player.getY() - (deckAt.y + 0.5)) < 0.6;
        KillClaude.LOGGER.info("[selftest] fight on the shuttle: {} Tokens alive, {} on the deck, nearest {} from the player, player on deck {}, health {} -> {}",
                alive, onDeck, alive == 0 ? "-" : String.format(java.util.Locale.ROOT, "%.2f", nearest), playerOnDeck, healthBefore, player.getHealth());
    }

    static void logFloat(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        double floor = Yards.TANK_MIN.getY();
        double surface = floor + Yards.TANK_DEPTH;
        for (UUID body : PhysicsRegistry.bodies(level, PlaygroundBuilder.OWNER_PLATFORMS + "/float")) {
            Vec3 at = SableBridge.position(level, body);
            KillClaude.LOGGER.info("[selftest] float: body of mass {} rests with its centre at y {} (tank floor {}, water surface {})",
                    SableBridge.mass(level, body), at == null ? "gone" : String.format(java.util.Locale.ROOT, "%.2f", at.y), floor, surface);
        }
    }

    static void logBodies(ServerPlayer player) {
        var lines = SableBridge.describe(player.serverLevel());
        KillClaude.LOGGER.info("[selftest] {} physics bodies", lines.size());
        for (String line : lines) KillClaude.LOGGER.info("[selftest]   {}", line);
    }
}
