package com.killclaude.ranch.life;

import com.killclaude.rooms.content.hub.HubRanch;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The meadow's one ball. Anybody kicks it by walking into it, harder when they run. */
public final class Ball {
    public static final double SIZE = 0.36;
    /** How many run after it at most. */
    private static final int MOST = 3;

    private final Meadow meadow;
    private @Nullable Toy toy;
    private Vec3 at, goes = Vec3.ZERO;
    private int kickAt;

    Ball(Meadow meadow) {
        this.meadow = meadow;
        at = meadow.world(HubRanch.BALL).add(0, SIZE, 0);
    }

    /** Its middle. */
    public Vec3 at() {
        return at;
    }

    void tick() {
        if (toy == null || toy.isRemoved()) toy = Toy.make(meadow.level, Toy.Kind.BALL, at);
        double floor = meadow.world(HubRanch.MIDDLE).y + SIZE;
        for (ServerPlayer player : meadow.level.players()) {
            if (player.isSpectator()) continue;
            Vec3 away = at.subtract(player.position().add(0, SIZE, 0)), step = player.getKnownMovement();
            if (away.horizontalDistance() < 0.75 && Math.abs(away.y) < 1.4 && meadow.ticks() > kickAt) {
                kick(away.multiply(1, 0, 1).normalize().scale(0.3).add(step.multiply(1.6, 0, 1.6)), 0.2 + step.horizontalDistance() * 0.6);
            }
        }
        boolean lies = at.y <= floor + 0.001 && Math.abs(goes.y) < 0.06;
        goes = lies ? new Vec3(goes.x * 0.94, 0, goes.z * 0.94) : new Vec3(goes.x * 0.985, goes.y - 0.04, goes.z * 0.985);
        if (lies && goes.lengthSqr() < 1.0e-5) return;
        at = at.add(goes);
        if (at.y < floor) {
            if (goes.y < -0.12) thud(1.5f);
            at = new Vec3(at.x, floor, at.z);
            goes = new Vec3(goes.x, -goes.y * 0.55, goes.z);
        }
        inside();
        toy.setPos(at);
    }

    /** Off the fence and off whatever stands in the meadow. */
    private void inside() {
        Vec3 middle = meadow.world(HubRanch.MIDDLE), out = at.subtract(middle).multiply(1, 0, 1);
        double far = out.length(), most = HubRanch.RUN + 1;
        if (far > most) {
            Vec3 way = out.scale(1 / far);
            at = new Vec3(middle.x + way.x * most, at.y, middle.z + way.z * most);
            bounce(way);
        }
        Vec3 origin = meadow.world(Vec3.ZERO);
        for (AABB taken : meadow.taken()) {
            AABB box = taken.move(origin);
            if (at.x <= box.minX || at.x >= box.maxX || at.z <= box.minZ || at.z >= box.maxZ) continue;
            // Out by the nearest side.
            double west = at.x - box.minX, east = box.maxX - at.x, north = at.z - box.minZ, south = box.maxZ - at.z, least = Math.min(Math.min(west, east), Math.min(north, south));
            if (least == west || least == east) {
                at = new Vec3(least == west ? box.minX : box.maxX, at.y, at.z);
                bounce(new Vec3(least == west ? 1 : -1, 0, 0));
            } else {
                at = new Vec3(at.x, at.y, least == north ? box.minZ : box.maxZ);
                bounce(new Vec3(0, 0, least == north ? 1 : -1));
            }
        }
    }

    /** @param wall the way into it */
    private void bounce(Vec3 wall) {
        double in = goes.dot(wall);
        if (in > 0) goes = goes.subtract(wall.scale(in * 1.6));
    }

    boolean mayKick() {
        return meadow.ticks() > kickAt;
    }

    void kick(Vec3 way, double up) {
        double most = Math.min(1, 0.7 / Math.max(way.length(), 0.01));
        goes = new Vec3(way.x * most, Math.min(up, 0.55), way.z * most);
        kickAt = meadow.ticks() + 8;
        thud(1.2f);
    }

    private void thud(float pitch) {
        meadow.level.playSound(null, at.x, at.y, at.z, SoundEvents.WOOL_HIT, SoundSource.NEUTRAL, 0.7f, pitch);
    }

    void remove() {
        if (toy != null) toy.discard();
        toy = null;
    }

    /** One more runs after it. */
    static final class Chase implements Idea {
        @Override
        public String id() {
            return "ball";
        }

        @Override
        public int rest() {
            return 0;
        }

        @Override
        public Activity begin(Meadow meadow, List<HomePet> free) {
            if (free.isEmpty()) return null;
            for (int i = 0; i < MOST; i++) if (meadow.open("ball." + i)) return new Running(meadow, free.getFirst(), "ball." + i);
            return null;
        }
    }

    private static final class Running extends Activity {
        private final HomePet pet;

        Running(Meadow meadow, HomePet pet, String place) {
            super(meadow);
            hold(place);
            join(pet);
            this.pet = pet;
        }

        @Override
        protected boolean tick() {
            Ball ball = meadow.ball;
            Vec3 at = ball.at(), feet = new Vec3(at.x, meadow.world(HubRanch.MIDDLE).y, at.z);
            if (pet.from(at) > 0.8) {
                // It may lie against the fence, where nobody runs.
                pet.go(feet, HomePet.RUN);
                if (pet.lost()) return false;
            } else if (ball.mayKick() && pet.onGround()) {
                Vec3 on = at.subtract(pet.position()).multiply(1, 0, 1).normalize().yRot((float) Math.toRadians(random.nextInt(70) - 35));
                pet.hop(0.25);
                ball.kick(on.scale(0.2 + random.nextDouble() * 0.16), 0.2 + random.nextDouble() * 0.16);
            }
            return age < 400;
        }
    }
}
