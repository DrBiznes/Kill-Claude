package com.killclaude.ranch.life;

import com.killclaude.rooms.content.hub.HubRanch;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A parade: a drum in front, twos behind it, a banner in the middle. East along the main path, round, and a bow in one line. */
final class March implements Idea {
    /** How far one marches in a tick, and how long one step is. */
    private static final double PACE = 0.09;
    private static final int BEAT = 8;
    /** The way, from the middle of the meadow: east along the path, a half circle north, and back. */
    private static final double START = -16.5, TURN = 8, ROUND = 1.8, LINE = 0.2, HALF_CIRCLE = Math.PI * ROUND;
    /** Where on the way the leader stands before they set off, and where it halts. */
    private static final double FROM = 8, TO = FROM + 48 * BEAT * PACE;

    @Override
    public String id() {
        return "parade";
    }

    @Override
    public int weight(Meadow meadow) {
        return 3;
    }

    @Override
    public int rest() {
        return 7200;
    }

    @Override
    public boolean rare() {
        return true;
    }

    @Override
    public View view() {
        return new View(HubRanch.MIDDLE.add(1.5, 5, 8), HubRanch.MIDDLE.add(0.5, 0, -1.5));
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        return free.size() < 6 ? null : new Marching(meadow, free);
    }

    /** The point so far along the way, on the ground of the meadow, from its middle: x east, z south, and in y the yaw. */
    private static Vec3 way(double s) {
        double straight = TURN - START;
        if (s <= straight) return new Vec3(START + s, -90, LINE);
        double round = (s - straight) / ROUND;
        if (round < Math.PI) return new Vec3(TURN + Math.sin(round) * ROUND, -90 - Math.toDegrees(round), LINE - ROUND + Math.cos(round) * ROUND);
        return new Vec3(TURN - (s - straight - HALF_CIRCLE), 90, LINE - 2 * ROUND);
    }

    /** Where one marches: so far behind the leader and so far beside its way, and what it does there: 0 marches, 1 drums, 2 the banner. */
    private record Place(HomePet pet, double behind, double side, int job) {}

    private static final class Marching extends Activity {
        private static final int[] TUNE = {
                6, 6, 10, 13, 15, 15, 13, -1, 11, 11, 10, 10, 8, 10, 6, -1,
                6, 6, 10, 13, 15, 18, 13, -1, 11, 15, 13, 10, 8, 8, 6, -1,
                10, 13, 13, 10, 11, 15, 15, 11, 13, 10, 8, 10, 6, 13, 18, -1};
        private static final int[] BASS = {6, 11, 11, 13, 6, 11, 11, 13, 10, 11, 13, 6};
        private static final int[] COLOURS = {0xF25C5C, 0xF5C531, 0x6FD08C, 0x6FB7F4, 0xF47FB7};

        private final List<Place> ranks = new ArrayList<>();
        private final List<HomePet> watchers = new ArrayList<>();
        private final List<HomePet> line = new ArrayList<>();
        private final double[] floor = new double[2];
        /** 0 falling in, 1 marching, 2 into the line, 3 bowing. */
        private int phase, since;
        private double front = FROM;
        private @Nullable Prop drum, skin;
        private final Prop[] poles = new Prop[2], cloth = new Prop[8];

        Marching(Meadow meadow, List<HomePet> free) {
            super(meadow);
            int marching = Math.min(12, free.size() - (free.size() >= 10 ? 2 : 0));
            double behind = 0;
            int left = marching - 1;
            join(free.getFirst());
            ranks.add(new Place(free.getFirst(), 0, 0, 1));
            // Two twos, then the banner between two that walk one after the other, then the rest in twos.
            int next = 1;
            for (int row = 0; left > 0; row++) {
                behind += 1.2;
                if (row == 2 && left >= 2) {
                    for (int i = 0; i < 2; i++) {
                        HomePet pet = free.get(next++);
                        join(pet);
                        ranks.add(new Place(pet, behind + i * 1.9, 0, 2));
                    }
                    behind += 1.9;
                    left -= 2;
                    continue;
                }
                int wide = Math.min(2, left);
                for (int i = 0; i < wide; i++) {
                    HomePet pet = free.get(next++);
                    join(pet);
                    ranks.add(new Place(pet, behind, wide == 1 ? 0 : i == 0 ? -0.55 : 0.55, 0));
                }
                left -= wide;
            }
            for (; next < free.size() && watchers.size() < 4; next++) {
                join(free.get(next));
                watchers.add(free.get(next));
            }
            floor[0] = Together.ground(meadow, -10, LINE).y;
            floor[1] = Together.ground(meadow, 2, LINE - 2 * ROUND).y;
        }

