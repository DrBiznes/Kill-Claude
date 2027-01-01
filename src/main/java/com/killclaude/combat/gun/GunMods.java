package com.killclaude.combat.gun;

import com.killclaude.KcIds;
import net.minecraft.resources.ResourceLocation;

/** The modifiers a gun can be built with, by name: Iron's Arms' (some ids differ from what the game shows) and the ones of ours that several guns share. */
public final class GunMods {
    private GunMods() {}

    public static final ResourceLocation GUN_OIL = irons("gun_oil");
    public static final ResourceLocation HAIR_TRIGGER = irons("hair_trigger");
    public static final ResourceLocation STEEL_CORE = irons("steel_core");
    public static final ResourceLocation LEAD_CORE = irons("lead_core");
    public static final ResourceLocation OVERCHARGED = irons("overcharged_powder");
    public static final ResourceLocation WIND_CHAMBER = irons("wind_chamber");
    public static final ResourceLocation VOLTAIC = irons("voltaic_core");
    public static final ResourceLocation BLACKPOWDER = irons("blackpowder_charge");
    public static final ResourceLocation FROZEN_JACKET = irons("frozen_jacket");
    public static final ResourceLocation INCENDIARY = irons("incendiary_tip");
    public static final ResourceLocation CHAIN_SHOT = irons("chain_shot");
    public static final ResourceLocation HOOK_SHOT = irons("hook_shot");
    public static final ResourceLocation SCATTERSHOT = irons("scattershot");
    public static final ResourceLocation SEEKING = irons("seeking_powder");
    public static final ResourceLocation ANTIGRAVITY = irons("antigravity_powder");
    public static final ResourceLocation TRICK_BULLET = irons("trick_bullet");
    public static final ResourceLocation REPEATER = irons("mechanical_repeater");
    public static final ResourceLocation ACCELERATOR = irons("mechanical_accelerator");
    public static final ResourceLocation ENCHANTED = irons("enchanted_bullet");
    public static final ResourceLocation GAS_VENT = irons("gas_vent");
    public static final ResourceLocation BUFFER_SPRING = irons("buffer_spring");
    public static final ResourceLocation SINGULARITY = irons("singularity_charge");
    public static final ResourceLocation SOULFIRE = irons("soulfire_coin");
    public static final ResourceLocation SCOPE = irons("scope_attachment");

    /** Ours ({@link OwnModifiers}, {@link Signatures}). The trick of a gun of our own is in its folder. */
    public static final ResourceLocation HIGH_TEMPERATURE = own("high_temperature");
    public static final ResourceLocation FIRST_TOKEN = own("first_token");
    public static final ResourceLocation STOP_SEQUENCE = own("stop_sequence");
    public static final ResourceLocation FAR_LOOKUP = own("far_lookup");
    public static final ResourceLocation CACHE_HIT = own("cache_hit");
    public static final ResourceLocation WILDFIRE = own("wildfire");

    public static ResourceLocation own(String name) {
        return KcIds.id(name + "_modifier");
    }

    private static ResourceLocation irons(String name) {
        return ResourceLocation.fromNamespaceAndPath("irons_artifice", name + "_modifier");
    }
}
