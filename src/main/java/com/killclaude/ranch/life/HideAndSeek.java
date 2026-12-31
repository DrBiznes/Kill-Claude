package com.killclaude.ranch.life;

import com.killclaude.subagent.SubagentKind;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * A search counts, and four others hide: one behind a bale that is a little too small, one in a barrel that walks, one in plain sight with its eyes
 * shut, and one right behind whoever seeks. That one is never found.
 */
final class HideAndSeek implements Idea {
    private static final Vec3 STAGE = new Vec3(-12.3, 0, 0);
    private static final DustParticleOptions AMBER = new DustParticleOptions(new Vector3f(0.96f, 0.73f, 0.21f), 1.1f);

    @Override
    public String id() {
        return "hide_and_seek";
    }

    @Override
    public int weight(Meadow meadow) {
        return 7;
    }

    @Override
    public int rest() {
        return 1600;
    }

    @Override
    public View view() {
        return Stunt.look(STAGE.add(-2.8, 3.2, 3.2), STAGE.add(1, 0.3, -0.1));
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        HomePet seeker = Stunt.one(free, SubagentKind.SEARCH);
        if (seeker == null || free.size() < 5) return null;
        List<HomePet> others = new ArrayList<>(free);
        others.remove(seeker);
        return new Running(meadow, seeker, others.subList(0, 4));
    }

    private static final class Running extends Stunt {
        private static final int BARREL_AT = 118;

        private final HomePet seeker, behindBale, inBarrel, plain, shadow;
        private final Vec3 eyes, bale, sight;
        private Prop barrel, plant;
        /** The way the seeker looks, and where its shadow is round it: both in degrees. */
        private float looks = 90, follows = 90;
        /** How far the barrel has crept to the north, and how high it is lifted. */
        private double crept, lifted;

        Running(Meadow meadow, HomePet seeker, List<HomePet> others) {
            super(meadow, STAGE);
            this.seeker = seeker;
            behindBale = others.get(0);
            inBarrel = others.get(1);
            plain = others.get(2);
            shadow = others.get(3);
            eyes = at(-9, 0, 0);
            bale = at(1.9, 0, -2);
            sight = at(1.1, 0, 2);
            join(seeker);
            others.forEach(this::join);
        }

        private Vec3 barrelAt() {
            return at(2, 0, 1.1 - crept);
        }

        /** One step out from the seeker, on the side it doesn't look at. */
        private Vec3 back() {
            return stage.subtract(Vec3.directionFromRotation(0, follows).scale(0.78));
        }

        private void look(float to) {
            looks = net.minecraft.util.Mth.approachDegrees(looks, to, 9);
            seeker.hold(stage, looks);
            // It comes after, a little late.
            follows = net.minecraft.util.Mth.approachDegrees(follows, looks, 7.5f);
            shadow.hold(back(), follows);
            shadow.loop(Math.abs(net.minecraft.util.Mth.wrapDegrees(looks - follows)) > 2 ? "sneak" : "");
        }

        /** Each stays where it hides, as long as nobody has found it. */
        private void hidden(boolean baleFound, boolean barrelFound, boolean plainFound) {
            if (!baleFound) stand(behindBale, bale.add(0.62, 0, 0.12), stage);
            if (!barrelFound) {
                stand(inBarrel, barrelAt(), stage);
                barrel.to(barrelAt().add(0, 0.42 + lifted, 0));
            }
            if (!plainFound) stand(plain, sight, eyes);
        }

