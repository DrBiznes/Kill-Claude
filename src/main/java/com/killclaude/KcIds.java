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

    /** Where every run is played: each level stands in its own place in here (docs/ROOM_KIT.md §14). */
    public static final ResourceKey<Level> RUN = ResourceKey.create(Registries.DIMENSION, id("run"));

    /** Claude's house, as it should be (docs/HUB.md). */
    public static final ResourceKey<Level> HUB = ResourceKey.create(Registries.DIMENSION, id("hub"));

    /** The same place before he is saved: something has been "renovating". */
    public static final ResourceKey<Level> HUB_BEFORE = ResourceKey.create(Registries.DIMENSION, id("hub_before"));

    /** The new hub: Claude's survival world, an island in an endless sea (docs/HUB.md §8). Takes the place of {@link #HUB} when it is ready. */
    public static final ResourceKey<Level> HOMESTEAD = ResourceKey.create(Registries.DIMENSION, id("homestead"));

    /** The same before he is saved. */
    public static final ResourceKey<Level> HOMESTEAD_BEFORE = ResourceKey.create(Registries.DIMENSION, id("homestead_before"));

    /** The dev playground: a flat test world with button consoles (docs/dev/PLAYGROUND.md). */
    public static final ResourceKey<Level> PLAYGROUND = ResourceKey.create(Registries.DIMENSION, id("playground"));

    // Damage type every pipeline hit uses. Anything else is cancelled inside combat zones.
    public static final ResourceKey<DamageType> COMBAT_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, id("combat"));

    // Items (owned by combat.weapon)
    public static final ResourceLocation BLADE = id("blade");

    // Entity types (owned by enemy)
    public static final ResourceLocation TOKEN = id("token");
    public static final ResourceLocation CURSOR = id("cursor");
    public static final ResourceLocation SPINNER = id("spinner");
    public static final ResourceLocation STARGAZER = id("stargazer");
    public static final ResourceLocation HALL_MONITOR = id("hall_monitor");
    public static final ResourceLocation STATIONMASTER = id("stationmaster");
    public static final ResourceLocation DOCKHAND = id("dockhand");
    public static final ResourceLocation HIGH_STRIKER = id("high_striker");
    public static final ResourceLocation GARDENER = id("gardener");
    public static final ResourceLocation TUTORIAL = id("tutorial");
    public static final ResourceLocation KEEPER = id("keeper");
    public static final ResourceLocation ENEMY_PROJECTILE = id("enemy_projectile");

    // Attack ids (DamageEvent.sourceId)
    public static final ResourceLocation ATK_BLADE_COMBO = id("blade_combo");
    public static final ResourceLocation ATK_BLADE_RISING = id("blade_rising");
    public static final ResourceLocation ATK_SLAM = id("slam");
    public static final ResourceLocation ATK_LEAP = id("leap");
    public static final ResourceLocation ATK_TOKEN_BITE = id("token_bite");
    public static final ResourceLocation ATK_CURSOR_BEAM = id("cursor_beam");
    public static final ResourceLocation ATK_SPINNER_SPIRAL = id("spinner_spiral");
    public static final ResourceLocation ATK_STARGAZER_STARE = id("stargazer_stare");
    public static final ResourceLocation ATK_STARGAZER_DROP = id("stargazer_drop");
    public static final ResourceLocation ATK_HALL_MONITOR_CHARGE = id("hall_monitor_charge");
    public static final ResourceLocation ATK_HALL_MONITOR_SWEEP = id("hall_monitor_sweep");
    public static final ResourceLocation ATK_HALL_MONITOR_WHISTLE = id("hall_monitor_whistle");
    public static final ResourceLocation ATK_STATIONMASTER_STEAM = id("stationmaster_steam");
    public static final ResourceLocation ATK_STATIONMASTER_LUGGAGE = id("stationmaster_luggage");
    public static final ResourceLocation ATK_DOCKHAND_DROP = id("dockhand_drop");
    public static final ResourceLocation ATK_DOCKHAND_SWING = id("dockhand_swing");
    public static final ResourceLocation ATK_HIGH_STRIKER_HAMMER = id("high_striker_hammer");
    public static final ResourceLocation ATK_HIGH_STRIKER_PUCK = id("high_striker_puck");
    public static final ResourceLocation ATK_GARDENER_LASH = id("gardener_lash");
    public static final ResourceLocation ATK_GARDENER_SEED = id("gardener_seed");
    public static final ResourceLocation ATK_GARDENER_ROOT = id("gardener_root");
    public static final ResourceLocation ATK_TUTORIAL_STAMP = id("tutorial_stamp");
    public static final ResourceLocation ATK_TUTORIAL_POINTER = id("tutorial_pointer");
    public static final ResourceLocation ATK_TUTORIAL_QUESTION = id("tutorial_question");
    public static final ResourceLocation ATK_TUTORIAL_CHARGE = id("tutorial_charge");
    public static final ResourceLocation ATK_TUTORIAL_ORDER = id("tutorial_order");
    public static final ResourceLocation ATK_TUTORIAL_KEY = id("tutorial_key");
    public static final ResourceLocation ATK_TUTORIAL_MARK = id("tutorial_mark");
}
