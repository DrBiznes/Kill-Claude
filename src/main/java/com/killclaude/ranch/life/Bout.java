package com.killclaude.ranch.life;

import com.killclaude.ranch.Building;
import com.killclaude.ranch.play.PlaySpots;
import com.killclaude.ranch.play.Stage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * A sporting bout on the sparring stage: three short rounds with a referee and a crowd, a count, and the winner carried round the ring on two
 * heads, with the cup. It is a game, and the one who lost claps. Then they all climb out again.
 */
final class Bout implements Idea {
    @Override
    public String id() {
        return "bout";
    }

    @Override
    public int weight(Meadow meadow) {
        return 5;
    }

    @Override
    public int rest() {
        return 20 * 100;
    }

    @Override
    public Map<Building, Integer> needs() {
        return Map.of(Building.SPARRING_STAGE, 1);
    }

    @Override
    public View view() {
        Vec3 referee = PlaySpots.of(Building.SPARRING_STAGE, 3, PlaySpots.Place.REFEREE).getFirst().feet();
        return new View(referee.add(0.6, 2.2, 6), referee.add(0, 0.5, 1.9));
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        if (free.size() < 5 || !meadow.open("stage") || people(meadow) > 0) return null;
        return new Running(meadow, free);
    }

    /** Ticks of a round and of the breath after it, and when in a round they go for each other. */
    private static final int ROUND = 64, BREATH = 22, FIRST = 12, APART = 18;
    /** When the referee says each number after the fall. */
    private static final int COUNT = 9;
    /** Ticks for once round the ring on the heads of two. */
    private static final int LAP = 150;
    private static final int[] COLOURS = {0xE8533F, 0xF2C230, 0x4FA8E8, 0x6CC45A, 0xC77BE0};

    private enum Step { ENTER, ROUNDS, COUNT, PARADE, LEAVE }

    /** How many people are in the ring. */
    private static int people(Meadow meadow) {
        AABB ring = Stage.RING.move(meadow.world(Vec3.ZERO));
        return (int) meadow.level.players().stream().filter(player -> !player.isSpectator() && ring.contains(player.position())).count();
    }

    private static final class Running extends Activity {
        /** One who has to get to its place: over the ground to {@code foot}, then up in a bow. */
        private static final class Way {
            final HomePet pet;
            final Vec3 foot, to;
            boolean up;

            Way(HomePet pet, Vec3 foot, Vec3 to) {
                this.pet = pet;
                this.foot = foot;
                this.to = to;
            }
        }

        private final HomePet one, two, referee;
        private final List<HomePet> crowd = new ArrayList<>();
        private final List<Way> ways = new ArrayList<>();
        private final Vec3 middle;
        private final Vec3 ref;
        private Step step = Step.ENTER;
        private int t, round, winner;
        /** How far each fighter has been knocked back, fading, and how far it lunges. */
        private final double[] back = new double[2], lunge = new double[2];
        private double angle = Math.PI;
        private Vec3 lost = Vec3.ZERO, start = Vec3.ZERO;
        private final Prop tie;
        private @Nullable Prop cup;

