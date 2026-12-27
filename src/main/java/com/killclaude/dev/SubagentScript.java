package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.look;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.combat.weapon.KitRegistry;
import com.killclaude.items.Tokens;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.subagent.SubagentEntity;
import com.killclaude.subagent.Subagents;
import java.util.Map;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** The Subagents with a real client: each at its work, on the shoulder, knocked out and back, for {@link PlaygroundSelfTest}. */
final class SubagentScript {
    private SubagentScript() {}

    private static int before;

    static void subagents(Map<String, PlacedButton> buttons) {
        then(5, p -> p.setGameMode(GameType.ADVENTURE));
        // Fetch, and the skins on their shelf behind it.
        press(buttons, "subagents/things", 40);
        press(buttons, "subagents/fetch", 10);
        then(10, p -> before = Tokens.balance(p));
        then(0, p -> PlaygroundSelfTest.closeUp = true);
        watch(160);
        then(5, p -> check("fetch", Tokens.balance(p) > before && p.getInventory().countItem(net.minecraft.world.item.Items.BREAD) > 0,
                "Tokens " + before + " to " + Tokens.balance(p) + ", bread " + p.getInventory().countItem(net.minecraft.world.item.Items.BREAD)));
        then(30, p -> p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ(), java.util.Set.of(), 180, 5));
        // Off the ground for longer than a jump: it climbs up, seen from behind.
        press(buttons, "subagents/scout", 20);
        press(buttons, "subagents/skin", 10);
        then(10, p -> PlaygroundSelfTest.backCamera = true);
        then(25, p -> {
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.teleportTo(p.getX(), p.getY() + 2, p.getZ());
        });
        then(30, p -> check("shoulder", mode(p) == SubagentEntity.Mode.RIDE, "in the air it is " + mode(p)));
        then(40, p -> p.setGameMode(GameType.ADVENTURE));
        then(5, p -> check("hops off", mode(p) == SubagentEntity.Mode.WALK, "on the ground it is " + mode(p)));
        then(5, p -> PlaygroundSelfTest.backCamera = false);
        // The Scout and the Distract in a fight.
        press(buttons, "player/heal", 4);
        press(buttons, "subagents/fight", 5);
        watch(100);
        press(buttons, "subagents/clear", 5);
        for (String kind : new String[] {"torch", "rocket", "wizard", "medic"}) {
            press(buttons, "player/heal", 4);
            press(buttons, "subagents/" + kind, 10);
            if (kind.equals("medic")) then(5, p -> p.setHealth(7));
            press(buttons, "subagents/fight", 5);
            watch(kind.equals("wizard") ? 130 : 90);
            press(buttons, "subagents/clear", 5);
        }
        press(buttons, "subagents/distract", 10);
        press(buttons, "player/heal", 4);
        press(buttons, "subagents/fight", 5);
        watch(50);
        // Knocked out until it is over.
        press(buttons, "subagents/knock", 20);
        watch(20);
        then(5, p -> check("knocked out", mode(p) == SubagentEntity.Mode.DOWN, "in the fight it is " + mode(p)));
        press(buttons, "subagents/clear", 90);
        then(5, p -> check("gets up", mode(p) == SubagentEntity.Mode.WALK, "after the fight it is " + mode(p)));
        // Carry takes the blade with the client's own right click, and gives it back.
        press(buttons, "subagents/things", 20);
        press(buttons, "subagents/carry", 30);
        then(5, p -> {
            p.getInventory().clearContent();
            p.getInventory().setItem(0, new ItemStack(KitRegistry.BLADE.get()));
            p.getInventory().selected = 0;
            p.connection.send(new ClientboundSetCarriedItemPacket(0));
        });
        click();
        then(5, p -> check("carry takes", body(p) != null && body(p).held().is(KitRegistry.BLADE.get()) && p.getInventory().countItem(KitRegistry.BLADE.get()) == 0,
                "it holds " + (body(p) == null ? null : body(p).held())));
        watch(30);
        click();
        then(5, p -> check("carry gives", body(p) != null && body(p).held().isEmpty() && p.getInventory().countItem(KitRegistry.BLADE.get()) == 1,
                "it holds " + (body(p) == null ? null : body(p).held())));
        press(buttons, "subagents/home", 10);
        then(5, p -> {
            PlaygroundSelfTest.closeUp = false;
            check("sent home", body(p) == null, "gone");
        });
    }

    /** Keeps the eyes on it for this long. */
    private static void watch(int ticks) {
        for (int i = 0; i < ticks; i += 4) then(3, SubagentScript::lookAtIt);
    }

    private static void lookAtIt(ServerPlayer p) {
        if (body(p) != null) look(p, body(p).position().add(0, 0.4, 0));
    }

    private static void click() {
        then(6, p -> {
            SubagentEntity pet = body(p);
            if (pet == null) return;
            // Within reach, whatever it has walked to.
            p.teleportTo(pet.getX(), p.getY(), pet.getZ() + 2);
            look(p, pet.position().add(0, 0.4, 0));
        });
        then(3, SubagentScript::lookAtIt);
        then(2, p -> PlaygroundSelfTest.holdUse = true);
        then(8, p -> PlaygroundSelfTest.holdUse = false);
    }

    private static SubagentEntity body(ServerPlayer p) {
        return Subagents.body(p);
    }

    private static SubagentEntity.Mode mode(ServerPlayer p) {
        return body(p) == null ? null : body(p).mode();
    }
}
