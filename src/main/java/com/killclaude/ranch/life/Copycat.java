package com.killclaude.ranch.life;

import com.killclaude.rooms.content.hub.HubRanch;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** One follows somebody and does what they do, then a second and a third behind it. Turned round on, they were never following anybody. */
final class Copycat implements Idea {
    /** Where the one who is copied walks when it is a pet, from the middle of the meadow. */
    private static final double WEST = -10, EAST = -1, LINE = -0.8;

    @Override
    public String id() {
        return "copycat";
    }

    @Override
    public int rest() {
        return 1200;
    }

    @Override
    public View view() {
        Vec3 at = HubRanch.MIDDLE.add(-6.5, 0.4, LINE);
        return new View(at.add(0.5, 3.6, 7.2), at);
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        ServerPlayer person = null;
        double near = 14 * 14;
        for (ServerPlayer player : meadow.watching()) {
            if (!player.onGround() || !meadow.free(player.position())) continue;
            for (HomePet pet : free) if (pet.distanceToSqr(player) < near) {
                near = pet.distanceToSqr(player);
                person = player;
            }
        }
        if (free.size() < (person == null ? 2 : 1)) return null;
        Following made = new Following(meadow, person, free);
        // A pet that leads walks the western half; a person goes where they like.
        return person != null || made.hold("west", "middle") ? made : null;
    }

    /** Where the leader was in one tick: at what length of its way, which way it looked, how high it was off the ground, and whether it crouched. */
    private record Step(Vec3 at, double length, float yaw, double up, boolean sneaks) {}

    private static final class Following extends Activity {
        /** How far behind the first one walks, how much further the next, and how much later each does what the leader did. */
        private static final double BEHIND = 2.4, NEXT = 1.3;
        private static final int BEAT = 7;

        private final @Nullable ServerPlayer person;
        private final @Nullable HomePet leader;
        private final List<HomePet> line = new ArrayList<>();
        private final List<Step> trail = new ArrayList<>();
        /** Which of the followers are on the leader's way already. */
        private final List<HomePet> on = new ArrayList<>();
        private int walked, caught, times, facing, part, since;
        private double ground;

        Following(Meadow meadow, @Nullable ServerPlayer person, List<HomePet> free) {
            super(meadow);
            this.person = person;
            int at = 0;
            if (person == null) {
                leader = free.get(at++);
                join(leader);
            } else leader = null;
            for (; at < free.size() && line.size() < 3; at++) {
                join(free.get(at));
                line.add(free.get(at));
            }
        }

        @Override
        protected boolean tick() {
            if (person != null && (person.isRemoved() || person.level() != meadow.level || person.isSpectator())) return false;
            if (trail.isEmpty()) {
                if (leader != null && !leader.gone(Together.ground(meadow, WEST, LINE), HomePet.RUN)) {
                    for (HomePet pet : line) pet.gone(Together.ground(meadow, WEST - 1.5, LINE + 0.8), HomePet.RUN);
                    return age < 700;
                }
                prefill();
            }
            walked++;
            if (leader != null) lead();
            else watch();
            if (leader == null && !meadow.free(person.position()) && person.position().distanceTo(meadow.world(HubRanch.MIDDLE)) > HubRanch.REACH) return false;
            follow();
            if (walked == 30 && !line.isEmpty()) line.getFirst().say("life.copy_start");
            return walked < 620 && times < 2 + (caught > 0 ? 1 : 0) && age < 1400;
        }

        /** The way up to where the leader stands, so that the others have somewhere to fall in. */
        private void prefill() {
            Vec3 at = leader != null ? leader.position() : person.position();
            ground = at.y;
            float yaw = leader != null ? -90 : person.getYRot();
            Vec3 back = new Vec3(Math.sin(Math.toRadians(yaw)), 0, -Math.cos(Math.toRadians(yaw)));
            for (int i = 60; i >= 0; i--) trail.add(new Step(at.add(back.scale(i * 0.1)), (60 - i) * 0.1, yaw, 0, false));
        }

        private void add(Vec3 at, float yaw, double up, boolean sneaks) {
            Step last = trail.getLast();
            double step = Math.hypot(at.x - last.at.x, at.z - last.at.z);
            trail.add(new Step(at, last.length + step, yaw, up, sneaks));
            if (trail.size() > 600) trail.removeFirst();
        }

        /** What a person did this tick. */
        private void watch() {
            if (person.onGround()) ground = person.getY();
            add(new Vec3(person.getX(), ground, person.getZ()), person.getYHeadRot(), Math.max(0, Math.min(1.3, person.getY() - ground)), person.isShiftKeyDown());
            if (caught > 0) return;
            if (line.isEmpty() || walked < 60 || on.isEmpty()) return;
            Vec3 to = on.getFirst().position().subtract(person.position()).multiply(1, 0, 1).normalize();
            Vec3 look = Vec3.directionFromRotation(0, person.getYHeadRot());
            facing = to.dot(look) > 0.85 ? facing + 1 : 0;
            if (facing > 6) freeze();
        }