        Running(Meadow meadow, List<HomePet> free) {
            super(meadow);
            hold("stage");
            List<Vec3> fighters = YardSpots.of(meadow, Building.SPARRING_STAGE, PlaySpots.Place.FIGHTER);
            middle = fighters.get(0).lerp(fighters.get(1), 0.5);
            ref = YardSpots.of(meadow, Building.SPARRING_STAGE, PlaySpots.Place.REFEREE).getFirst();
            List<Vec3> watch = YardSpots.of(meadow, Building.SPARRING_STAGE, PlaySpots.Place.WATCH);
            List<Vec3> seats = YardSpots.of(meadow, Building.SPARRING_STAGE, PlaySpots.Place.CROWD);
            double ground = watch.getFirst().y, before = watch.getFirst().z;
            one = free.get(0);
            two = free.get(1);
            referee = free.get(2);
            for (int i = 0; i < 3; i++) {
                HomePet pet = free.get(i);
                join(pet);
                Vec3 to = i < 2 ? fighters.get(i) : ref;
                ways.add(new Way(pet, new Vec3(to.x + (i == 2 ? 1.6 : 0), ground, before), to));
            }
            // The seats in the middle rows, both sides in turn. Without benches they stand in front, the two ends first.
            int[] order = seats.isEmpty() ? new int[] {0, 6, 1, 5, 2, 4} : new int[] {4, 5, 2, 3, 6, 7};
            for (int i = 0; i < order.length && i + 3 < free.size(); i++) {
                HomePet pet = free.get(i + 3);
                join(pet);
                crowd.add(pet);
                Vec3 to = (seats.isEmpty() ? watch : seats).get(order[i]);
                ways.add(new Way(pet, new Vec3(to.x, ground, before), to));
            }
            tie = prop(referee.position()).model("ranch_referee");
        }

        @Override
        protected boolean tick() {
            t++;
            switch (step) {
                case ENTER -> enter();
                case ROUNDS -> rounds();
                case COUNT -> count();
                case PARADE -> {
                    parade();
                    if (t > LAP + 70) leave();
                }
                case LEAVE -> {
                    if (climbOut()) return false;
                }
            }
            tie.held(referee, 0.32, 0.36, 0, 0, 0);
            if (step == Step.LEAVE || step == Step.ENTER) return age < 1500;
            // Two people want to spar, and this is where one does that.
            if (people(meadow) >= 2) leave();
            else watchers();
            return age < 1500;
        }

        private void enter() {
            boolean all = true;
            for (Way way : ways) {
                HomePet pet = way.pet;
                if (!way.up) {
                    if (pet.gone(way.foot, HomePet.RUN)) {
                        way.up = true;
                        if (way.to.distanceToSqr(way.foot) > 0.1) pet.leap(way.to, 1.3, 18, p -> p.hold(way.to, YardSpots.facing(way.to, middle)));
                    }
                    all = false;
                } else if (pet.leaping()) all = false;
                else pet.hold(way.to, YardSpots.facing(way.to, middle));
            }
            if (!all && t < 400) return;
            for (Way way : ways) way.pet.hold(way.to, YardSpots.facing(way.to, middle));
            referee.say("life.bout.start");
            winner = random.nextInt(2);
            one.loop("guard");
            two.loop("guard");
            next(Step.ROUNDS);
        }

        private void leave() {
            next(Step.LEAVE);
            if (cup != null) cup.discard();
            cup = null;
            for (Way way : ways) way.pet.loop("");
        }

        /** Over the ropes and off the benches the way they came, one after the other: nobody finds a way out of there on foot. @return whether all are down */
        private boolean climbOut() {
            boolean all = t > ways.size() * 5;
            for (int i = 0; i < ways.size(); i++) {
                Way way = ways.get(i);
                if (t == 1 + i * 5) way.pet.leap(way.foot, 1.5, 20, down -> {
                    down.puff(2);
                    down.facing(0);
                });
                all &= !way.pet.leaping();
            }
            return all;
        }

        private HomePet fighter(int i) {
            return i == 0 ? one : two;
        }

        /** Where that one stands now: opposite each other, going slowly round. */
        private Vec3 stands(int i) {
            double out = 1.05 - lunge[i] + back[i], side = i == 0 ? 1 : -1;
            return middle.add(side * Math.cos(angle) * out, 0, side * Math.sin(angle) * out * 0.8);
        }

        private void fighters(int lying) {
            for (int i = 0; i < 2; i++) {
                lunge[i] = Math.max(0, lunge[i] - 0.07);
                if (i == lying) continue;
                back[i] = Math.max(0, back[i] - 0.03);
                Vec3 at = stands(i);
                fighter(i).hold(at, YardSpots.facing(at, stands(1 - i)));
            }
        }

