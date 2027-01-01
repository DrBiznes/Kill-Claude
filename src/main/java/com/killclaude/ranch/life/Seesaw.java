package com.killclaude.ranch.life;

import com.killclaude.rooms.content.hub.HubRanch;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The seesaw behind the yards. Two of them rock on it, and whoever really stands on it is heavier than any of them. But not than three that land on
 * the other end at once, or than another player: then they fly ({@link Fling}).
 */
public final class Seesaw {
    /** The axle over the ground, and how far the plank tips, in radians. */
    public static final double AXLE = 0.56, TIPS = 0.2;
    /** Its place for {@link Activity#hold}. */
    static final String PLACE = "seesaw";
    /** Blocks up for somebody whom another player's jump throws. */
    private static final double BY_PLAYER = 6;
    /** Whoever stands there this long is asking for it. */
    private static final int ASKING = 40;

    private final Meadow meadow;
    private @Nullable Toy toy;
    private double tip = TIPS;
    /** Who stands on each end, how high everybody near was at the last tick, and for how long somebody has stood there. */
    private final ServerPlayer[] on = new ServerPlayer[2];
    private final Map<UUID, Double> high = new HashMap<>();
    private int stood, flungAt = -100, askAt;
    /** The end that pets weigh down though they don't ride it, and until when. */
    private int loaded = -1, loadedUntil;
    /** Someone came down on this end from above in this tick, or -1. */
    private int landed = -1;

    Seesaw(Meadow meadow) {
        this.meadow = meadow;
    }

    static List<AABB> room() {
        return List.of(new AABB(HubRanch.SEESAW.x - 2.6, HubRanch.SEESAW.y, HubRanch.SEESAW.z - 0.6, HubRanch.SEESAW.x + 2.6, HubRanch.SEESAW.y + 1, HubRanch.SEESAW.z + 0.6));
    }

    /** Where one stands on that end, 0 on the left (low x), from the seesaw's own place on the ground. */
    static Vec3 seat(int i, double tip) {
        double side = i == 0 ? -1 : 1;
        return new Vec3(side * Math.cos(tip) * (HubRanch.SEESAW_HALF - 0.35), AXLE + 0.06 - side * Math.sin(tip) * HubRanch.SEESAW_HALF, 0);
    }

    Vec3 at() {
        return meadow.world(HubRanch.SEESAW);
    }

    /** That end of the plank as it is now. */
    Vec3 end(int i) {
        return at().add(seat(i, tip));
    }

    /** The same with that end up. */
    Vec3 raised(int i) {
        return at().add(seat(i, i == 0 ? TIPS : -TIPS));
    }

    /** On the grass beside that end. */
    Vec3 beside(int i) {
        return at().add((i == 0 ? -1 : 1) * (HubRanch.SEESAW_HALF - 0.35), 0, 0.9);
    }

    @Nullable Toy toy() {
        return toy;
    }

    boolean sits(int i) {
        return toy != null && toy.getPassengers().stream().anyMatch(one -> one instanceof HomePet pet && pet.seat() == i);
    }

    /** The end that a player stands on, or -1. */
    int stands() {
        return on[0] != null ? 0 : on[1] != null ? 1 : -1;
    }

    /** Whether somebody has stood there for a while, and wants to see something. */
    boolean asks() {
        return stood >= ASKING;
    }

    /** They have stood there for so long that whoever has time will have to do. */
    boolean patient() {
        return stood >= ASKING * 5;
    }

    /** The end a player came down on from above just now, or -1. */
    int landed() {
        return landed;
    }

    /** Pets stand on that end. Say it every tick. */
    void load(int i) {
        loaded = i;
        loadedUntil = meadow.ticks() + 1;
    }

    private void look() {
        on[0] = on[1] = null;
        landed = -1;
        Vec3 middle = at();
        for (ServerPlayer player : meadow.level.players()) {
            if (player.isSpectator() || player.isPassenger() || !player.position().closerThan(middle, 14)) {
                high.remove(player.getUUID());
                continue;
            }
            double y = player.getY(), was = high.getOrDefault(player.getUUID(), y);
            high.put(player.getUUID(), y);
            for (int i = 0; i < 2; i++) {
                Vec3 end = end(i);
                if (Math.abs(player.getX() - end.x) > 0.9 || Math.abs(player.getZ() - end.z) > 0.8 || y - end.y > 0.6 || y < end.y - 1) continue;
                on[i] = player;
                // Onto the end that is up, from above it.
                if (y < was - 0.05 && was > end.y - 0.1 && (i == 0 ? tip > 0 : tip < 0)) landed = i;
            }
        }
        high.keySet().removeIf(id -> meadow.level.getPlayerByUUID(id) == null);
        stood = on[0] == null && on[1] == null ? 0 : stood + 1;
    }

