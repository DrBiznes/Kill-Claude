package com.killclaude.combat.melee.kit;

import com.killclaude.combat.melee.kit.MeleeFxPayload.Shape;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.net.KcNetwork;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * The effects of the Legendary melee weapons: the same shapes as {@link Fx}, with the same numbers, but drawn as flat pixel-art sprites by
 * {@code client/LegendaryFxClient}. A payload is told apart by the {@link #MARK} its art begins with.
 */
public final class LegendaryFx {
    private LegendaryFx() {}

    public static final String MARK = "*";
    private static final double SEEN = 96;

    private static void send(ServerLevel level, Shape shape, Palette c, int owner, Vec3 a, Vec3 b, double size, int ticks, int variant, String art) {
        MeleeFxPayload payload = new MeleeFxPayload(shape, c, owner, a, b, (float) size, Math.max(1, ticks), variant, MARK + art);
        for (ServerPlayer viewer : level.players()) {
            if (viewer.position().distanceToSqr(a) < SEEN * SEEN && viewer.connection != null && viewer.connection.hasChannel(MeleeFxPayload.TYPE)) {
                KcNetwork.sendToPlayer(viewer, payload);
            }
        }
    }

    public static void slash(ServerPlayer player, Palette c, double reach, double arc, Fx.Way way, boolean heavy) {
        double height = player.getBbHeight() * 0.55 - Mth.clamp(player.getXRot() / 90.0, -1.0, 1.0) * 0.8;
        slash(player.serverLevel(), c, player.getId(), player.position().add(0, height, 0), KitTargeting.horizontalLook(player), reach, arc, way, heavy, 8);
    }

    public static void slash(ServerLevel level, Palette c, int owner, Vec3 middle, Vec3 ahead, double reach, double arc, Fx.Way way, boolean heavy, int ticks) {
        send(level, Shape.SLASH, c, owner, middle, ahead, reach, ticks, way.ordinal() | (heavy ? 8 : 0) | (int) Math.round(arc) << 4, "");
    }

    public static void thrust(ServerLevel level, Palette c, Vec3 from, Vec3 to, int ticks) {
        send(level, Shape.THRUST, c, -1, from, to, from.distanceTo(to), ticks, 0, "");
    }

    public static void thrust(ServerPlayer player, Palette c, double reach) {
        Vec3 from = player.getEyePosition().add(0, -0.45, 0), look = player.getLookAngle();
        thrust(player.serverLevel(), c, from.add(look.scale(0.9)), from.add(look.scale(reach)), 6);
    }

    public static void ring(ServerLevel level, Palette c, Vec3 middle, double radius, int ticks) {
        send(level, Shape.RING, c, -1, middle, Vec3.ZERO, radius, ticks, 0, "");
    }

    public static void burst(ServerLevel level, Palette c, Vec3 at, int count, double size, int ticks) {
        send(level, Shape.BURST, c, -1, at, Vec3.ZERO, size, ticks, count, "");
    }

    public static void pillar(ServerLevel level, Palette c, Vec3 at, double halfWidth, double height, int ticks) {
        send(level, Shape.PILLAR, c, -1, at, new Vec3(0, height, 0), halfWidth, ticks, 0, "");
    }

    public static void spikes(ServerLevel level, Palette c, Vec3 from, Vec3 to, double height, int count, int ticks) {
        send(level, Shape.SPIKES, c, -1, from, to, height, ticks, count, "");
    }

    public static void crack(ServerLevel level, Palette c, Vec3 from, Vec3 to, int ticks) {
        send(level, Shape.CRACK, c, -1, from, to, 1, ticks, 0, "");
    }

    public static void bolt(ServerLevel level, Palette c, Vec3 from, Vec3 to, double width, int ticks) {
        send(level, Shape.BOLT, c, -1, from, to, width, ticks, 0, "");
    }

    public static void beam(ServerLevel level, Palette c, Vec3 from, Vec3 to, double halfWidth, int ticks) {
        send(level, Shape.BEAM, c, -1, from, to, halfWidth, ticks, 0, "");
    }

    public static void orbit(Entity round, Palette c, double radius, double height, int count, int ticks) {
        orbit(round, c, "", radius, height, count, ticks);
    }

    public static void orbit(Entity round, Palette c, String art, double radius, double height, int count, int ticks) {
        send((ServerLevel) round.level(), Shape.ORBIT, c, round.getId(), round.position(), new Vec3(0, height, 0), radius, ticks, count, art);
    }

    public static void fly(ServerLevel level, Palette c, Vec3 from, Vec3 to, double half, int ticks, String art) {
        send(level, Shape.FLY, c, -1, from, to, half, ticks, 0, art);
    }

    public static void floorArt(ServerLevel level, Palette c, String art, Vec3 at, double half, int turn, int ticks) {
        send(level, Shape.FLOOR_ART, c, -1, at, Vec3.ZERO, half, ticks, turn, art);
    }

    public static void sprite(ServerLevel level, Palette c, String art, Vec3 at, double half, double rise, int ticks) {
        send(level, Shape.SPRITE, c, -1, at, new Vec3(0, rise, 0), half, ticks, 0, art);
    }

    public static void plane(ServerLevel level, Palette c, String art, Vec3 foot, Vec3 facing, double height, Fx.Motion motion, int ticks) {
        send(level, Shape.PLANE, c, -1, foot, facing, height, ticks, motion.ordinal(), art);
    }

    public static void hand(ServerLevel level, Palette c, Vec3 from, Vec3 to, double height, Vec3 facing, Fx.Reach reach, boolean left,
                            int curlFrom, int curlTo, boolean clip, boolean ghost, boolean fade, int ticks) {
        int yaw = (int) Math.round(Math.toDegrees(Math.atan2(facing.z, facing.x))) % 360;
        if (yaw < 0) yaw += 360;
        int variant = yaw | reach.ordinal() << 9 | (left ? 1 : 0) << 11 | curlFrom << 12 | curlTo << 14 | (clip ? 1 : 0) << 16 | (ghost ? 1 : 0) << 17 | (fade ? 1 : 0) << 18;
        send(level, Shape.HAND, c, -1, from, to, height, ticks, variant, "");
    }

    public static void storm(ServerLevel level, Palette c, Vec3 middle, double radius, int ticks) {
        send(level, Shape.STORM, c, -1, middle, Vec3.ZERO, radius, ticks, 0, "");
    }

    /** The edges of the screen are no sprite: as {@link Fx#gloom} has them. */
    public static void gloom(ServerLevel level, Palette c, Vec3 middle, double radius, int ticks) {
        Fx.gloom(level, c, middle, radius, ticks);
    }

    public static void tree(ServerLevel level, Palette c, Vec3 foot, double height, double spread, int age, int total, int ticks) {
        send(level, Shape.TREE, c, -1, foot, new Vec3(spread, 0, 0), height, ticks, age | total << 12, "");
    }

    public static void root(ServerLevel level, Palette c, Vec3 from, Vec3 to, double tall, int grow, int ticks) {
        send(level, Shape.ROOT, c, -1, from, to, tall, ticks, grow, "");
    }

    public static void leaves(ServerLevel level, Palette c, Vec3 middle, double radius, double height, int count, int ticks) {
        send(level, Shape.LEAVES, c, -1, middle, new Vec3(0, height, 0), radius, ticks, count, "");
    }
}