        private void rounds() {
            int in = t - 20;
            if (t == 2) whistle();
            if (in >= 0 && in < ROUND) {
                // Forwards and back again, so that they stay where one sees both from the side.
                angle = Math.PI + Math.sin((in + round * ROUND) * 0.045) * 0.75;
                if (in >= FIRST && (in - FIRST) % APART == 0) exchange((in - FIRST) / APART);
                if (step != Step.ROUNDS) return;
            }
            fighters(-1);
            referee.hold(ref, 0);
            if (in == ROUND + 2) {
                whistle();
                referee.say(Component.translatable("killclaude.ranch.life.bout.round." + (round + 1)));
            }
            if (in == ROUND + BREATH) {
                round++;
                one.loop("guard");
                two.loop("guard");
                t = 18;
            }
        }

        private void exchange(int number) {
            int hits = (round + number) % 2 == 0 ? winner : 1 - winner;
            boolean last = round == 2 && number == 2;
            if (last) hits = winner;
            HomePet from = fighter(hits), to = fighter(1 - hits);
            from.act("punch");
            lunge[hits] = 0.45;
            if (last) {
                lost = stands(1 - hits).add(stands(1 - hits).subtract(stands(hits)).normalize().scale(0.5));
                one.loop("");
                two.loop("");
                to.act("knocked");
                puff(lost);
                next(Step.COUNT);
            } else if (number == 1) {
                to.act("hurt");
                back[1 - hits] = 0.5;
                puff(stands(1 - hits));
            } else to.act("duck");
        }

        private void puff(Vec3 at) {
            meadow.level.sendParticles(ParticleTypes.POOF, at.x, at.y + 0.5, at.z, 5, 0.15, 0.15, 0.15, 0.02);
            YardSpots.sound(meadow, at, SoundEvents.WOOL_HIT, 0.7f, 0.8);
        }

        private void whistle() {
            referee.act("whistle");
            tie.play("blow");
            YardSpots.sound(meadow, referee.position(), SoundEvents.NOTE_BLOCK_FLUTE.value(), 0.6f, 1.9);
        }

        /** The referee comes to the one that lies and hops the numbers. */
        private void count() {
            HomePet won = fighter(winner), down = fighter(1 - winner);
            fighters(1 - winner);
            down.hold(lost, YardSpots.facing(lost, middle));
            Vec3 by = new Vec3(Math.clamp(lost.x, middle.x - 1.2, middle.x + 1.2), middle.y, lost.z - 0.9);
            double hop = 0;
            for (int n = 1; n <= 3; n++) {
                int at = 8 + (n - 1) * COUNT;
                if (t >= at && t < at + 6) hop = Math.sin((t - at) / 6.0 * Math.PI) * 0.45;
                if (t == at) {
                    referee.say(Component.translatable("killclaude.ranch.life.bout.count." + n));
                    YardSpots.sound(meadow, by, SoundEvents.NOTE_BLOCK_HAT.value(), 0.7f, 0.9 + n * 0.15);
                }
            }
            referee.hold(ref.lerp(by, Math.min(1, t / 8.0)).add(0, hop, 0), 0);
            if (t == 8 + 3 * COUNT) {
                whistle();
                won.loop("cheer");
                crowd.forEach(pet -> pet.loop("cheer"));
                Stage.cheer(meadow.level, 170 + LAP / 2);
            }
            if (t == 8 + 3 * COUNT + 18) {
                won.say("life.bout.won");
                start = won.position();
                down.act("clap");
                next(Step.PARADE);
            }
        }

        /** Where the two who carry are, this far into the round: once round the middle, starting and ending in front. */
        private Vec3 round(double share) {
            double a = Math.PI / 2 + share * Math.PI * 2;
            return middle.add(Math.cos(a) * 1.5, 0, Math.sin(a) * 1.4);
        }

