package com.killclaude.dev;

import static com.killclaude.dev.RunSelfTest.act;
import static com.killclaude.dev.RunSelfTest.check;
import static com.killclaude.dev.RunSelfTest.friend;
import static com.killclaude.dev.RunSelfTest.log;
import static com.killclaude.dev.RunSelfTest.me;
import static com.killclaude.dev.RunSelfTest.on;
import static com.killclaude.dev.RunSelfTest.waitTicks;

import com.killclaude.camera.Films;
import com.killclaude.camera.Intro;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.boss.BossEntity;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ServerChatEvent;

/**
 * {@code gradlew runRunSelfTest -Pguest=film} with {@code runRunGuest}: two real clients watch a boss come in and press the real jump key
 * (docs/CAMERA.md §4a). It asks each client over the chat, because the guest's is another program; {@code client/dev/PartyRobot} answers.
 */
public final class FilmRobot {
    private FilmRobot() {}

    /** What a client is asked, and how its answer starts. After the answer: what stands in the corner about skipping, or {@link #NO_FILM}. */
    public static final String JUMP = "[robot] jump", LOOK = "[robot] look ", SEES = "[robot] sees ";
    public static final String NO_FILM = "no film";

    private static final Map<UUID, String> SEEN = new ConcurrentHashMap<>();

    static void watch() {
        NeoForge.EVENT_BUS.addListener((ServerChatEvent event) -> {
            if (event.getRawText().startsWith(SEES)) SEEN.put(event.getPlayer().getUUID(), event.getRawText().substring(SEES.length()));
        });
        act(() -> {
            RunSelfTest.server.tickRateManager().setTickRate(20);
            friend().teleportTo(me().serverLevel(), me().getX() + 1.5, me().getY(), me().getZ(), java.util.Set.of(), me().getYRot(), 0);
        });
        waitTicks(60);
        // Before it gets up and while it does: either may be first, and the second may come at any time.
        votes("early", me(), friend(), 3);
        votes("late", friend(), me(), 24);
        alone();
    }

    /** One wants it skipped: nothing ends, and both read how it stands. Then the other does too, and it is over for both. */
    private static void votes(String name, ServerPlayer first, ServerPlayer second, int between) {
        BossEntity boss = comesIn();
        waitTicks(12);
        String before = sees("film_" + name + "_0", first), other = sees("film_" + name + "_0", second);
        check(before.endsWith("to skip") && other.endsWith("to skip"), name + ": before anybody pressed they read '" + before + "' and '" + other + "'");
        ask(first, JUMP);
        waitTicks(between);
        look("film_" + name + "_1");
        String waiting = SEEN.getOrDefault(first.getUUID(), ""), asked = SEEN.getOrDefault(second.getUUID(), "");
        log("  {}: after one press the first reads '{}', the second '{}'", name, waiting, asked);
        check(waiting.contains("1 of 2") && waiting.startsWith("Waiting"), name + ": whoever pressed reads '" + waiting + "'");
        check(asked.contains("1 of 2") && asked.contains("skip too"), name + ": the other reads '" + asked + "'");
        check(on(() -> boss.entering() && boss.watchers().size() == 2 && boss.votes() == 1), name + ": one press of two ended it");
        ask(second, JUMP);
        waitTicks(8);
        look("film_" + name + "_2");
        check(SEEN.values().stream().allMatch(NO_FILM::equals) && SEEN.size() == 2, name + ": after both pressed they see " + SEEN.values());
        check(on(() -> !boss.waits() && boss.watchers().isEmpty()), name + ": the boss still waits after both pressed");
        log("  {}: after both pressed: {}", name, SEEN.values());
        act(boss::discard);
        waitTicks(30);
    }

    /** Nobody else presses: it goes on to its end for both. */
    private static void alone() {
        BossEntity boss = comesIn();
        waitTicks(12);
        ask(friend(), JUMP);
        int length = on(() -> Intro.of(boss).ticks());
        waitTicks(length - 12 - 16);
        look("film_alone");
        check(SEEN.size() == 2 && SEEN.values().stream().noneMatch(NO_FILM::equals), "one press of two cut it short near its end: " + SEEN.values());
        waitTicks(50);
        look("film_alone_over");
        check(SEEN.size() == 2 && SEEN.values().stream().allMatch(NO_FILM::equals), "it never ended: " + SEEN.values());
        log("  alone: one press changed nothing, and it ended by itself after {} ticks", length);
        act(boss::discard);
    }

    private static BossEntity comesIn() {
        return on(() -> {
            BossEntity boss = EnemyEntities.HALL_MONITOR.get().create(me().serverLevel());
            var at = me().position().add(net.minecraft.world.phys.Vec3.directionFromRotation(0, me().getYRot()).scale(9 + boss.getBbWidth()));
            boss.moveTo(at.x, at.y, at.z, me().getYRot() + 180, 0);
            boss.onShow();
            me().serverLevel().addFreshEntity(boss);
            Films.bossEnters(boss, List.of(me(), friend()));
            return boss;
        });
    }

    private static String sees(String shot, ServerPlayer who) {
        look(shot);
        return SEEN.getOrDefault(who.getUUID(), "nothing");
    }

    private static void look(String shot) {
        SEEN.clear();
        ask(me(), LOOK + shot);
        ask(friend(), LOOK + shot);
        for (int i = 0; i < 40 && SEEN.size() < 2; i++) waitTicks(1);
    }

    private static void ask(ServerPlayer who, String what) {
        act(() -> who.sendSystemMessage(Component.literal(what)));
    }
}
