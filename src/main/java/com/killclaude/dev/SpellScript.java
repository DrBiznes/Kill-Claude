package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.closeUp;
import static com.killclaude.dev.PlaygroundSelfTest.frontCamera;
import static com.killclaude.dev.PlaygroundSelfTest.look;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.KillClaude;
import com.killclaude.combat.arsenal.ActionServer;
import com.killclaude.combat.arsenal.ArsenalInputPayload;
import com.killclaude.combat.spell.Spell;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.combat.spell.tome.Tomes;
import com.killclaude.combat.spell.wand.Wands;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.world.Playground;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Every spell of the pool, cast at living targets (docs/MAGIC.md), for {@link PlaygroundSelfTest}. */
final class SpellScript {
    private SpellScript() {}

    /** Casts the whole pool (docs/MAGIC.md) at a crowd, through the same input path a player uses, and checks that each one hurt it. */
    static void spells(Map<String, PlacedButton> buttons) {
        press(buttons, "player/clear_inv", 5);
        then(1, player -> closeUp = true);
        for (boolean outside : new boolean[] {false, true}) {
            then(1, player -> frontCamera = outside);
            cast("firewall", SpellModule.SCROLL_OF_FIREWALL.get(), false, 1, 50, false);
        }
        then(1, player -> frontCamera = false);
        cast("undo", SpellModule.SCROLL_OF_UNDO.get(), false, 1, 16, false);
        cast("cherry picks", com.killclaude.combat.thrown.ThrownModule.CHERRY_PICKS.get(), false, 50, 4);
        cast("javelin", com.killclaude.combat.thrown.ThrownModule.THROW_EXCEPTION.get(), false, 24, 24);
        cast("zip bomb", com.killclaude.combat.thrown.ThrownModule.ZIP_BOMB.get(), false, 1, 60);
        cast("meteor shower", SpellModule.SCROLL_OF_METEOR_SHOWER.get(), false, 1, 84);
        // Every magic weapon that drops: its basic attack, then its big spell (Spell#demo says for how long).
        for (Spell spell : SpellModule.pool()) {
            Spell.Demo demo = spell.demo();
            cast(spell.id, SpellModule.item(spell), false, demo.hold(), demo.watch());
            cast(spell.id + ", big", SpellModule.item(spell), true, 1, demo.big());
        }
        // Two big ones as another player would see them.
        then(1, player -> frontCamera = true);
        cast("thunderstrike, seen from outside", Wands.SPARK_WAND.get(), true, 1, 24);
        cast("beam, seen from outside", Tomes.BOOK_OF_FULL_ATTENTION.get(), true, 1, 50);
        then(1, player -> {
            frontCamera = false;
            closeUp = false;
        });
        press(buttons, "fight/clear", 5);
        press(buttons, "player/clear_inv", 10);
    }

    /** One spell: stand, aim at a fresh crowd of six Spinners, hold the button for {@code hold} ticks, look for {@code watch}. */
    static void cast(String name, net.minecraft.world.item.Item item, boolean secondary, int hold, int watch) {
        cast(name, item, secondary, hold, watch, true);
    }

    /** @param hurts whether it should do damage to them */
    private static void cast(String name, net.minecraft.world.item.Item item, boolean secondary, int hold, int watch, boolean hurts) {
        List<net.minecraft.world.entity.LivingEntity> crowd = new java.util.ArrayList<>();
        float[] before = {0};
        then(14, player -> {
            ServerLevel level = player.serverLevel();
            level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, player.getBoundingBox().inflate(60), e -> e instanceof KcEnemy)
                    .forEach(Entity::discard);
            player.setGameMode(GameType.ADVENTURE);
            player.setHealth(player.getMaxHealth());
            player.teleportTo(level, 0.5, Playground.STAND_Y, -20.5, 0f, 0f);
            for (int i = 0; i < 6; i++) {
                var e = com.killclaude.enemy.EnemyEntities.SPINNER.get().create(level);
                e.moveTo(-2.5 + i % 3 * 2.5 + i / 3, Playground.STAND_Y, -14.5 + i / 3 * 2.5, 180, 0);
                e.setNoAi(true);
                level.addFreshEntity(e);
                crowd.add(e);
            }
            int slot = player.getInventory().findSlotMatchingItem(new ItemStack(item));
            if (slot < 0) player.getInventory().setItem(slot = 0, new ItemStack(item));
            player.getInventory().setItem(0, new ItemStack(item));
            player.getInventory().selected = 0;
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(0));
            look(player, new Vec3(0.5, Playground.STAND_Y + 0.9, -12));
        });
        then(hold, player -> {
            before[0] = (float) crowd.stream().mapToDouble(e -> e.getHealth()).sum();
            KillClaude.LOGGER.info("[selftest] cast {}", name);
            ActionServer.onInput(new ArsenalInputPayload(secondary, true), player);
        });
        then(watch, player -> ActionServer.onInput(new ArsenalInputPayload(secondary, false), player));
        then(1, player -> {
            float dealt = before[0] - (float) crowd.stream().mapToDouble(e -> Math.max(0, e.getHealth())).sum();
            if (hurts) check("spell " + name, dealt > 0, "dealt " + dealt + " to six");
        });
    }
}