        private void parade() {
            HomePet won = fighter(winner), down = fighter(1 - winner);
            HomePet left = crowd.get(0), right = crowd.get(1);
            Vec3 first = round(0), ringside = middle.add(-2, 0, -2);
            // The one who lost gets up, steps aside and is a good sport about it.
            Vec3 aside = middle.add(2.1, 0, -2);
            down.hold(lost.lerp(aside, Math.min(1, t / 25.0)), YardSpots.facing(aside, middle));
            if (t % 30 == 0) down.act("clap");
            if (t == 45) down.say("life.bout.lost");
            referee.hold(referee.position().lerp(ringside, 0.15), YardSpots.facing(ringside, middle));
            if (t == 1) {
                left.leap(first.add(0.36, 0, 0), 1.6, 20, p -> p.hold(first.add(0.36, 0, 0), 0));
                right.leap(first.add(-0.36, 0, 0), 1.6, 20, p -> p.hold(first.add(-0.36, 0, 0), 0));
            }
            if (t < 24) {
                if (t > 20) {
                    left.hold(first.add(0.36, 0, 0), 0);
                    right.hold(first.add(-0.36, 0, 0), 0);
                }
                won.hold(start, 0);
                return;
            }
            if (t == 24) {
                won.leap(first.add(0, 0.75, 0), 0.9, 16, p -> p.hold(first.add(0, 0.75, 0), 0));
                cup = prop(start).model("ranch_cup");
            }
            if (cup != null) cup.held(won, 0, 0.95, 0, 0, 0);
            if (t < 40) {
                left.hold(first.add(0.36, 0, 0), 0);
                right.hold(first.add(-0.36, 0, 0), 0);
                return;
            }
            double share = Math.clamp((t - 46) / (double) LAP, 0, 1);
            Vec3 at = round(share), ahead = round(share + 0.02);
            float yaw = share >= 1 ? 0 : YardSpots.facing(at, ahead);
            double r = Math.toRadians(yaw);
            Vec3 across = new Vec3(Math.cos(r) * 0.36, 0, Math.sin(r) * 0.36);
            left.loop("haul");
            right.loop("haul");
            left.hold(at.add(across), yaw);
            right.hold(at.subtract(across), yaw);
            won.loop("cheer");
            won.hold(at.add(0, 0.75, 0), yaw);
            if (t % 6 == 0) confetti(at.add(0, 2, 0));
            if (t % 24 == 0) YardSpots.sound(meadow, at, SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, 0.5f, 1.2 + random.nextDouble() * 0.4);
        }

        private void confetti(Vec3 at) {
            int rgb = COLOURS[random.nextInt(COLOURS.length)];
            Vector3f colour = new Vector3f((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f);
            meadow.level.sendParticles(new DustParticleOptions(colour, 1.0f), at.x, at.y, at.z, 6, 0.6, 0.25, 0.6, 0);
        }

        /** Those on the seats stay there and follow it. The two who carry leave theirs at the end. */
        private void watchers() {
            for (int i = 0; i < crowd.size(); i++) {
                HomePet pet = crowd.get(i);
                if (step == Step.PARADE && i < 2) continue;
                Way way = ways.get(3 + i);
                pet.hold(way.to, YardSpots.facing(way.to, fighter(winner).position()));
                if (step == Step.ROUNDS && t % 9 == i && random.nextInt(5) == 0) pet.act(random.nextBoolean() ? "clap" : "point");
            }
        }

        private void next(Step to) {
            step = to;
            t = 0;
        }

        @Override
        protected boolean without(HomePet gone) {
            int i = crowd.indexOf(gone);
            // The first two carry the winner home.
            if (i < 2) return false;
            crowd.remove(i);
            ways.remove(3 + i);
            return true;
        }

        @Override
        protected void end() {
            cast.forEach(pet -> YardSpots.ground(meadow, pet));
        }
    }
}
