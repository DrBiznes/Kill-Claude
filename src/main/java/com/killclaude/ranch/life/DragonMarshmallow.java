package com.killclaude.ranch.life;

import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.rooms.content.hub.RanchSpots;
import com.killclaude.subagent.SubagentKind;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Three friends hold marshmallows round the campfire and a dragon toasts them: golden, rather brown, and coal. It eats the coal. */
final class DragonMarshmallow implements Idea {
    /** Where they sit round the fire, in degrees from east towards south: the far side, seen from the north. */
    private static final double[] SEATS = {20, 90, 160};
    /** Where the dragon stands for each, from the fire. */
    private static final Vec3[] STANDS = {new Vec3(2.25, 0, -0.55), new Vec3(1.15, 0, 1.55), new Vec3(-2.25, 0, -0.55)};
    /** How long the flame plays on each, and what becomes of it. */
    private static final int[] FLAME = {24, 36, 56};
    private static final Block[][] DONE = {{Blocks.HONEYCOMB_BLOCK}, {Blocks.HONEYCOMB_BLOCK, Blocks.TERRACOTTA}, {Blocks.HONEYCOMB_BLOCK, Blocks.BROWN_TERRACOTTA, Blocks.COAL_BLOCK}};
    private static final double STICK = 0.55, REACH = 1.45, LUMP = 0.34;

    @Override
    public String id() {
        return "dragon_marshmallow";
    }

    @Override
    public int weight(Meadow meadow) {
        return 6;
    }

    @Override
    public int rest() {
        return 1600;
    }

    @Override
    public View view() {
        Vec3 fire = RanchSpots.FIRE;
        return new View(fire.add(0, 3, -5.2), fire.add(0, 0.3, 0.6));
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        HomePet dragon = Stunt.one(free, SubagentKind.DRAGON);
        if (dragon == null || !meadow.open("fire")) return null;
        List<HomePet> friends = new ArrayList<>(free);
        friends.remove(dragon);
        if (friends.size() < 3) return null;
        return new Running(meadow, dragon, friends.subList(0, 3));
    }

    private static final class Running extends Stunt {
        private final HomePet dragon;
        private final List<HomePet> friends;
        private final Vec3 eyes;
        private final Prop[] lumps = new Prop[3];
        private int which;

        Running(Meadow meadow, HomePet dragon, List<HomePet> friends) {
            super(meadow, RanchSpots.FIRE.subtract(HubRanch.MIDDLE));
            this.dragon = dragon;
            this.friends = List.copyOf(friends);
            this.eyes = at(0, 0, -8);
            hold("fire");
            join(dragon);
            friends.forEach(this::join);
        }

        /** Round the fire, so far out, at that seat. */
        private Vec3 ring(int i, double far) {
            double a = Math.toRadians(SEATS[i]);
            return at(Math.cos(a) * far, 0, Math.sin(a) * far);
        }

        private Vec3 tip(int i) {
            return ring(i, RanchSpots.FIRE_SEAT - REACH).add(0, STICK, 0);
        }

        private void sit() {
            for (int i = 0; i < 3; i++) stand(friends.get(i), ring(i, RanchSpots.FIRE_SEAT), stage);
        }

