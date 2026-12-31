package com.killclaude.ranch.life;

import com.killclaude.subagent.SubagentKind;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A storm gives a friend a shower under its own small cloud, and then a crackle that stands the friend's hair on end. They want another. */
final class StormShower implements Idea {
    private static final Vec3 STAGE = new Vec3(10, 0, 0);
    /** Where the parts of the cloud are, from its middle, and how big. */
    private static final double[][] CLOUD = {{0, 0, 0, 0.9}, {0.55, -0.08, 0.1, 0.65}, {-0.55, -0.08, -0.1, 0.65}, {0.2, 0.3, -0.1, 0.6}, {-0.25, 0.25, 0.15, 0.55}, {0.9, -0.15, -0.1, 0.4}, {-0.9, -0.15, 0.1, 0.4}};
    private static final double OVER = 2.7;

    @Override
    public String id() {
        return "storm_shower";
    }

    @Override
    public int rest() {
        return 800;
    }

    @Override
    public View view() {
        return Stunt.look(new Vec3(4.4, 2.3, 0.2), new Vec3(10, 1.3, 0));
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        HomePet storm = Stunt.one(free, SubagentKind.STORM);
        if (storm == null || free.size() < 2) return null;
        HomePet friend = free.getFirst() == storm ? free.get(1) : free.getFirst();
        Running made = new Running(meadow, storm, friend);
        return made.hold("east") ? made : null;
    }

    private static final class Running extends Stunt {
        private final HomePet storm, friend;
        private final Vec3 eyes;
        private final List<Prop> cloud = new ArrayList<>(), hair = new ArrayList<>();
        private Prop flower;

        Running(Meadow meadow, HomePet storm, HomePet friend) {
            super(meadow, STAGE);
            this.storm = storm;
            this.friend = friend;
            this.eyes = at(-9, 0, 0);
            join(storm);
            join(friend);
        }

        private Vec3 spot() {
            return at(0, 0, -0.45);
        }

        private void hover(double in) {
            Vec3 now = spot().add(0, OVER - 0.85 + Math.sin(age * 0.12) * 0.07, 0);
            storm.hold(now.add(0, 0, 0.0), yaw(stage, eyes));
            for (int i = 0; i < cloud.size(); i++) {
                double[] part = CLOUD[i];
                double swell = part[3] * in * (1 + Math.sin(age * 0.15 + i) * 0.05);
                // Round it and over it, so that its face looks out underneath.
                cloud.get(i).to(spot().add(part[2] + 0.15, OVER + 0.25 + part[1], part[0])).size(swell, swell * 0.7, swell);
            }
        }

        private void rain(int much) {
            for (int i = 0; i < much; i++) {
                Vec3 drop = spot().add((random.nextDouble() - 0.5) * 1.1, OVER - 0.2 - random.nextDouble() * 1.4, (random.nextDouble() - 0.5) * 1.9);
                puff(ParticleTypes.FALLING_WATER, drop, 1, 0, 0);
            }
            if (age % 3 == 0) puff(ParticleTypes.SPLASH, spot().add(0, 0.1, 0), 6, 0.4, 0);
            if (age % 12 == 0) sound(SoundEvents.WEATHER_RAIN, spot(), 0.3f, 1.3f);
        }

        private void crackle() {
            Vec3 from = spot().add(0, OVER - 0.3, 0.2);
            for (int i = 0; i < 14; i++) {
                double k = i / 13.0;
                puff(ParticleTypes.ELECTRIC_SPARK, from.add((i % 2 == 0 ? 0.18 : -0.18) * (1 - k), -(OVER - 1.1) * k, (i % 4 < 2 ? 0.15 : -0.15)), 3, 0.03, 0.02);
            }
            sound(SoundEvents.AMETHYST_BLOCK_BREAK, spot(), 0.7f, 1.7f);
            sound(SoundEvents.FIREWORK_ROCKET_TWINKLE, spot(), 0.4f, 1.5f);
        }

