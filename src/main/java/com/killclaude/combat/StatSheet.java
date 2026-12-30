package com.killclaude.combat;

import net.minecraft.resources.ResourceLocation;

/**
 * One per living entity in combat. value = (base + sum of ADD) * product of MULTIPLY factors.
 * Modifiers are keyed by (source, stat); setting again replaces. Implemented by the combat core.
 */
public interface StatSheet {
    enum Op { ADD, MULTIPLY }

    double get(Stat stat);

    /** Overrides the base for this entity (enemies use this; players keep {@link Stat#base}). */
    void setBase(Stat stat, double value);

    void setModifier(ResourceLocation source, Stat stat, Op op, double value);

    void removeModifiers(ResourceLocation source);

    /** One of its own with the same base and modifiers, to try a change on. Changing it changes nobody. */
    StatSheet copy();
}
