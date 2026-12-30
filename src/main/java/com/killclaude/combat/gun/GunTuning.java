package com.killclaude.combat.gun;

import com.killclaude.KcIds;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;

/** Numbers and ids for the Iron's Arms integration. Mirrored in docs/m1b/guns.md; change both together. */
public final class GunTuning {
    private GunTuning() {}

    private static ResourceLocation artifice(String path) {
        return ResourceLocation.fromNamespaceAndPath("irons_artifice", path);
    }

    // --- Iron's Arms registry ids we reference (we ship none of its files) ---------------------------

    public static final ResourceLocation BLACKPOWDER_REVOLVER = artifice("blackpowder_revolver");
    public static final ResourceLocation SIX_SHOOTER = artifice("six_shooter");
    public static final ResourceLocation FLINTLOCK = artifice("flintlock");
    public static final ResourceLocation BLUNDERBUSS = artifice("blunderbuss");
    public static final ResourceLocation MUSKET = artifice("musket");
    public static final ResourceLocation ARQUEBUS = artifice("arquebus");
    public static final ResourceLocation CLOCKWORK_RIFLE = artifice("clockwork_rifle");
    /** COMBAT §2.2 order: commons first. */
    public static final List<ResourceLocation> ARTIFICE_GUNS = List.of(
            BLACKPOWDER_REVOLVER, FLINTLOCK, SIX_SHOOTER, BLUNDERBUSS, MUSKET, ARQUEBUS, CLOCKWORK_RIFLE);

    /** Our own guns ({@link OwnGuns}). */
    public static final ResourceLocation TOKEN_STREAM = KcIds.id("token_stream");
    public static final ResourceLocation DUCK_LAUNCHER = KcIds.id("duck_launcher");
    public static final ResourceLocation POPUP_BLOCKER = KcIds.id("popup_blocker");
    public static final ResourceLocation NOT_FOUND = KcIds.id("not_found");
    public static final ResourceLocation KERNEL_PANIC = KcIds.id("kernel_panic");
    public static final ResourceLocation BEAM_SEARCH = KcIds.id("beam_search");
    public static final ResourceLocation SHIP_IT = KcIds.id("ship_it");
    public static final ResourceLocation UPLINK = KcIds.id("uplink");

    public static final ResourceLocation BULLET = artifice("bullet");

    // --- Damage conversion ---------------------------------------------------------------------------

    /**
     * Damage types that, when a player causes them in a combat zone, are re-issued through our
     * pipeline instead of being cancelled: Iron's Arms bullets and soul damage, and the vanilla types
     * its modifiers use (blackpowder explosions, voltaic chains). Data: {@code data/killclaude/tags/damage_type}.
     */
    public static final TagKey<DamageType> CONVERTED_DAMAGE = TagKey.create(Registries.DAMAGE_TYPE, KcIds.id("converted_in_combat"));

    /** Guns that fire at least this often (fire delay in ticks or less) use 1 tick of hit-stop. */
    public static final int FAST_FIRE_DELAY_TICKS = 5;
    public static final int FAST_HIT_STOP_TICKS = 1;
    /** Faster than this (fire delay in ticks) gives no hit-stop: at 10 hits a second even 1 tick would lock an enemy in place. */
    public static final int NO_HIT_STOP_DELAY_TICKS = 2;
    public static final int SLOW_HIT_STOP_TICKS = 2;
    /** Modifier side effects (explosions, chains): no crit, half proc strength, no hit-stop. */
    public static final double SECONDARY_PROC_COEFFICIENT = 0.5;
    /** A gun that lands this many hits a second or fewer, reloads counted, sets items off in full. */
    public static final double PROC_FULL_HITS_PER_SECOND = 2;
    /** How steeply a faster gun loses: 1 would give every gun the same number of procs a second, 0 would take nothing. */
    public static final double PROC_CURVE = 0.75;
    public static final double PROC_LEAST = 0.25;
    /** A build that should not follow the rule, by build id. Empty: the rule has held for every gun so far. */
    private static final java.util.Map<String, Double> PROC_COEFFICIENTS = java.util.Map.of();

    /**
     * How readily one hit of a gun sets items off (docs/COMBAT_AND_ITEMS.md §3e). Every chance of an item is multiplied by it.
     * From how many hits a second the gun lands over a whole magazine and its reload, because most of what items set off is
     * worth the same whether a small hit or a big one started it. A slow gun keeps 1.
     *
     * @param pellets per pull of the trigger
     */
    public static double procCoefficient(net.minecraft.world.item.ItemStack gun, int fireDelayTicks, double pellets, int magazine, int reloadTicks) {
        String id = gun == null || gun.isEmpty() ? null : GunBuilds.buildId(gun);
        Double named = id == null ? null : PROC_COEFFICIENTS.get(id);
        if (named != null) return named;
        int shots = Math.max(1, magazine);
        double ticks = shots * (double) Math.max(1, fireDelayTicks) + Math.max(0, reloadTicks);
        double hits = shots * Math.max(1, pellets) * 20 / ticks;
        return hits <= PROC_FULL_HITS_PER_SECOND ? 1 : Math.max(PROC_LEAST, Math.pow(PROC_FULL_HITS_PER_SECOND / hits, PROC_CURVE));
    }

    // --- Aim ------------------------------------------------------------------------------------------

    /**
     * Max angle between the client-sent fire direction and the server's view of the player's look.
     * The server look is about a tick old, so this has to allow a fast flick; it only stops shots
     * aimed somewhere the player isn't looking.
     */
    public static final double AIM_TOLERANCE_DEGREES = 20.0;

    /** Bullets handed out with the arena gun loadouts. */
    public static final int ARENA_BULLETS = 128;
    /** Bullets in the Revolver set, on top of the loaded six: one stack (james, 2026-12-30; it was two). */
    public static final int STARTING_BULLETS = 64;
}
