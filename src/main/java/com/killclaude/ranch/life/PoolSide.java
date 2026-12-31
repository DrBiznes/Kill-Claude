package com.killclaude.ranch.life;

import com.killclaude.ranch.Building;
import com.killclaude.ranch.play.PlaySpots;
import com.killclaude.rooms.content.hub.HubRanch;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** What the games in the pool share: where the water is, how one gets in and out, and what splashes. All places are the world's. */
final class PoolSide {
    private PoolSide() {}

    /** Held by whoever uses the floating spots. */
    static final String FLOATS = "pool.float";

    static int level(Meadow meadow) {
        return meadow.stands(Building.SWIMMING_POOL);
    }

    /** A point by the numbers of {@link PlaySpots}: east of the meadow's middle, over the ground, south. */
    static Vec3 at(Meadow meadow, double x, double y, double z) {
        return meadow.world(new Vec3(HubRanch.MIDDLE.x - 0.5 + x, HubRanch.MIDDLE.y + y, HubRanch.MIDDLE.z - 0.5 + z));
    }

    static List<PlaySpots.Spot> spots(Meadow meadow, PlaySpots.Place place) {
        return PlaySpots.of(Building.SWIMMING_POOL, level(meadow), place);
    }

    /** The places in the water where no person is. */
    static List<PlaySpots.Spot> floats(Meadow meadow) {
        return spots(meadow, PlaySpots.Place.FLOAT).stream().filter(spot -> !YardSpots.people(meadow, meadow.world(spot.feet()), 1, 2)).toList();
    }

    /** How high the water stands. */
    static double surface(Meadow meadow) {
        return meadow.world(HubRanch.MIDDLE).y + (level(meadow) == 1 ? PlaySpots.TUB : PlaySpots.WATER);
    }

    /** The dry ground west or east of the pool, whichever is nearer to that point of it. */
    static Vec3 bank(Meadow meadow, Vec3 in) {
        Vec3 origin = at(meadow, 0, 0, 0);
        double x = in.x - origin.x, z = Math.max(4.5, Math.min(12, in.z - origin.z));
        return at(meadow, x < -9.5 ? -14.6 : -4.4, 0, z);
    }

    /** Whoever is broken off in the water or up in the air is put on dry ground. */
    static void dry(Meadow meadow, HomePet pet) {
        if (pet.propped() || pet.leaping()) pet.pop(bank(meadow, pet.position()));
    }

    /** Water thrown up, about as much as {@code size} of one to five. */
    static void splash(Meadow meadow, Vec3 where, int size) {
        double y = surface(meadow) + 0.1, wide = 0.15 + size * 0.12;
        meadow.level.sendParticles(ParticleTypes.SPLASH, where.x, y, where.z, size * 25, wide, 0.1, wide, 0.2);
        meadow.level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState()),
                where.x, y + 0.1, where.z, size * 6, wide, 0.15, wide, 0.3);
        meadow.level.playSound(null, where.x, y, where.z, size > 3 ? SoundEvents.PLAYER_SPLASH_HIGH_SPEED : SoundEvents.GENERIC_SPLASH,
                SoundSource.NEUTRAL, 0.3f + size * 0.07f, 1.5f - size * 0.12f);
    }

    /** Drops that run off somebody who shakes. */
    static void drip(Meadow meadow, HomePet pet) {
        meadow.level.sendParticles(ParticleTypes.SPLASH, pet.getX(), pet.getY() + 0.7, pet.getZ(), 14, 0.35, 0.2, 0.35, 0.1);
        meadow.level.sendParticles(ParticleTypes.FALLING_WATER, pet.getX(), pet.getY() + 0.8, pet.getZ(), 5, 0.3, 0.2, 0.3, 0);
    }

    /** Big drops of water, which can be seen from far off where the game's own particles can't. */
    static final class Drops {
        private static final int MOST = 14;
        private final Function<Vec3, Prop> make;
        private final List<Drop> all = new ArrayList<>();

        private static final class Drop {
            Prop prop;
            Vec3 at, speed;
            double floor;
        }

        Drops(Function<Vec3, Prop> make) {
            this.make = make;
        }

        /** So many from there, outwards and up. */
        void burst(Vec3 from, int count, double out, double up, double floor, double size) {
            for (int i = 0; i < count && all.size() < MOST; i++) {
                double a = i * Math.PI * 2 / count;
                Drop drop = new Drop();
                drop.at = from;
                drop.speed = new Vec3(Math.cos(a) * out, up * (i % 2 == 0 ? 1 : 0.7), Math.sin(a) * out);
                drop.floor = floor;
                drop.prop = make.apply(from).block(Blocks.LIGHT_BLUE_STAINED_GLASS).size(size);
                all.add(drop);
            }
        }

        void tick() {
            all.removeIf(drop -> {
                drop.speed = drop.speed.add(0, -0.05, 0);
                drop.at = drop.at.add(drop.speed);
                drop.prop.to(drop.at);
                if (drop.speed.y > 0 || drop.at.y > drop.floor) return false;
                drop.prop.discard();
                return true;
            });
        }
    }

    /** One who gets into the water from the side, stays, gets out again and shakes. */
    static final class Bather {
        enum Now { COMING, JUMPING, IN, OUT, DRYING, DONE }

        final HomePet pet;
        final Vec3 spot, bank;
        final float yaw;
        Now now = Now.COMING;
        private int since;

        Bather(Meadow meadow, HomePet pet, PlaySpots.Spot to) {
            this.pet = pet;
            spot = meadow.world(to.feet());
            yaw = to.yaw();
            bank = meadow.floor(bank(meadow, spot));
        }

        /** Gets on with getting in or out. In the water it is for whoever asks to hold it. */
        void tick(Meadow meadow) {
            since++;
            if (now == Now.COMING && pet.gone(bank, HomePet.RUN)) {
                pet.turn(spot, 180);
                now = Now.JUMPING;
                pet.leap(spot, 1.1, 14, one -> {
                    now = Now.IN;
                    one.hold(spot, yaw);
                    splash(meadow, spot, 2);
                });
            } else if (now == Now.DRYING) {
                if (since % 6 == 1) drip(meadow, pet);
                if (since > 24) now = Now.DONE;
            }
        }

        /** In the water, or about to be: held there, a little up or down. */
        void stay(double up, float turned) {
            if (now == Now.IN) pet.hold(spot.add(0, up, 0), turned);
        }

        void getOut(Meadow meadow) {
            if (now != Now.IN) {
                if (now == Now.COMING) now = Now.DONE;
                return;
            }
            now = Now.OUT;
            pet.loop("");
            splash(meadow, spot, 1);
            pet.leap(bank, 1.1, 14, one -> {
                now = Now.DRYING;
                since = 0;
                one.act("shake");
            });
        }
    }
}
