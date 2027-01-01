package com.killclaude.ranch.life;

import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.content.hub.HubRanch;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The meadow's one ball. Anybody kicks it by walking into it, harder when they run, and a click picks it up: another throws it, and pets bring it
 * back ({@link Fetch}). It is a real body ({@link BallBlock}), so it knocks over whatever is loose. While somebody has it in hand there is none.
 */
public final class Ball {
    public static final double SIZE = 0.36;
    /** How many run after it at most. */
    private static final int MOST = 3;
    /** Three times a crate, or it would bounce off a tower of them. */
    private static final double MASS = 1.5;
    /** Share of its speed it keeps each tick on the ground. Its shape has corners, and left to them it stops after three blocks. */
    private static final double KEEP = 0.965;
    /** Slower than this it is left to come to rest, in blocks a tick. Less than this share of what it had left: it ran into something, and that counts. */
    private static final double LEAST = 0.03, KNOCKED = 0.35;
    /** Blocks a second along the look, and up on top of that. */
    private static final double THROW = 11, LOB = 2.2;

    private final Meadow meadow;
    private @Nullable Toy toy;
    private @Nullable UUID body;
    /** Its middle, and how far it goes in a tick. */
    private Vec3 at, goes = Vec3.ZERO;
    private int kickAt;
    /** A player or a pet. */
    private @Nullable Entity holder;
    private @Nullable ServerPlayer thrower;
    private int throwsDone, wantedUntil;

    Ball(Meadow meadow) {
        this.meadow = meadow;
        at = meadow.world(HubRanch.BALL).add(0, SIZE, 0);
    }

    /** Its middle. */
    public Vec3 at() {
        return at;
    }

    /** Who has it in hand or over the head, or null. */
    public @Nullable Entity holder() {
        return holder;
    }

    /** Who picked it up last. */
    @Nullable ServerPlayer thrower() {
        return thrower;
    }

    /** How often it was thrown, ever. */
    int thrown() {
        return throwsDone;
    }

    /** Somebody has it or has just thrown it, and wants to see somebody run. */
    boolean wanted() {
        return thrower != null && meadow.ticks() < wantedUntil;
    }

    /** It is in a game, so nobody just runs after it. */
    boolean busy() {
        return holder != null || !meadow.open(Fetch.PLACE);
    }

    /** What stands for it in the physics, for tests. Null while somebody holds it. */
    public @Nullable UUID body() {
        return body;
    }

    private double floor() {
        return meadow.world(HubRanch.MIDDLE).y + SIZE;
    }

    void tick() {
        if (toy == null || toy.isRemoved()) toy = Toy.make(meadow.level, Toy.Kind.BALL, at).onTouch(this::clicked);
        // Somebody wants to play, and nobody had time for it yet.
        if (wanted() && meadow.ticks() % 10 == 0 && meadow.open(Fetch.PLACE)) meadow.start(Fetch.IT, meadow.idle(pet -> true));
        if (holder != null && !has(holder)) drop();
        if (holder != null) {
            toy.setPos(at = toy.carried(1, false));
            return;
        }
        if (body == null || !SableBridge.exists(meadow.level, body)) {
            body = Loose.make(meadow.level, LifeModule.BALL.get().defaultBlockState(), at, MASS, Loose.BALL);
            if (body == null) return;
            speed(goes);
        }
        roll();
        for (ServerPlayer player : meadow.level.players()) {
            if (player.isSpectator()) continue;
            Vec3 away = at.subtract(player.position().add(0, SIZE, 0)), step = player.getKnownMovement();
            if (away.horizontalDistance() < 0.75 && Math.abs(away.y) < 1.4 && meadow.ticks() > kickAt) {
                kick(away.multiply(1, 0, 1).normalize().scale(0.3).add(step.multiply(1.6, 0, 1.6)), 0.2 + step.horizontalDistance() * 0.6);
            }
        }
        inside();
        toy.setPos(at);
    }

    /** Where the physics has brought it, and a hand with the rolling. How it is turned is only drawn, so it may slide. */
    private void roll() {
        Vec3 now = SableBridge.position(meadow.level, body), fast = SableBridge.velocity(meadow.level, body);
        if (now == null || fast == null) return;
        Vec3 was = goes.multiply(1, 0, 1);
        at = now;
        goes = fast.scale(0.05);
        if (goes.y > 0.08 && was.lengthSqr() > 0.001 && at.y < floor() + 0.25) thud(1.5f);
        double had = was.length() * KEEP, has = goes.horizontalDistance();
        if (at.y > floor() + 0.06 || Math.abs(goes.y) > 0.08 || had < LEAST || has > had || has < had * KNOCKED) return;
        Vec3 way = goes.multiply(1, 0, 1).scale(1 / Math.max(has, 1.0e-6)).scale(had);
        SableBridge.roll(meadow.level, body, way.subtract(goes).multiply(20, 0, 20), Vec3.ZERO);
        goes = new Vec3(way.x, goes.y, way.z);
    }

