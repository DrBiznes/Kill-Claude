package com.killclaude.ranch.life;

import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.rooms.content.hub.RanchSpots;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A song round the campfire: a guitar, somebody who conducts, and somebody who cannot wait for the pause to end. */
final class Singalong implements Idea {
    @Override
    public String id() {
        return "singalong";
    }

    @Override
    public int weight(Meadow meadow) {
        return 3;
    }

    @Override
    public int rest() {
        return 6600;
    }

    @Override
    public boolean rare() {
        return true;
    }

    /** From the north, where the ring is open. */
    @Override
    public View view() {
        return new View(RanchSpots.FIRE.add(0.4, 3.4, -6), RanchSpots.FIRE.add(0, 0.4, 0.3));
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        if (free.size() < 6 || !meadow.open("fire")) return null;
        return new Song(meadow, free.subList(0, Math.min(10, free.size())));
    }

    /** One of the ring, and its place in degrees: 0 is east of the fire, 90 south. */
    private record Seat(HomePet pet, double angle, int job) {}

    private static final class Song extends Activity {
        private static final int SINGER = 0, GUITAR = 1, CONDUCTOR = 2, EARLY = 3;
        /** Ticks of one beat. */
        private static final int BEAT = 10;
        private static final int[] VERSE = {
                10, 13, 13, 15, 13, 10, 11, 10, 8, 10, -1, -1,
                10, 13, 13, 15, 18, 17, 15, 13, 11, 13, -1, -1};
        private static final int[] LAST = {8, 10, 11, 10, 8, 8};
        /** A bass note for every three beats. */
        private static final int[] LOW = {6, 3, 11, 6, 6, 11, 8, 13};
        /** When the pause begins, when the early one sings into it, and when they go on. */
        private static final int PAUSE = VERSE.length * BEAT, TOO_SOON = PAUSE + 22, ON = PAUSE + 100, HOLD = ON + LAST.length * BEAT, DONE = HOLD + 70;

        private final List<Seat> ring = new ArrayList<>();
        private final Vec3 fire;
        private @Nullable Prop body, neck, stick;
        private int song = -1;

        Song(Meadow meadow, List<HomePet> with) {
            super(meadow);
            hold("fire");
            fire = meadow.floor(meadow.world(RanchSpots.FIRE.add(RanchSpots.FIRE_SEAT, 0, 0))).add(-RanchSpots.FIRE_SEAT, 0, 0);
            int singers = with.size() - 1;
            for (int i = 0; i < with.size(); i++) {
                HomePet pet = with.get(i);
                join(pet);
                // Open to the north, and the one who conducts stands a little aside in the gap.
                if (i == singers) ring.add(new Seat(pet, -62, CONDUCTOR));
                else ring.add(new Seat(pet, -25 + 230.0 * i / (singers - 1), i == singers / 2 + 1 ? GUITAR : i == 1 ? EARLY : SINGER));
            }
        }

        private Vec3 seat(Seat one) {
            double a = Math.toRadians(one.angle), r = one.job == CONDUCTOR ? 2.3 : RanchSpots.FIRE_SEAT - 0.1;
            return fire.add(Math.cos(a) * r, 0, Math.sin(a) * r);
        }

        @Override
        protected boolean tick() {
            if (song < 0) {
                boolean there = true;
                for (Seat one : ring) {
                    if (one.pet.gone(seat(one), HomePet.RUN)) one.pet.turn(fire, 24);
                    else there = false;
                }
                if (!there && age < 360) return true;
                for (Seat one : ring) one.pet.hold(seat(one), Together.yaw(seat(one), fire));
                instruments();
                find(CONDUCTOR).ifPresent(pet -> pet.say("life.sing_start"));
                song = 0;
                return true;
            }
            int t = song++;
            boolean singing = t < PAUSE || t >= ON;
            for (Seat one : ring) sit(one, t, singing);
            if (t < PAUSE && t % BEAT == 0) play(t / BEAT, VERSE[t / BEAT]);
            if (t >= ON && t < HOLD && (t - ON) % BEAT == 0) play(VERSE.length + (t - ON) / BEAT, LAST[(t - ON) / BEAT]);
            if (t == TOO_SOON) tooSoon();
            if (t == TOO_SOON + 34) find(EARLY).ifPresent(pet -> {
                pet.act("shrug");
                pet.say("life.sing_sorry");
            });
            // The last note: all of it at once, and again softer, for as long as it holds.
            if (t == HOLD || t == HOLD + 14 || t == HOLD + 30 || t == HOLD + 48) {
                float soft = 0.55f - (t - HOLD) * 0.006f;
                for (int step : new int[] {6, 10, 13}) Together.sound(meadow, fire, SoundEvents.NOTE_BLOCK_HARP.value(), soft, Together.pitch(step));
                Together.sound(meadow, fire, SoundEvents.NOTE_BLOCK_BASS.value(), soft, Together.pitch(6));
                for (Seat one : ring) if (one.job != CONDUCTOR) Together.noteOver(meadow, one.pet.position(), 6);
            }
            if (t == DONE - 16) {
                for (Seat one : ring) one.pet.act("clap");
                find(GUITAR).ifPresent(pet -> pet.say("life.sing_end"));
            }
            return t < DONE + 20;
        }

