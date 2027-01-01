package com.killclaude.combat.spell.client.style;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;

/**
 * What a cast looks like through your own eyes: how far the wand, staff or book moves, by the name of the pose. Keys are the
 * right hand's; a left hand gets them mirrored. A new spell uses these by its style and {@code StaffSpell.move}.
 */
final class FirstPerson {
    private FirstPerson() {}

    /** At {@code tick}: moved by x, y, z blocks, and turned: pitch (negative tips the head forward), yaw, roll. */
    private record Key(float tick, float x, float y, float z, float pitch, float yaw, float roll) {}

    private static Key k(float tick, float x, float y, float z, float pitch, float yaw, float roll) {
        return new Key(tick, x, y, z, pitch, yaw, roll);
    }

    private static Key rest(float tick) {
        return k(tick, 0, 0, 0, 0, 0, 0);
    }

    // --- wand: quick flicks, one then the other -------------------------------------------------

    private static final Key[] WAND_1 = {rest(0), k(0.8f, 0.04f, 0.05f, 0.05f, 16, -6, -6), k(2, -0.14f, 0.04f, -0.16f, -42, 14, 14), k(4, -0.08f, 0.02f, -0.08f, -22, 8, 8), rest(8)};
    private static final Key[] WAND_2 = {rest(0), k(0.8f, -0.14f, -0.04f, 0, -10, 18, 20), k(2, 0.02f, 0.12f, -0.18f, -30, -10, -20), k(4, 0, 0.06f, -0.1f, -16, -5, -10), rest(8)};
    private static final Key[] WAND_BIG = {rest(0), k(2, 0.02f, 0.28f, 0.08f, 48, -8, -10), k(4, -0.2f, -0.02f, -0.3f, -62, 16, 12), k(9, -0.18f, -0.02f, -0.26f, -56, 14, 10), rest(14)};

    // --- staff: both hands' worth ---------------------------------------------------------------

    private static final Key[] STAFF_1 = {rest(0), k(1, 0.14f, 0.14f, 0, 14, -16, -26), k(3, -0.5f, 0.1f, -0.2f, -46, 26, 40), k(6, -0.52f, 0.05f, -0.16f, -50, 28, 46), rest(12)};
    private static final Key[] STAFF_2 = {rest(0), k(1, -0.48f, 0.08f, -0.1f, -42, 26, 40), k(3, 0.16f, 0.16f, -0.12f, -20, -30, -40), k(6, 0.18f, 0.14f, -0.08f, -14, -32, -44), rest(12)};
    private static final Key[] CHARGE = {rest(0), k(20, -0.22f, 0.12f, 0.14f, -48, 6, -28)};
    private static final Key[] RELEASE = {k(0, -0.22f, 0.12f, 0.14f, -48, 6, -28), k(2, -0.3f, 0.1f, -0.42f, -70, 4, -26), k(6, -0.28f, 0.08f, -0.34f, -64, 4, -24), rest(12)};
    // A finisher strikes at 4 and is over at 16; a big spell winds up to 17, strikes at 20 and holds to 30 of 40.
    private static final Key[] SLAM = {rest(0), k(2, -0.08f, 0.34f, 0.06f, 34, 0, -30), k(4, -0.34f, -0.14f, -0.3f, -82, 8, -26), k(9, -0.34f, -0.16f, -0.28f, -84, 8, -26), rest(16)};
    private static final Key[] SWEEP = {rest(0), k(2, 0.3f, 0.12f, -0.05f, -30, -40, -62), k(4, -0.62f, 0, -0.2f, -66, 34, 60), k(9, -0.66f, -0.04f, -0.16f, -68, 36, 66), rest(16)};
    private static final Key[] SPIN = {rest(0), k(2, -0.3f, 0.06f, -0.2f, -70, 0, 20), k(4, -0.34f, 0.08f, -0.26f, -74, 0, 200), k(9, -0.34f, 0.06f, -0.22f, -72, 0, 394), k(16, 0, 0, 0, 0, 0, 360)};
    private static final Key[] LIFT = {rest(0), k(2, -0.2f, -0.34f, -0.05f, -66, 10, 10), k(4, -0.16f, 0.3f, -0.2f, 8, 0, -30), k(9, -0.16f, 0.32f, -0.16f, 14, 0, -30), rest(16)};
    private static final Key[] THRUST = {rest(0), k(2, -0.14f, 0.04f, 0.26f, -66, 6, -26), k(4, -0.32f, 0.1f, -0.52f, -78, 6, -28), k(9, -0.32f, 0.1f, -0.46f, -76, 6, -28), rest(16)};

