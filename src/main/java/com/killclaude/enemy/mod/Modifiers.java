package com.killclaude.enemy.mod;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.Stat;
import com.killclaude.combat.StatSheet;
import com.killclaude.enemy.KcEnemyEntity;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/** Every {@link Modifier}, and how one gets onto an enemy (docs/ENEMIES.md §5). */
public final class Modifiers {
    private Modifiers() {}

    /** An enemy stronger than its kind. The Pacer drops something for it. */
    public static final String STRONG = "kc_elite";
    private static final ResourceLocation DAMAGE = KcIds.id("elite");
    public static final double HEALTH = 2.5, LEAST_HEALTH = 60;
    private static final double HITS = 1.5;
    private static final double ELITE_SIZE = 1.6, MODIFIED_SIZE = 1.25;

    private static final Map<String, Modifier> ALL = new LinkedHashMap<>();

    public static void init() {
        LayerTwoModifiers.addAll();
        Combat.api().registerTrigger(TriggerType.ON_DAMAGE_TAKEN, ctx -> {
            if (ctx.other() instanceof KcEnemyEntity enemy && enemy.modifier() != null && ctx.owner() instanceof Player player && ctx.damage() != null && !ctx.damage().cancelled
                    && ctx.damage().kind != DamageEvent.Kind.STATUS) {
                enemy.modifier().onHitPlayer(enemy, player, ctx.damage());
            }
        });
    }

    static <T extends Modifier> T add(T modifier) {
        ALL.put(modifier.id(), modifier);
        return modifier;
    }

    public static Collection<Modifier> all() {
        return Collections.unmodifiableCollection(ALL.values());
    }

    public static @Nullable Modifier get(String id) {
        return ALL.get(id);
    }

    public static List<Modifier> on(int layer) {
        return ALL.values().stream().filter(m -> m.fromLayer() <= layer).toList();
    }

    /** What a modifier costs on top of the enemy: about as many Tokens stay away. */
    public static final int COST = 3;

    /** Puts a modifier on an enemy that isn't in the world yet. */
    public static void put(KcEnemyEntity enemy, Modifier modifier) {
        strengthen(enemy, MODIFIED_SIZE, "killclaude.modifier." + modifier.id());
        enemy.setModifier(modifier);
        modifier.onSpawn(enemy);
    }

    /** Bigger, tougher, hits harder, and says so. The plain kind, without a modifier. */
    public static void makeElite(LivingEntity entity) {
        strengthen(entity, ELITE_SIZE, "killclaude.elite");
        var resist = entity.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (resist != null) resist.setBaseValue(Math.max(0.6, resist.getBaseValue()));
        entity.setGlowingTag(true);
    }

    private static void strengthen(LivingEntity entity, double size, String name) {
        var scale = entity.getAttribute(Attributes.SCALE);
        if (scale != null) scale.setBaseValue(size);
        var health = entity.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) health.setBaseValue(Math.max(LEAST_HEALTH, health.getBaseValue() * HEALTH));
        entity.setHealth(entity.getMaxHealth());
        Combat.api().stats(entity).setModifier(DAMAGE, Stat.DAMAGE, StatSheet.Op.MULTIPLY, HITS);
        entity.setCustomName(Component.translatable(name, entity.getType().getDescription()));
        entity.setCustomNameVisible(true);
        entity.addTag(STRONG);
    }
}
