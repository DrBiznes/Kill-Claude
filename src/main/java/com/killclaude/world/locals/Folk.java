package com.killclaude.world.locals;

import java.util.Locale;

/** The peoples, one to a world. The name in small letters is the name of the model. */
public enum Folk {
    COTTAGER, NINEPIN, FLURRY, BOTTLING, DOG_EAR, DRIFTER;

    /**
     * The Drifters' hats, by which you know one from another: the model has a bone {@code hat_<name>} for each and shows one. The
     * first four are the townsfolk's. The rest are the gang's, who are made of lint and so wear paint 4.
     */
    public static final java.util.List<String> HATS = java.util.List.of("sheriff", "bonnet", "bowler", "ten_gallon", "boss", "battered", "flat_cap", "straw", "narrow", "fisher");

    /** What somebody of this people wears besides their paint, from who they are: a Drifter's hat is the end of their id. Otherwise 0. */
    public int dress(String who) {
        if (this != DRIFTER) return 0;
        for (int i = HATS.size() - 1; i >= 0; i--) if (who.endsWith("." + HATS.get(i)) || who.endsWith("_" + HATS.get(i))) return i;
        return 0;
    }

    /** How many paints each has: {@code textures/entity/<id>_<paint>.png}, from 1. */
    public static final int PAINTS = 3;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