        /** What a pet does that leads: walk, two hops, on tiptoe, a turn on the spot, and then a look back. */
        private void lead() {
            since++;
            Step last = trail.getLast();
            Vec3 at = last.at;
            float yaw = last.yaw;
            double up = 0;
            boolean sneaks = false, moves = false;
            switch (part) {
                // East along the grass, long enough for two more to fall in.
                case 0 -> {
                    at = walk(at, WEST + 4.5, 0.08);
                    yaw = -90;
                    moves = true;
                    if (leader.getX() >= meadow.world(HubRanch.MIDDLE).x + WEST + 4.5) turnTo(1);
                }
                case 1 -> {
                    up = since < 40 ? Math.max(0, Math.sin((since % 20) / 14.0 * Math.PI)) * (since % 20 < 14 ? 0.8 : 0) : 0;
                    if (since >= 46) turnTo(2);
                }
                case 2 -> {
                    at = walk(at, WEST + 7.5, 0.05);
                    yaw = -90;
                    sneaks = moves = true;
                    if (since >= 60) turnTo(3);
                }
                case 3 -> {
                    yaw = -90 + Math.min(360, since * 12);
                    if (since >= 40) turnTo(4);
                }
                case 4 -> {
                    at = walk(at, EAST, 0.08);
                    yaw = -90;
                    moves = true;
                    if (since >= 36) turnTo(5);
                }
                // Round it turns, to the ones behind it.
                case 5 -> {
                    yaw = -90 + Math.min(180, since * 18);
                    if (since == 12) freeze();
                    if (since == 50) leader.act("shrug");
                    if (since >= 90) turnTo(6);
                }
                default -> {
                    yaw = 90 + Math.min(180, since * 18);
                    if (since > 14 && since < 60) {
                        at = walk(at, EAST + 2.5, 0.06);
                        moves = true;
                    }
                    // Once more, quicker than they can think.
                    if (since == 62) leader.act("twist");
                    if (since > 90) times = 9;
                }
            }
            add(at, yaw, up, sneaks);
            leader.hold(at.add(0, up, 0), yaw);
            leader.loop(sneaks ? "sneak" : moves ? "move" : "");
        }

        private void turnTo(int next) {
            part = next;
            since = 0;
        }

        private Vec3 walk(Vec3 at, double east, double fast) {
            double to = meadow.world(HubRanch.MIDDLE).x + east;
            return new Vec3(Math.min(to, at.x + fast), at.y, at.z);
        }

        private void freeze() {
            caught = 70;
            times++;
            for (int i = 0; i < on.size(); i++) {
                HomePet pet = on.get(i);
                pet.loop("");
                pet.facing(trail.getLast().yaw + (i % 2 == 0 ? 100 : -100) + i * 25);
            }
        }

        private void follow() {
            double front = trail.getLast().length;
            if (caught > 0) {
                caught--;
                for (int i = 0; i < on.size(); i++) if (caught == 62 - i * 6) {
                    on.get(i).act("whistle");
                    Together.noteOver(meadow, on.get(i).position().add(0, -0.3, 0), 18 + i);
                    Together.sound(meadow, on.get(i).position(), SoundEvents.NOTE_BLOCK_FLUTE.value(), 0.3f, Together.pitch(20 - i * 3));
                }
                if (caught == 40 && !on.isEmpty()) on.getLast().say("life.copy_caught");
                // A person who keeps looking keeps them waiting.
                if (person != null && facing > 0 && caught < 10 && walked < 560) {
                    Vec3 to = on.isEmpty() ? Vec3.ZERO : on.getFirst().position().subtract(person.position()).multiply(1, 0, 1).normalize();
                    if (to.dot(Vec3.directionFromRotation(0, person.getYHeadRot())) > 0.85) caught = 10;
                    else facing = 0;
                }
                return;
            }
            for (int i = 0; i < line.size(); i++) {
                HomePet pet = line.get(i);
                // The next one joins after the one before has had a while.
                if (walked < i * 55) {
                    if (!on.contains(pet)) pet.gone(Together.ground(meadow, WEST - 1 + i * 0.6, LINE + 2), HomePet.WALK);
                    continue;
                }
                double want = front - BEHIND - NEXT * i;
                int back = trail.size() - 1;
                while (back > 0 && trail.get(back).length > want) back--;
                Step spot = trail.get(back), pose = trail.get(Math.max(0, trail.size() - 1 - BEAT * (i + 1)));
                if (!on.contains(pet)) {
                    if (!pet.gone(spot.at, HomePet.RUN)) continue;
                    on.add(pet);
                    pet.act("ready");
                }
                Vec3 to = pet.position().multiply(1, 0, 1), aim = spot.at.multiply(1, 0, 1);
                double far = to.distanceTo(aim);
                if (far > 0.2) to = to.add(aim.subtract(to).scale(0.2 / far));
                else to = aim;
                boolean moves = far > 0.03;
                pet.hold(new Vec3(to.x, spot.at.y + pose.up, to.z), moves ? Together.yaw(pet.position(), new Vec3(aim.x, pet.getY(), aim.z)) : pose.yaw);
                pet.loop(pose.sneaks ? "sneak" : moves ? "move" : "");
            }
        }

        @Override
        protected void end() {
            for (HomePet pet : cast) pet.down();
        }

        @Override
        protected boolean without(HomePet gone) {
            if (gone == leader) return false;
            line.remove(gone);
            on.remove(gone);
            return !line.isEmpty();
        }
    }
}