        @Override
        protected boolean play() {
            switch (scene) {
                case 0 -> {
                    boolean all = place(dragon, at(STANDS[0].x, 0, STANDS[0].z), eyes);
                    for (int i = 0; i < 3; i++) all &= place(friends.get(i), ring(i, RanchSpots.FIRE_SEAT), stage);
                    if (all || t > 360) {
                        for (int i = 0; i < 3; i++) {
                            Vec3 hand = ring(i, RanchSpots.FIRE_SEAT - 0.3).add(0, STICK - 0.1, 0), middle = hand.add(tip(i)).scale(0.5);
                            double long_ = hand.distanceTo(tip(i));
                            prop(middle).block(Blocks.STRIPPED_SPRUCE_LOG).size(0.07, 0.07, long_).turn(yaw(hand, tip(i)), -Math.toDegrees(Math.asin(0.1 / long_)), 0);
                            lumps[i] = prop(tip(i)).block(Blocks.WHITE_WOOL).size(LUMP);
                            friends.get(i).loop("sit");
                        }
                        dragon.say("life.dragon_marshmallow.ready");
                        next();
                    }
                }
                case 1 -> {
                    sit();
                    stand(dragon, at(STANDS[0].x, 0, STANDS[0].z), eyes);
                    if (t == 10) dragon.perform();
                    if (t > 115) next();
                }
                case 2 -> toast();
                case 3 -> {
                    // The coal: it looks at it, and at everybody, and takes it all the same.
                    sit();
                    Vec3 here = at(STANDS[2].x, 0, STANDS[2].z);
                    stand(dragon, here, t < 40 ? tip(2) : eyes);
                    if (t == 8) friends.get(2).say("life.dragon_marshmallow.coal");
                    if (t > 50 && t <= 62) lumps[2].to(tip(2).lerp(here.add(0, 0.55, 0), (t - 50) / 12.0));
                    if (t == 62) {
                        lumps[2].discard();
                        dragon.act("gulp");
                        sound(SoundEvents.GENERIC_EAT, here, 0.7f, 0.8f);
                    }
                    if (t > 66 && t < 90 && t % 4 == 0) puff(ParticleTypes.SMOKE, here.add(0, 0.75, -0.3), 3, 0.08, 0.01);
                    if (t == 88) {
                        dragon.say("life.dragon_marshmallow.ate");
                        dragon.act("give");
                    }
                    if (t == 100) dragon.act("give");
                    if (t > 130) next();
                }
                default -> {
                    sit();
                    stand(dragon, at(STANDS[2].x, 0, STANDS[2].z), eyes);
                    if (t == 1) {
                        friends.get(0).loop("cheer");
                        friends.get(1).loop("cheer");
                        friends.get(2).loop("");
                        friends.get(2).act("shrug");
                    }
                    return t < 60;
                }
            }
            return true;
        }

        private void toast() {
            sit();
            Vec3 here = at(STANDS[which].x, 0, STANDS[which].z), lump = tip(which);
            if (which > 0 && t == 1) dragon.leap(here, 1, 16, null);
            if (t < 20) return;
            stand(dragon, here, lump);
            int burn = t - 30;
            if (t == 22) dragon.act("whistle");
            if (burn >= 0 && burn < FLAME[which]) {
                Vec3 mouth = here.add(0, 0.5, 0), way = lump.subtract(mouth);
                mouth = mouth.add(way.normalize().scale(0.35));
                for (int i = 0; i < 3; i++) {
                    Vec3 at = mouth.lerp(lump, random.nextDouble());
                    puff(ParticleTypes.SMALL_FLAME, at, 1, 0.04, 0.004);
                }
                puff(ParticleTypes.FLAME, mouth.lerp(lump, 0.6), 1, 0.05, 0.01);
                if (burn % 10 == 0) sound(SoundEvents.FIRECHARGE_USE, mouth, 0.3f, 1.6f);
                // Its colour goes step by step while the flame is on it.
                Block[] steps = DONE[which];
                lumps[which].block(steps[Math.min(steps.length - 1, burn * steps.length / FLAME[which])]);
            }
            if (burn == FLAME[which] + 4) {
                puff(ParticleTypes.SMOKE, lump.add(0, 0.2, 0), which * 6 + 2, 0.1, 0.02);
                if (which < 2) {
                    friends.get(which).say("life.dragon_marshmallow." + (which == 0 ? "golden" : "brown"));
                    friends.get(which).act("clap");
                }
            }
            if (burn == FLAME[which] + 34) {
                if (which < 2) {
                    which++;
                    t = 0;
                } else next();
            }
        }
    }
}
