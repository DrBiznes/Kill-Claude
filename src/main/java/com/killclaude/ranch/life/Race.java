package com.killclaude.ranch.life;

import com.killclaude.rooms.content.hub.HubRanch;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Three line up to race to the flags and back, and leave the blue lane free. Whoever stands in it at the word runs with them: a person who sprints
 * beats them, one who walks does not. One of them falls on its face on the way.
 */
final class Race implements Idea {
    static final Race IT = new Race();
    static final String PLACE = "race";
    /** The line, and the flags, from the middle of the meadow along x. */
    private static final double LINE = -10, FLAGS = 10;
    /** The lanes along z: three of theirs, and the last is for a person. */
    private static final double[] LANES = {-2.4, -0.8, 0.8, 2.4};
    private static final int RUNNERS = 3;
    /** Blocks a tick. A person walks 0.215 and sprints 0.28. */
    private static final double PACE = 0.228;

    private Race() {}

    @Override
    public String id() {
        return "race";
    }

    @Override
    public int weight(Meadow meadow) {
        return 6;
    }

    @Override
    public int rest() {
        return 1800;
    }

    @Override
    public View view() {
        return Stunt.look(new Vec3(-7.6, 3, -4.7), new Vec3(-7.6, 0.3, 0.4));
    }

    @Override
    public @Nullable Activity begin(Meadow meadow, List<HomePet> free) {
        if (free.size() < RUNNERS || !meadow.open(PLACE)) return null;
        Running made = new Running(meadow, free.subList(0, RUNNERS));
        return made.hold(PLACE) ? made : null;
    }

    private static final class Running extends Stunt {
        /** Ticks they wait at the line for somebody to join. */
        private static final int INVITE = 110;

        private final HomePet[] runners = new HomePet[RUNNERS];
        /** How far each has run. */
        private final double[] far = new double[RUNNERS];
        private final int trips, stumbleAt;
        private @Nullable ServerPlayer person;
        private boolean turned, personDone;
        /** Who was first: a runner's number, {@link #RUNNERS} for the person, -1 nobody yet. */
        private int winner = -1;

        Running(Meadow meadow, List<HomePet> with) {
            super(meadow, Vec3.ZERO);
            for (int i = 0; i < RUNNERS; i++) {
                runners[i] = with.get(i);
                join(runners[i]);
            }
            trips = random.nextInt(RUNNERS);
            stumbleAt = 30 + random.nextInt(25);
        }

        private Vec3 start(int lane) {
            return at(LINE - 0.35, 0, LANES[lane]);
        }

        private Vec3 east(int lane) {
            return at(FLAGS + 6, 0, LANES[lane]);
        }

        @Override
        protected boolean play() {
            switch (scene) {
                case 0 -> {
                    boolean all = true;
                    for (int i = 0; i < RUNNERS; i++) all &= place(runners[i], start(i), east(i));
                    if (all || t > 320) {
                        course();
                        runners[1].say("life.race.join");
                        next();
                    }
                }
                case 1 -> {
                    for (int i = 0; i < RUNNERS; i++) stand(runners[i], start(i), east(i));
                    if (t == INVITE - 60) count(runners[0], "life.race.three", 0.9f);
                    if (t == INVITE - 40) count(runners[1], "life.race.two", 0.9f);
                    if (t == INVITE - 20) count(runners[2], "life.race.one", 0.9f);
                    if (t >= INVITE) {
                        person = standing();
                        sound(SoundEvents.NOTE_BLOCK_BELL.value(), at(LINE, 1, 0), 1, 1.6f);
                        if (person != null) tell(person, "go");
                        next();
                    }
                }
                case 2 -> run();
                default -> {
                    return after();
                }
            }
            return true;
        }

        private void count(HomePet by, String line, float pitch) {
            by.say(line);
            sound(SoundEvents.NOTE_BLOCK_BIT.value(), at(LINE, 1, 0), 0.7f, pitch);
        }