    void tick() {
        if (toy == null || toy.isRemoved()) toy = Toy.make(meadow.level, Toy.Kind.SEESAW, at());
        look();
        // Of two that stand there the one below stays below, unless the other comes down hard.
        int stands = landed >= 0 ? landed : on[0] != null && on[1] != null ? tip < 0 ? 0 : 1 : stands();
        if (landed >= 0 && on[1 - landed] != null) fling(on[1 - landed], BY_PLAYER);
        if (asks() && meadow.ticks() > askAt && meadow.open(PLACE)) {
            askAt = meadow.ticks() + 60;
            meadow.start(Fling.IT, meadow.idle(pet -> true));
        }
        boolean left = sits(0), right = sits(1), weighs = meadow.ticks() <= loadedUntil;
        double to = stands >= 0 ? stands == 0 ? -TIPS : TIPS : weighs ? loaded == 0 ? -TIPS : TIPS
                : left && right ? Math.sin(meadow.ticks() * 0.09) * TIPS : left ? -TIPS : right ? TIPS : tip < 0 ? -TIPS : TIPS;
        double turned = Mth.clamp(to - tip, -0.1, 0.1) * (stands >= 0 || weighs ? 1 : 0.6);
        tip += turned;
        toy.turn(tip);
        if (stands < 0 || Math.abs(turned) < 0.05) return;
        Vec3 end = end(stands);
        meadow.level.playSound(null, end.x, end.y, end.z, SoundEvents.WOOD_HIT, SoundSource.NEUTRAL, 0.8f, 0.8f);
        // Up it goes when somebody big gets on at the other end, and down on the same end again.
        for (Entity one : List.copyOf(toy.getPassengers())) {
            if (!(one instanceof HomePet pet) || pet.seat() == stands) continue;
            int seat = pet.seat();
            pet.puff(4);
            pet.leap(end(seat).add(0, 0.2, 0), 3.4, 26, back -> back.sit(toy, seat));
        }
    }

    /** So many land on that end at once. @return the player who stood on the other and flies now, or null */
    @Nullable ServerPlayer slam(int i, int pets) {
        Vec3 end = end(i);
        meadow.level.playSound(null, end.x, end.y, end.z, SoundEvents.WOOD_HIT, SoundSource.NEUTRAL, 1, 0.6f);
        // A second look: they may have stepped off since.
        ServerPlayer who = on[1 - i];
        if (who == null || who.isRemoved()) return null;
        fling(who, 3.5 + 1.5 * pets);
        // At once, or it would still hold the plank down.
        on[1 - i] = null;
        tip = i == 0 ? -TIPS : TIPS;
        return who;
    }

    /** Straight up. Falls at the ranch hurt nobody (ranch/play). */
    private void fling(ServerPlayer who, double blocks) {
        if (meadow.ticks() < flungAt + 10) return;
        flungAt = meadow.ticks();
        who.setDeltaMovement(who.getKnownMovement().x * 0.2, speed(blocks), who.getKnownMovement().z * 0.2);
        who.hurtMarked = true;
        who.resetFallDistance();
        meadow.level.sendParticles(ParticleTypes.POOF, who.getX(), who.getY() + 0.1, who.getZ(), 14, 0.35, 0.05, 0.35, 0.04);
        meadow.level.playSound(null, who.getX(), who.getY(), who.getZ(), SoundEvents.PISTON_EXTEND, SoundSource.NEUTRAL, 0.6f, 1.4f);
    }

    /** How fast somebody has to leave the ground to come up that high, in blocks a tick. */
    static double speed(double blocks) {
        for (double up = 0.4; up < 3; up += 0.02) {
            double y = 0, now = up;
            while (now > 0) {
                y += now;
                now = (now - 0.08) * 0.98;
            }
            if (y >= blocks) return up;
        }
        return 1;
    }

    void remove() {
        if (toy != null) toy.discard();
        toy = null;
    }

    /** Two on it, until they have had enough. */
    static final class Play implements Idea {
        @Override
        public String id() {
            return "seesaw";
        }

        @Override
        public Activity begin(Meadow meadow, List<HomePet> free) {
            if (free.size() < 2 || !meadow.open(PLACE)) return null;
            return new Running(meadow, free.get(0), free.get(1));
        }
    }

    private static final class Running extends Activity {
        private final HomePet[] ends;
        private int both;

        Running(Meadow meadow, HomePet a, HomePet b) {
            super(meadow);
            hold(PLACE);
            join(a);
            join(b);
            ends = new HomePet[] {a, b};
        }

        @Override
        protected boolean tick() {
            Toy toy = meadow.seesaw.toy();
            if (toy == null) return false;
            // Whoever stays on it wants to fly too: they make room for those who see to that.
            if (meadow.seesaw.stood > ASKING * 2) return false;
            for (int i = 0; i < 2; i++) {
                HomePet pet = ends[i];
                if (pet.isPassenger()) pet.facing(i == 0 ? -90 : 90);
                else if (!pet.leaping() && pet.gone(meadow.seesaw.beside(i), HomePet.RUN)) pet.sit(toy, i);
            }
            if (ends[0].isPassenger() && ends[1].isPassenger()) both++;
            return both < 700 && age < 1600;
        }
    }
}
