package com.killclaude.client.dev;

import com.killclaude.KillClaude;
import com.killclaude.client.ClientCombatState;
import com.killclaude.items.tool.HookMotion;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Swings the Blade with the real keys for {@link com.killclaude.dev.PlaygroundSelfTest}: stands still for
 * two swings, holds the given movement keys for the third, and checks which way that one leaps.
 */
final class BladeRobot {
    private BladeRobot() {}

    /** Flat distance covered in {@link #WATCH} ticks: walking alone stays under this, walking and leaping passes it. */
    private static final double LEAP_LEAST = 1.3;
    /** With no keys there is only the leap. */
    private static final double LEAP_LEAST_STANDING = 0.6;
    private static final int WATCH = 6;

    private static String doing;
    private static Vec3 from;
    private static int watched;

    /** Ends of client ticks. {@code keys} holds the letters of the movement keys, "" for none; null stops. */
    static void tick(Minecraft mc, String keys) {
        LocalPlayer player = mc.player;
        if (keys == null) {
            if (doing != null) hold(mc, "", false);
            doing = null;
            return;
        }
        if (!keys.equals(doing)) {
            doing = keys;
            from = null;
            watched = 0;
        }
        int step = ClientCombatState.comboStep;
        if (from == null && step == 3) from = new Vec3(player.xo, player.yo, player.zo);
        if (from != null && ++watched == WATCH) check(player, keys);
        // Let go of the sword once the third swing is out, so the next combo doesn't blur the measurement.
        hold(mc, step >= 2 && watched < WATCH ? keys : "", from == null);
    }

    private static void check(LocalPlayer player, String keys) {
        Vec3 moved = player.position().subtract(from).multiply(1, 0, 1);
        double left = (keys.contains("a") ? 1 : 0) - (keys.contains("d") ? 1 : 0);
        double forward = keys.isEmpty() ? 1 : (keys.contains("w") ? 1 : 0) - (keys.contains("s") ? 1 : 0);
        Vec3 wanted = HookMotion.wish(player.getYRot(), left, forward).normalize();
        double along = moved.dot(wanted);
        double off = Math.toDegrees(Math.acos(Math.min(1, along / Math.max(1.0e-6, moved.length()))));
        boolean good = off < 10 && along > (keys.isEmpty() ? LEAP_LEAST_STANDING : LEAP_LEAST);
        String line = String.format(Locale.ROOT, "[selftest] %s blade leap, keys '%s': %.2f blocks, %.0f degrees off", good ? "PASS" : "FAIL", keys, along, off);
        if (good) KillClaude.LOGGER.info(line);
        else KillClaude.LOGGER.error(line);
    }

    private static void hold(Minecraft mc, String keys, boolean attack) {
        mc.options.keyUp.setDown(keys.contains("w"));
        mc.options.keyLeft.setDown(keys.contains("a"));
        mc.options.keyDown.setDown(keys.contains("s"));
        mc.options.keyRight.setDown(keys.contains("d"));
        mc.options.keyAttack.setDown(attack);
    }
}
