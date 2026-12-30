package com.killclaude.items.fx.client;

import com.killclaude.items.Passive;
import com.killclaude.items.worn.Worn;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;

/**
 * The playground's stand-in for another player: a figure only this client knows, that runs up and down, swings and crouches
 * while the flashes go off on it one after another, to judge whether they stay on the models.
 */
final class StandIn {
    private StandIn() {}

    private static final int TICKS = 320, ID = -73_001;
    /** A spread over the body: legs, arms, torso, back and head. */
    private static final Passive[] CARRIES = {Passive.WEBHOOK, Passive.FAN_OUT, Passive.TERMINAL_VELOCITY, Passive.WARM_BOOT_BAND, Passive.COLD_BOOT_BAND,
            Passive.QUICK_DRAW, Passive.BURN_RATE, Passive.CRITICAL_PATH, Passive.STATIC_CHARGE, Passive.MEMORY_LEAK};

    private static RemotePlayer figure;
    private static Vec3 from, to;
    private static int age;

    static void clear() {
        if (figure != null && figure.level() instanceof ClientLevel level) level.removeEntity(ID, Entity.RemovalReason.DISCARDED);
        figure = null;
    }

    static void start(Vec3 a, Vec3 b) {
        clear();
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        from = a;
        to = b;
        age = 0;
        figure = new RemotePlayer(level, new GameProfile(UUID.randomUUID(), "Stand-in"));
        figure.setId(ID);
        figure.setPos(a.x, a.y, a.z);
        int[] counts = new int[Passive.values().length];
        for (Passive passive : CARRIES) counts[passive.ordinal()] = 1;
        Worn.set(figure, counts);
        level.addEntity(figure);
    }

    static void tick(ClientLevel level) {
        if (figure == null) return;
        if (figure.level() != level || ++age > TICKS) {
            clear();
            return;
        }
        // Back and forth, six blocks or so a second.
        double length = from.distanceTo(to), far = (age * 0.28) % (2 * length);
        boolean back = far > length;
        Vec3 way = to.subtract(from).normalize(), at = from.add(way.scale(back ? 2 * length - far : far));
        float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90 + (back ? 180 : 0);
        // The server never moves it, so it is moved as a lerp target of its own would be.
        figure.lerpTo(at.x, at.y, at.z, yaw, 0, 1);
        figure.lerpHeadTo(yaw, 1);
        figure.setYBodyRot(yaw);
        figure.setPose(age % 160 > 130 ? Pose.CROUCHING : Pose.STANDING);
        figure.setShiftKeyDown(age % 160 > 130);
        if (age % 14 == 0) figure.swing(InteractionHand.MAIN_HAND);
        if (age % 8 == 0) ItemFxClient.add(new Tiered.Spot(figure, CARRIES[age / 8 % CARRIES.length], true));
    }
}
