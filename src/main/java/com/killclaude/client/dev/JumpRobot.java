package com.killclaude.client.dev;

import com.killclaude.KillClaude;
import com.killclaude.client.ClientCombatState;
import com.killclaude.world.PlaygroundBuilder;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Presses the real movement keys for {@link com.killclaude.dev.PlaygroundSelfTest}'s jump tests and logs how far each jump goes. */
final class JumpRobot {
    private JumpRobot() {}

    private static String doing;
    static boolean back;
    private static boolean fell;
    private static boolean wasOnGround;
    private static int offRope, airTicks, groundTicks, jumps, pad;
    private static double top;
    private static Vec3 from = Vec3.ZERO;

    /** End of a client tick: the keys set here are read in the next. */
    static void tick(Minecraft mc, String how) {
        LocalPlayer player = mc.player;
        if (how == null) {
            if (doing != null) {
                keys(mc, false, false);
                mc.options.keyShift.setDown(false);
            }
            doing = null;
            back = false;
            return;
        }
        if (!how.equals(doing)) {
            doing = how;
            airTicks = groundTicks = jumps = 0;
            pad = 1;
            fell = false;
            offRope = 0;
            if (how.equals("rope")) {
                wasOnGround = false;
                from = player.position();
            }
            wasOnGround = true;
            back = false;
        }
        boolean ground = player.onGround();
        Vec3 at = player.position();
        double speed = player.getDeltaMovement().horizontalDistance();
        if (wasOnGround && !ground) {
            from = new Vec3(player.xo, player.yo, player.zo);
            top = 0;
            airTicks = 0;
        }
        top = Math.max(top, at.y - from.y);
        if (ground && !wasOnGround) {
            jumps++;
            KillClaude.LOGGER.info(String.format(Locale.ROOT, "[selftest] jump %s %d: %.1f blocks, %d ticks, %.2f high, lands at speed %.2f, from %.1f %.1f %.1f to %.1f %.1f %.1f",
                    how, jumps, at.subtract(from).horizontalDistance(), airTicks + 1, top, speed, from.x, from.y, from.z, at.x, at.y, at.z));
            groundTicks = 0;
        }
        if (ground) groundTicks++;
        else airTicks++;
        wasOnGround = ground;

        boolean forward = true, jump = false, sneak = false;
        switch (how) {
            case "run" -> {}
            case "single" -> jump = ground && groundTicks > 10 && jumps == 0;
            case "double" -> jump = ground ? groundTicks > 10 && jumps == 0 : doubleNow(player);
            // As late as a Leap's longer flight allows.
            case "late" -> jump = ground ? groundTicks > 10 && jumps == 0 : airTicks == 12;
            case "slam" -> {
                sneak = !ground && jumps == 0 && airTicks > 3;
                jump = jumps == 0 ? sneak : ground && jumps < 2 || !ground && airTicks > 9;
            }
            // Slam, jump as it lands, then double jump: how far a Slam can carry someone.
            case "slamfar" -> {
                sneak = !ground && jumps == 0 && airTicks > 3;
                jump = jumps == 0 ? sneak : ground ? jumps < 2 : doubleNow(player);
            }
            case "climb" -> {
                forward = false;
                jump = ground ? jumps == 0 && groundTicks > 3 : ClientCombatState.wallKickReady && player.getDeltaMovement().y < 0.15;
            }
            // Holds the key from just before landing, as a player does.
            case "chain" -> jump = ground ? jumps > 0 || groundTicks > 10 : doubleNow(player) || airTicks > 20;
            // Taps too early, three ticks above the ground, and lets go again: the press should wait for the ground.
            case "early" -> jump = ground ? jumps == 0 && groundTicks > 10 : doubleNow(player) || airTicks > 14 && soon(player);
            case "back" -> {
                jump = ground ? jumps == 0 && groundTicks > 10 : doubleNow(player);
                back = !ground && airTicks > 11;
                forward = !back;
            }
            // Off a rope at speed: a double jump on the way, then on into a chain.
            case "rope" -> jump = ClientCombatState.airJumpsLeft > 0 ? !ground && ++offRope == 2 : ground || player.getDeltaMovement().y < -0.3;
            case "course" -> {
                if (at.y < PlaygroundBuilder.JUMP_START.getY() - 0.5) {
                    if (!fell) KillClaude.LOGGER.error("[selftest] FAIL jump course: fell short of pad {} at {}", pad, at);
                    fell = true;
                    forward = false;
                } else if (pad >= PlaygroundBuilder.JUMP_PADS.size()) {
                    forward = false;
                } else {
                    int[] p = PlaygroundBuilder.JUMP_PADS.get(pad);
                    if (ground && at.x > p[0] - 0.3 && at.x < p[2] + 1.3 && at.z > p[1] - 0.3 && at.z < p[3] + 1.3) {
                        pad++;
                        break;
                    }
                    // Over a pad already: look where it goes next, as a player would.
                    boolean over = at.x > p[0] - 1 && at.x < p[2] + 2 && at.z > p[1] - 1 && at.z < p[3] + 2;
                    if (over && pad + 1 < PlaygroundBuilder.JUMP_PADS.size()) p = PlaygroundBuilder.JUMP_PADS.get(pad + 1);
                    double x = (p[0] + p[2] + 1) / 2.0 - at.x, z = (p[1] + p[3] + 1) / 2.0 - at.z;
                    player.setYRot(Mth.approachDegrees(player.getYRot(), (float) (Mth.atan2(-x, z) * Mth.RAD_TO_DEG), 25));
                    int[] q = PlaygroundBuilder.JUMP_PADS.get(pad - 1);
                    Vec3 next = at.add(player.getDeltaMovement().multiply(2.2, 0, 2.2));
                    boolean edge = next.x < q[0] - 0.2 || next.x > q[2] + 1.2 || next.z < q[1] - 0.2 || next.z > q[3] + 1.2;
                    boolean last = pad == PlaygroundBuilder.JUMP_PADS.size() - 1;
                    jump = ground ? edge || pad > 1 && ClientCombatState.tailCalls > 0 : doubleNow(player) || airTicks > 20 && !last && ClientCombatState.tailCalls > 0;
                }
            }
            default -> {}
        }
        mc.options.keyShift.setDown(sneak);
        keys(mc, forward, jump);
    }

    private static boolean doubleNow(LocalPlayer player) {
        // Over a gap as late as it goes; on the flat a press that late waits for the ground instead.
        return airTicks == ("course".equals(doing) ? 10 : 8);
    }

    private static boolean soon(LocalPlayer player) {
        return player.getDeltaMovement().y < 0 && player.getY() - from.y < 1.5 && player.getY() - from.y > 0.75;
    }

    private static void keys(Minecraft mc, boolean forward, boolean jump) {
        mc.options.keyUp.setDown(forward);
        mc.options.keySprint.setDown(forward);
        mc.options.keyJump.setDown(jump);
    }
}
