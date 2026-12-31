package com.killclaude.ranch.life;

import com.killclaude.rooms.content.hub.HubRanch;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** One dances, another joins, then everybody, in rows and in step. It ends in one pose, a silence, and nobody will speak of it. */
final class EverybodyDances implements Idea {
    /** The middle of the floor, from the middle of the meadow. They face west. */
    private static final double EAST = -4.5, SOUTH = 0;
    /** Ticks of one beat: four of them are one round of the dance. */
    private static final int BEAT = 6;

    @Override
    public String id() {
        return "everybody_dances";
    }

    @Override
    public int weight(Meadow meadow) {
        return 3;
    }

    @Override
    public int rest() {
        return 7800;
    }

    @Override
    public boolean rare() {
        return true;
    }

    @Override
    public View view() {
        Vec3 at = HubRanch.MIDDLE.add(EAST, 0, SOUTH);
        return new View(at.add(-5.6, 3.4, 1.2), at.add(-0.3, 0.3, 0));
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        if (free.size() < 5) return null;
        Dance made = new Dance(meadow, free);
        return made.hold("west") ? made : null;
    }

    /** A dancer and its place: row 0 is at the front. */
    private record Dancer(HomePet pet, int row, double side, int since) {}

    private static final class Dance extends Activity {
        /** When the second looks, joins, three more come, and everybody, in ticks; then the beats of what all do together. */
        private static final int LOOKS = 40, SECOND = 60, THREE = 108, ALL = 156, TOGETHER = 228;
        private static final int BEATS = 56, POSE = TOGETHER + BEATS * BEAT, QUIET = POSE + 40, OFF = QUIET + 60;
        /** Where each in turn stands: the first in the front, the others round it. */
        private static final double[] SIDES = {-0.65, 0.65, -1.95, 1.95};
        private static final int[] LINE = {6, 6, 18, 6, 9, 9, 11, 13};

        private final List<Dancer> dancers = new ArrayList<>();
        private boolean off;

        Dance(Meadow meadow, List<HomePet> free) {
            super(meadow);
            add(free.stream().min(Comparator.comparingDouble(pet -> pet.distanceToSqr(Together.ground(meadow, EAST, SOUTH)))).orElseThrow());
            List<HomePet> others = new ArrayList<>(free);
            others.remove(dancers.getFirst().pet);
            // The next four are spoken for from the start, so that nothing else calls them away.
            others.stream().limit(4).forEach(this::add);
        }

        private void add(HomePet pet) {
            int i = dancers.size();
            join(pet);
            dancers.add(new Dancer(pet, i / 4, SIDES[i % 4], age));
        }

        private Vec3 place(Dancer one) {
            return Together.ground(meadow, EAST - 1.6 + one.row * 1.35, SOUTH + one.side);
        }

        /** How many are dancing by now. */
        private int called() {
            return Math.min(dancers.size(), age < SECOND ? 1 : age < THREE ? 2 : age < ALL ? 5 : dancers.size());
        }

        @Override
        protected boolean tick() {
            // Whoever gets free while there is still time to run over joins in too.
            if (age >= ALL && age < TOGETHER - 40 && age % BEAT == 0) for (HomePet pet : meadow.idle(pet -> !pet.wrapped())) if (dancers.size() < 16) add(pet);
            if (off) return walkOff();
            int beat = (age - TOGETHER) / BEAT;
            boolean step = age % BEAT == 0;
            for (int i = 0; i < dancers.size(); i++) {
                Dancer one = dancers.get(i);
                if (i >= called()) {
                    if (i == 1 && age > LOOKS) one.pet.turn(dancers.getFirst().pet.position(), 12);
                    continue;
                }
                dance(one, beat, step);
            }
            if (age == LOOKS) dancers.get(1).pet.act("ready");
            if (age == 12) dancers.getFirst().pet.say("life.dance_start");
            if (age < POSE && step) music((age / BEAT));
            if (age >= TOGETHER && age < POSE && step) answer();
            if (age == POSE) {
                for (Dancer one : dancers) one.pet.act("point");
                for (HomePet pet : cast) Together.speck(meadow, pet.position().add(0, 1.4, 0), 0xF5C531, 4, 0.2);
                Vec3 at = Together.ground(meadow, EAST, SOUTH);
                Together.sound(meadow, at, SoundEvents.NOTE_BLOCK_PLING.value(), 0.6f, Together.pitch(18));
                Together.sound(meadow, at, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 0.6f, 1);
            }
            if (age == QUIET - 4) dancers.get(random.nextInt(dancers.size())).pet.say("life.dance_end");
            if (age >= QUIET) {
                off = true;
                for (Dancer one : dancers) {
                    one.pet.down();
                    one.pet.loop("");
                }
            }
            return age < OFF + 60;
        }