        /** Five stiff strands, straight out of its head. */
        private void bristle() {
            for (int i = 0; i < 5; i++) {
                double side = (i - 2) * 0.13;
                hair.add(prop(spot().add(0.02, 0.87 - Math.abs(i - 2) * 0.03, side)).block(Blocks.YELLOW_WOOL).size(0.06, 0.42, 0.06).turn(0, (i - 2) * 24, 0));
            }
            puff(ParticleTypes.ELECTRIC_SPARK, spot().add(0, 0.8, 0), 10, 0.25, 0.05);
        }

        private void calm() {
            hair.forEach(Prop::discard);
            hair.clear();
        }

        @Override
        protected boolean play() {
            switch (scene) {
                case 0 -> {
                    boolean a = place(friend, spot(), eyes), b = place(storm, at(0, 0, 1.3), eyes);
                    if (a && b || t > 300) {
                        flower = prop(at(-0.2, 0.3, -1.7)).block(Blocks.POPPY).size(0.7);
                        storm.say("life.storm_shower.offer");
                        next();
                    }
                }
                case 1 -> {
                    stand(friend, spot(), eyes);
                    if (t == 30) {
                        storm.perform();
                        sound(SoundEvents.BEACON_POWER_SELECT, stage, 0.3f, 1.6f);
                    }
                    if (t < 40) stand(storm, at(0, 0, 1.3), eyes);
                    if (t == 40) {
                        for (int i = 0; i < CLOUD.length; i++) cloud.add(prop(spot().add(0, OVER, 0)).block(i % 3 == 1 ? Blocks.GRAY_WOOL : Blocks.LIGHT_GRAY_WOOL).size(0.05));
                        storm.leap(spot().add(0, OVER - 0.85, 0), 0.6, 20, null);
                    }
                    if (t > 40) {
                        if (t >= 62) hover(Math.min(1, (t - 60) / 8.0));
                        if (t == 62) {
                            storm.loop("fly");
                            puff(ParticleTypes.CLOUD, spot().add(0, OVER, 0), 20, 0.5, 0.03);
                            next();
                        }
                    }
                }
                case 2 -> {
                    hover(Math.min(1, 0.4 + t / 8.0));
                    rain(5);
                    stand(friend, spot(), eyes);
                    if (t == 16) friend.loop("dance_spin");
                    if (t == 20) friend.say("life.storm_shower.enjoy");
                    // What it rains on grows.
                    flower.size(0.7 + Math.min(1, t / 100.0) * 0.7).to(at(-0.2, 0.3 + Math.min(1, t / 100.0) * 0.25, -1.7));
                    if (t % 4 == 0) puff(ParticleTypes.FALLING_WATER, at(-0.2, 1.4, -1.7), 2, 0.15, 0);
                    if (t > 110) next();
                }
                case 3 -> zap(true);
                case 4 -> zap(false);
                default -> {
                    cloud.forEach(Prop::discard);
                    cloud.clear();
                    if (t == 1) {
                        puff(ParticleTypes.CLOUD, spot().add(0, OVER, 0), 24, 0.5, 0.04);
                        storm.loop("");
                        storm.leap(at(0, 0, 1.3), 0.6, 20, null);
                    }
                    if (t > 22) stand(storm, at(0, 0, 1.3), eyes);
                    stand(friend, spot(), eyes);
                    if (t == 30) {
                        storm.act("bow");
                        friend.act("clap");
                    }
                    return t < 75;
                }
            }
            return true;
        }

        /** A crackle, the hair, a shake of the head, and the first time the friend asks for more. */
        private void zap(boolean first) {
            hover(1);
            stand(friend, spot(), eyes);
            if (t == 1) friend.loop("");
            if (t == 8) {
                crackle();
                bristle();
            }
            if (t == 30 && first) storm.say("life.storm_shower.static");
            if (t == 46) {
                friend.act("shake");
                puff(ParticleTypes.SPLASH, spot().add(0, 0.6, 0), 20, 0.35, 0);
            }
            if (t == 62) calm();
            if (first && t == 68) {
                friend.say("life.storm_shower.again");
                friend.loop("cheer");
            }
            if (!first && t == 66) friend.loop("cheer");
            if (first && t < 100) rain(2);
            if (t > (first ? 100 : 80)) {
                friend.loop("");
                next();
            }
        }
    }
}
