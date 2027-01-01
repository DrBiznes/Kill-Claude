package com.killclaude.combat.spell.client;

import com.killclaude.combat.spell.client.FxCanvas.Palette;
import com.killclaude.net.SpellFxPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;

/** One short-lived thing drawn for one {@link SpellFxPayload}. A spell's own are registered in {@link SpellLooks}. */
public abstract class SpellEffect {
    protected final SpellFxPayload p;
    protected final Palette c;
    protected final long seed = FxSparks.RANDOM.nextInt(1 << 20);
    protected int life;
    protected int age;

    protected SpellEffect(SpellFxPayload p, int life) {
        this(p, life, Palette.of(p.school()));
    }

    protected SpellEffect(SpellFxPayload p, int life, Palette c) {
        this.p = p;
        this.c = c;
        this.life = life;
    }

    protected float t(float partial) {
        return Mth.clamp((age + partial) / (life + 1), 0, 1);
    }

    /** One tick older; false when it is over. */
    final boolean step() {
        if (age++ >= life) return false;
        tick();
        return true;
    }

    protected void tick() {}

    protected abstract void draw(FxCanvas g, float partial);

    /** What isn't light but blocks of the world. The pose stands at the camera and counts in world coordinates. */
    protected void blocks(PoseStack pose, MultiBufferSource buffers, float partial) {}
}
