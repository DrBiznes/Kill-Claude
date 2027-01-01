package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.backCamera;
import static com.killclaude.dev.PlaygroundSelfTest.bladeKeys;
import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.closeUp;
import static com.killclaude.dev.PlaygroundSelfTest.look;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.combat.arsenal.ActionServer;
import com.killclaude.combat.arsenal.ArsenalInputPayload;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.reply.ReplyModule;
import com.killclaude.combat.spell.staff.Staffs;
import com.killclaude.combat.spell.wand.Wands;
import com.killclaude.combat.weapon.KitRegistry;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.toys.ToyPlot;
import com.killclaude.playground.BoardLayout.PlacedButton;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Weapons used on the crates of the physics toys by a real client, for {@link PlaygroundSelfTest}. */
final class PushScript {
    private PushScript() {}

    private static final Map<UUID, Vec3> HOME = new HashMap<>();
    private static double farthest;

    static void pushes(Map<String, PlacedButton> buttons) {
        Consumer<ServerPlayer> hold = p -> bladeKeys = "", stop = p -> bladeKeys = null;
        // The first visit builds the plot's bodies.
        press(buttons, "toys/crates", 60);
        use(buttons, "blade", () -> new ItemStack(KitRegistry.BLADE.get()), 1.3, 45, hold, stop);
        use(buttons, "reply all", () -> new ItemStack(ReplyModule.REPLY_ALL.get()), 1.3, 10, p -> input(p, false, true), p -> input(p, false, false));
        use(buttons, "token stream", () -> GunBuilds.create("token_stream"), 0, 40, hold, stop);
        use(buttons, "spark", () -> new ItemStack(Wands.SPARK_WAND.get()), 0, 40, p -> input(p, false, true), p -> input(p, false, false));
        use(buttons, "ember", () -> new ItemStack(Staffs.EMBER_WAND.get()), 0, 30, p -> input(p, false, true), p -> input(p, false, false));
        press(buttons, "player/clear_inv", 5);
        press(buttons, "toys/reset", 10);
    }

    private static void use(Map<String, PlacedButton> buttons, String name, Supplier<ItemStack> item, double closer, int ticks, Consumer<ServerPlayer> start, Consumer<ServerPlayer> stop) {
        press(buttons, "toys/crates", 15);
        then(1, player -> {
            player.getInventory().clearContent();
            player.getInventory().setItem(0, item.get());
            player.getInventory().selected = 0;
            player.connection.send(new ClientboundSetCarriedItemPacket(0));
            HOME.clear();
            for (UUID id : PhysicsRegistry.bodies(player.serverLevel(), ToyPlot.OWNER)) HOME.put(id, SableBridge.position(player.serverLevel(), id));
            Vec3 crate = HOME.values().stream().min(java.util.Comparator.comparingDouble(at -> at.distanceTo(player.getEyePosition()))).orElseThrow();
            if (closer > 0) player.teleportTo(player.getX(), player.getY(), player.getZ() + closer);
            look(player, crate);
            farthest = 0;
            closeUp = true;
        });
        then(15, start);
        for (int i = 0; i < ticks; i++) then(1, PushScript::measure);
        then(0, stop);
        for (int i = 0; i < 20; i++) then(1, PushScript::measure);
        then(1, player -> check(name + " moves a crate", farthest > 0.5, String.format(java.util.Locale.ROOT, "%.1f blocks", farthest)));
        then(1, player -> closeUp = backCamera = false);
    }

    private static void measure(ServerPlayer player) {
        HOME.forEach((id, at) -> {
            Vec3 now = SableBridge.position(player.serverLevel(), id);
            if (now != null && at != null) farthest = Math.max(farthest, now.distanceTo(at));
        });
    }

    private static void input(ServerPlayer player, boolean secondary, boolean down) {
        ActionServer.onInput(new ArsenalInputPayload(secondary, down), player);
    }
}
