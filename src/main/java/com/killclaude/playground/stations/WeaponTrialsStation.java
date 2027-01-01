package com.killclaude.playground.stations;

import com.killclaude.combat.melee.MeleeModule;
import com.killclaude.combat.melee.Stasis;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.lab.EnemyLab;
import com.killclaude.playground.lab.Hands;
import com.killclaude.world.ArenaSpawner;
import com.killclaude.world.Playground;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** A great weapon in your hand and somebody to try it on, with one press: a crowd that shoots too, or one that is treated as a boss. */
@PlaygroundStation
public final class WeaponTrialsStation extends BasicStation {
    private static final float BOSS_HEALTH = 3000;

    public WeaponTrialsStation() {
        super("weapon_trials", "WEAPON TRIALS", District.WEAPONS, 41, Blocks.CYAN_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                crowd("zero_latency", "Zero Latency", MeleeModule.ZERO_LATENCY),
                boss("zero_latency", "Zero Latency", MeleeModule.ZERO_LATENCY),
                // Whatever one has in hand: any weapon from the BLADES pages can be tried this way.
                StationButton.action("held_crowd", "What I hold: a crowd", "15, some shoot", player -> trial(player, held(player), CROWD, enemy -> {})),
                StationButton.action("held_boss", "What I hold: a boss", "one big, 3000 health", player -> trial(player, held(player), BOSS, WeaponTrialsStation::boss)),
                StationButton.action("clear", "Clear", "all enemies", EnemyLab::clear));
    }

    private static final List<ArenaSpawner.Group> CROWD = List.of(new ArenaSpawner.Group(EnemyEntities.TOKEN.id(), 8),
            new ArenaSpawner.Group(EnemyEntities.CURSOR.id(), 3), new ArenaSpawner.Group(EnemyEntities.SPINNER.id(), 4));
    private static final List<ArenaSpawner.Group> BOSS = List.of(new ArenaSpawner.Group(EnemyEntities.LEGACY.id(), 1));

    private static Supplier<Item> held(ServerPlayer player) {
        Item item = player.getMainHandItem().isEmpty() ? MeleeModule.ZERO_LATENCY.get() : player.getMainHandItem().getItem();
        return () -> item;
    }

    private static void boss(Entity enemy) {
        enemy.addTag(Stasis.AS_BOSS);
        if (!(enemy instanceof LivingEntity living)) return;
        living.getAttribute(Attributes.MAX_HEALTH).setBaseValue(BOSS_HEALTH);
        living.setHealth(BOSS_HEALTH);
    }

    private static StationButton crowd(String id, String name, Supplier<? extends Item> weapon) {
        return StationButton.action(id + "_crowd", name + ": a crowd", "15, some shoot", player -> trial(player, weapon, CROWD, enemy -> {}))
                .with(() -> new ItemStack(weapon.get()));
    }

    private static StationButton boss(String id, String name, Supplier<? extends Item> weapon) {
        return StationButton.action(id + "_boss", name + ": a boss", "one big, 3000 health", player -> trial(player, weapon, BOSS, WeaponTrialsStation::boss))
                .with(() -> new ItemStack(weapon.get()));
    }

    private static void trial(ServerPlayer player, Supplier<? extends Item> weapon, List<ArenaSpawner.Group> enemies, Consumer<Entity> each) {
        EnemyLab.clear(player);
        Playground.fight(player);
        player.teleportTo(player.serverLevel(), 0.5, Playground.STAND_Y, 0.5, 0, 0);
        player.setHealth(player.getMaxHealth());
        Hands.give(player, new ItemStack(weapon.get()));
        player.getCooldowns().removeCooldown(weapon.get());
        ArenaSpawner.spawn(player.serverLevel(), enemies, each);
    }
}
