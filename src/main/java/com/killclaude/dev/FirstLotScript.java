package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.backCamera;
import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.closeUp;
import static com.killclaude.dev.PlaygroundSelfTest.frontCamera;
import static com.killclaude.dev.PlaygroundSelfTest.look;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.combat.arsenal.ActionServer;
import com.killclaude.combat.arsenal.ArsenalInputPayload;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.shove.ShoveModule;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.items.Ensemble;
import com.killclaude.items.ItemModule;
import com.killclaude.items.Passive;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.world.Playground;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Force Push, Attention Head, Backprop and the Ensemble used on real enemies, for {@link PlaygroundSelfTest}. */
final class FirstLotScript {
    private FirstLotScript() {}

    private static final List<LivingEntity> CROWD = new ArrayList<>();

    static void firstLot(Map<String, PlacedButton> buttons) {
        press(buttons, "player/clear_inv", 5);
        then(1, player -> closeUp = true);
        // The ram: held, a shove into a crowd, --force into a heavy one.
        then(30, player -> stage(player, EnemyEntities.TOKEN.get(), 6, false, new ItemStack(ShoveModule.FORCE_PUSH.get())));
        then(4, player -> input(player, false, true));
        then(24, player -> input(player, false, false));
        then(1, player -> hurt("force push on six Tokens"));
        then(20, player -> stage(player, EnemyEntities.SPINNER.get(), 3, true, new ItemStack(ShoveModule.FORCE_PUSH.get())));
        then(20, player -> input(player, true, true));
        then(20, player -> input(player, true, false));
        then(1, player -> hurt("--force on three Spinners"));
        then(20, player -> frontCamera = true);
        then(1, player -> frontCamera = false);
        // The orb.
        then(4, player -> stage(player, EnemyEntities.SPINNER.get(), 1, true, new ItemStack(ShoveModule.FORCE_PUSH.get()), ItemModule.item(Passive.ATTENTION_HEAD).getDefaultInstance()));
        then(50, player -> {});
        then(40, player -> backCamera = true);
        then(1, player -> hurt("Attention Head on what you look at"));
        // Every weapon of a full hotbar, from behind, from the front, and as you see it yourself.
        then(20, player -> stage(player, EnemyEntities.SPINNER.get(), 3, true, new ItemStack(ShoveModule.FORCE_PUSH.get()), new ItemStack(SpellModule.SPARK_WAND.get()),
                GunBuilds.create("token_stream"), new ItemStack(SpellModule.EMBER_WAND.get()), GunBuilds.create("hot_path"), new ItemStack(SpellModule.FROST_WAND.get()),
                ItemModule.item(Passive.ENSEMBLE).getDefaultInstance()));
        then(5, player -> check("Ensemble: five float", Ensemble.of(player).size() == 5, Ensemble.of(player).toString()));
        then(40, player -> input(player, false, true));
        then(30, player -> frontCamera = true);
        then(1, player -> frontCamera = false);
        then(30, player -> backCamera = false);
        then(1, player -> input(player, false, false));
        then(1, player -> hurt("Ensemble"));
        // What was taken goes back.
        then(4, player -> stage(player, EnemyEntities.TOKEN.get(), 6, true, new ItemStack(ShoveModule.FORCE_PUSH.get()), ItemModule.item(Passive.BACKPROP).getDefaultInstance()));
        then(20, player -> com.killclaude.combat.Combat.api().damage(com.killclaude.combat.DamageEvent.of(CROWD.getFirst(), player, com.killclaude.KcIds.id("test"),
                com.killclaude.combat.DamageEvent.Kind.MELEE, 5).noCrit()));
        then(3, player -> input(player, false, true));
        then(12, player -> input(player, false, false));
        then(1, player -> hurt("Backprop"));
        then(1, player -> closeUp = false);
        press(buttons, "fight/clear", 5);
        press(buttons, "player/clear_inv", 10);
    }

    private static void input(ServerPlayer player, boolean secondary, boolean down) {
        ActionServer.onInput(new ArsenalInputPayload(secondary, down), player);
    }

    private static void hurt(String what) {
        double dealt = CROWD.stream().mapToDouble(e -> e.getMaxHealth() - Math.max(0, e.getHealth())).sum();
        check(what, dealt > 0, "dealt " + dealt + " to " + CROWD.size() + ", " + CROWD.stream().filter(e -> !e.isAlive()).count() + " beaten");
    }

    /** A fresh crowd in front, and these in the inventory, the first in hand. */
    private static void stage(ServerPlayer player, EntityType<? extends Mob> type, int count, boolean still, ItemStack... hotbar) {
        ServerLevel level = player.serverLevel();
        level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(60), e -> e instanceof KcEnemy).forEach(Entity::discard);
        CROWD.clear();
        backCamera = false;
        player.setGameMode(GameType.ADVENTURE);
        player.setHealth(player.getMaxHealth());
        player.teleportTo(level, 0.5, Playground.STAND_Y, -20.5, 0f, 0f);
        player.getInventory().clearContent();
        for (ItemStack stack : hotbar) player.getInventory().placeItemBackInInventory(stack);
        player.getInventory().selected = 0;
        player.connection.send(new ClientboundSetCarriedItemPacket(0));
        for (int i = 0; i < count; i++) {
            Mob e = type.create(level);
            double x = count == 1 ? 0.5 : -1 + i % 3 * 1.5;
            e.moveTo(x, Playground.STAND_Y, -17.5 + i / 3 * 2.2, 180, 0);
            e.setNoAi(still);
            level.addFreshEntity(e);
            CROWD.add(e);
        }
        look(player, new Vec3(0.5, Playground.STAND_Y + 0.9, -14));
    }
}
