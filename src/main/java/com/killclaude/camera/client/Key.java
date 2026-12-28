package com.killclaude.camera.client;

import net.minecraft.util.Mth;

/**
 * One end of a {@link Shot}: where the camera is and how it looks.
 *
 * @param party whether it is measured from the player instead of the boss
 * @param side  round the boss: degrees to the side of the line from it to the player. From the player: blocks to the side
 * @param away  round the boss: how far off, where 1 has all of it in the picture. From the player: blocks behind them
 * @param up    round the boss: how high, in its own heights above its feet. From the player: blocks above their eyes
 * @param look  the point of the boss the camera looks at, in its heights
 * @param fov   in degrees
 * @param roll  in degrees
 */
record Key(boolean party, double side, double away, double up, double look, float fov, float roll) {
    static Key round(double side, double away, double up, double look, double fov) {
        return new Key(false, side, away, up, look, (float) fov, 0);
    }

    static Key party(double side, double back, double up, double look, double fov) {
        return new Key(true, side, back, up, look, (float) fov, 0);
    }

    Key roll(double degrees) {
        return new Key(party, side, away, up, look, fov, (float) degrees);
    }

    Key mix(Key to, double s) {
        return new Key(party, Mth.lerp(s, side, to.side), Mth.lerp(s, away, to.away), Mth.lerp(s, up, to.up), Mth.lerp(s, look, to.look), (float) Mth.lerp(s, fov, to.fov), (float) Mth.lerp(s, roll, to.roll));
    }
}
