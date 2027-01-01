package com.killclaude.ranch.life;

import com.killclaude.ranch.Building;
import com.killclaude.ranch.play.PlaySpots;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/**
 * One brave pet climbs the high springboard and stands at its end for a long time, while a small crowd looks up. Then it does jump, falls a long
 * way, is thrown nearly as high again, and takes its bow. The long wait is the joke.
 */
final class Springboard implements Idea {
    @Override
    public String id() {
        return "springboard";
    }

    @Override
    public int weight(Meadow meadow) {
        return 6;
    }

    @Override
    public int rest() {
        return 20 * 90;
    }

    @Override
    public Map<Building, Integer> needs() {
        return Map.of(Building.TRAMPOLINE, 3);
    }

    @Override
    public View view() {
        Vec3 edge = PlaySpots.of(Building.TRAMPOLINE, 3, PlaySpots.Place.EDGE).getLast().feet();
        return new View(edge.add(4.8, 1.2, 1.4), edge.add(-0.4, -0.2, 0));
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        if (free.size() < 3 || !meadow.open("trampoline")) return null;
        // Not while a person climbs or bounces there.
        if (YardSpots.people(meadow, YardSpots.of(meadow, Building.TRAMPOLINE, PlaySpots.Place.BOUNCE).getFirst(), 4.5, 14)) return null;
        return new Running(meadow, free);
    }

    private enum Step { WALK, CLIMB, ALONG, WAIT, FALL, UP, DOWN, BOW, AWAY }

    /** Blocks a tick up the ladder and along the board. */
    private static final double CLIMBS = 0.12, STEPS = 0.09;
    /** The bounces after the long one: how high, and the trick. */
    private static final double[] SMALL = {3.6, 1.6, 0.6};

    private static final class Running extends Activity {
        private final HomePet jumper;
        private final List<HomePet> crowd = new ArrayList<>();
        /** Where the crowd stands: beside and in front of the mat, where one sees them with the board over them. */
        private final List<Vec3> watch;
        private final Vec3 foot, top, back, corner, edge, mat, out;
        private Step step = Step.WALK;
        private int t, small;

        Running(Meadow meadow, List<HomePet> free) {
            super(meadow);
            hold("trampoline");
            List<Vec3> climb = YardSpots.of(meadow, Building.TRAMPOLINE, PlaySpots.Place.CLIMB);
            List<Vec3> beside = YardSpots.of(meadow, Building.TRAMPOLINE, PlaySpots.Place.WATCH), before = YardSpots.of(meadow, Building.TRAMPOLINE, PlaySpots.Place.QUEUE);
            watch = List.of(before.get(2), before.get(4), beside.get(2), beside.get(1));
            foot = climb.get(0);
            top = climb.get(1);
            edge = YardSpots.of(meadow, Building.TRAMPOLINE, PlaySpots.Place.EDGE).getLast();
            corner = new Vec3(top.x, edge.y, edge.z);
            back = edge.add(-0.9, 0, 0);
            mat = YardSpots.of(meadow, Building.TRAMPOLINE, PlaySpots.Place.BOUNCE).getFirst();
            out = before.get(3);
            jumper = free.stream().filter(pet -> pet.one().kind().equals("rocket")).findFirst().orElse(free.getFirst());
            join(jumper);
            for (HomePet pet : free) {
                if (pet == jumper || crowd.size() == watch.size()) continue;
                join(pet);
                crowd.add(pet);
            }
        }

