package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.KillClaude;
import com.killclaude.meta.Profiles;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.Built;
import com.killclaude.ranch.life.Activity;
import com.killclaude.ranch.life.HomePet;
import com.killclaude.ranch.life.Idea;
import com.killclaude.ranch.life.Ideas;
import com.killclaude.ranch.life.Meadow;
import com.killclaude.ranch.life.Meadows;
import com.killclaude.ranch.life.Moves;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.subagent.RanchStation;
import com.killclaude.world.Playground;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * What the pets do at home, one thing after the other, each from where its idea says it is seen best (docs/dev/PLAYGROUND.md). KC_LIFE names the
 * ideas, with commas: all of them without it. moves0, moves1 and so on show eight animations each instead. KC_LIFE_TICKS says how long each is watched, 200 without it.
 */
final class LifeScript {
    private LifeScript() {}

    static void life(Map<String, PlacedButton> buttons) {
        String named = System.getenv("KC_LIFE"), long_ = System.getenv("KC_LIFE_TICKS");
        List<Idea> ideas = new ArrayList<>();
        if (named == null || named.isBlank()) ideas.addAll(Ideas.all());
        else for (String id : named.split(",")) {
            Idea idea = id.startsWith("moves") ? new Parade(Integer.parseInt(id.substring(5))) : Ideas.get(id.strip());
            if (idea == null) then(0, p -> check("there is an idea " + id, false, Ideas.all().stream().map(Idea::id).toList().toString()));
            else ideas.add(idea);
        }
        int ticks = long_ == null ? 200 : Integer.parseInt(long_);
        then(40, p -> {
            for (Building one : Building.values()) if (one.boost() != null) Profiles.change(p, Built.PART, built -> built.at(one, Building.TOP));
            RanchStation.go(p, 20, true, there -> {});
        });
        // The hub is still being made when the robot is the first to go there.
        RunScripts.until("the ranch", 1600, p -> meadow(p) != null);
        then(60, p -> {
            // The same light for everything.
            p.server.overworld().setDayTime(6000);
            p.setGameMode(GameType.SPECTATOR);
            Minecraft.getInstance().options.hideGui = true;
        });
        for (Idea idea : ideas) {
            then(30, p -> look(p, idea.view()));
            then(ticks, p -> {
                Meadow meadow = meadow(p);
                PlaygroundSelfTest.closeUp = true;
                check("begins: " + idea.id(), meadow != null && begin(meadow, idea), "after picture " + PlaygroundSelfTest.pictures);
            });
            then(5, p -> {
                Meadow meadow = meadow(p);
                KillClaude.LOGGER.info("[selftest] {} until picture {}, still on: {}, a tick of the ranch costs {} ms, of the server {} ms", idea.id(), PlaygroundSelfTest.pictures,
                        meadow.going().stream().anyMatch(one -> one.id().equals(idea.id())), String.format("%.3f", meadow.cost()), String.format("%.2f", p.server.getAverageTickTimeNanos() / 1.0e6));
                PlaygroundSelfTest.closeUp = false;
                meadow.stopAll();
            });
        }
        then(60, p -> {
            Minecraft.getInstance().options.hideGui = false;
            Playground.enter(p);
        });
        then(5, p -> check("the ranch is closed", Meadows.all().isEmpty(), Meadows.all().size() + " are open"));
    }

    private static Meadow meadow(ServerPlayer p) {
        return Meadows.of(p.serverLevel());
    }

    private static void look(ServerPlayer p, Idea.View view) {
        Meadow meadow = meadow(p);
        if (meadow == null) return;
        Vec3 eyes = meadow.world(view.eyes()), d = view.at().subtract(view.eyes());
        p.teleportTo(p.serverLevel(), eyes.x, eyes.y - p.getEyeHeight(), eyes.z, Set.of(), (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
    }

    private static boolean begin(Meadow meadow, Idea idea) {
        if (!(idea instanceof Parade)) return meadow.force(idea.id());
        meadow.stopAll();
        return meadow.start(idea, meadow.idle(pet -> true));
    }

    /** Eight of them in two rows, each with another animation. */
    private record Parade(int page) implements Idea {
        private static final List<String> LOOPS = List.of("float", "swim", "dance", "dance_spin", "sing", "stir", "pour", "knead", "fish", "steer", "sit", "haul", "cheer", "guard", "flail", "roll",
                "doze", "hide", "march", "climb", "balance", "sneak");

        @Override
        public String id() {
            return "moves" + page;
        }

        @Override
        public View view() {
            return new View(HubRanch.MIDDLE.add(-7, 1.9, 4), HubRanch.MIDDLE.add(-7, 0.6, 0));
        }

        @Override
        public Activity begin(Meadow meadow, List<HomePet> free) {
            List<String> all = new ArrayList<>(LOOPS);
            all.addAll(Moves.ONCE);
            List<String> mine = all.subList(Math.min(all.size(), page * 8), Math.min(all.size(), page * 8 + 8));
            KillClaude.LOGGER.info("[selftest] moves, from the left, the front row first: {}", mine);
            return new Activity(meadow) {
                {
                    free.stream().limit(mine.size()).forEach(this::join);
                }

                @Override
                protected boolean tick() {
                    for (int i = 0; i < cast.size(); i++) {
                        HomePet pet = cast.get(i);
                        // Seen from the side a little, so that forwards and backwards can be told apart.
                        pet.hold(meadow.world(HubRanch.MIDDLE.add((i % 4 - 1.5) * 1.5 - 7, 0, 1 - i / 4 * 1.8)), 30);
                        if (LOOPS.contains(mine.get(i))) pet.loop(mine.get(i));
                        else if (age % 40 == 5) pet.act(mine.get(i));
                    }
                    return true;
                }
            };
        }
    }
}
