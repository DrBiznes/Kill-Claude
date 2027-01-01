package com.killclaude.combat.melee.kit;

import com.killclaude.combat.melee.kit.Fx.Lash;
import com.killclaude.combat.melee.kit.Fx.Motion;
import com.killclaude.combat.melee.kit.Fx.Stroke;
import com.killclaude.combat.melee.kit.Fx.Way;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The same effects as {@link Fx}, for the Rare melee weapons: what is sent through here is drawn as flat animated pixel art
 * ({@code kit/client/RareFxClient}, {@code art/fx/rare_atlas.py}) and not out of blocks. Only the drawing differs: every argument means
 * what it does there.
 */
public final class RareFx {
    private RareFx() {}

    private static void tagged(Runnable send) {
        Fx.rare = true;
        try {
            send.run();
        } finally {
            Fx.rare = false;
        }
    }

    public static void slash(ServerPlayer player, Palette c, double reach, double arc, Way way, boolean heavy) {
        tagged(() -> Fx.slash(player, c, reach, arc, way, heavy));
    }

    public static void slash(ServerLevel level, Palette c, int owner, Vec3 middle, Vec3 ahead, double reach, double arc,
            Way way, boolean heavy, int ticks) {
        tagged(() -> Fx.slash(level, c, owner, middle, ahead, reach, arc, way, heavy, ticks));
    }

    public static void thrust(ServerLevel level, Palette c, Vec3 from, Vec3 to, int ticks) {
        tagged(() -> Fx.thrust(level, c, from, to, ticks));
    }

    public static void thrust(ServerPlayer player, Palette c, double reach) {
        tagged(() -> Fx.thrust(player, c, reach));
    }

    public static void ring(ServerLevel level, Palette c, Vec3 middle, double radius, int ticks) {
        tagged(() -> Fx.ring(level, c, middle, radius, ticks));
    }

    public static void burst(ServerLevel level, Palette c, Vec3 at, int count, double size, int ticks) {
        tagged(() -> Fx.burst(level, c, at, count, size, ticks));
    }

    public static void pillar(ServerLevel level, Palette c, Vec3 at, double halfWidth, double height, int ticks) {
        tagged(() -> Fx.pillar(level, c, at, halfWidth, height, ticks));
    }

    public static void spikes(ServerLevel level, Palette c, Vec3 from, Vec3 to, double height, int count, int ticks) {
        tagged(() -> Fx.spikes(level, c, from, to, height, count, ticks));
    }

    public static void crack(ServerLevel level, Palette c, Vec3 from, Vec3 to, int ticks) {
        tagged(() -> Fx.crack(level, c, from, to, ticks));
    }

    public static void bolt(ServerLevel level, Palette c, Vec3 from, Vec3 to, double width, int ticks) {
        tagged(() -> Fx.bolt(level, c, from, to, width, ticks));
    }

    public static void beam(ServerLevel level, Palette c, Vec3 from, Vec3 to, double halfWidth, int ticks) {
        tagged(() -> Fx.beam(level, c, from, to, halfWidth, ticks));
    }

    public static void links(ServerLevel level, Palette c, Vec3 from, Vec3 to, int ticks) {
        tagged(() -> Fx.links(level, c, from, to, ticks));
    }

    public static void orbit(Entity round, Palette c, double radius, double height, int count, int ticks) {
        tagged(() -> Fx.orbit(round, c, radius, height, count, ticks));
    }

    public static void orbit(Entity round, Palette c, String art, double radius, double height, int count, int ticks) {
        tagged(() -> Fx.orbit(round, c, art, radius, height, count, ticks));
    }

    public static void floorArt(ServerLevel level, Palette c, String art, Vec3 at, double half, int turn, int ticks) {
        tagged(() -> Fx.floorArt(level, c, art, at, half, turn, ticks));
    }

    public static void sprite(ServerLevel level, Palette c, String art, Vec3 at, double half, double rise, int ticks) {
        tagged(() -> Fx.sprite(level, c, art, at, half, rise, ticks));
    }

    public static void plane(ServerLevel level, Palette c, String art, Vec3 foot, Vec3 facing, double height, Motion motion, int ticks) {
        tagged(() -> Fx.plane(level, c, art, foot, facing, height, motion, ticks));
    }

    public static void storm(ServerLevel level, Palette c, Vec3 middle, double radius, int ticks) {
        tagged(() -> Fx.storm(level, c, middle, radius, ticks));
    }

    public static void gloom(ServerLevel level, Palette c, Vec3 middle, double radius, int ticks) {
        tagged(() -> Fx.gloom(level, c, middle, radius, ticks));
    }

    public static void spin(ServerLevel level, Palette c, String art, Vec3 from, Vec3 to, double half, int ticks) {
        tagged(() -> Fx.spin(level, c, art, from, to, half, ticks));
    }

    public static void circle(Entity round, Palette c, String art, double radius, double height, double tall, int count, int ticks) {
        tagged(() -> Fx.circle(round, c, art, radius, height, tall, count, ticks));
    }

    public static void lash(ServerPlayer player, Palette c, Lash lash, Stroke stroke, Vec3 toward, double reach, double arc,
            boolean big, int ticks) {
        tagged(() -> Fx.lash(player, c, lash, stroke, toward, reach, arc, big, ticks));
    }

    public static void hover(ServerLevel level, Palette c, String art, Vec3 at, double half, int ticks, int owner) {
        tagged(() -> Fx.hover(level, c, art, at, half, ticks, owner));
    }

    public static void rubble(ServerLevel level, Vec3 from, Vec3 ahead, double reach, double arc, int count, BlockState of, int ticks) {
        tagged(() -> Fx.rubble(level, from, ahead, reach, arc, count, of, ticks));
    }
}
