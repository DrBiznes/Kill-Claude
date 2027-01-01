package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.closeUp;
import static com.killclaude.dev.PlaygroundSelfTest.look;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;
import static com.killclaude.dev.PlaygroundSelfTest.walk;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.melee.MeleeModule;
import com.killclaude.combat.spell.wand.Wands;
import com.killclaude.combat.thrown.ThrownModule;
import com.killclaude.enemy.TokenEntity;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.lab.TargetRange;
import com.killclaude.playground.Yards;
import com.killclaude.world.Playground;
import java.util.Comparator;
import java.util.Map;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** The crosshair (HUD_AND_UI §2l), for {@link PlaygroundSelfTest}. It is for looking at: the log says what is in hand when. */
final class CrosshairScript {
    private CrosshairScript() {}

    static void crosshair(Map<String, PlacedButton> buttons) {
        view(60, Yards.LINE_X - 1.0, Playground.STAND_Y, Yards.LANE_Z, -90, 0, false);
        press(buttons, "player/clear_inv", 5);
        press(buttons, "targets/row", 30);
        then(1, player -> closeUp = true);
        hold("nothing", ItemStack.EMPTY, false);
        hold("a gun", GunBuilds.create("token_stream"), true);
        hold("the same, nearly empty, reloading", ArtificeBridge.loadedForTest(GunBuilds.create("token_stream"), 1), false);
        // In creative it needs no bullets.
        then(1, player -> {
            player.setGameMode(GameType.CREATIVE);
            ArtificeBridge.reloadForTest(player);
        });
        then(30, player -> player.setGameMode(GameType.ADVENTURE));
        hold("a gun with a scope", GunBuilds.create("long_poll"), false);
        then(1, player -> walk = "u");
        then(16, player -> walk = "");
        hold("a wand", new ItemStack(Wands.SPARK_WAND.get()), true);
        then(1, player -> walk = "u");
        then(4, player -> walk = "");
        then(24, player -> {});
        hold("a thrown utility", new ItemStack(com.killclaude.utility.UtilityModule.LOGIC_BOMB.get(), 4), false);
        // Right in front of one, for the blade.
        then(2, player -> {
            Vec3 at = target(player).position();
            player.teleportTo(at.x - 2, at.y, at.z);
        });
        hold("a blade", new ItemStack(MeleeModule.POINTER.get()), true);
        press(buttons, "targets/remove", 5);

        press(buttons, "physics/clear_bodies", 5);
        press(buttons, "physics/tool_use", 5);
        press(buttons, "physics/crate", 40);
        view(10, Yards.PROP_DROP.getX() + 5.5, Playground.STAND_Y, Yards.PROP_DROP.getZ() + 0.5, 90, -30, false);
        then(16, player -> KillClaude.LOGGER.info("[selftest] crosshair: Tool Use, off and on a crate, then holding it"));
        then(12, player -> player.connection.teleport(player.getX(), player.getY(), player.getZ(), 90, 12.5f));
        then(12, player -> walk = "u");
        then(20, player -> walk = "");
        press(buttons, "physics/clear_bodies", 5);

        press(buttons, "player/clear_inv", 5);
        press(buttons, "hookshot/take", 5);
        view(10, Yards.HOOK_START.getX() + 0.5, Yards.HOOK_START.getY(), Yards.HOOK_START.getZ() + 0.5, 0, 0, false);
        then(10, player -> look(player, Vec3.atCenterOf(Yards.HOOK_ANCHORS.get(0)).add(1.4, 0, 0)));
        then(16, player -> look(player, Vec3.atCenterOf(Yards.HOOK_ANCHORS.get(2))));
        then(16, player -> walk = "v");
        then(12, player -> walk = "");
        then(12, player -> walk = "v");
        then(5, player -> walk = "");
        // One that comes to you.
        view(10, 0.5, Playground.STAND_Y, -20.5, 0, 0, false);
        press(buttons, "enemies/token", 5);
        for (int i = 0; i < 4; i++) then(5, player -> player.serverLevel().getEntitiesOfClass(TokenEntity.class, player.getBoundingBox().inflate(40)).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).ifPresent(e -> look(player, e.getBoundingBox().getCenter())));
        press(buttons, "fight/clear", 5);
        then(1, player -> closeUp = false);
        press(buttons, "player/clear_inv", 5);
    }

    /** In hand, standing still, and if asked used on the nearest target. */
    private static void hold(String name, ItemStack stack, boolean use) {
        then(5, player -> {
            KillClaude.LOGGER.info("[selftest] crosshair: {}", name);
            player.getInventory().setItem(0, stack.copy());
            player.getInventory().selected = 0;
            player.connection.send(new ClientboundSetCarriedItemPacket(0));
            look(player, target(player).getBoundingBox().getCenter());
        });
        then(14, player -> {});
        if (!use) return;
        then(1, player -> walk = "f");
        then(16, player -> walk = "");
    }

    private static LivingEntity target(ServerPlayer player) {
        return player.serverLevel().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(60), TargetRange::isTarget).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElseThrow();
    }
}
