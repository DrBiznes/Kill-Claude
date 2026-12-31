package com.killclaude.ranch.life;

import com.killclaude.rooms.content.hub.HubRanch;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The seesaw behind the yards. Two of them rock on it, and whoever really stands on it is heavier than any of them. */
public final class Seesaw {
    /** The axle over the ground, and how far the plank tips, in radians. */
    public static final double AXLE = 0.56, TIPS = 0.2;
    /** Its place for {@link Activity#hold}. */
    static final String PLACE = "seesaw";

    private final Meadow meadow;
    private @Nullable Toy toy;
    private double tip = TIPS;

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

    void tick() {
        if (toy == null || toy.isRemoved()) toy = Toy.make(meadow.level, Toy.Kind.SEESAW, at());
        int stands = -1;
        for (ServerPlayer player : meadow.level.players()) {
            if (player.isSpectator()) continue;
            for (int i = 0; i < 2; i++) {
                Vec3 end = end(i);
                if (Math.abs(player.getX() - end.x) < 0.9 && Math.abs(player.getZ() - end.z) < 0.8 && player.getY() - end.y < 0.6 && player.getY() > end.y - 1) stands = i;
            }
        }
        boolean left = sits(0), right = sits(1);
        double to = stands >= 0 ? stands == 0 ? -TIPS : TIPS : left && right ? Math.sin(meadow.ticks() * 0.09) * TIPS : left ? -TIPS : right ? TIPS : tip < 0 ? -TIPS : TIPS;
        double turned = Mth.clamp(to - tip, -0.1, 0.1) * (stands >= 0 ? 1 : 0.6);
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
