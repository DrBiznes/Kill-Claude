package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.rooms.content.hub.Homestead;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.world.Playground;
import java.util.Map;
import net.minecraft.core.BlockPos;

/** The buttons of the hub's board, for {@link PlaygroundSelfTest}. */
final class HubScript {
    private HubScript() {}

    /** Each button of the hub's board: the right version, and the green button home. */
    static void hub(Map<String, PlacedButton> buttons) {
        for (String key : new String[] {"before", "after"}) {
            BlockPos front = buttons.get("hub/" + key).buttonPos();
            view(60, front.getX() + 0.5, Playground.STAND_Y, front.getZ() - 4.5, 0, -10, false);
            press(buttons, "hub/" + key, 100);
            inHub(HubLayout.OLD.dimension(key.equals("after")), key);
            then(60, player -> pressBack(player, HubLayout.OLD));
            then(5, player -> KillClaude.LOGGER.info("[selftest] {} back from the hub to {}", Playground.isPlayground(player.level()) ? "ok" : "FAIL",
                    player.level().dimension().location()));
        }
        // The game's own hub, in both versions: there, and home by its own button.
        for (String key : new String[] {"land_before", "land_after", "study", "study_example"}) {
            press(buttons, "hub/" + key, 600);
            if (key.startsWith("study")) {
                then(20, player -> {
                    double off = player.position().distanceTo(HubLayout.LAND.world(com.killclaude.rooms.content.hub.HubStudy.ARRIVE));
                    KillClaude.LOGGER.info("[selftest] {} {} leads to {} blocks from the foot of its stairs", off < 1 ? "ok" : "FAIL", key, Math.round(off));
                    Playground.enter(player);
                });
                then(60, player -> KillClaude.LOGGER.info("[selftest] {} back from the study", Playground.isPlayground(player.level()) ? "ok" : "FAIL"));
                continue;
            }
            inHub(HubLayout.LAND.dimension(key.equals("land_after")), key);
            then(60, player -> {
                KillClaude.LOGGER.info("[selftest] {} on the new land at {}, speed {}", Math.abs(player.getZ() - 84.5) < 3 ? "ok" : "FAIL", player.blockPosition().toShortString(), player.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED));
                player.teleportTo(150, Homestead.SEA + 1, 195);
            });
            then(100, player -> {
                long out = Math.round(Homestead.out(player.getX(), player.getZ()));
                KillClaude.LOGGER.info("[selftest] {} the current took a swimmer from 20 to {} blocks past the line, at {}", out < 5 ? "ok" : "FAIL", out, player.blockPosition().toShortString());
                // The button only answers a hand that reaches it.
                net.minecraft.world.phys.Vec3 back = HubLayout.LAND.world(HubLayout.LAND.back()).getBottomCenter();
                player.teleportTo(back.x - 1.5, back.y, back.z);
            });
            then(10, player -> pressBack(player, HubLayout.LAND));
            then(5, player -> KillClaude.LOGGER.info("[selftest] {} back from the new land to {}", Playground.isPlayground(player.level()) ? "ok" : "FAIL",
                    player.level().dimension().location()));
        }
        // The swap, as after a first win. Both stand by now.
        press(buttons, "hub/win", 60);
        inHub(HubLayout.GAME.dimension(false), "win");
        then(100, player -> {});
        inHub(HubLayout.GAME.dimension(true), "win");
        then(20, Playground::enter);
    }

    private static void pressBack(net.minecraft.server.level.ServerPlayer player, HubLayout hub) {
        BlockPos back = hub.world(hub.back());
        player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(back.getCenter(), net.minecraft.core.Direction.UP, back, false));
    }

    static void inHub(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> which, String key) {
        then(5, player -> KillClaude.LOGGER.info("[selftest] {} hub button {} leads to {}", player.level().dimension() == which ? "ok" : "FAIL",
                key, player.level().dimension().location()));
    }
}
