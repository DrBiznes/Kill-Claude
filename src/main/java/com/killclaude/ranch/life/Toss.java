package com.killclaude.ranch.life;

import com.killclaude.rooms.content.hub.HubRanch;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * One is picked up by its owner, rides over their head and is tossed. It comes down on its feet or on its face, runs back and wants to go again. A
 * second pat right after the first picks it up ({@link Hands}), and now and then one comes and says so.
 *
 * @param by who has just picked it up, or null for one that comes to ask
 */
record Toss(@Nullable ServerPlayer by) implements Idea {
    /** Tosses until it is dizzy. Ticks it asks for, and ticks it stays up there. */
    private static final int ENOUGH = 5, ASKS = 260, UP = 700;
    /** From the middle: no farther than this, or it would be over the fence. */
    private static final double FENCE = HubRanch.RUN - 0.6;

    @Override
    public String id() {
        return "toss";
    }

    @Override
    public int weight(Meadow meadow) {
        return meadow.level.players().stream().anyMatch(player -> good(meadow, player)) ? 4 : 0;
    }

    @Override
    public int rest() {
        return by == null ? 2400 : 0;
    }

    @Override
    public View view() {
        return new View(HubRanch.MIDDLE.add(6, 2.2, 3), HubRanch.MIDDLE.add(9, 0.8, 0));
    }

    static boolean good(Meadow meadow, ServerPlayer player) {
        return !player.isRemoved() && player.isAlive() && !player.isSpectator() && player.level() == meadow.level && !player.isPassenger()
                && player.position().closerThan(meadow.world(HubRanch.MIDDLE), HubRanch.RUN + 2.5);
    }

    @Override
    public @Nullable Activity begin(Meadow meadow, List<HomePet> free) {
        if (by != null) return free.isEmpty() || !good(meadow, by) ? null : new Running(meadow, free.getFirst(), by, true);
        // Only their own may ask, and somebody who only looks on may be asked if there is nobody else: for robots.
        for (ServerPlayer player : meadow.level.players().stream().sorted(Comparator.comparing(player -> !good(meadow, player))).toList()) {
            HomePet pet = free.stream().filter(one -> one.of(player)).min(Comparator.comparingDouble(one -> one.distanceToSqr(player))).orElse(null);
            if (pet != null) return new Running(meadow, pet, player, false);
        }
        return null;
    }

    /** Its owner has patted it a second time. @return whether it is up there now */
    static boolean pick(HomePet pet, ServerPlayer player) {
        Meadow meadow = pet.meadow();
        if (pet.nap || pet.wrapped() || !good(meadow, player) || meadow.ball.holder() == player) return false;
        if (meadow.going().stream().anyMatch(one -> one instanceof Running other && other.with == player && other.phase == Phase.UP)) return false;
        if (pet.doing instanceof Running running && running.with == player) {
            if (running.phase != Phase.ASK) return false;
            running.lift();
            return true;
        }
        meadow.quit(pet);
        return meadow.start(new Toss(player), List.of(pet));
    }

    private enum Phase { ASK, UP, FLY, LIE }

    static final class Running extends Activity {
        private final HomePet pet;
        private final ServerPlayer with;
        private Phase phase = Phase.ASK;
        private @Nullable Toy hand;
        private int since, tossed, asked;
        private boolean face;

        Running(Meadow meadow, HomePet pet, ServerPlayer with, boolean up) {
            super(meadow);
            join(pet);
            this.pet = pet;
            this.with = with;
            if (up) lift();
        }

        private void turnTo(Phase next) {
            phase = next;
            since = 0;
        }

        private void lift() {
            pet.stop();
            hand = Toy.make(meadow.level, Toy.Kind.HAND, with.position()).onTouch(this::toss);
            hand.hold(with);
            pet.sit(hand, 0);
            pet.loop("cheer");
            pet.say("life.toss.up");
            meadow.level.playSound(null, with.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.5f, 0.7f);
            turnTo(Phase.UP);
        }

        private void letGo() {
            if (hand != null) hand.discard();
            hand = null;
        }

        @Override
        protected boolean tick() {
            since++;
            return switch (phase) {
                case ASK -> ask();
                case UP -> {
                    if (hand == null || !pet.isPassenger() || !good(meadow, with)) yield false;
                    // It looks at whoever holds it up.
                    pet.facing(with.getYRot() + 180);
                    if (since == 200) pet.say("life.toss.wait");
                    yield since < UP;
                }
                case FLY -> since < 200;
                case LIE -> {
                    if (since < (face ? 30 : 14)) yield true;
                    if (tossed >= ENOUGH) {
                        pet.say("life.toss.done");
                        yield false;
                    }
                    asked = 0;
                    turnTo(Phase.ASK);
                    yield true;
                }
            };
        }

