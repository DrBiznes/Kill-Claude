package com.killclaude.combat.spell.client;

import com.killclaude.combat.spell.SpellBoltEntity;
import com.killclaude.combat.spell.client.FxCanvas.Palette;
import com.killclaude.net.SpellFxPayload.School;
import net.minecraft.world.phys.Vec3;

/** How one kind of bolt is drawn, for the bolts {@link BoltFx} doesn't know. Registered in {@link SpellLooks}. */
public interface BoltLook {
    School school();

    /** Whether it slides out of the caster's hand, which all that start at them should. */
    default boolean fromHand() {
        return true;
    }

    /** Every tick: what it leaves behind it. {@code back} is a little against its flight. */
    default void trail(SpellBoltEntity bolt, Vec3 at, Vec3 back, Palette c) {}

    /**
     * Every frame.
     *
     * @param k how big to draw it: small while it leaves your own hand, 1 a few blocks out
     */
    void draw(FxCanvas g, SpellBoltEntity bolt, Vec3 at, Vec3 dir, double k, float partial, Palette c);
}
