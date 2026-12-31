package com.killclaude.ranch.life;

import com.killclaude.subagent.SubagentKind;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** A rocket takes a passenger: three hops of a countdown, a steep bow up, a small firework of dust, and home under a parachute of wool. */
final class RocketRide implements Idea {
    private static final Vec3 STAGE = new Vec3(0.5, 0, -0.5);
    /** How far the passenger sits over the rocket's feet. */
    private static final double SEAT = 1.15, HIGH = 7.5;

    @Override
    public String id() {
        return "rocket_ride";
    }

    @Override
    public int weight(Meadow meadow) {
        return 7;
    }

    @Override
    public int rest() {
        return 1200;
    }

    @Override
    public View view() {
        return Stunt.look(new Vec3(-5, 2.4, 3.6), new Vec3(1.3, 3.4, -0.5));
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        HomePet rocket = Stunt.one(free, SubagentKind.ROCKET);
        if (rocket == null) return null;
        List<HomePet> others = new ArrayList<>(free);
        others.remove(rocket);
        if (others.size() < 2) return null;
        Running made = new Running(meadow, rocket, others.get(0), others.get(1));
        return made.hold("middle") ? made : null;
    }

    private static final class Running extends Stunt {
        private final HomePet rocket, rider, clapper;
        private final Vec3 eyes;
        private final List<Prop> chute = new ArrayList<>();

        Running(Meadow meadow, HomePet rocket, HomePet rider, HomePet clapper) {
            super(meadow, STAGE);
            this.rocket = rocket;
            this.rider = rider;
            this.clapper = clapper;
            this.eyes = at(-7.5, 0, 5);
            join(rocket);
            join(rider);
            join(clapper);
        }

        /** Where they come down: a little to the side of where they left, on a heap of hay. */
        private Vec3 pad() {
            return at(1.4, 0, -2);
        }

        private void seated(Vec3 rocketAt) {
            float way = yaw(stage, eyes);
            rocket.hold(rocketAt, way);
            rider.hold(rocketAt.add(0, SEAT, 0), way);
        }

        @Override
        protected boolean play() {
            stand(clapper, at(-1.2, 0, 2.4), scene < 2 ? stage : rocket.position());
            switch (scene) {
                case 0 -> {
                    boolean a = place(rocket, stage, eyes), b = place(rider, at(0.2, 0, 1.5), stage);
                    if (a && b || t > 300) {
                        Prop hay = prop(pad().add(0, 0.2, 0)).block(Blocks.HAY_BLOCK).size(1.7, 0.4, 1.7);
                        puff(ParticleTypes.POOF, hay.position(), 8, 0.5, 0.02);
                        rider.leap(stage.add(0, SEAT, 0), 0.8, 14, null);
                        next();
                    }
                }
                case 1 -> {
                    stand(rocket, stage, eyes);
                    if (t > 16) rider.hold(stage.add(0, SEAT, 0), yaw(stage, eyes));
                    if (t == 24) clapper.say("life.rocket_ride.watch");
                    // Three, two, one: a hop each.
                    for (int i = 0; i < 3; i++) {
                        int from = 50 + i * 26, in = t - from;
                        if (in == 0) {
                            rocket.say("life.rocket_ride.count" + (3 - i));
                            sound(SoundEvents.NOTE_BLOCK_PLING.value(), stage, 0.6f, 0.8f + i * 0.2f);
                        }
                        if (in >= 0 && in < 14) {
                            seated(at(0, Math.sin(in / 14.0 * Math.PI) * (0.3 + i * 0.15), 0));
                            puff(ParticleTypes.LARGE_SMOKE, at(0, 0.15, 0), 1 + i, 0.3, 0.02);
                        }
                    }
                    if (t >= 130) {
                        rocket.perform();
                        rider.loop("flail");
                        sound(SoundEvents.FIREWORK_ROCKET_LAUNCH, stage, 0.7f, 0.9f);
                        next();
                    }
                }
                case 2 -> {
                    double k = Math.min(1, t / 30.0), up = 1 - (1 - k) * (1 - k);
                    Vec3 now = at(1.4 * k * k, HIGH * up, -2 * k * k);
                    seated(now);
                    puff(ParticleTypes.FLAME, now.add(0, -0.05, 0), 3, 0.1, 0.01);
                    puff(ParticleTypes.CAMPFIRE_COSY_SMOKE, now.add(0, -0.3, 0), 1, 0.05, 0.005);
                    puff(ParticleTypes.LARGE_SMOKE, now.add(0, -0.2, 0), 2, 0.15, 0.01);
                    if (t >= 30) next();
                }
                case 3 -> {
                    seated(pad().add(0, HIGH, 0));
                    if (t == 2 || t == 12 || t == 20) firework(t / 8);
                    if (t == 16) clapper.say("life.rocket_ride.up");
                    if (t >= 34) {
                        open();
                        next();
                    }
                }
                case 4 -> {
                    int fall = 110;
                    double k = Math.min(1, t / (double) fall), sway = Math.sin(t * 0.11) * (1 - k);
                    Vec3 now = pad().add(sway * 0.9, 0.4 + (HIGH - 0.4) * (1 - k), sway * 0.5);
                    seated(now);
                    rider.loop("cheer");
                    drift(now, sway * 14);
                    if (t % 30 == 2) clapper.act("clap");
                    if (t >= fall) {
                        chute.forEach(Prop::discard);
                        chute.clear();
                        puff(ParticleTypes.POOF, pad().add(0, 0.5, 0), 14, 0.6, 0.03);
                        sound(SoundEvents.GRASS_BREAK, pad(), 0.7f, 0.7f);
                        rider.loop("");
                        rider.leap(at(0.2, 0, 1.5), 1.2, 16, null);
                        next();
                    }
                }
                default -> {
                    stand(rocket, pad().add(0, 0.4, 0), eyes);
                    if (t > 18) stand(rider, at(0.2, 0, 1.5), eyes);
                    if (t == 10) clapper.act("clap");
                    if (t == 26) rider.say("life.rocket_ride.landed");
                    if (t == 46) {
                        rocket.act("bow");
                        rider.loop("cheer");
                    }
                    return t < 90;
                }
            }
            return true;
        }