        /** Back to them, and once more, please. */
        private boolean ask() {
            Vec3 middle = meadow.world(HubRanch.MIDDLE), them = new Vec3(with.getX(), middle.y, with.getZ());
            if (since > 900 || with.isRemoved() || with.level() != meadow.level || them.distanceTo(middle) > HubRanch.RUN + 6) return false;
            Vec3 way = pet.position().subtract(them).multiply(1, 0, 1), to = them.add((way.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : way.normalize()).scale(1.5));
            if (pet.from(them) > 2.2 && meadow.free(to) && !pet.lost() && asked < ASKS) {
                pet.loop("");
                pet.go(to, HomePet.RUN);
                return true;
            }
            pet.stop();
            if (asked++ == 0) pet.say(tossed == 0 ? "life.toss.ask" : "life.toss.again");
            pet.turn(them, 24);
            // Arms up, as one asks for it.
            pet.loop(asked % 60 < 40 ? "cheer" : "");
            return asked < ASKS;
        }

        private void toss(ServerPlayer by) {
            if (phase != Phase.UP || by != with) return;
            Vec3 look = with.getLookAngle(), middle = meadow.world(HubRanch.MIDDLE);
            double up = Mth.clamp(-with.getXRot() / 50.0, -0.3, 1);
            Vec3 way = Vec3.directionFromRotation(0, with.getYRot()), from = new Vec3(with.getX(), middle.y, with.getZ());
            double far = Math.max(2.5, look.horizontalDistance() * (6 + up * 5)), high = 2.4 + Math.max(0, up) * 3.2;
            letGo();
            with.swing(InteractionHand.MAIN_HAND, true);
            tossed++;
            pet.loop("roll");
            meadow.level.playSound(null, pet.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.NEUTRAL, 0.7f, 0.5f);
            pet.chirp(1.9f);
            turnTo(Phase.FLY);
            Vec3 to = from.add(way.scale(far));
            if (to.subtract(middle).length() <= FENCE) {
                pet.leap(onGrass(to, from), high, 20 + (int) (high * 5), one -> land());
                return;
            }
            // Against the fence, or what would be one if it were as high as this, and back in.
            double t = far;
            while (t > 0 && from.add(way.scale(t)).subtract(middle).length() > FENCE) t -= 0.25;
            Vec3 wall = from.add(way.scale(Math.max(0, t))), in = middle.subtract(wall).normalize();
            Vec3 back = onGrass(wall.add(in.scale(3)), from);
            pet.leap(wall.add(0, 1.6, 0), high * 0.6, 14 + (int) (high * 2), one -> {
                one.puff(8);
                meadow.level.playSound(null, one.blockPosition(), SoundEvents.WOOD_HIT, SoundSource.NEUTRAL, 0.7f, 0.7f);
                one.say("life.toss.fence");
                one.leap(back, 0.8, 16, two -> land());
            });
        }

        /** That place, or the nearest one on the way back that nothing stands on. */
        private Vec3 onGrass(Vec3 to, Vec3 from) {
            for (int i = 0; i <= 20; i++) {
                Vec3 at = to.lerp(from, i / 20.0);
                if (meadow.free(at) && at.subtract(meadow.world(HubRanch.MIDDLE)).length() <= FENCE) return at;
            }
            return meadow.spot(null);
        }

        private void land() {
            face = random.nextInt(5) < 2;
            pet.loop("");
            pet.puff(5);
            meadow.level.playSound(null, pet.blockPosition(), SoundEvents.WOOL_FALL, SoundSource.NEUTRAL, 0.7f, face ? 0.7f : 1.2f);
            pet.act(face ? "trip" : "up");
            if (face) pet.say("life.toss.face");
            turnTo(Phase.LIE);
        }

        @Override
        protected void end() {
            letGo();
            // Never left behind somewhere: whoever held it up may have carried it off, and it may be in the air.
            if (!pet.isRemoved() && (phase == Phase.UP || phase == Phase.FLY) && !meadow.free(new Vec3(pet.getX(), meadow.world(HubRanch.MIDDLE).y, pet.getZ()))) pet.pop(meadow.spot(null));
        }
    }
}
