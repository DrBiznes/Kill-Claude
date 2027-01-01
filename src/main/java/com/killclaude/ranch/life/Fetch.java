package com.killclaude.ranch.life;

import com.killclaude.rooms.content.hub.HubRanch;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Fetch, with anybody and anybody's pets. It begins when somebody picks the ball up, or one of the pets brings it to somebody who stands about. Two
 * race after each throw, the first has it back over its head and lays it at the thrower's feet.
 */
final class Fetch implements Idea {
    static final Fetch IT = new Fetch();
    static final String PLACE = "fetch";
    /** Throws until they have had enough, and ticks without one. */
    private static final int THROWS = 3, PATIENCE = 400;

    private Fetch() {}

    @Override
    public String id() {
        return "fetch";
    }

    @Override
    public int weight(Meadow meadow) {
        return !meadow.ball.busy() && somebody(meadow, false) != null ? 5 : 0;
    }

    @Override
    public int rest() {
        return 1800;
    }

    @Override
    public View view() {
        return new View(HubRanch.MIDDLE.add(-8.4, 1.9, -0.6), HubRanch.MIDDLE.add(-5, 0.5, -4));
    }

    /** Whoever stands on the meadow and would be good at throwing. */
    private static @Nullable ServerPlayer somebody(Meadow meadow, boolean anybody) {
        Vec3 middle = meadow.world(HubRanch.MIDDLE);
        return meadow.level.players().stream().filter(player -> player.isAlive() && player.position().closerThan(middle, HubRanch.RUN) && (anybody || !player.isSpectator() && !player.isPassenger()))
                .min(Comparator.comparing(ServerPlayer::isSpectator).thenComparingDouble(player -> player.position().distanceToSqr(meadow.ball.at()))).orElse(null);
    }

    @Override
    public @Nullable Activity begin(Meadow meadow, List<HomePet> free) {
        Ball ball = meadow.ball;
        ServerPlayer with = ball.holder() instanceof ServerPlayer holder ? holder : ball.wanted() ? ball.thrower() : somebody(meadow, true);
        if (with == null || free.isEmpty() || !meadow.open(PLACE)) return null;
        // A pet of their own comes before one that is a little nearer.
        List<HomePet> dogs = free.stream().sorted(Comparator.comparingDouble(pet -> pet.position().distanceTo(ball.at()) + (pet.of(with) ? 0 : 5))).limit(2).toList();
        return new Running(meadow, with, dogs);
    }

    private enum Phase { WAIT, RACE, BACK }

    private static final class Running extends Activity {
        private ServerPlayer with;
        private Phase phase;
        private @Nullable HomePet carrier;
        private int since, throwsSeen, played;
        private boolean told;

        Running(Meadow meadow, ServerPlayer with, List<HomePet> dogs) {
            super(meadow);
            hold(PLACE);
            dogs.forEach(this::join);
            this.with = with;
            throwsSeen = meadow.ball.thrown();
            // Thrown before anybody had time for it.
            if (meadow.ball.wanted() && meadow.ball.holder() == null) throwsSeen--;
            phase = meadow.ball.holder() == null ? Phase.RACE : Phase.WAIT;
        }

        private void turnTo(Phase next) {
            phase = next;
            since = 0;
        }

        @Override
        protected boolean tick() {
            Ball ball = meadow.ball;
            if (ball.holder() instanceof ServerPlayer now) with = now;
            Vec3 middle = meadow.world(HubRanch.MIDDLE);
            if (age > 3000 || with.isRemoved() || !with.isAlive() || with.level() != meadow.level || !with.position().closerThan(middle, HubRanch.RUN + 4)) return false;
            since++;
            if (ball.thrown() != throwsSeen) {
                throwsSeen = ball.thrown();
                played++;
                turnTo(Phase.RACE);
            }
            return switch (phase) {
                case WAIT -> waiting(ball);
                case RACE -> race(ball, middle.y);
                case BACK -> back(ball);
            };
        }