        @Override
        protected boolean play() {
            switch (scene) {
                case 0 -> {
                    boolean all = place(seeker, stage, eyes);
                    all &= place(behindBale, at(0.9, 0, -1.3), stage);
                    all &= place(inBarrel, at(1.3, 0, 0.3), stage);
                    all &= place(plain, at(0.4, 0, 1.6), stage);
                    all &= place(shadow, at(1.2, 0, -0.5), stage);
                    if (all || t > 320) {
                        prop(bale.add(0, 0.32, 0)).block(Blocks.HAY_BLOCK).size(0.8, 0.64, 0.8);
                        barrel = prop(barrelAt().add(0, 0.42, 0)).block(Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.DOWN)).size(0.92, 0.84, 0.92);
                        puff(ParticleTypes.POOF, bale.add(0, 0.4, 0), 6, 0.3, 0.02);
                        puff(ParticleTypes.POOF, barrel.position(), 6, 0.3, 0.02);
                        seeker.say("life.hide_and_seek.rules");
                        next();
                    }
                }
                case 1 -> count();
                case 2 -> first();
                case 3 -> second();
                case 4 -> third();
                case 5 -> missing();
                default -> {
                    return shown();
                }
            }
            return true;
        }

        /** Its hands over its eyes, to whoever looks on. Behind it everybody runs. */
        private void count() {
            seeker.hold(stage, 90);
            seeker.loop("hide");
            if (t == 1) {
                behindBale.leap(bale.add(0.62, 0, 0.12), 0.5, 26, null);
                inBarrel.leap(barrelAt(), 1.2, 22, one -> {
                    one.setInvisible(true);
                    sound(SoundEvents.BARREL_CLOSE, barrelAt(), 0.6f, 1.1f);
                });
                plain.leap(sight, 0.4, 20, one -> one.loop("hide"));
            }
            for (int i = 0; i < 3; i++) if (t == 14 + i * 24) {
                seeker.say("life.hide_and_seek.count" + (3 - i));
                sound(SoundEvents.NOTE_BLOCK_HAT.value(), stage, 0.6f, 0.9f + i * 0.15f);
            }
            if (t == 30) plant = prop(sight.add(0, 0.98, 0)).block(Blocks.FERN).size(0.62);
            if (t < 34) shadow.hold(at(1.2, 0, -0.5), yaw(at(1.2, 0, -0.5), stage));
            else {
                // It has looked everywhere for a place, and then this one is free.
                double k = ease((t - 34) / 30.0);
                shadow.loop(k < 1 ? "sneak" : "");
                shadow.hold(at(1.2, 0, -0.5).lerp(back(), k), 90);
            }
            if (t > 28) hidden(false, false, false);
            if (t >= 86) {
                seeker.loop("");
                next();
            }
        }

