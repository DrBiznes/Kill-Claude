package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.look;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.KillClaude;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.subagent.CanEntity;
import com.killclaude.subagent.FireballEntity;
import com.killclaude.subagent.ForkEntity;
import com.killclaude.subagent.GearSet;
import com.killclaude.subagent.RocketEntity;
import com.killclaude.subagent.Shape;
import com.killclaude.subagent.SubagentEntity;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.SubagentSkin;
import com.killclaude.subagent.Subagents;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** The Subagents with a real client: each called, and its F used, for {@link PlaygroundSelfTest}. */
final class SubagentScript {
    private SubagentScript() {}

    private static final SubagentSkin[] SKINS = {SubagentSkin.STARRY, SubagentSkin.PAPER, SubagentSkin.MAGMA, SubagentSkin.FIRST_DRAFT, SubagentSkin.GOLD,
            SubagentSkin.WOOL, SubagentSkin.STARRY, SubagentSkin.MOSS, SubagentSkin.PAPER, SubagentSkin.MAGMA};

    static void subagents(Map<String, PlacedButton> buttons) {
        then(5, p -> p.setGameMode(GameType.ADVENTURE));
        // Each kind painted and dressed differently, so that the pictures show that its shape carries both over.
        SubagentSkin now = SubagentSkin.CLAY;
        int outfit = 0, outfits = GearSet.values().length + 1;
        for (SubagentKind kind : SubagentKind.values()) {
            SubagentSkin next = SKINS[kind.ordinal() % SKINS.length];
            for (int i = Math.floorMod(next.ordinal() - now.ordinal(), SubagentSkin.values().length); i > 0; i--) press(buttons, "subagents/skin", 1);
            now = next;
            // Past "nothing".
            for (int i = outfit == outfits - 1 ? 2 : 1; i > 0; i--, outfit = (outfit + 1) % outfits) press(buttons, "subagents/dress", 1);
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
            // The pane from one's own eyes as well: it must stay thin.
            if (kind == SubagentKind.PARRY) {
                then(1, p -> PlaygroundSelfTest.walk = "v");
                then(2, p -> PlaygroundSelfTest.walk = "");
                then(40, p -> {});
                press(buttons, "subagents/ready", 2);
                press(buttons, "subagents/use", 2);
                then(8, p -> PlaygroundSelfTest.walk = "v");
                then(2, p -> PlaygroundSelfTest.walk = "");
            }
            // The Search needs a run's chests and shrines, so here it only shakes its head.
            if (kind != SubagentKind.SEARCH) then(1, p -> check(kind.id() + " on F", Subagents.waits(p) > 0, "nothing happened"));
            int until = PORTRAIT_AT[kind.ordinal()];
            watch(until);
            // Held still and looked at from close by, to judge what it wears. The one in the fireball is its own camera.
            if (kind != SubagentKind.DRAGON) portrait(kind);
            else {
                then(1, p -> PlaygroundSelfTest.frontCamera = true);
                then(10, p -> KillClaude.LOGGER.info("[selftest] portrait dragon"));
                then(4, p -> PlaygroundSelfTest.frontCamera = false);
                until += 15;
            }
            watch(90 - until);
            then(0, p -> PlaygroundSelfTest.closeUp = false);
            if (fights) press(buttons, "subagents/clear", 5);
        }
        press(buttons, "subagents/home", 10);
        then(5, p -> check("sent home", body(p) == null, "gone"));
    }

    /** Ticks after F at which there is most to see of each. */
    private static final int[] PORTRAIT_AT = {40, 20, 20, 20, 36, 72, 12, 4, 40, 20};

    private static void portrait(SubagentKind kind) {
        then(1, p -> {
            p.level().getServer().tickRateManager().setFrozen(true);
            // The rockets are a second shape beside the pet, which is dressed.
            Entity it = kind == SubagentKind.FORK || kind == SubagentKind.STORM || kind == SubagentKind.BLACK_HOLE || kind == SubagentKind.DELIVERY
                    || kind == SubagentKind.SAWBLADE || kind == SubagentKind.SPROUT ? shape(p) : body(p);
            if (it == null) return;
            was = p.position();
            Vec3 middle = it.position().add(0, it.getBbHeight() / 2, 0), off = p.position().subtract(it.position()).multiply(1, 0, 1).normalize();
            double far = kind == SubagentKind.DELIVERY || kind == SubagentKind.SPROUT || kind == SubagentKind.STORM ? 3.5 : 1.8;
            Vec3 at = middle.add(off.scale(far)).add(0, -p.getEyeHeight() + 0.4, 0);
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.teleportTo(p.serverLevel(), at.x, at.y, at.z, java.util.Set.of(), 0, 0);
            look(p, middle);
        });
        then(14, p -> {
            KillClaude.LOGGER.info("[selftest] portrait {}", kind.id());
        });
        then(6, p -> {
            p.setGameMode(GameType.ADVENTURE);
            if (was != null) p.teleportTo(p.serverLevel(), was.x, was.y, was.z, java.util.Set.of(), p.getYRot(), 0);
            was = null;
            p.level().getServer().tickRateManager().setFrozen(false);
        });
    }

    private static Vec3 was;

    /** Keeps the eyes on it for this long. */
    private static void watch(int ticks) {
        for (int i = 0; i < ticks; i += 4) then(3, SubagentScript::lookAtIt);
    }

    private static net.minecraft.world.phys.Vec3 spot;

    private static void lookAtIt(ServerPlayer p) {
        // The one who is in the fireball looks where they roll.
        if (FireballEntity.class.isInstance(shape(p))) return;
        Entity shape = shape(p);
        if (shape != null) {
            look(p, shape.position().add(0, shape.getBbHeight() / 2, 0));
            return;
        }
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

    /** What it has turned into or brought, if something of that is out: the machine before its cans. */
    private static Entity shape(ServerPlayer p) {
        return p.level().getEntitiesOfClass(Entity.class, p.getBoundingBox().inflate(32), e -> e instanceof Shape && !(e instanceof RocketEntity) || e instanceof ForkEntity)
                .stream().min(java.util.Comparator.comparingInt((Entity e) -> e instanceof CanEntity ? 1 : 0).thenComparingDouble(p::distanceToSqr)).orElse(null);
    }

    private static SubagentEntity body(ServerPlayer p) {
        return Subagents.body(p);
    }

    private static SubagentEntity.Mode mode(ServerPlayer p) {
        return body(p) == null ? null : body(p).mode();
    }
}
