package com.killclaude.ranch.life;

import com.killclaude.ranch.Building;
import com.killclaude.net.KcNetwork;
import com.killclaude.ranch.play.Pads;
import com.killclaude.ranch.play.PlaySpots;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** What the games on the trampolines and the stage share. */
final class YardSpots {
    private YardSpots() {}

    /** Where the play thing has them now, at whatever level it stands, in the world. */
    static List<Vec3> of(Meadow meadow, Building building, PlaySpots.Place place) {
        return PlaySpots.of(building, meadow.stands(building), place).stream().map(spot -> meadow.world(spot.feet())).toList();
    }

    /** Whether a person who can play is there: within so far of the place, and from a block under it to that high over it. */
    static boolean people(Meadow meadow, Vec3 at, double wide, double high) {
        for (ServerPlayer player : meadow.level.players()) {
            Vec3 off = player.position().subtract(at);
            if (!player.isSpectator() && off.horizontalDistance() < wide && off.y > -1 && off.y < high) return true;
        }
        return false;
    }

    /** The mat or the board there gives, for everybody who sees it. @param fast how fast it throws, in blocks a tick: 0.6 is a pet's hop */
    static void pushed(Meadow meadow, Vec3 at, double fast) {
        Pads.Bounce bounce = Pads.under(meadow.level, at);
        if (bounce == null) return;
        for (ServerPlayer player : meadow.level.players()) if (player.position().closerThan(at, 48)) KcNetwork.sendToPlayer(player, bounce.by(-1, (float) fast));
    }

    /** Whoever is broken off up there or in the ring is put back on the meadow: from there nobody finds a way down. */
    static void ground(Meadow meadow, HomePet pet) {
        if (pet.propped() || pet.leaping()) pet.pop(meadow.spot(null));
    }

    /** The yaw of one at {@code from} who looks at {@code to}. */
    static float facing(Vec3 from, Vec3 to) {
        return (float) Math.toDegrees(Math.atan2(from.x - to.x, to.z - from.z));
    }

    static void sound(Meadow meadow, Vec3 at, SoundEvent what, float volume, double pitch) {
        meadow.level.playSound(null, at.x, at.y, at.z, what, SoundSource.NEUTRAL, volume, (float) pitch);
    }
}