        private java.util.Optional<HomePet> find(int job) {
            return ring.stream().filter(one -> one.job == job).map(Seat::pet).findFirst();
        }

        private void sit(Seat one, int t, boolean singing) {
            Vec3 at = seat(one);
            float yaw = Together.yaw(at, fire);
            boolean last = t >= HOLD && t < DONE - 16;
            // All sway the same way at the same time.
            double sway = singing && !last && t < DONE - 16 ? Math.sin(t * Math.PI / (BEAT * 3)) * 0.2 : 0;
            double a = Math.toRadians(one.angle);
            Vec3 to = at.add(-Math.sin(a) * sway, 0, Math.cos(a) * sway);
            boolean sings = singing && t < DONE - 16;
            if (one.job == EARLY && t >= TOO_SOON && t < TOO_SOON + 8) sings = true;
            // Everybody looks at the one who came in too early.
            if (t > TOO_SOON + 8 && t < ON - 10 && one.job != EARLY) {
                HomePet early = find(EARLY).orElse(null);
                if (early != null) yaw = Together.yaw(at, early.position());
            }
            one.pet.hold(to.add(0, -0.08, 0), yaw);
            one.pet.loop(sings ? one.job == CONDUCTOR ? "cheer" : "sing" : "");
            if (one.job == GUITAR && body != null) {
                Vec3 front = Vec3.directionFromRotation(0, yaw), side = new Vec3(-front.z, 0, front.x);
                Vec3 hands = one.pet.position().add(front.scale(0.42)).add(0, 0.34, 0);
                body.to(hands.add(side.scale(-0.1))).turn(yaw, 0, 0);
                neck.to(hands.add(side.scale(0.3)).add(0, 0.2, 0)).turn(yaw, 0, 50);
            }
            if (one.job == CONDUCTOR && stick != null) {
                Vec3 front = Vec3.directionFromRotation(0, yaw);
                double beat = sings ? Math.sin(t * Math.PI / BEAT) : 0;
                stick.to(one.pet.position().add(front.scale(0.45)).add(0, 0.95 + Math.abs(beat) * 0.3, 0)).turn(yaw, 20, beat * 40);
            }
        }

        private void instruments() {
            body = prop(fire.add(0, 2, 0)).block(Blocks.STRIPPED_ACACIA_WOOD).size(0.4, 0.34, 0.14);
            neck = prop(fire.add(0, 2, 0)).block(Blocks.DARK_OAK_PLANKS).size(0.09, 0.55, 0.08);
            stick = prop(fire.add(0, 2, 0)).block(Blocks.END_ROD).size(0.5, 0.75, 0.5);
        }

        private void play(int beat, int step) {
            if (step >= 0) {
                Together.sound(meadow, fire, SoundEvents.NOTE_BLOCK_HARP.value(), 0.5f, Together.pitch(step));
                Together.sound(meadow, fire, SoundEvents.NOTE_BLOCK_GUITAR.value(), 0.3f, Together.pitch(step));
                Seat one = ring.get(random.nextInt(ring.size()));
                Together.noteOver(meadow, one.pet.position(), step);
                if (beat % 2 == 0) Together.noteOver(meadow, ring.get(beat % ring.size()).pet.position(), step);
            }
            if (beat % 3 == 0) Together.sound(meadow, fire, SoundEvents.NOTE_BLOCK_BASS.value(), 0.4f, Together.pitch(LOW[beat / 3 % LOW.length]));
        }

        private void tooSoon() {
            find(EARLY).ifPresent(pet -> {
                pet.hop(0.2);
                Together.sound(meadow, pet.position(), SoundEvents.NOTE_BLOCK_BIT.value(), 0.6f, Together.pitch(20));
                for (int i = 0; i < 3; i++) Together.noteOver(meadow, pet.position().add((i - 1) * 0.3, i * 0.15, 0), 2);
            });
        }

        @Override
        protected void end() {
            for (HomePet pet : cast) pet.down();
        }

        @Override
        protected boolean without(HomePet gone) {
            ring.removeIf(one -> {
                if (one.pet != gone) return false;
                if (one.job == GUITAR && body != null) {
                    body.discard();
                    neck.discard();
                    body = null;
                }
                if (one.job == CONDUCTOR && stick != null) {
                    stick.discard();
                    stick = null;
                }
                return true;
            });
            return ring.size() >= 4;
        }
    }
}