        /** It turns, unfolds the dish, and the ring goes out. The one with the fern is the first. */
        private void first() {
            hidden(false, false, t >= 78);
            look(t < 10 ? 90 : t < 50 ? -90 : yaw(stage, sight));
            if (t == 34) {
                seeker.perform();
                sound(SoundEvents.BEACON_POWER_SELECT, stage, 0.3f, 1.7f);
            }
            ring(t - 42);
            if (t == 66) {
                seeker.act("point");
                seeker.say("life.hide_and_seek.found");
                pip(sight, 1.2f);
            }
            if (t >= 78) stand(plain, sight, stage);
            if (t == 78) {
                plain.loop("");
                plain.act("shrug");
                plain.say("life.hide_and_seek.shut");
                plant.discard();
                puff(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.FERN.defaultBlockState()), sight.add(0, 1, 0), 10, 0.2, 0.05);
            }
            if (t >= 116) next();
        }

        /** A barrel that is nearer whenever one looks again. */
        private void second() {
            stand(plain, sight, stage);
            // It looks away twice, and both times the barrel goes a little way.
            boolean away = t < 34 || t > 52 && t < 88;
            look(away ? yaw(stage, sight) : yaw(stage, barrelAt()));
            boolean creeps = t > 12 && t < 28 || t > 66 && t < 82;
            if (creeps) {
                crept += 0.055;
                lifted = 0.12;
                inBarrel.setInvisible(false);
                inBarrel.loop("sneak");
                if (t % 5 == 0) sound(SoundEvents.WOOL_STEP, barrelAt(), 0.5f, 1.5f);
            } else {
                lifted = 0;
                inBarrel.setInvisible(t < BARREL_AT);
                inBarrel.loop("");
            }
            hidden(false, t >= BARREL_AT, true);
            if (t == 28 || t == 82) sound(SoundEvents.WOOD_PLACE, barrelAt(), 0.5f, 0.8f);
            if (t == 100) seeker.act("point");
            if (t == 106) pip(barrelAt(), 1.4f);
            if (t >= BARREL_AT) {
                // Up it stands, with the barrel for a hat.
                double k = Math.min(1, (t - BARREL_AT) / 6.0);
                stand(inBarrel, barrelAt(), stage);
                barrel.to(barrelAt().add(0, 0.42 + k * 0.58, 0)).turn(0, 0, k * 8).size(0.92 - k * 0.2, 0.84 - k * 0.3, 0.92 - k * 0.2);
                if (t == BARREL_AT) {
                    inBarrel.act("wave");
                    inBarrel.say("life.hide_and_seek.barrel");
                    sound(SoundEvents.BARREL_OPEN, barrelAt(), 0.6f, 1.2f);
                }
            }
            if (t >= BARREL_AT + 42) next();
        }

        private void third() {
            stand(plain, sight, stage);
            stand(inBarrel, barrelAt(), stage);
            hidden(t >= 40, true, true);
            look(yaw(stage, bale));
            if (t == 20) seeker.act("point");
            if (t == 28) pip(bale, 1.6f);
            if (t == 40) {
                behindBale.leap(bale.add(-0.1, 0.64, 0), 0.8, 12, one -> one.act("bow"));
                sound(SoundEvents.GRASS_BREAK, bale, 0.6f, 1.2f);
            }
            if (t > 53) stand(behindBale, bale.add(-0.1, 0.64, 0), stage);
            if (t >= 84) next();
        }

        /** Three of four. It looks round and round, and everybody else can see why. */
        private void missing() {
            found();
            look(t < 24 ? 90 : t < 50 ? 0 : t < 76 ? -90 : t < 102 ? 180 : 90);
            if (t == 4) seeker.say("life.hide_and_seek.missing");
            if (t == 40) plain.act("point");
            if (t == 58) inBarrel.act("laugh");
            if (t == 72) behindBale.act("laugh");
            if (t == 112) seeker.act("shrug");
            if (t == 122) seeker.say("life.hide_and_seek.gives_up");
            if (t >= 160) next();
        }

        private void found() {
            stand(plain, sight, stage);
            stand(inBarrel, barrelAt(), stage);
            stand(behindBale, bale.add(-0.1, 0.64, 0), stage);
        }

        /** Out it steps, beside the one who looked for it. */
        private boolean shown() {
            found();
            Vec3 beside = at(0.1, 0, -0.95);
            seeker.hold(stage, t < 30 ? 90 : yaw(stage, beside));
            if (t == 1) shadow.loop("");
            if (t == 6) shadow.leap(beside, 0.5, 12, null);
            if (t < 6) shadow.hold(back(), follows);
            if (t > 19) stand(shadow, beside, t < 40 ? stage : eyes);
            if (t == 24) {
                shadow.act("wave");
                shadow.say("life.hide_and_seek.shadow");
            }
            if (t == 32) seeker.hop(0.3);
            if (t == 50) {
                shadow.act("bow");
                seeker.act("clap");
                plain.act("clap");
                behindBale.loop("cheer");
                inBarrel.loop("cheer");
            }
            return t < 110;
        }

        private void ring(int since) {
            if (since < 0 || since > 16) return;
            double far = 0.5 + since * 0.2;
            for (int i = 0; i < 22; i++) {
                double a = i * Math.PI * 2 / 22;
                puff(AMBER, stage.add(Math.cos(a) * far, 0.25, Math.sin(a) * far), 1, 0.02, 0);
            }
        }

        private void pip(Vec3 where, float pitch) {
            sound(SoundEvents.NOTE_BLOCK_BIT.value(), where, 0.5f, pitch);
            puff(AMBER, where.add(0, 1.1, 0), 10, 0.12, 0);
        }
    }
}
