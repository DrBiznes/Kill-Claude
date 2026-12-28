package com.killclaude.camera;

import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.net.FilmPayload;
import com.killclaude.net.FilmPayload.Kind;
import com.killclaude.net.KcNetwork;
import java.util.Collection;
import net.minecraft.server.level.ServerPlayer;

/** The server's side of the camera: it only says what happens, each client films it (docs/CAMERA.md §4). */
public final class Films {
    private Films() {}

    /** Farther off than this, a player isn't at the fight. */
    private static final double BOSS_RANGE = 64;

    /** A boss comes in. The film is as long as it takes to get up, and nothing can be hit until then. */
    public static void bossEnters(BossEntity boss, Collection<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            if (!player.isSpectator() && player.position().closerThan(boss.position(), BOSS_RANGE)) KcNetwork.sendToPlayer(player, new FilmPayload(Kind.BOSS, boss.getId(), boss.entranceTicks()));
        }
    }

    /** @param strength 0 to 1. Big hits of bosses shake by themselves, from their sound ({@code camera.client.Shake}) */
    public static void shake(ServerPlayer player, float strength) {
        KcNetwork.sendToPlayer(player, new FilmPayload(Kind.SHAKE, 0, Math.round(strength * 100)));
    }

    /** The ship they are in has gone over by so much ({@code rooms.content.branches.wreck}). Send it right before the teleport. */
    public static void roll(ServerPlayer player, int degrees, int ticks) {
        KcNetwork.sendToPlayer(player, new FilmPayload(Kind.ROLL, ticks, degrees));
    }

    /** The places near this player that are seen from the side, in place of any sent before. An empty list ends it. */
    public static void sideViews(ServerPlayer player, java.util.List<SideZone> zones) {
        KcNetwork.sendToPlayer(player, new com.killclaude.net.SideViewPayload(zones));
    }

    /** For the playground: the view over the shoulder, and films that belong to other places, around wherever the player stands. */
    public static void play(ServerPlayer player, Kind kind) {
        KcNetwork.sendToPlayer(player, new FilmPayload(kind, 0, 0));
    }
}
