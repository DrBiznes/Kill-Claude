package com.killclaude.combat.spell.client.tome;

import com.killclaude.combat.spell.client.FxCanvas;
import com.killclaude.combat.spell.client.FxCanvas.Cell;
import com.killclaude.combat.spell.client.FxCanvas.Layer;
import com.killclaude.combat.spell.client.FxSparks;
import com.killclaude.combat.spell.client.SpellEffect;
import com.killclaude.combat.spell.client.SpellFx;
import com.killclaude.net.SpellFxPayload;
import net.minecraft.world.phys.Vec3;

/** One pulse of Full Attention's thin ray, from the caster's hand to where it stops. The next is there before it is gone. */
final class RayEffect extends SpellEffect {
    RayEffect(SpellFxPayload p) {
        super(p, p.ticks());
    }

    @Override
    protected void tick() {
        FxSparks.add(Layer.ADD, Cell.STAR, p.b(), FxSparks.any().scale(0.15), 0.09, 7, c.core(), c.body());
    }

    @Override
    protected void draw(FxCanvas g, float partial) {
        Vec3 from = SpellFx.hand(p.caster(), partial);
        if (from == null) return;
        g.strip(Layer.ADD, Cell.BEAM, from, p.b(), 0.04, 0.16, c.body(), 0.8f, c.body(), 0.8f);
        g.strip(Layer.ALPHA, Cell.WHITE, from, p.b(), 0.012, 0.045, c.core(), 1, c.core(), 1);
        g.sprite(Layer.ADD, Cell.GLOW, p.b(), 0.45, 0, c.body(), 0.8f);
    }
}