        /** The line in white, the free lane in blue, and a flag at the end of each. */
        private void course() {
            prop(at(LINE, 0.02, 0)).block(Blocks.WHITE_CONCRETE).size(0.22, 0.03, 6.4);
            prop(at(LINE - 0.8, 0.021, LANES[RUNNERS])).block(Blocks.LIGHT_BLUE_CONCRETE).size(1.3, 0.03, 1.2);
            Block[] colours = {Blocks.RED_WOOL, Blocks.YELLOW_WOOL, Blocks.LIME_WOOL, Blocks.LIGHT_BLUE_WOOL};
            for (int i = 0; i < LANES.length; i++) {
                prop(at(FLAGS + 0.4, 0.75, LANES[i])).block(Blocks.OAK_PLANKS).size(0.14, 1.5, 0.14);
                prop(at(FLAGS + 0.4, 1.3, LANES[i] + 0.3)).block(colours[i]).size(0.07, 0.4, 0.5);
                puff(ParticleTypes.POOF, at(FLAGS + 0.4, 0.3, LANES[i]), 4, 0.1, 0.02);
            }
        }

        /** Whoever stands in the blue lane. */
        private @Nullable ServerPlayer standing() {
            Vec3 lane = at(LINE - 0.8, 0, LANES[RUNNERS]);
            return meadow.level.players().stream().filter(one -> one.isAlive() && !one.isSpectator() && !one.isPassenger())
                    .filter(one -> Math.abs(one.getX() - lane.x) < 1.6 && Math.abs(one.getZ() - lane.z) < 1 && Math.abs(one.getY() - lane.y) < 1.5).findFirst().orElse(null);
        }

        private void tell(ServerPlayer who, String what) {
            who.displayClientMessage(Component.translatable("killclaude.ranch.life.race." + what), true);
        }

        private void run() {
            double length = FLAGS - LINE;
            boolean all = true;
            for (int i = 0; i < RUNNERS; i++) {
                HomePet pet = runners[i];
                boolean fallen = i == trips && t >= stumbleAt && t < stumbleAt + 22;
                if (i == trips && t == stumbleAt) {
                    pet.act("trip");
                    pet.say("life.race.trip");
                    sound(SoundEvents.WOOL_FALL, pet.position(), 0.8f, 0.9f);
                    puff(ParticleTypes.POOF, pet.position(), 6, 0.2, 0.02);
                }
                if (!fallen && far[i] < 2 * length) far[i] = Math.min(2 * length, far[i] + PACE * (1 + 0.09 * Math.sin(t * 0.07 + i * 2.2)));
                boolean back = far[i] > length;
                double x = LINE + (back ? 2 * length - far[i] : far[i]);
                // Round its flag, not through it.
                double round = Math.max(0, 1 - Math.abs(far[i] - length) / 1.4) * 0.45;
                pet.hold(at(x - (far[i] == 0 ? 0.35 : 0), 0, LANES[i] - round), back ? 90 : -90);
                if (far[i] >= 2 * length) {
                    if (winner < 0) win(i);
                } else all = false;
            }
            if (person != null && !personDone) {
                if (person.isRemoved() || person.isSpectator()) person = null;
                else {
                    if (!turned && person.getX() > at(FLAGS - 0.8, 0, 0).x) {
                        turned = true;
                        sound(SoundEvents.NOTE_BLOCK_CHIME.value(), person.position(), 0.8f, 1.4f);
                        tell(person, "back");
                    }
                    if (turned && person.getX() < at(LINE + 0.2, 0, 0).x) {
                        personDone = true;
                        if (winner < 0) win(RUNNERS);
                        else tell(person, "lost");
                    }
                }
            }
            if (all && (person == null || personDone || t > 260) || t > 420) next();
        }

        private void win(int who) {
            winner = who;
            sound(SoundEvents.PLAYER_LEVELUP, at(LINE, 1, 0), 0.5f, 1.4f);
            puff(ParticleTypes.HAPPY_VILLAGER, at(LINE, 1.2, LANES[who]), 24, 0.6, 0);
            if (who == RUNNERS && person != null) tell(person, "won");
        }

        private boolean after() {
            for (int i = 0; i < RUNNERS; i++) stand(runners[i], start(i), at(LINE - 6, 0, LANES[i]));
            if (t == 2) {
                if (winner == RUNNERS) runners[0].say("life.race.you_won");
                else if (winner >= 0) runners[winner].say("life.race.won");
                for (int i = 0; i < RUNNERS; i++) runners[i].loop(i == winner ? "cheer" : "");
            }
            if (t == 20) {
                List<HomePet> others = new ArrayList<>(List.of(runners));
                if (winner >= 0 && winner < RUNNERS) others.remove(winner);
                others.forEach(one -> one.act("clap"));
            }
            if (t == 50 && winner >= 0 && winner < RUNNERS) runners[(winner + 1) % RUNNERS].say("life.race.again");
            return t < 90;
        }
    }
}