        private Vec3 spot(double s, double side) {
            Vec3 on = way(Math.max(0, s));
            double yaw = Math.toRadians(on.y);
            Vec3 at = meadow.world(HubRanch.MIDDLE.add(on.x - Math.cos(yaw) * side, 0, on.z - Math.sin(yaw) * side));
            return new Vec3(at.x, floor[on.z < LINE - ROUND ? 1 : 0], at.z);
        }

        private float heading(double s) {
            return (float) way(Math.max(0, s)).y;
        }

        /** Those that only watch stand between the two legs of the way, faces south. */
        private Vec3 stand(int i) {
            return Together.ground(meadow, -6 + i * 3.4, LINE - ROUND);
        }

        private void next() {
            phase++;
            since = 0;
        }

        @Override
        protected boolean tick() {
            since++;
            if (phase == 0) {
                boolean there = true;
                for (Place one : ranks) {
                    Vec3 to = spot(front - one.behind, one.side);
                    if (one.pet.propped()) continue;
                    if (one.pet.gone(to, HomePet.RUN)) one.pet.hold(to, heading(front - one.behind));
                    else there = false;
                }
                if (there || since > 300) {
                    for (Place one : ranks) one.pet.hold(spot(front - one.behind, one.side), heading(front - one.behind));
                    dress();
                    ranks.getFirst().pet.say("life.parade_start");
                    next();
                }
            } else if (phase == 1) {
                march();
                if (front >= TO) {
                    halt();
                    next();
                }
            } else if (phase == 2) {
                boolean there = true;
                for (int i = 0; i < line.size(); i++) {
                    Vec3 to = slot(i);
                    boolean is = line.get(i).gone(to, HomePet.RUN);
                    if (is) line.get(i).turn(to.add(0, 0, 9), 24);
                    there &= is;
                }
                if (there && since > 20 || since > 200) next();
            } else {
                for (int i = 0; i < line.size(); i++) line.get(i).hold(slot(i), 0);
                if (since == 8 || since == 40) for (HomePet pet : line) pet.act("bow");
                if (since == 10) {
                    Together.sound(meadow, slot(line.size() / 2), SoundEvents.NOTE_BLOCK_CHIME.value(), 0.5f, Together.pitch(18));
                    for (int i = 0; i < line.size(); i++) Together.speck(meadow, slot(i).add(0, 1.6, 0), COLOURS[i % COLOURS.length], 6, 0.3);
                    for (HomePet pet : watchers) pet.act("clap");
                    line.get(line.size() / 2).say("life.parade_end");
                }
                if (since > 80) return false;
            }
            cheer();
            return age < 1500;
        }

        private Vec3 slot(int i) {
            return Together.ground(meadow, -3.5 + i * 1.05 - (line.size() - 6) * 0.45, -1.2);
        }

        /** The watchers go to their places, turn with the parade and wave. */
        private void cheer() {
            Vec3 head = ranks.isEmpty() ? meadow.world(HubRanch.MIDDLE) : ranks.getFirst().pet.position();
            for (int i = 0; i < watchers.size(); i++) {
                HomePet pet = watchers.get(i);
                if (!pet.gone(stand(i), HomePet.RUN)) continue;
                if (phase < 3) pet.turn(new Vec3(head.x, pet.getY(), Math.max(head.z, pet.getZ() + 1.5)), 8);
                else pet.turn(pet.position().add(0, 0, 5), 8);
                if (phase == 1 && (age + i * 11) % 34 == 0) pet.act("wave");
            }
        }

        private void dress() {
            Vec3 at = ranks.getFirst().pet.position();
            drum = prop(at).block(Blocks.RED_CONCRETE).size(0.46, 0.34, 0.46);
            skin = prop(at).block(Blocks.WHITE_CONCRETE).size(0.5, 0.06, 0.5);
            if (ranks.stream().filter(one -> one.job == 2).count() < 2) return;
            for (int i = 0; i < 2; i++) poles[i] = prop(at).block(Blocks.STRIPPED_OAK_LOG).size(0.09, 1.5, 0.09);
            for (int i = 0; i < cloth.length; i++) cloth[i] = prop(at).block(i % 2 == 0 ? Blocks.TERRACOTTA : Blocks.BONE_BLOCK).size(0.05, 0.6, 0.26);
        }

