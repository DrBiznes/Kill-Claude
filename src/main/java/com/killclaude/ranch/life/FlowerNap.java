package com.killclaude.ranch.life;

import com.killclaude.rooms.content.hub.RanchSites;
import com.killclaude.subagent.SubagentKind;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * A sprout plants itself in the flower bed, blooms and sleeps. A friend comes with the watering can and waters the row, and the sprout with it, which
 * grows. It smells this new flower, sneezes, and is told that the bed is taken. Then it lies down in it as well.
 */
final class FlowerNap implements Idea {
    @Override
    public String id() {
        return "flower_nap";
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
        Vec3 bed = RanchSites.FLOWER_BED.middle();
        return new View(bed.add(5.4, 2.1, 0.4), bed.add(0.7, 0.55, 0));
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        HomePet sprout = Stunt.one(free, SubagentKind.SPROUT);
        if (sprout == null || free.size() < 2 || !meadow.open("flowers")) return null;
        Running made = new Running(meadow, sprout, free.getFirst() == sprout ? free.get(1) : free.getFirst());
        return made.hold("flowers") ? made : null;
    }

    private static final class Running extends Chore {
        /** How big the flower is before and after it was watered. The ability's own is 0.6. */
        private static final double SMALL = 0.55, BIG = 0.92;
        private static final DustParticleOptions POLLEN = new DustParticleOptions(new Vector3f(1, 0.86f, 0.35f), 0.9f);
        /** Along the bed's front, the last before the sprout. */
        private static final double[] STOPS = {-1.5, 0};

        private final HomePet sprout, friend;
        /** Where it is planted, and before the bed. */
        private final Vec3 bed, before;
        private Prop flower;
        private Tool can;
        private double size = SMALL;

        Running(Meadow meadow, HomePet sprout, HomePet friend) {
            super(meadow);
            this.sprout = sprout;
            this.friend = friend;
            join(sprout);
            join(friend);
            Vec3 middle = meadow.world(RanchSites.FLOWER_BED.middle());
            bed = middle.add(0.9, 0, 0);
            before = ground(RanchSites.FLOWER_BED.middle().add(4.15, 0, 0));
        }

        /** Out of the bed, whenever it ends. */
        @Override
        protected void end() {
            for (HomePet pet : cast) if (pet.propped() || pet.leaping()) pet.pop(pet == sprout ? before : before.add(0, 0, -1));
        }

        @Override
        protected boolean work() {
            switch (step) {
                case 0 -> {
                    if (since == 0) friend.go(before.add(2.2, 0, -3), HomePet.WALK);
                    if (post(sprout, before, 90, 420)) next(1);
                }
                case 1 -> plant();
                case 2 -> comes();
                case 3 -> pours(0);
                case 4 -> pours(1);
                case 5 -> smells();
                case 6 -> taken();
                default -> two();
            }
            return step < 8;
        }

        private void plant() {
            if (since == 4) {
                sprout.say("life.flower_nap.bed");
                sprout.act("bow");
            }
            if (since < 34) sprout.hold(before, 90);
            if (since == 34) sprout.leap(bed, 0.9, 16, null);
            if (since == 52) {
                sprout.perform();
                sound(SoundEvents.ROOTED_DIRT_BREAK, bed, 0.7f, 0.9f);
                puff(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, Blocks.PODZOL.defaultBlockState()), bed.add(0, 0.15, 0), 24, 0.3, 0.05);
            }
            if (since > 51) sprout.hold(bed, -90);
            if (since == 64) {
                // Its middle is the pet, which looks out of it.
                flower = prop(bed).shape("flower", sprout).turn(-90, 0, 0).size(SMALL).play("spawn");
                sound(SoundEvents.AMETHYST_BLOCK_CHIME, bed, 0.9f, 1.2f);
                petals(10);
            }
            if (since == 100) sprout.loop("doze");
            if (since >= 126) next(2);
        }

        private void petals(int count) {
            puff(ParticleTypes.CHERRY_LEAVES, bed.add(0.3, 1.2, 0), count, 0.5, 0);
        }

        /** It sleeps in its flower. */
        private void sleeps() {
            sprout.hold(bed, -90);
            sprout.loop("doze");
            flower.size(size, size * (1 + Math.sin(age * 0.1) * 0.03), size);
            if (age % 34 == 0) sound(SoundEvents.FOX_SLEEP, bed, 0.35f, 1.7f);
            if (age % 24 == 0) petals(1);
        }

        private Vec3 stop(int i) {
            return before.add(-0.12, 0, STOPS[i]);
        }

        private void comes() {
            sleeps();
            boolean there = post(friend, stop(0).add(0, 0, -1.2), 90, 160);
            if (can == null && (there || friend.from(before) < 5)) can = can();
            if (can != null) hang(0);
            if (there && since > 20) next(3);
        }

