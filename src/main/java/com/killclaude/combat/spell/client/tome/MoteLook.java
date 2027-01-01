package com.killclaude.combat.spell.client.tome;

import com.killclaude.combat.spell.SpellBoltEntity;
import com.killclaude.combat.spell.client.BoltLook;
import com.killclaude.combat.spell.client.FxCanvas;
import com.killclaude.combat.spell.client.FxCanvas.Cell;
import com.killclaude.combat.spell.client.FxCanvas.Layer;
import com.killclaude.combat.spell.client.FxCanvas.Palette;
import com.killclaude.combat.spell.client.FxSparks;
import com.killclaude.net.SpellFxPayload.School;
import net.minecraft.world.phys.Vec3;

/** A mote of Garbage Collection: a small dark bead with a bright rim and a short tail. */
final class MoteLook implements BoltLook {
    @Override
    public School school() {
        return School.VOID;
    }

    @Override
    public void trail(SpellBoltEntity bolt, Vec3 at, Vec3 back, Palette c) {
        FxSparks.add(Layer.ADD, Cell.GLOW, at, FxSparks.any().scale(0.015), 0.08, 8, c.core(), c.body());
    }

    @Override
    public void draw(FxCanvas g, SpellBoltEntity bolt, Vec3 at, Vec3 dir, double k, float partial, Palette c) {
        double r = 0.13 * Math.max(k, 0.35);
        g.strip(Layer.ADD, Cell.BEAM, at, at.subtract(bolt.getDeltaMovement().scale(1.6 * k)), r * 0.9, r * 0.15, c.body(), 0.7f, c.body(), 0);
        g.sprite(Layer.ALPHA, Cell.GLOW, at, r * 2.6, 0, c.edge(), 0.7f);
        g.ball(at, r, 0x14020C);
        g.sprite(Layer.ADD, Cell.WAVE, at, r * 1.45, 0, c.core(), 0.9f);
    }
}
