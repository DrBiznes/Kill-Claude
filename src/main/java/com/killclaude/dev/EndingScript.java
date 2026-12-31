package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.KillClaude;
import com.killclaude.rooms.content.parked.ending.arm.ArmEntity;
import com.killclaude.rooms.content.parked.ending.arm.ArmPlot;
import com.killclaude.rooms.content.parked.ending.drive.DrivePlot;
import com.killclaude.rooms.content.parked.ending.drive.GuardianRideEntity;
import com.killclaude.playground.BoardLayout.Board;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.world.Playground;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A Guardian driven through its walls and the arm run up, by a real client with real keys, for {@link PlaygroundSelfTest}. */
final class EndingScript {
    private EndingScript() {}

    private static void result(boolean ok, String what) {
        KillClaude.LOGGER.info("[selftest] {} ending: {}", ok ? "ok" : "FAIL", what);
    }

    private static Board board(String id) {
        return PlaygroundBuilder.layout().boards().stream().filter(b -> b.station().id().equals(id)).findFirst().orElseThrow();
    }

    /** In front of its gate. */
    static void visit(String id) {
        Board board = board(id);
        BlockPos front = board.front().relative(board.facing(), 5);
        PlaygroundSelfTest.view(60, front.getX() + 0.5, Playground.STAND_Y, front.getZ() + 0.5, board.facing().getOpposite().toYRot(), 0, false);
    }

    static void ending(Map<String, PlacedButton> buttons) {
        BlockPos street = board("drive").plot().origin();
        visit("drive");
        press(buttons, "drive/king", 20);
        then(0, p -> result(GuardianRideEntity.isDriving(p), "at the controls, holding " + p.getMainHandItem().getItem()));
        keys("w", 14);
        then(0, p -> result(p.getZ() - street.getZ() > 8 && p.getZ() - street.getZ() < DrivePlot.WALLS[0], "walked to the first wall: " + (p.getZ() - street.getZ())));
        // Two punches with the left button, then on through the hole.
        keys("1", 15);
        keys("w", 14);
        keys("1", 15);
        keys("w", 22);
        then(0, p -> result(p.getZ() - street.getZ() > DrivePlot.WALLS[0] + 2, "through the first wall: " + (p.getZ() - street.getZ())));
        keys("k", 30);
        then(0, p -> result(p.getZ() - street.getZ() > DrivePlot.WALLS[1] + 2, "charged through the second: " + (p.getZ() - street.getZ())));
        double[] top = new double[1];
        then(0, p -> top[0] = p.getY());
        then(6, p -> PlaygroundSelfTest.walk = "wj");
        then(4, p -> top[0] = Math.max(0, p.getY() - top[0]));
        then(30, p -> PlaygroundSelfTest.walk = "");
        then(0, p -> result(top[0] > 1.5, "hopped, " + top[0] + " up on the way"));
        keys("s", 12);
        keys("1", 15);
        keys("w", 14);
        keys("1", 15);
        // The steps are at 55 to 61, and behind them the street ends.
        for (int i = 0; i < 60; i++) then(0, p -> PlaygroundSelfTest.walk = p.getZ() - street.getZ() < 58.5 ? "w" : "");
        then(0, p -> {
            double z = p.getZ() - street.getZ(), y = p.getVehicle() == null ? -1 : p.getVehicle().getY() - street.getY();
            result(z > 57 && y > 2.5, "to the end and up both steps: " + z + ", " + y);
        });
        keys("c", 15);
        then(0, p -> result(!p.isPassenger(), "out again"));

        Vec3 yard = Vec3.atLowerCornerOf(board("arm").plot().origin()), shoulder = yard.add(ArmPlot.SHOULDER);
        visit("arm");
        press(buttons, "arm/start", 5);
        then(10, p -> look(p, shoulder.add(0, 5, 0)));
        then(60, p -> {});
        // Out of the strip while it is lit, back when it lies.
        then(30, p -> look(p, p.position().add(-6, 1, 0)));
        keys("w", 26);
        float[] health = new float[1];
        then(0, p -> health[0] = p.getHealth());
        then(10, p -> look(p, shoulder.add(0, 5, 0)));
        then(0, p -> result(arm(p) != null && arm(p).state() == ArmEntity.State.RESTING, "the arm is " + (arm(p) == null ? "gone" : arm(p).state())));
        then(2, p -> {
            ArmEntity arm = arm(p);
            if (arm == null) return;
            Vec3 foot = arm.ramp().foot().add(Vec3.directionFromRotation(0, arm.getYRot()).scale(1.5));
            p.teleportTo(p.serverLevel(), foot.x, foot.y, foot.z, Set.of(), arm.getYRot() + 180, 0);
        });
        keys("w", 115);
        then(0, p -> {
            double up = p.getY() - yard.y;
            result(up > 9.5, "ran up the arm to " + up + ", health " + health[0] + " to " + p.getHealth());
        });
        then(80, p -> {});
        then(0, p -> result(p.getY() - yard.y < 1, "thrown off when it lifts, now at " + (p.getY() - yard.y) + ", arm " + (arm(p) == null ? "gone" : arm(p).state())));
        press(buttons, "arm/stop", 10);
        then(0, p -> {
            BlockPos corner = board("arm").plot().origin();
            boolean left = BlockPos.betweenClosedStream(corner, corner.offset(40, 14, 45)).anyMatch(at -> !p.serverLevel().getBlockState(at).isAir());
            result(!left, "nothing firm is left behind");
        });
    }

