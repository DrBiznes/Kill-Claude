package com.killclaude.ranch.life;

import com.killclaude.ranch.Building;
import com.killclaude.ranch.play.PlaySpots;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/**
 * A queue for the trampoline. One (two, with more mats) gets on and bounces, higher each time with another trick, gets off to the end of the line and
 * the queue moves up. One of them wants a trick too many and lands on its back.
 */
final class Trampolining implements Idea {
    @Override
    public String id() {
        return "trampoline";
    }

    @Override
    public int weight(Meadow meadow) {
        return 6;
    }

    @Override
    public int rest() {
        return 20 * 60;
    }

    @Override
    public Map<Building, Integer> needs() {
        return Map.of(Building.TRAMPOLINE, 1);
    }

    @Override
    public View view() {
        Vec3 mat = PlaySpots.of(Building.TRAMPOLINE, 3, PlaySpots.Place.BOUNCE).getLast().feet();
        return new View(mat.add(0.6, 2.6, 4.8), mat.add(-1.1, 1.4, -0.8));
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        if (free.size() < 4 || !meadow.open("trampoline")) return null;
        return new Running(meadow, free);
    }

    /** How high each bounce of a turn goes over the mat, and what is done on the way. */
    private static final double[] HIGH = {1.5, 2.4, 3.4, 4.5};
    private static final String[] TRICK = {"flip", "backflip", "twist", "flip"};

    private static final class Running extends Activity {
        /** One who is on a mat, or on the way to it or from it. */
        private static final class Turn {
            final HomePet pet;
            final Vec3 mat;
            /** Bounces done. */
            int bounces;
            /** Ticks of the bounce it is in, or that it still lies there. */
            int since, lies;
            boolean off;
            final boolean clumsy;

            Turn(HomePet pet, Vec3 mat, boolean clumsy) {
                this.pet = pet;
                this.mat = mat;
                this.clumsy = clumsy;
            }
        }

        private final List<HomePet> line = new ArrayList<>(), fans = new ArrayList<>();
        private final List<Turn> turns = new ArrayList<>();
        private final Set<HomePet> had = new HashSet<>();
        private final Map<HomePet, Integer> cheers = new HashMap<>();
        private final List<Vec3> queue, watch, mats;
        private int started, ending, waited;

        Running(Meadow meadow, List<HomePet> free) {
            super(meadow);
            hold("trampoline");
            queue = YardSpots.of(meadow, Building.TRAMPOLINE, PlaySpots.Place.QUEUE);
            watch = YardSpots.of(meadow, Building.TRAMPOLINE, PlaySpots.Place.WATCH);
            List<Vec3> all = YardSpots.of(meadow, Building.TRAMPOLINE, PlaySpots.Place.BOUNCE);
            // One mat, or two of them as far apart as there are.
            mats = all.size() == 1 ? all : List.of(all.getFirst(), all.getLast());
            int jumpers = Math.min(mats.size() == 1 ? 4 : 5, free.size());
            for (int i = 0; i < free.size() && line.size() + fans.size() < jumpers + 2; i++) {
                join(free.get(i));
                (line.size() < jumpers ? line : fans).add(free.get(i));
            }
        }

        @Override
        protected boolean tick() {
            for (Turn turn : List.copyOf(turns)) bounce(turn);
            queue();
            for (int i = 0; i < fans.size(); i++) {
                HomePet fan = fans.get(i);
                if (fan.gone(watch.get(2 + i), HomePet.RUN)) look(fan);
            }
            cheers.entrySet().removeIf(e -> {
                if (age < e.getValue()) return false;
                e.getKey().loop("");
                return true;
            });
            if (turns.isEmpty() && had.containsAll(line)) {
                if (ending++ == 0) {
                    line.forEach(pet -> cheer(pet, 50));
                    fans.forEach(pet -> cheer(pet, 50));
                    if (!line.isEmpty()) line.getLast().say("life.trampoline.end");
                }
                return ending < 55;
            }
            // People have all the mats, and seem to like it there.
            waited = turns.isEmpty() && free() == null ? waited + 1 : 0;
            return waited < 300 && age < 1400;
        }

        /** A mat with nobody on it, pet or person, or null. */
        private Vec3 free() {
            for (Vec3 mat : mats) if (turns.stream().noneMatch(turn -> turn.mat.equals(mat)) && !people(mat)) return mat;
            return null;
        }

        private boolean people(Vec3 mat) {
            return YardSpots.people(meadow, mat, 1.5, 9);
        }