        private Tool can() {
            return new Tool().part(Blocks.LIGHT_BLUE_CONCRETE, 0, 0, 0, 0.42, 0.4, 0.42, 0).part(Blocks.LIGHT_BLUE_CONCRETE, 0, 0.03, 0.37, 0.11, 0.11, 0.44, -28)
                    .part(Blocks.IRON_BLOCK, 0, 0.16, 0.59, 0.24, 0.24, 0.08, -28).part(Blocks.IRON_BLOCK, 0, 0.36, -0.04, 0.08, 0.08, 0.42, 0)
                    .part(Blocks.IRON_BLOCK, 0, 0.27, 0.13, 0.08, 0.14, 0.08, 0).part(Blocks.IRON_BLOCK, 0, 0.27, -0.21, 0.08, 0.14, 0.08, 0);
        }

        private void hang(float tip) {
            can.at(ahead(friend.position(), friend.getYRot(), 0.52, 0.45, 0), friend.getYRot(), tip);
        }

        /** To the next place along the bed, and water on whatever grows there. */
        private void pours(int which) {
            sleeps();
            double k = Math.min(1, since / 20.0);
            Vec3 from = which == 0 ? stop(0).add(0, 0, -1.2) : stop(which - 1);
            friend.hold(from.lerp(stop(which), k), k < 1 ? 0 : 90);
            friend.loop(k < 1 ? "sneak" : since < 74 ? "pour" : "");
            boolean wets = since > 24 && since < 74;
            hang(k < 1 ? 0 : wets ? Math.min(36, (since - 22) * 5) : 0);
            if (wets) {
                Vec3 rose = can.point(0, 0.15, 0.66);
                puff(ParticleTypes.FALLING_WATER, rose, 3, 0.07, 0);
                if (since % 4 == 0) puff(ParticleTypes.SPLASH, new Vec3(rose.x - 0.1, before.y + 0.5, rose.z), 5, 0.18, 0);
                if (since % 14 == 0) sound(SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, rose, 0.5f, 1.3f);
            }
            if (which == 0 && since == 30) friend.say("life.flower_nap.water");
            if (which == 1) {
                // What is watered here grows.
                if (since > 40 && since <= 80) size = SMALL + (BIG - SMALL) * (1 - Math.cos((since - 40) / 40.0 * Math.PI)) / 2;
                if (since == 48 || since == 60 || since == 72) sound(SoundEvents.NOTE_BLOCK_CHIME.value(), bed, 0.5f, 0.8f + since * 0.006f);
                if (since > 44 && since < 80 && since % 6 == 0) puff(ParticleTypes.HAPPY_VILLAGER, bed.add(0.2, 0.8, 0), 3, 0.5, 0);
            }
            if (since >= (which == 0 ? 78 : 100)) next(step + 1);
        }

        /** It leans in to smell it. */
        private void smells() {
            sleeps();
            Vec3 near = stop(1).add(-0.55, 0.12, 0);
            if (since == 0) friend.loop("sneak");
            if (since < 46) {
                friend.hold(stop(1).lerp(near, Stunt.ease(since / 16.0)), 90);
                hang(0);
            }
            if (since == 20) friend.say("life.flower_nap.smell");
            if (since == 30) friend.loop("");
            if (since > 24 && since < 46 && since % 5 == 0) puff(POLLEN, bed.add(0.9, 0.75, 0), 3, 0.1, 0);
            if (since == 46) {
                friend.act("knocked");
                friend.leap(before.add(0.9, 0, 0), 0.5, 9, null);
                puff(POLLEN, bed.add(0.7, 0.8, 0), 40, 0.35, 0);
                petals(26);
                sound(SoundEvents.PANDA_SNEEZE, near, 0.9f, 1.4f);
                // The can lies where it fell.
                can.at(before.add(0.35, 0.21, 0.95), 40, 0);
            }
            if (since > 55) friend.hold(before.add(0.9, 0, 0), 90);
            if (since >= 70) next(6);
        }

        private void taken() {
            friend.hold(before.add(0.9, 0, 0), 90);
            sprout.hold(bed, -90);
            flower.size(size);
            if (since == 0) sprout.loop("");
            if (since == 4) sprout.act("up");
            if (since == 12) sprout.say("life.flower_nap.taken");
            if (since == 40) friend.act("hurt");
            if (since == 60) friend.act("bow");
            if (since == 84) sprout.act("shrug");
            if (since >= 104) next(7);
        }

        /** There is room for two. */
        private void two() {
            Vec3 beside = bed.add(0.25, 0, 1.05);
            sleeps();
            if (since == 0) friend.leap(beside, 1, 18, null);
            if (since > 19) {
                friend.hold(beside, -90);
                friend.loop("doze");
            }
            if (since == 40) friend.say("life.flower_nap.two");
            if (since > 40 && since % 20 == 0) petals(3);
            if (since >= 190) next(8);
        }
    }
}
