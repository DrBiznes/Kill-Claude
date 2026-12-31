package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.look;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.subagent.SubagentEntity;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.Subagents;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/** The Subagents with a real client: each called, and its F used, for {@link PlaygroundSelfTest}. */
final class SubagentScript {
    private SubagentScript() {}

    static void subagents(Map<String, PlacedButton> buttons) {
        then(5, p -> p.setGameMode(GameType.ADVENTURE));
        press(buttons, "subagents/skin", 10);
        for (SubagentKind kind : SubagentKind.values()) {
            press(buttons, "player/heal", 4);
            if (kind == SubagentKind.BLACK_HOLE) press(buttons, "subagents/things", 40);
            press(buttons, "subagents/" + kind.id(), 10);
            if (kind == SubagentKind.SPROUT) press(buttons, "subagents/hurt", 4);
            boolean fights = kind != SubagentKind.SPROUT && kind != SubagentKind.SEARCH;
            if (fights) press(buttons, "subagents/fight", 5);
            then(0, p -> PlaygroundSelfTest.closeUp = true);
            watch(20);
            then(5, p -> check(kind.id() + " flies", mode(p) == SubagentEntity.Mode.FLY, "it is " + mode(p)));
            // What lands on a spot is aimed at one, and watched there.
            then(2, p -> {
                spot = kind == SubagentKind.DELIVERY ? p.position().add(net.minecraft.world.phys.Vec3.directionFromRotation(0, p.getYRot()).scale(7)) : null;
                if (spot != null) look(p, spot);
            });
            press(buttons, "subagents/use", 2);
            // The Search needs a run's chests and shrines, so here it only shakes its head.
            if (kind != SubagentKind.SEARCH) then(1, p -> check(kind.id() + " on F", Subagents.waits(p) > 0, "nothing happened"));
            watch(90);
            then(0, p -> PlaygroundSelfTest.closeUp = false);
            if (fights) press(buttons, "subagents/clear", 5);
        }
        press(buttons, "subagents/home", 10);
        then(5, p -> check("sent home", body(p) == null, "gone"));
    }

    /** Keeps the eyes on it for this long. */
    private static void watch(int ticks) {
        for (int i = 0; i < ticks; i += 4) then(3, SubagentScript::lookAtIt);
    }

    private static net.minecraft.world.phys.Vec3 spot;

    private static void lookAtIt(ServerPlayer p) {
        if (spot != null) {
            look(p, spot.add(0, 0.8, 0));
            return;
        }
        // Where the fight is, when there is one: most of what F does happens there.
        var enemy = p.level().getEntitiesOfClass(com.killclaude.enemy.KcEnemyEntity.class, p.getBoundingBox().inflate(32), e -> e.isAlive() && !e.isNoAi())
                .stream().min(java.util.Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
        if (enemy != null && p.tickCount / 24 % 2 == 0) look(p, enemy.position().add(0, 0.6, 0));
        else if (body(p) != null) look(p, body(p).position().add(0, 0.4, 0));
    }

    private static SubagentEntity body(ServerPlayer p) {
        return Subagents.body(p);
    }

    private static SubagentEntity.Mode mode(ServerPlayer p) {
        return body(p) == null ? null : body(p).mode();
    }
}