        private void queue() {
            for (int i = 0; i < line.size(); i++) {
                HomePet pet = line.get(i);
                if (!pet.gone(queue.get(i), pet.from(queue.get(i)) > 3 ? HomePet.RUN : HomePet.WALK)) continue;
                look(pet);
                Vec3 mat = had.contains(pet) ? null : free();
                // The second waits until the first is well up, so that they don't go in step.
                if (mat == null || turns.stream().anyMatch(t -> t.bounces < 2 && !t.off)) continue;
                line.remove(i--);
                cheers.remove(pet);
                pet.loop("");
                had.add(pet);
                turns.add(new Turn(pet, mat, started == 1));
                pet.leap(mat, 1.6, 18, p -> p.hold(mat, 0));
                if (started++ == 0) pet.say("life.trampoline.start");
            }
        }

        private void bounce(Turn turn) {
            HomePet pet = turn.pet;
            if (turn.off) {
                if (pet.leaping()) return;
                turns.remove(turn);
                line.add(pet);
                return;
            }
            if (pet.leaping()) {
                turn.since++;
                int n = turn.bounces - 1;
                if (n < 0) return;
                // At the top of the high one the others have something to say about it.
                if (n == HIGH.length - 1 && turn.since == ticks(HIGH[n]) / 2) react(turn.clumsy);
                // A second trick on the way down of the last.
                if (n == HIGH.length - 1 && !turn.clumsy && turn.since == 10) pet.act("twist");
                return;
            }
            if (turn.lies > 0) {
                pet.hold(turn.mat, 0);
                if (--turn.lies == 0) off(turn);
                return;
            }
            pet.hold(turn.mat, 0);
            if (turn.bounces > 0) {
                landing(turn);
                // Somebody wants to bounce here themselves: they make room.
                if (turn.bounces < HIGH.length && people(turn.mat)) {
                    off(turn);
                    return;
                }
                if (turn.bounces == HIGH.length) {
                    if (turn.clumsy) {
                        pet.loop("");
                        pet.act("knocked");
                        pet.say("life.trampoline.down");
                        turn.lies = 36;
                    } else off(turn);
                    return;
                }
            }
            double high = HIGH[turn.bounces];
            boolean wild = turn.clumsy && turn.bounces == HIGH.length - 1;
            if (wild) pet.loop("flail");
            else pet.act(TRICK[turn.bounces]);
            turn.bounces++;
            turn.since = 0;
            YardSpots.pushed(meadow, turn.mat, 0.4 + high * 0.1);
            YardSpots.sound(meadow, turn.mat, SoundEvents.SLIME_BLOCK_FALL, 0.45f, 0.65 + high * 0.19);
            pet.leap(turn.mat, high, ticks(high), p -> p.hold(turn.mat, 0));
        }

        private static int ticks(double high) {
            return (int) Math.round(12 * Math.sqrt(high));
        }

        private void landing(Turn turn) {
            meadow.level.sendParticles(ParticleTypes.POOF, turn.mat.x, turn.mat.y + 0.05, turn.mat.z, 3, 0.3, 0, 0.3, 0.01);
            YardSpots.sound(meadow, turn.mat, SoundEvents.WOOL_FALL, 0.5f, 0.8 + turn.bounces * 0.12);
        }

        private void off(Turn turn) {
            turn.off = true;
            turn.pet.loop("");
            turn.pet.leap(queue.get(Math.min(line.size(), queue.size() - 1)), 1.4, 20, null);
        }

        private void react(boolean fell) {
            List<HomePet> all = new ArrayList<>(fans);
            all.addAll(line);
            for (HomePet pet : all) {
                if (pet.going()) continue;
                if (fell) pet.act(random.nextBoolean() ? "laugh" : "point");
                else if (random.nextBoolean()) pet.act("clap");
                else cheer(pet, 30);
            }
        }

        private void cheer(HomePet pet, int ticks) {
            if (pet.going()) return;
            pet.loop("cheer");
            cheers.put(pet, age + ticks);
        }

        /** To whoever is highest. */
        private void look(HomePet pet) {
            Vec3 to = mats.getFirst();
            double top = -1;
            for (Turn turn : turns) if (turn.pet.getY() > top) {
                top = turn.pet.getY();
                to = turn.pet.position();
            }
            pet.turn(to, 18);
        }

        @Override
        protected boolean without(HomePet gone) {
            line.remove(gone);
            fans.remove(gone);
            had.remove(gone);
            cheers.remove(gone);
            turns.removeIf(turn -> turn.pet == gone);
            return line.size() + turns.size() >= 2;
        }

        @Override
        protected void end() {
            cast.forEach(pet -> YardSpots.ground(meadow, pet));
        }
    }
}
