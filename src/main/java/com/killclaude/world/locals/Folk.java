package com.killclaude.world.locals;

import java.util.Locale;

/** The peoples, one to a world. The name in small letters is the name of the model. */
public enum Folk {
    COTTAGER, NINEPIN, FLURRY, BOTTLING, DOG_EAR;

    /** How many paints each has: {@code textures/entity/<id>_<paint>.png}, from 1. */
    public static final int PAINTS = 3;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
