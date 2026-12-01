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

    public static final ResourceLocation BULLET = artifice("bullet");

    /**
     * Claude's first-guess "common" modifier pool (Iron's Arms has no rarity): plain stat changes that
     * work in a combat zone. Tune at playtest.
     */
    public static final List<ResourceLocation> COMMON_MODIFIERS = List.of(
            artifice("gun_oil_modifier"),            // reload +25%
            artifice("hair_trigger_modifier"),       // fire rate +50%
            artifice("steel_core_modifier"),         // +2 piercing
            artifice("lead_core_modifier"),          // +25% damage, slower fire and reload
            artifice("overcharged_powder_modifier"), // +15% damage, faster bullets, more recoil
            artifice("wind_chamber_modifier"));      // halves the in-air accuracy penalty

    // --- Damage conversion ---------------------------------------------------------------------------

    /**
     * Damage types that, when a player causes them in a combat zone, are re-issued through our
     * pipeline instead of being cancelled: Iron's Arms bullets and soul damage, and the vanilla types
     * its modifiers use (blackpowder explosions, voltaic chains). Data: {@code data/killclaude/tags/damage_type}.
     */
    public static final TagKey<DamageType> CONVERTED_DAMAGE = TagKey.create(Registries.DAMAGE_TYPE, KcIds.id("converted_in_combat"));

    /** Guns that fire at least this often (fire delay in ticks or less) use 1 tick of hit-stop, like the Repeater bolt. */
    public static final int FAST_FIRE_DELAY_TICKS = 5;
    public static final int FAST_HIT_STOP_TICKS = 1;
    public static final int SLOW_HIT_STOP_TICKS = 2;
    /** Modifier side effects (explosions, chains): no crit, half proc strength, no hit-stop. */
    public static final double SECONDARY_PROC_COEFFICIENT = 0.5;

    // --- Aim ------------------------------------------------------------------------------------------

    /**
     * Max angle between the client-sent fire direction and the server's view of the player's look.
     * The server look is about a tick old, so this has to allow a fast flick; it only stops shots
     * aimed somewhere the player isn't looking.
     */
    public static final double AIM_TOLERANCE_DEGREES = 20.0;

    // --- Modifier screen ------------------------------------------------------------------------------

    /** G (Iron's Arms modifier screen) is refused while a live enemy is this close. Stand-in for "room clear" until M2 rooms. */
    public static final double ROOM_RADIUS = 48.0;

    /** Bullets handed out with the arena gun loadouts. */
    public static final int ARENA_BULLETS = 128;
}
