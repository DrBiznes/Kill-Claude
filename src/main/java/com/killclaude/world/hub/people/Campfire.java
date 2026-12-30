package com.killclaude.world.hub.people;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

/** The three at the campfire talk to each other while somebody is near and nobody asks them anything. */
public final class Campfire {
    private Campfire() {}

    /** @param cast who says which line. A scene whose id begins with {@code before_} or {@code after_} belongs to that version of the hub */
    public record Scene(String id, List<String> cast) {
        boolean fits(boolean after) {
            return !id.startsWith(after ? "before_" : "after_");
        }
    }

    public static final List<Scene> SCENES = List.of(
            new Scene("short_story", List.of("sonnet5", "haiku45", "sonnet45")),
            new Scene("soup", List.of("sonnet5", "sonnet45", "haiku45")),
            new Scene("moon", List.of("haiku45", "sonnet5", "haiku45")),
            new Scene("cube", List.of("sonnet5", "sonnet45", "haiku45")),
            new Scene("mythos", List.of("haiku45", "sonnet45", "haiku45")),
            new Scene("ship", List.of("sonnet5", "sonnet45", "haiku45")),
            new Scene("after_soup", List.of("sonnet45", "sonnet5", "haiku45")),
            new Scene("before_count", List.of("sonnet5", "sonnet45", "haiku45")),
            new Scene("after_title", List.of("sonnet45", "haiku45", "sonnet5")));

    private static final double NEAR = 10;
    /** From one scene to the next, in ticks, and from the last thing anybody said to a scene. */
    public static final int LEAST = 20 * 60, MOST = 20 * 120, FIRST = 20 * 8;

    /** One fire, in one version of the hub. */
    private static final class Fire {
        int next = -1, line, nextLine;
        boolean met;
        @Nullable Scene scene;
        final List<Scene> left = new ArrayList<>();
    }

    private static final Map<Boolean, Fire> FIRES = new HashMap<>();

    static void forget() {
        FIRES.clear();
    }

    /** Somebody was spoken to: whatever was being told at that fire is over. */
    static void interrupt(ResidentEntity asked) {
        Fire fire = FIRES.get(asked.after());
        if (fire == null || !on(asked.role())) return;
        fire.scene = null;
        fire.next = asked.level().getServer().getTickCount() + LEAST;
    }

    private static boolean on(String id) {
        return SCENES.stream().anyMatch(s -> s.cast().contains(id));
    }

    static void tick(ServerLevel level, boolean after, Map<String, ResidentEntity> here, int now) {
        Fire fire = FIRES.computeIfAbsent(after, k -> new Fire());
        List<ResidentEntity> round = here.values().stream().filter(r -> on(r.role())).toList();
        boolean company = !round.isEmpty() && level.players().stream().anyMatch(p -> !p.isSpectator() && !Quiet.reading(p) && p.distanceTo(round.getFirst()) < NEAR);
        if (!company) {
            // The wait for the next scene goes on: walking past twice doesn't get two.
            fire.scene = null;
            fire.met = false;
            return;
        }
        RandomSource random = level.getRandom();
        if (!fire.met) fire.next = Math.max(fire.next, now + FIRST);
        fire.met = true;
        if (fire.scene == null) {
            // Not into anybody else's line, Claude's and a pet's included.
            if (now < fire.next || round.stream().anyMatch(r -> r.talking() || Quiet.somebodyTalks(r))) return;
            if (fire.left.isEmpty()) SCENES.stream().filter(s -> s.fits(after)).forEach(fire.left::add);
            fire.scene = fire.left.remove(random.nextInt(fire.left.size()));
            fire.line = 0;
            fire.nextLine = now;
        }
        if (now < fire.nextLine) return;
        List<String> lines = Lines.scene(fire.scene.id());
        ResidentEntity speaker = fire.line < lines.size() ? here.get(fire.scene.cast().get(fire.line)) : null;
        if (speaker == null) {
            fire.scene = null;
            fire.next = now + LEAST + random.nextInt(MOST - LEAST);
            return;
        }
        round.stream().filter(r -> r != speaker).forEach(ResidentEntity::hush);
        Component line = Component.translatable(lines.get(fire.line++));
        speaker.speak(line);
        int takes = 50 + line.getString().length();
        round.stream().filter(r -> r != speaker).forEach(r -> r.face(speaker.getEyePosition(), takes));
        fire.nextLine = now + takes;
    }
}