        /** On the meadow, that far before them on this one's side. */
        private Vec3 before(HomePet pet, double far) {
            Vec3 middle = meadow.world(HubRanch.MIDDLE), them = new Vec3(with.getX(), middle.y, with.getZ());
            Vec3 way = pet.position().subtract(them).multiply(1, 0, 1), at = them.add((way.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : way.normalize()).scale(far)), out = at.subtract(middle);
            return out.length() < HubRanch.RUN - 0.5 ? at : middle.add(out.normalize().scale(HubRanch.RUN - 0.5));
        }

        private boolean waiting(Ball ball) {
            boolean ready = ball.holder() instanceof ServerPlayer;
            if (!ready && played >= THROWS && since > 45) {
                meadow.speak(cast.getFirst(), "life.fetch.done");
                return false;
            }
            if (since > PATIENCE) {
                cast.getFirst().say("life.fetch.bored");
                return false;
            }
            // Kicked away: that counts as a throw for them, but not for the end of it.
            if (!ready && ball.at().distanceTo(with.position()) > 4 && since > 10) turnTo(Phase.RACE);
            for (HomePet pet : cast) {
                if (since > 25 && pet.from(with.position()) > 4) pet.go(before(pet, 2.2), HomePet.RUN);
                if (pet.going()) continue;
                pet.turn(ready ? with.position() : random.nextInt(60) < 40 ? with.position() : ball.at(), 24);
                // It can hardly wait.
                if (ready && random.nextInt(14) == 0) pet.hop(0.34);
                if (!ready && since == 130) pet.act("point");
            }
            return true;
        }

        private boolean race(Ball ball, double ground) {
            if (ball.holder() instanceof ServerPlayer) {
                turnTo(Phase.WAIT);
                return true;
            }
            if (since > 400) return false;
            Vec3 at = ball.at(), feet = new Vec3(at.x, ground, at.z);
            for (HomePet pet : cast) {
                pet.loop("");
                pet.go(feet, HomePet.RUN);
                if (pet.lost()) pet.pop(meadow.spot(null));
                if (since < 8 || pet.from(at) > 0.85 || at.y > ground + 1.2) continue;
                carrier = pet;
                ball.give(pet);
                pet.stop();
                pet.loop("haul");
                if (played > 0 && random.nextInt(2) == 0) pet.say("life.fetch.got");
                for (HomePet other : cast) if (other != pet) other.act(random.nextBoolean() ? "shrug" : "clap");
                turnTo(Phase.BACK);
                return true;
            }
            return true;
        }

        private boolean back(Ball ball) {
            if (carrier == null || ball.holder() != carrier) {
                // Somebody took it off its head, or it is gone.
                if (carrier != null) carrier.loop("");
                turnTo(ball.holder() instanceof ServerPlayer ? Phase.WAIT : Phase.RACE);
                return true;
            }
            for (HomePet pet : cast) if (pet != carrier && since > 16) {
                if (pet.from(carrier.position()) > 1.6) pet.go(carrier.position(), HomePet.RUN);
                else pet.stop();
            }
            if (since < 12) return true;
            Vec3 to = before(carrier, 1.9);
            if (carrier.from(to) > 0.6 && since < 500) {
                carrier.go(to, HomePet.RUN);
                if (carrier.lost()) carrier.pop(meadow.spot(null));
                return true;
            }
            carrier.stop();
            carrier.turn(with.position(), 180);
            carrier.loop("");
            ball.lay(carrier.position().add(before(carrier, 1.2).subtract(carrier.position()).multiply(1, 0, 1).normalize().scale(0.65)));
            carrier.act("bow");
            if (played == 0 && !told) carrier.say("life.fetch.ask");
            else if (played < THROWS) carrier.say("life.fetch.back");
            told = true;
            carrier = null;
            turnTo(Phase.WAIT);
            return true;
        }

        @Override
        protected boolean without(HomePet gone) {
            if (gone == carrier) {
                meadow.ball.drop();
                carrier = null;
            }
            return !cast.isEmpty();
        }

        @Override
        protected void end() {
            if (meadow.ball.holder() instanceof HomePet) meadow.ball.drop();
        }
    }
}
