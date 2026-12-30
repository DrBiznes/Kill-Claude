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
            cast("firewall", com.killclaude.combat.spell.SpellModule.SCROLL_OF_FIREWALL.get(), false, 1, 50, false);
        }
        then(1, player -> frontCamera = false);
        cast("undo", com.killclaude.combat.spell.SpellModule.SCROLL_OF_UNDO.get(), false, 1, 16, false);
        cast("cherry picks", com.killclaude.combat.thrown.ThrownModule.CHERRY_PICKS.get(), false, 50, 4);
        cast("javelin", com.killclaude.combat.thrown.ThrownModule.THROW_EXCEPTION.get(), false, 24, 24);
        cast("zip bomb", com.killclaude.combat.thrown.ThrownModule.ZIP_BOMB.get(), false, 1, 60);
        cast("rocks", com.killclaude.combat.spell.SpellModule.HEAVY_LOAD.get(), false, 24, 24);
        cast("heavy load", com.killclaude.combat.spell.SpellModule.HEAVY_LOAD.get(), true, 1, 44);
        cast("night", com.killclaude.combat.spell.SpellModule.DARK_MODE.get(), false, 24, 24);
        cast("moon", com.killclaude.combat.spell.SpellModule.DARK_MODE.get(), true, 1, 84);
        cast("prompt", com.killclaude.combat.spell.SpellModule.PROMPT_WAND.get(), false, 20, 16);
        cast("completion", com.killclaude.combat.spell.SpellModule.PROMPT_WAND.get(), true, 1, 24);
        cast("stack", com.killclaude.combat.spell.SpellModule.STACK_OVERFLOW.get(), false, 40, 20);
        cast("overflow", com.killclaude.combat.spell.SpellModule.STACK_OVERFLOW.get(), true, 1, 30);
        cast("rings", com.killclaude.combat.spell.SpellModule.CALLBACK.get(), false, 30, 20);
        cast("promise", com.killclaude.combat.spell.SpellModule.CALLBACK.get(), true, 1, 34);
        cast("bubbles", com.killclaude.combat.spell.SpellModule.BUBBLE_SORT.get(), false, 30, 20);
        cast("big o", com.killclaude.combat.spell.SpellModule.BUBBLE_SORT.get(), true, 1, 40);
        cast("arrow", com.killclaude.combat.spell.SpellModule.EXTENDED_THINKING.get(), false, 32, 12);
        cast("conclusion", com.killclaude.combat.spell.SpellModule.EXTENDED_THINKING.get(), true, 1, 16);
        cast("wind", com.killclaude.combat.spell.SpellModule.SPIN_LOCK.get(), false, 24, 12);
        cast("cyclone", com.killclaude.combat.spell.SpellModule.SPIN_LOCK.get(), true, 1, 70);
        cast("weight", com.killclaude.combat.spell.SpellModule.FLOATING_POINT.get(), false, 20, 20);
        cast("rounding error", com.killclaude.combat.spell.SpellModule.FLOATING_POINT.get(), true, 1, 44);
        cast("fire stream", com.killclaude.combat.spell.SpellModule.OVERCLOCK.get(), false, 30, 10);
        cast("thermal runaway", com.killclaude.combat.spell.SpellModule.OVERCLOCK.get(), true, 1, 40);
        cast("crescent", com.killclaude.combat.spell.SpellModule.CUTTING_EDGE.get(), false, 24, 20);
        cast("bleeding edge", com.killclaude.combat.spell.SpellModule.CUTTING_EDGE.get(), true, 1, 30);
        cast("meteor shower", com.killclaude.combat.spell.SpellModule.SCROLL_OF_METEOR_SHOWER.get(), false, 1, 84);
        cast("spark", com.killclaude.combat.spell.SpellModule.SPARK_WAND.get(), false, 16, 20);
        cast("thunderstrike", com.killclaude.combat.spell.SpellModule.SPARK_WAND.get(), true, 1, 28);
        cast("ember", com.killclaude.combat.spell.SpellModule.EMBER_WAND.get(), false, 20, 20);
        cast("meteor", com.killclaude.combat.spell.SpellModule.EMBER_WAND.get(), true, 1, 44);
        cast("frost", com.killclaude.combat.spell.SpellModule.FROST_WAND.get(), false, 20, 16);
        cast("ice wave", com.killclaude.combat.spell.SpellModule.FROST_WAND.get(), true, 1, 48);
        cast("black hole", com.killclaude.combat.spell.SpellModule.BOOK_OF_GARBAGE_COLLECTION.get(), false, 1, 96);
        cast("beam", com.killclaude.combat.spell.SpellModule.BOOK_OF_FULL_ATTENTION.get(), false, 1, 90);
        // The same three big ones as another player would see them.
        then(1, player -> frontCamera = true);
        cast("thunderstrike, seen from outside", com.killclaude.combat.spell.SpellModule.SPARK_WAND.get(), true, 1, 24);
        cast("beam, seen from outside", com.killclaude.combat.spell.SpellModule.BOOK_OF_FULL_ATTENTION.get(), false, 1, 50);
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
