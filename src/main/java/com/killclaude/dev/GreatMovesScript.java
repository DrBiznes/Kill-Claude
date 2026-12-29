package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.backCamera;
import static com.killclaude.dev.PlaygroundSelfTest.closeUp;
import static com.killclaude.dev.PlaygroundSelfTest.look;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.combat.arsenal.ActionServer;
import com.killclaude.combat.arsenal.ArsenalInputPayload;
import com.killclaude.combat.melee.MeleeModule;
import com.killclaude.combat.melee.MeleeTuning;
import com.killclaude.combat.reply.ReplyModule;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.world.Playground;
import java.util.Map;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** The great moves of the four Legendary melee weapons (docs/m1b/arsenal.md §4e), each once among enemies and seen from behind, for {@link PlaygroundSelfTest}. */
final class GreatMovesScript {
    private GreatMovesScript() {}

    private static final Vec3 STAND = new Vec3(0.5, Playground.STAND_Y, -14.5);

    static void greatMoves(Map<String, PlacedButton> buttons) {
        // A number is the ticks a step stands before the next one.
        // Singularity: light ones all round, far off.
        then(40, player -> {
            stage(player, MeleeModule.SINGULARITY.get());
            for (int i = 0; i < 10; i++) enemy(player, EnemyEntities.TOKEN.get(), Math.cos(i * 0.628) * 10, Math.sin(i * 0.628) * 10, false);
        });
        then(2, player -> input(player, true, true));
        then(70, player -> input(player, true, false));
        // Hard Fork: a group far ahead.
        then(40, player -> {
            stage(player, MeleeModule.HARD_FORK.get());
            for (int i = 0; i < 9; i++) enemy(player, EnemyEntities.TOKEN.get(), -2 + i % 3 * 2, 12 + i / 3 * 2.5, true);
            look(player, STAND.add(0, 0, 13));
        });
        then(2, player -> input(player, true, true));
        then(90, player -> input(player, true, false));
        // Zero Latency: surrounded, let go at the glint, then cuts with a live blade at a row ahead.
        then(40, player -> {
            stage(player, MeleeModule.ZERO_LATENCY.get());
            for (int i = 0; i < 8; i++) enemy(player, EnemyEntities.TOKEN.get(), Math.cos(i * 0.785) * 6, Math.sin(i * 0.785) * 6, true);
            for (int i = 0; i < 3; i++) enemy(player, EnemyEntities.TOKEN.get(), 0, 9 + i * 2.5, true);
        });
        then(MeleeTuning.DRAW_READY + 3, player -> input(player, true, true));
        then(25, player -> input(player, true, false));
        then(40, player -> input(player, false, true));
        then(20, player -> input(player, false, false));
        // Reply All: Spinners that shoot, the glaive kept turning, and let go.
        then(50, player -> {
            stage(player, ReplyModule.REPLY_ALL.get());
            for (int i = 0; i < 6; i++) enemy(player, EnemyEntities.SPINNER.get(), -6 + i * 2.4, 8, false);
        });
        then(58, player -> input(player, true, true));
        then(50, player -> input(player, true, false));
        then(5, player -> {
            clear(player);
            player.getInventory().clearContent();
            closeUp = backCamera = false;
        });
    }

    /** The six of 2026-12-29, each one's RMB once among enemies. */
    static void moreMelee(Map<String, PlacedButton> buttons) {
        Item[] six = {MeleeModule.BACKSLASH.get(), MeleeModule.BRUTE_FORCE.get(), MeleeModule.CRON_JOB.get(), MeleeModule.PING.get(), MeleeModule.FORCE_QUIT.get(), MeleeModule.DAISY_CHAIN.get()};
        for (Item weapon : six) {
            then(30, player -> {
                stage(player, weapon);
                for (int i = 0; i < 3; i++) enemy(player, EnemyEntities.TOKEN.get(), -1.5 + i * 1.5, 2.8, true);
                for (int i = 0; i < 4; i++) enemy(player, EnemyEntities.TOKEN.get(), -3 + i * 3, 9 + i % 2 * 2, true);
            });
            then(weapon == MeleeModule.BRUTE_FORCE.get() ? MeleeTuning.BRUTE_FULL + 4 : 2, player -> input(player, true, true));
            then(weapon == MeleeModule.CRON_JOB.get() ? 70 : 30, player -> input(player, true, false));
            // And the chain, for the swing and the model.
            then(40, player -> input(player, false, true));
            then(10, player -> input(player, false, false));
        }
        then(5, player -> {
            clear(player);
            player.getInventory().clearContent();
            closeUp = backCamera = false;
        });
    }

    private static void stage(ServerPlayer player, Item weapon) {
        clear(player);
        player.setGameMode(GameType.ADVENTURE);
        player.setHealth(player.getMaxHealth());
        player.teleportTo(player.serverLevel(), STAND.x, STAND.y, STAND.z, 0f, 0f);
        player.getInventory().clearContent();
        player.getInventory().setItem(0, new ItemStack(weapon));
        player.getInventory().selected = 0;
        player.connection.send(new ClientboundSetCarriedItemPacket(0));
        player.getCooldowns().removeCooldown(weapon);
        look(player, STAND.add(0, 1.2, 8));
        closeUp = backCamera = true;
    }

    private static void clear(ServerPlayer player) {
        player.serverLevel().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(60), e -> e instanceof KcEnemy).forEach(Entity::discard);
    }

    /** @param x to the left of the player, {@code z} ahead */
    private static void enemy(ServerPlayer player, EntityType<? extends Mob> type, double x, double z, boolean still) {
        ServerLevel level = player.serverLevel();
        Mob e = type.create(level);
        e.moveTo(STAND.x + x, STAND.y, STAND.z + z, 180, 0);
        e.setNoAi(still);
        e.getAttribute(Attributes.MAX_HEALTH).setBaseValue(2000);
        e.setHealth(2000);
        level.addFreshEntity(e);
    }

    private static void input(ServerPlayer player, boolean secondary, boolean down) {
        ActionServer.onInput(new ArsenalInputPayload(secondary, down), player);
    }
}