        @Override
        protected boolean tick() {
            t++;
            for (int i = 0; i < crowd.size(); i++) {
                HomePet pet = crowd.get(i);
                if (pet.gone(watch.get(i), HomePet.RUN)) pet.turn(jumper.position(), 15);
            }
            switch (step) {
                case WALK -> {
                    if (jumper.gone(foot, HomePet.RUN)) next(Step.CLIMB);
                }
                case CLIMB -> {
                    double up = Math.min(top.y - foot.y, t * CLIMBS);
                    jumper.hold(foot.add(0, up, 0), 180);
                    jumper.loop("climb");
                    if (t % 9 == 0) YardSpots.sound(meadow, jumper.position(), SoundEvents.LADDER_STEP, 0.4f, 1.3);
                    if (up >= top.y - foot.y) next(Step.ALONG);
                }
                case ALONG -> {
                    jumper.loop("move");
                    double north = top.distanceTo(corner), walked = t * STEPS;
                    if (walked < north) jumper.hold(top.lerp(corner, walked / north), 180);
                    else jumper.hold(corner.lerp(edge, Math.min(1, (walked - north) / corner.distanceTo(edge))), -90);
                    if (walked >= north + corner.distanceTo(edge)) next(Step.WAIT);
                }
                case WAIT -> hesitate();
                case FALL -> {
                    if (jumper.leaping()) return true;
                    thud(1.0);
                    jumper.hold(mat, 0);
                    jumper.loop("");
                    jumper.act("twist");
                    jumper.leap(mat, 7.5, 40, p -> p.hold(mat, 0));
                    next(Step.UP);
                }
                case UP -> {
                    if (jumper.leaping()) {
                        if (t == 18) jumper.act("twist");
                        if (t == 20) crowd.forEach(pet -> pet.act("point"));
                        return true;
                    }
                    jumper.hold(mat, 0);
                    next(Step.DOWN);
                }
                case DOWN -> {
                    if (jumper.leaping()) return true;
                    thud(1.0 + small * 0.2);
                    jumper.hold(mat, 0);
                    if (small == SMALL.length) {
                        next(Step.BOW);
                        return true;
                    }
                    double high = SMALL[small];
                    if (small == 0) jumper.act("backflip");
                    if (small == 1) jumper.act("flip");
                    small++;
                    jumper.leap(mat, high, (int) Math.round(12 * Math.sqrt(high)), p -> p.hold(mat, 0));
                }
                case BOW -> {
                    jumper.hold(mat, 0);
                    if (t == 10) {
                        jumper.act("bow");
                        jumper.say("life.springboard.done");
                        crowd.forEach(pet -> pet.loop("cheer"));
                        meadow.level.sendParticles(ParticleTypes.HAPPY_VILLAGER, mat.x, mat.y + 1, mat.z, 12, 0.7, 0.5, 0.7, 0);
                        YardSpots.sound(meadow, mat, SoundEvents.ALLAY_AMBIENT_WITH_ITEM, 0.7f, 1.3);
                    }
                    if (t == 40) jumper.act("bow");
                    if (t == 70) {
                        next(Step.AWAY);
                        jumper.leap(out, 1.4, 24, null);
                    }
                }
                case AWAY -> {
                    return jumper.leaping();
                }
            }
            return age < 1500;
        }

        /** Looks down, wobbles, thinks about it, steps back, thinks again, and goes. */
        private void hesitate() {
            float east = -90;
            if (t < 190) jumper.hold(edge, east);
            if (t == 1) jumper.loop("");
            if (t == 25) {
                jumper.loop("balance");
                jumper.say("life.springboard.edge");
            }
            if (t == 75) jumper.loop("");
            if (t == 82) jumper.act("shrug");
            if (t == 95 && !crowd.isEmpty()) crowd.getFirst().say("life.springboard.crowd");
            if (t == 110 && crowd.size() > 1) crowd.get(1).act("point");
            // One careful step back.
            if (t > 120 && t <= 140) {
                jumper.loop("move");
                jumper.hold(edge.lerp(back, (t - 120) / 20.0), east);
            }
            if (t > 140 && t < 190) {
                jumper.loop("");
                jumper.hold(back, east);
            }
            if (t == 150) jumper.say("life.springboard.back");
            if (t == 165 && crowd.size() > 2) crowd.get(2).act("shrug");
            if (t == 190) jumper.loop("move");
            if (t >= 190) {
                double run = (t - 190) / 6.0;
                jumper.hold(back.lerp(edge, Math.min(1, run)), east);
                if (run >= 1) {
                    jumper.loop("roll");
                    YardSpots.sound(meadow, edge, SoundEvents.BAMBOO_WOOD_HIT, 0.7f, 0.8);
                    YardSpots.pushed(meadow, edge, 0.8);
                    jumper.leap(mat, 0.8, 30, p -> p.hold(mat, 0));
                    next(Step.FALL);
                }
            }
        }

        private void thud(double pitch) {
            YardSpots.pushed(meadow, mat, 1.1 * pitch);
            meadow.level.sendParticles(ParticleTypes.POOF, mat.x, mat.y + 0.05, mat.z, 8, 0.5, 0, 0.5, 0.02);
            YardSpots.sound(meadow, mat, SoundEvents.SLIME_BLOCK_FALL, 0.7f, 0.6 * pitch);
        }

        private void next(Step to) {
            step = to;
            t = 0;
        }

        @Override
        protected boolean without(HomePet gone) {
            return crowd.remove(gone);
        }

        @Override
        protected void end() {
            cast.forEach(pet -> YardSpots.ground(meadow, pet));
        }
    }
}
