package com.killclaude.combat.melee.kit;

import com.killclaude.combat.melee.kit.MeleeFxPayload.Shape;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * The effects of the Uncommon melee weapons: the same calls as {@link Fx}, marked so that {@code kit/client/UncommonFxClient} draws them as
 * flat animated pixel art ({@code art/fx/uncommon_atlas.py}). Server thread only.
 */
public final class UncommonFx {
    private UncommonFx() {}

    private static final String MARK = "~";
    private static boolean marking;

    public static boolean marking() {
        return marking;
    }

    /** Whatever {@code draws} sends is an Uncommon weapon's. */
    public static void marked(Runnable draws) {
        boolean before = marking;
        marking = true;
        try {
            draws.run();
        } finally {
            marking = before;
        }
    }

    static String tag(String art) {
        return marking ? MARK + art : art;
    }

    public static boolean isMarked(MeleeFxPayload p) {
        return p.art().startsWith(MARK);
    }

    public static MeleeFxPayload unmark(MeleeFxPayload p) {
        return new MeleeFxPayload(p.shape(), p.palette(), p.owner(), p.a(), p.b(), p.size(), p.ticks(), p.variant(), p.art().substring(MARK.length()));
    }

    public static void slash(ServerPlayer player, Palette c, double reach, double arc, Fx.Way way, boolean heavy) {
        marked(() -> Fx.slash(player, c, reach, arc, way, heavy));
    }

    public static void slash(ServerLevel level, Palette c, int owner, Vec3 middle, Vec3 ahead, double reach, double arc, Fx.Way way, boolean heavy, int ticks) {
        marked(() -> Fx.slash(level, c, owner, middle, ahead, reach, arc, way, heavy, ticks));
    }

    public static void thrust(ServerLevel level, Palette c, Vec3 from, Vec3 to, int ticks) {
        marked(() -> Fx.thrust(level, c, from, to, ticks));
    }

    public static void thrust(ServerPlayer player, Palette c, double reach) {
        marked(() -> Fx.thrust(player, c, reach));
    }

    public static void ring(ServerLevel level, Palette c, Vec3 middle, double radius, int ticks) {
        marked(() -> Fx.ring(level, c, middle, radius, ticks));
    }

    public static void burst(ServerLevel level, Palette c, Vec3 at, int count, double size, int ticks) {
        marked(() -> Fx.burst(level, c, at, count, size, ticks));
    }

    public static void pillar(ServerLevel level, Palette c, Vec3 at, double halfWidth, double height, int ticks) {
        marked(() -> Fx.pillar(level, c, at, halfWidth, height, ticks));
    }

    public static void spikes(ServerLevel level, Palette c, Vec3 from, Vec3 to, double height, int count, int ticks) {
        marked(() -> Fx.spikes(level, c, from, to, height, count, ticks));
    }

    public static void crack(ServerLevel level, Palette c, Vec3 from, Vec3 to, int ticks) {
        marked(() -> Fx.crack(level, c, from, to, ticks));
    }

    public static void beam(ServerLevel level, Palette c, Vec3 from, Vec3 to, double halfWidth, int ticks) {
        marked(() -> Fx.beam(level, c, from, to, halfWidth, ticks));
    }

    public static void links(ServerLevel level, Palette c, Vec3 from, Vec3 to, int ticks) {
        marked(() -> Fx.links(level, c, from, to, ticks));
    }

    public static void floorArt(ServerLevel level, Palette c, String art, Vec3 at, double half, int turn, int ticks) {
        marked(() -> Fx.floorArt(level, c, art, at, half, turn, ticks));
    }

    public static void sprite(ServerLevel level, Palette c, String art, Vec3 at, double half, double rise, int ticks) {
        marked(() -> Fx.sprite(level, c, art, at, half, rise, ticks));
    }

    public static void plane(ServerLevel level, Palette c, String art, Vec3 foot, Vec3 facing, double height, Fx.Motion motion, int ticks) {
        marked(() -> Fx.plane(level, c, art, foot, facing, height, motion, ticks));
    }

    public static void spin(ServerLevel level, Palette c, String art, Vec3 from, Vec3 to, double half, int ticks) {
        marked(() -> Fx.spin(level, c, art, from, to, half, ticks));
    }

    public static void hover(ServerLevel level, Palette c, String art, Vec3 at, double half, int ticks, int owner) {
        marked(() -> Fx.hover(level, c, art, at, half, ticks, owner));
    }

    public static void hand(ServerLevel level, Palette c, Vec3 from, Vec3 to, double height, Vec3 facing, Fx.Reach reach, boolean left,
                            int curlFrom, int curlTo, boolean clip, boolean ghost, boolean fade, int ticks) {
        marked(() -> Fx.hand(level, c, from, to, height, facing, reach, left, curlFrom, curlTo, clip, ghost, fade, ticks));
    }

    public static void lash(ServerPlayer player, Palette c, Fx.Lash lash, Fx.Stroke stroke, Vec3 toward, double reach, double arc, boolean big, int ticks) {
        marked(() -> Fx.lash(player, c, lash, stroke, toward, reach, arc, big, ticks));
    }
}
