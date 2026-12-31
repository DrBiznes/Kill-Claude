package com.killclaude.combat.melee.kit;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Puts a {@link MeleeWeapon} in the game. Found by scanning, as playground stations are, so there is no list to edit. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface KitWeapon {}