    // --- tome: the book answers ------------------------------------------------------------------

    private static final Key[] BOOK_1 = {rest(0), k(2, -0.06f, 0.06f, -0.12f, -16, 0, 6), k(5, -0.04f, 0.04f, -0.08f, -10, 0, 4), rest(10)};
    private static final Key[] BOOK_2 = {rest(0), k(2, -0.02f, 0.12f, -0.06f, 12, 0, -8), k(5, -0.02f, 0.08f, -0.04f, 8, 0, -5), rest(10)};
    private static final Key[] BOOK_BIG = {rest(0), k(7, -0.14f, 0.18f, 0, 16, 10, -6), k(17, -0.18f, 0.24f, 0, 22, 14, -8), k(20, -0.2f, 0.1f, -0.2f, -20, 14, 6), k(30, -0.18f, 0.1f, -0.16f, -14, 12, 4), rest(40)};
    private static final Key[] BOOK_CHANNEL = {rest(0), k(5, -0.14f, 0.1f, -0.06f, -8, 8, 0)};
    private static final Key[] BOOK_SUSTAIN = {rest(0), k(5, -0.1f, 0.2f, 0, 14, 8, -6), k(14, -0.16f, 0.12f, -0.1f, -12, 10, 4), k(70, -0.16f, 0.12f, -0.1f, -12, 10, 4), rest(76)};

    private static Key[] keys(String style, String pose) {
        if (style.equals("tome")) {
            return switch (pose) {
                case "basic_1" -> BOOK_1;
                case "basic_2" -> BOOK_2;
                case "channel" -> BOOK_CHANNEL;
                case "sustain" -> BOOK_SUSTAIN;
                default -> BOOK_BIG;
            };
        }
        if (style.equals("wand")) return pose.equals("basic_1") ? WAND_1 : pose.equals("basic_2") ? WAND_2 : WAND_BIG;
        return switch (pose) {
            case "basic_1" -> STAFF_1;
            case "basic_2" -> STAFF_2;
            case "charge" -> CHARGE;
            case "release" -> RELEASE;
            default -> switch (pose.substring(pose.indexOf('_') + 1)) {
                case "sweep" -> SWEEP;
                case "spin" -> SPIN;
                case "lift" -> LIFT;
                case "thrust" -> THRUST;
                default -> SLAM;
            };
        };
    }

    /** Moves the view's pose by where the cast is now. Does nothing when there is none, or it is over. */
    static void apply(PoseStack pose, AbstractClientPlayer player, String style, float side, float partialTick) {
        CastClock.Cast cast = CastClock.of(player);
        if (cast == null) return;
        Key[] keys = keys(style, cast.pose());
        float age = cast.age(player, partialTick), end = keys[keys.length - 1].tick;
        boolean lasts = cast.pose().equals("charge") || cast.pose().equals("channel");
        // A staff's big spell is a finisher's strike with a longer wind-up: the server says how long it all takes.
        if (style.equals("staff") && cast.pose().startsWith("big")) {
            float strike = cast.ticks() / 2f;
            age = age < strike ? age / strike * 4 : 4 + (age - strike) / (cast.ticks() - strike) * 12;
        } else if (cast.ticks() > 0 && !lasts) {
            age *= end / cast.ticks();
        }
        if (age >= end && !lasts) return;
        Key a = keys[0], b = keys[0];
        for (Key key : keys) {
            a = b;
            b = key;
            if (key.tick >= age) break;
        }
        float part = b.tick == a.tick ? 1 : Mth.clamp((age - a.tick) / (b.tick - a.tick), 0, 1);
        part = part * part * (3 - 2 * part);
        // A charge that is whole trembles.
        float shake = cast.pose().equals("charge") && age > 30 ? 0.006f * Mth.sin(age * 4) : 0;
        pose.translate(side * Mth.lerp(part, a.x, b.x), Mth.lerp(part, a.y, b.y) + shake, Mth.lerp(part, a.z, b.z));
        pose.mulPose(Axis.YP.rotationDegrees(side * Mth.lerp(part, a.yaw, b.yaw)));
        pose.mulPose(Axis.ZP.rotationDegrees(side * Mth.lerp(part, a.roll, b.roll)));
        pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(part, a.pitch, b.pitch)));
    }
}