    /** Cold Storage's final boss down the street: a punch, a charge, a jump, and out. */
    static void machines(Map<String, PlacedButton> buttons) {
        BlockPos street = board("drive").plot().origin();
        for (String machine : new String[] {"thermostat"}) {
            then(0, p -> PlaygroundSelfTest.closeUp = false);
            visit("drive");
            press(buttons, "drive/" + machine, 20);
            then(0, p -> result(GuardianRideEntity.isDriving(p) && ((GuardianRideEntity) p.getVehicle()).machine().boss.getPath().equals(machine), "at the controls of the " + machine));
            then(0, p -> PlaygroundSelfTest.closeUp = true);
            keys("w", 14);
            keys("1", 15);
            keys("w", 14);
            keys("1", 15);
            keys("w", 22);
            then(0, p -> result(p.getZ() - street.getZ() > DrivePlot.WALLS[0] + 2, "through the first wall: " + (p.getZ() - street.getZ())));
            keys("k", 30);
            then(0, p -> result(p.getZ() - street.getZ() > DrivePlot.WALLS[1] + 2, "charged through the second: " + (p.getZ() - street.getZ())));
            keys("j", 4);
            then(30, p -> {});
            keys("c", 15);
            then(0, p -> result(!p.isPassenger(), "out again"));
        }
        then(0, p -> PlaygroundSelfTest.closeUp = false);
    }

    private static ArmEntity arm(ServerPlayer player) {
        return player.serverLevel().getEntitiesOfClass(ArmEntity.class, new AABB(player.blockPosition()).inflate(60)).stream().findFirst().orElse(null);
    }

    static void look(ServerPlayer player, Vec3 at) {
        Vec3 way = at.subtract(player.getEyePosition());
        player.teleportTo(player.serverLevel(), player.getX(), player.getY(), player.getZ(), Set.of(), (float) Math.toDegrees(Math.atan2(-way.x, way.z)),
                (float) Math.toDegrees(-Math.atan2(way.y, way.horizontalDistance())));
    }

    /** Holds keys for a while and lets go. 1 is a click with the left button. */
    private static void keys(String keys, int ticks) {
        then(ticks, p -> PlaygroundSelfTest.walk = keys);
        then(3, p -> PlaygroundSelfTest.walk = "");
    }
}
