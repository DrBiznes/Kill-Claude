package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.backCamera;
import static com.killclaude.dev.PlaygroundSelfTest.look;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.combat.ActionSlot;
import com.killclaude.combat.arsenal.ActionServer;
import com.killclaude.combat.weapon.KitRegistry;
import com.killclaude.net.ActionInputPayload;
import com.killclaude.net.KcNetwork;
import com.killclaude.combat.arsenal.ArsenalInputPayload;
import com.killclaude.combat.melee.MeleeModule;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.world.Playground;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * Pictures of melee weapons at work, named {@code kc_fx_<id>_<what>.png}: a swing and the skill, from behind and from your own eyes, a
 * few enemies standing still. {@code KC_HELD} names the weapons, with commas; without it, every weapon with a chain.
 * {@code KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=melee_fx KC_HELD=pointer,blade scripts/cloud-client.sh}
 */
final class MeleeFxScript {
    private MeleeFxScript() {}

    private static final Vec3 STAND = new Vec3(0.5, Playground.STAND_Y, -14.5);

    static void shots(Map<String, PlacedButton> buttons) {
        PlaygroundSelfTest.namedOnly = true;
        String only = System.getenv("KC_HELD");
        List<String> ids = new ArrayList<>();
        if (only != null && !only.isBlank()) ids.addAll(List.of(only.split(",")));
        else MeleeModule.ALL.forEach(item -> ids.add(item.getId().getPath()));
        // The first pictures of a client are slow to come: one to warm up on.
        then(20, player -> stage(player, ids.getFirst().trim(), false));
        then(1, player -> input(player, false, true));
        then(1, player -> input(player, false, false));
        then(40, player -> {});
        for (String id : ids) weapon(id.trim());
        then(20, player -> {
            clear(player);
            player.getInventory().clearContent();
            backCamera = false;
        });
    }

    private static void weapon(String id) {
        for (boolean eyes : new boolean[] {false, true}) {
            String view = eyes ? "eyes" : "behind";
            then(10, player -> stage(player, id, eyes));
            // Three hits of the chain, each caught as it shows.
            for (int i = 1; i <= 3; i++) {
                String name = id + "_" + view + "_swing" + i;
                then(1, player -> input(player, false, true));
                then(1, player -> input(player, false, false));
                then(eyes ? 3 : 4, player -> PlaygroundSelfTest.shot = name);
                then(3, player -> PlaygroundSelfTest.shot = name + "_late");
                then(14, player -> {});
            }
            then(30, player -> stage(player, id, eyes));
            then(2, player -> input(player, true, true));
            int[] at = {4, 6, 8, 12, 20, 30};
            int last = 0;
            for (int tick : at) {
                String name = id + "_" + view + "_skill" + tick;
                then(tick - last, player -> PlaygroundSelfTest.shot = name);
                if (tick == 20) then(1, player -> input(player, true, false));
                last = tick + (tick == 20 ? 1 : 0);
            }
            then(60, player -> input(player, true, false));
        }
    }

    private static void stage(ServerPlayer player, String id, boolean eyes) {
        clear(player);
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("killclaude", id));
        player.setGameMode(GameType.ADVENTURE);
        player.setHealth(player.getMaxHealth());
        player.teleportTo(player.serverLevel(), STAND.x, STAND.y, STAND.z, 0f, 0f);
        player.getInventory().clearContent();
        player.getInventory().setItem(0, new ItemStack(item));
        player.getInventory().selected = 0;
        player.connection.send(new ClientboundSetCarriedItemPacket(0));
        player.getCooldowns().removeCooldown(item);
        look(player, STAND.add(0, 0.9, 5));
        PlaygroundSelfTest.ourView = !eyes;
        backCamera = !eyes;
        for (double[] at : new double[][] {{-1.1, 2.6}, {1.1, 2.8}, {0, 5}, {-2.5, 9}, {2.5, 10}}) {
            Mob enemy = EnemyEntities.TOKEN.get().create(player.serverLevel());
            enemy.moveTo(STAND.x + at[0], STAND.y, STAND.z + at[1], 180, 0);
            enemy.setNoAi(true);
            enemy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(5000);
            enemy.setHealth(5000);
            player.serverLevel().addFreshEntity(enemy);
        }
    }

    private static void clear(ServerPlayer player) {
        player.serverLevel().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(60), e -> e instanceof KcEnemy).forEach(LivingEntity::discard);
    }

    private static void input(ServerPlayer player, boolean secondary, boolean down) {
        if (player.getMainHandItem().is(KitRegistry.BLADE.get())) {
            KcNetwork.onActionInput.accept(new ActionInputPayload(secondary ? ActionSlot.SECONDARY : ActionSlot.PRIMARY, down), player);
            return;
        }
        ActionServer.onInput(new ArsenalInputPayload(secondary, down), player);
    }
}