    /** @param tick blocks a tick */
    private void speed(Vec3 tick) {
        goes = tick;
        if (body != null) SableBridge.steer(meadow.level, body, tick.scale(20), 1, true, 0.5);
    }

    /** Off the fence and off whatever stands in the meadow, where nobody could get it back. */
    private void inside() {
        Vec3 was = at, had = goes, middle = meadow.world(HubRanch.MIDDLE), out = at.subtract(middle).multiply(1, 0, 1);
        double far = out.length(), most = HubRanch.RUN - 0.3;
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
        if (at.y < floor() - 1) at = new Vec3(at.x, floor(), at.z);
        if (at != was) Loose.put(meadow.level, body, at, 0);
        if (at != was || goes != had) speed(goes);
    }

    /** @param wall the way into it */
    private void bounce(Vec3 wall) {
        double in = goes.dot(wall);
        if (in > 0) goes = goes.subtract(wall.scale(in * 1.6));
    }

    boolean mayKick() {
        return holder == null && meadow.ticks() > kickAt;
    }

    void kick(Vec3 way, double up) {
        double most = Math.min(1, 0.6 / Math.max(way.length(), 0.01));
        speed(new Vec3(way.x * most, Math.min(up, 0.45), way.z * most));
        kickAt = meadow.ticks() + 8;
        thud(1.2f);
    }

    private void thud(float pitch) {
        sound(SoundEvents.WOOL_HIT, pitch);
    }

    private void sound(SoundEvent what, float pitch) {
        meadow.level.playSound(null, at.x, at.y, at.z, what, SoundSource.NEUTRAL, 0.7f, pitch);
    }

    // ---- In hand -----------------------------------------------------------------------------------

    /** On the meadow, and able to hold something. */
    private boolean has(Entity who) {
        if (who.isRemoved() || !who.isAlive() || who.level() != meadow.level || who.isSpectator()) return false;
        return !(who instanceof ServerPlayer) || who.position().closerThan(meadow.world(HubRanch.MIDDLE), HubRanch.RUN + 2.5);
    }

    private void clicked(ServerPlayer player) {
        if (holder == player) {
            Vec3 look = player.getLookAngle(), eye = player.getEyePosition(), from = eye.add(look.scale(0.8)).add(0, -0.2, 0);
            boolean wall = meadow.level.clip(new ClipContext(eye, from, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() != HitResult.Type.MISS;
            hurl(wall ? eye : from, look.scale(THROW).add(0, LOB, 0).add(player.getKnownMovement().multiply(20, 0, 20)));
            player.swing(InteractionHand.MAIN_HAND, true);
            throwsDone++;
            wantedUntil = meadow.ticks() + 60;
        } else if (!(holder instanceof ServerPlayer) && has(player)) {
            give(player);
            thrower = player;
            wantedUntil = meadow.ticks() + 400;
            sound(SoundEvents.ITEM_PICKUP, 0.8f);
        }
    }

    /** Into a player's hands or over a pet's head. */
    void give(Entity who) {
        Loose.remove(meadow.level, body);
        body = null;
        goes = Vec3.ZERO;
        holder = who;
        if (toy != null) toy.hold(who);
    }

    /** From there, that fast in blocks a second. */
    void hurl(Vec3 from, Vec3 fast) {
        let();
        at = from;
        goes = fast.scale(0.05);
        kickAt = meadow.ticks() + 8;
        sound(SoundEvents.SNOWBALL_THROW, 0.7f);
    }

    /** At rest there on the ground. */
    void lay(Vec3 ground) {
        let();
        at = new Vec3(ground.x, floor(), ground.z);
        goes = Vec3.ZERO;
        kickAt = meadow.ticks() + 12;
        thud(1.3f);
    }

    /** Whoever had it lets go. */
    void drop() {
        let();
        goes = Vec3.ZERO;
    }

    private void let() {
        holder = null;
        if (toy != null) toy.hold(null);
    }

    void remove() {
        if (toy != null) toy.discard();
        toy = null;
        holder = null;
        Loose.remove(meadow.level, body);
        body = null;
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
            if (free.isEmpty() || meadow.ball.busy()) return null;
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
            if (ball.busy()) return false;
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
