package com.killclaude;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.Level;

/**
 * Shared ids. Modules look each other's content up by id through the vanilla registries instead of
 * referencing each other's registry classes, so modules stay independently compilable.
 */
public final class KcIds {
    private KcIds() {}

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(KillClaude.MODID, path);
    }

    // Dimensions
    /**
     * Dev hook: -Dkillclaude.dev.arenaDimension=minecraft:the_nether hosts the arena in another
     * dimension. Only for the game-test server, which cannot load datapack dimensions.
     */
    public static final ResourceKey<Level> ARENA = ResourceKey.create(Registries.DIMENSION,
            System.getProperty("killclaude.dev.arenaDimension") != null
                    ? ResourceLocation.parse(System.getProperty("killclaude.dev.arenaDimension"))
                    : id("arena"));

    /** The dev playground: a flat test world with button consoles (docs/dev/PLAYGROUND.md). */
    public static final ResourceKey<Level> PLAYGROUND = ResourceKey.create(Registries.DIMENSION, id("playground"));

    // Damage type every pipeline hit uses. Anything else is cancelled inside combat zones.
    public static final ResourceKey<DamageType> COMBAT_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, id("combat"));

    // Items (owned by combat.weapon)
    public static final ResourceLocation BLADE = id("blade");
    public static final ResourceLocation REPEATER = id("repeater");

    // Entity types (owned by enemy, except BOLT which is owned by combat.weapon)
    public static final ResourceLocation TOKEN = id("token");
    public static final ResourceLocation CURSOR = id("cursor");
    public static final ResourceLocation SPINNER = id("spinner");
    public static final ResourceLocation ENEMY_PROJECTILE = id("enemy_projectile");
    public static final ResourceLocation BOLT = id("bolt");

    // Attack ids (DamageEvent.sourceId)
    public static final ResourceLocation ATK_BLADE_COMBO = id("blade_combo");
    public static final ResourceLocation ATK_BLADE_RISING = id("blade_rising");
    public static final ResourceLocation ATK_REPEATER_BOLT = id("repeater_bolt");
    public static final ResourceLocation ATK_REPEATER_CHARGED = id("repeater_charged");
    public static final ResourceLocation ATK_TOKEN_BITE = id("token_bite");
    public static final ResourceLocation ATK_CURSOR_BEAM = id("cursor_beam");
    public static final ResourceLocation ATK_SPINNER_SPIRAL = id("spinner_spiral");
}