        private void dance(Dancer one, int beat, boolean step) {
            HomePet pet = one.pet;
            Vec3 at = place(one);
            if (!pet.propped()) {
                if (age < TOGETHER - 30 ? !pet.gone(at, HomePet.RUN) : !pet.gone(at, HomePet.RUN) && age < TOGETHER) return;
                pet.hold(at, 90);
            }
            // After the last note nobody moves a finger.
            if (age >= POSE) {
                pet.hold(at, 90);
                pet.loop("");
                if (age == POSE + 16 || age == POSE + 32) pet.act("point");
                return;
            }
            String loop = "dance";
            double up = 0;
            float yaw = 90;
            if (age >= TOGETHER) {
                int part = beat / 8;
                int into = (age - TOGETHER) % BEAT;
                switch (part) {
                    case 1 -> loop = "dance_spin";
                    // Claps on every second beat, over a step.
                    case 2 -> {
                        if (step && beat % 2 == 0) pet.act("clap");
                    }
                    // Jumps, all on the same beat.
                    case 3, 6 -> {
                        loop = "cheer";
                        if (beat % 2 == 0) up = Math.sin((into + 1) / (double) BEAT * Math.PI) * 0.7;
                    }
                    // A wave through the rows, from the front to the back and again.
                    case 4, 5 -> {
                        double wave = ((age - TOGETHER) / (double) BEAT - one.row * 0.8) % 4;
                        boolean crest = wave >= 0 && wave < 1.6;
                        up = crest ? Math.sin(wave / 1.6 * Math.PI) * 0.9 : 0;
                        loop = crest ? "cheer" : "";
                    }
                    default -> yaw = 90 + (beat % 4 < 2 ? 30 : -30);
                }
            }
            pet.hold(at.add(0, up, 0), yaw);
            pet.loop(loop);
        }

        /** Drum on the one and three, hat between, and the bass line on top. */
        private void music(int beat) {
            Vec3 at = Together.ground(meadow, EAST, SOUTH);
            Together.sound(meadow, at, (beat % 2 == 0 ? SoundEvents.NOTE_BLOCK_BASEDRUM : SoundEvents.NOTE_BLOCK_HAT).value(), age < ALL ? 0.35f : 0.5f, 1);
            if (age >= SECOND) Together.sound(meadow, at, SoundEvents.NOTE_BLOCK_PLING.value(), 0.35f, Together.pitch(LINE[beat % LINE.length]));
            if (age >= ALL && beat % 4 == 0) Together.sound(meadow, at, SoundEvents.NOTE_BLOCK_BASS.value(), 0.45f, Together.pitch(6));
            if (beat % 2 == 0) {
                HomePet pet = dancers.get(random.nextInt(Math.max(1, called()))).pet;
                Together.noteOver(meadow, pet.position(), LINE[beat % LINE.length]);
            }
        }

        /** A person who jumps or sneaks along gets the same back from those closest. */
        private void answer() {
            for (ServerPlayer player : meadow.watching()) {
                boolean jumps = !player.onGround() && !player.getAbilities().flying, sneaks = player.isShiftKeyDown();
                if (!jumps && !sneaks || player.position().distanceTo(Together.ground(meadow, EAST, SOUTH)) > 9) continue;
                dancers.stream().map(Dancer::pet).filter(HomePet::propped).sorted(Comparator.comparingDouble(pet -> pet.distanceToSqr(player))).limit(3).forEach(pet -> {
                    pet.facing(Together.yaw(pet.position(), player.position()));
                    if (sneaks) pet.loop("sneak");
                    else pet.hold(pet.position().add(0, 0.6, 0), pet.getYRot());
                });
            }
        }

        /** Each goes somewhere else, as if it had only been passing. */
        private boolean walkOff() {
            for (int i = 0; i < dancers.size(); i++) {
                HomePet pet = dancers.get(i).pet;
                if (age == QUIET + 1 + i % 5 * 4) {
                    Vec3 to = meadow.spot(pet.position());
                    pet.go(to, HomePet.WALK);
                }
                if (age == QUIET + 30 && i == 0) pet.act("whistle");
            }
            return age < OFF;
        }

        @Override
        protected void end() {
            for (HomePet pet : cast) if (pet.propped()) pet.down();
        }

        @Override
        protected boolean without(HomePet gone) {
            dancers.removeIf(one -> one.pet == gone);
            return dancers.size() >= 2;
        }
    }
}