        private void open() {
            for (int i = 0; i < 3; i++) chute.add(prop(rocket.position()).block(i == 1 ? Blocks.WHITE_WOOL : Blocks.RED_WOOL).size(0.9, 0.28, 1.5));
            for (int i = 0; i < 2; i++) chute.add(prop(rocket.position()).block(Blocks.WHITE_WOOL).size(0.05, 1.3, 0.05));
            sound(SoundEvents.WOOL_PLACE, rocket.position(), 0.7f, 0.7f);
        }

        /** The canopy over the two, three strips bent into a bow across the view, with its two cords. */
        private void drift(Vec3 under, double roll) {
            float way = yaw(stage, eyes);
            double a = Math.toRadians(way);
            Vec3 side = new Vec3(Math.cos(a), 0, Math.sin(a));
            Vec3 top = under.add(0, SEAT + 2.05, 0);
            for (int i = 0; i < 3; i++) chute.get(i).to(top.add(side.scale((i - 1) * 0.86)).add(0, i == 1 ? 0.18 : 0, 0)).turn(way, 0, (i - 1) * 24 + roll);
            for (int i = 0; i < 2; i++) chute.get(3 + i).to(under.add(side.scale((i * 2 - 1) * 0.66)).add(0, SEAT + 1.2, 0)).turn(way, 0, (i * 2 - 1) * 22);
        }

        private void firework(int which) {
            Vector3f colour = switch (which % 3) {
                case 0 -> new Vector3f(1, 0.3f, 0.25f);
                case 1 -> new Vector3f(1, 0.85f, 0.25f);
                default -> new Vector3f(0.35f, 0.85f, 1);
            };
            Vec3 middle = pad().add((which - 1) * 1.6, HIGH + 1.4 + which % 2, 0);
            DustParticleOptions dust = new DustParticleOptions(colour, 1.6f);
            for (int i = 0; i < 26; i++) {
                double y = 1 - i / 12.5, r = Math.sqrt(Math.max(0, 1 - y * y)), turn = i * 2.4;
                puff(dust, middle.add(Math.cos(turn) * r * 1.3, y * 1.3, Math.sin(turn) * r * 1.3), 2, 0.04, 0);
            }
            puff(ParticleTypes.FIREWORK, middle, 12, 0.1, 0.12);
            sound(SoundEvents.FIREWORK_ROCKET_BLAST, middle, 0.6f, 1.1f + which * 0.2f);
            sound(SoundEvents.FIREWORK_ROCKET_TWINKLE, middle, 0.3f, 1.2f);
        }
    }
}