        private void march() {
            front = Math.min(TO, front + PACE);
            List<Vec3> flags = new ArrayList<>(2);
            for (Place one : ranks) {
                double s = front - one.behind;
                Vec3 at = spot(s, one.side);
                one.pet.hold(at, heading(s));
                one.pet.loop("march");
                if (one.job == 2) flags.add(at);
                if (one.job == 1 && drum != null) {
                    double yaw = Math.toRadians(heading(s));
                    Vec3 before = at.add(-Math.sin(yaw) * 0.52, 0.38, Math.cos(yaw) * 0.52);
                    drum.to(before).turn(heading(s), 0, 0);
                    skin.to(before.add(0, 0.2, 0)).turn(heading(s), 0, 0);
                }
            }
            banner(flags);
            play(since - 1);
        }

        private void banner(List<Vec3> flags) {
            if (poles[0] == null) return;
            if (flags.size() < 2) {
                for (Prop one : poles) one.discard();
                for (Prop one : cloth) one.discard();
                poles[0] = null;
                return;
            }
            Vec3 a = flags.get(0).add(0, 1.25, 0), b = flags.get(1).add(0, 1.25, 0), along = b.subtract(a);
            for (int i = 0; i < 2; i++) poles[i].to((i == 0 ? a : b).add(0, -0.05, 0));
            float yaw = Together.yaw(a, b);
            Vec3 aside = new Vec3(-along.z, 0, along.x).normalize();
            double wide = Math.hypot(along.x, along.z) / cloth.length;
            for (int i = 0; i < cloth.length; i++) {
                double wave = Math.sin(since * 0.35 - i * 0.9);
                Vec3 at = a.add(along.scale((i + 0.5) / cloth.length)).add(aside.scale(wave * 0.09)).add(0, 0.4 + Math.sin(since * 0.35 - i * 0.9 + 1) * 0.04, 0);
                cloth[i].to(at).turn(yaw, 0, 0).size(0.05, 0.6, wide * 1.05);
            }
        }

        /** The march, a note a step: flute on top, drum on one and three, snare between, and the bass at each new bar. */
        private void play(int tick) {
            int beat = tick / BEAT;
            if (tick % BEAT != 0 || beat >= TUNE.length) return;
            Vec3 at = ranks.getFirst().pet.position();
            if (TUNE[beat] >= 0) Together.sound(meadow, at, SoundEvents.NOTE_BLOCK_FLUTE.value(), 0.5f, Together.pitch(TUNE[beat]));
            Together.sound(meadow, at, (beat % 2 == 0 ? SoundEvents.NOTE_BLOCK_BASEDRUM : SoundEvents.NOTE_BLOCK_SNARE).value(), 0.4f, 1);
            if (beat % 4 == 0) Together.sound(meadow, at, SoundEvents.NOTE_BLOCK_BASS.value(), 0.5f, Together.pitch(BASS[beat / 4]));
            if (beat % 2 == 0) for (int i = 0; i < 2; i++) {
                Place one = ranks.get(random.nextInt(ranks.size()));
                Together.speck(meadow, one.pet.position().add(0, 1.5, 0), COLOURS[random.nextInt(COLOURS.length)], 2, 0.25);
            }
        }

        private void halt() {
            for (Place one : ranks) {
                one.pet.down();
                one.pet.loop("");
                line.add(one.pet);
            }
            // Whoever stands furthest west goes furthest west, so that nobody crosses.
            line.sort(java.util.Comparator.comparingDouble(HomePet::getX));
            for (Prop one : new Prop[] {drum, skin, poles[0], poles[1]}) if (one != null) one.discard();
            for (Prop one : cloth) if (one != null) one.discard();
            poles[0] = null;
            drum = null;
        }

        @Override
        protected void end() {
            for (HomePet pet : cast) pet.down();
        }

        @Override
        protected boolean without(HomePet gone) {
            watchers.remove(gone);
            line.remove(gone);
            boolean led = !ranks.isEmpty() && ranks.getFirst().pet == gone;
            ranks.removeIf(one -> one.pet == gone);
            return !led && ranks.size() >= 3;
        }
    }
}
