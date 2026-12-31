package com.killclaude.ranch.life;

import com.killclaude.rooms.content.hub.HubRanch;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Two that nap side by side in a sunny spot. Which two comes from their keys, so it is always the same pair and one learns who they are. */
final class SideBySide implements Idea {
    /** Where the sun is, from the middle of the meadow. */
    static final Vec3 SPOT = new Vec3(-7.5, 0, 0.6);
    /** How far each lies from the middle of the two. */
    private static final double APART = 0.36;

    @Override
    public String id() {
        return "side_by_side";
    }

    @Override
    public int rest() {
        return 2400;
    }

    @Override
    public View view() {
        Vec3 at = HubRanch.MIDDLE.add(SPOT);
        return new View(at.add(0.6, 2.2, 4.2), at.add(0, 0.3, 0));
    }

    /** A number that stays the same for this pet of this player, spread well over all numbers. */
    static int mark(HomePet pet) {
        int h = pet.who().owner().hashCode() * 31 + pet.who().key().hashCode();
        h = (h ^ h >>> 16) * 0x85ebca6b;
        h = (h ^ h >>> 13) * 0xc2b2ae35;
        return h ^ h >>> 16;
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        List<HomePet> pair = meadow.pets().stream().filter(pet -> !pet.nap && !pet.wrapped())
                .sorted(Comparator.comparingInt(SideBySide::mark).thenComparing(pet -> pet.who().key())).limit(2).toList();
        if (pair.size() < 2 || !free.containsAll(pair)) return null;
        Nap made = new Nap(meadow, pair.get(0), pair.get(1));
        return made.hold("west") ? made : null;
    }

    private static final class Nap extends Activity {
        private static final int LIES = 280, PEEK_QUIET = 100;

        private final HomePet left, right;
        private final Vec3 middle;
        /** 0 walking, 1 turning round, 2 lying, 3 up again. */
        private int phase, since, peeked;

        Nap(Meadow meadow, HomePet a, HomePet b) {
            super(meadow);
            join(a);
            join(b);
            left = a;
            right = b;
            middle = Together.ground(meadow, SPOT.x + random.nextDouble() - 0.5, SPOT.z + (random.nextDouble() - 0.5) * 0.6);
        }

        private Vec3 place(HomePet pet, double apart) {
            return middle.add(pet == left ? -apart : apart, 0, 0);
        }

        private void next() {
            phase++;
            since = 0;
        }

        @Override
        protected boolean tick() {
            since++;
            switch (phase) {
                case 0 -> {
                    boolean there = true;
                    for (HomePet pet : cast) {
                        boolean is = pet.gone(place(pet, 0.55), HomePet.WALK);
                        if (is) pet.turn(middle.add(0, 0, 10), 18);
                        there &= is;
                    }
                    if (there || since > 500) next();
                }
                // Once round on the spot, as whoever makes a bed for itself does.
                case 1 -> {
                    for (HomePet pet : cast) pet.hold(place(pet, 0.55), since * 15);
                    if (since >= 24) next();
                }
                case 2 -> lie();
                default -> {
                    if (since == 1) for (HomePet pet : cast) {
                        pet.loop("");
                        pet.hold(place(pet, 0.55), 0);
                    }
                    if (since == 12) for (HomePet pet : cast) pet.act("heave");
                    if (since == 14) {
                        Together.sound(meadow, middle, net.minecraft.sounds.SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, 0.3f, 0.8f);
                        right.say("life.side_wake");
                    }
                    return since < 50;
                }
            }
            return age < 1100;
        }

        private void lie() {
            // They shuffle together as they go down.
            double apart = Math.max(APART, 0.55 - since * 0.012);
            if (since == 1) {
                for (HomePet pet : cast) pet.loop("doze");
                Together.sound(meadow, middle, net.minecraft.sounds.SoundEvents.WOOL_PLACE, 0.4f, 0.8f);
            }
            // The one on the right sinks slowly, lower and lower onto its side.
            double sink = Math.min(0.14, Math.max(0, since - 80) * 0.0014);
            // Then it leaves it for a good while, however busy it is round them.
            boolean peeks = peeked > 0 && --peeked > PEEK_QUIET;
            left.hold(place(left, apart), peeks ? Together.yaw(middle, middle.add(1, 0, 1)) : 0);
            right.hold(place(right, apart).add(0, -sink, 0), (float) (sink * 100));
            left.loop(peeks ? "" : "doze");
            // Both breathe out at once: two specks, one over each.
            if (since % 60 == 30) for (HomePet pet : cast) Together.particles(meadow, ParticleTypes.SNEEZE, pet.position().add(0, 0.75, 0.2), 2, 0.04);
            if (since > 50 && peeked == 0 && since % 10 == 0 && somebodyClose()) {
                peeked = PEEK_QUIET + 26;
                left.say("life.side_eye");
            }
            if (since >= LIES) next();
        }

        private boolean somebodyClose() {
            for (ServerPlayer player : meadow.watching()) if (player.position().closerThan(middle, 2.4)) return true;
            for (HomePet pet : meadow.pets()) if (pet.doing != this && !pet.nap && pet.position().closerThan(middle, 1.7)) return true;
            return false;
        }

        @Override
        protected void end() {
            for (HomePet pet : cast) pet.down();
        }
    }
}
