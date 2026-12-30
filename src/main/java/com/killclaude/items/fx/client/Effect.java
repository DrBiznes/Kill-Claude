package com.killclaude.items.fx.client;

import com.killclaude.combat.spell.client.FxCanvas;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A shape that lives a few ticks. */
abstract class Effect {
    int age;
    final int life;

    Effect(int life) {
        this.life = life;
    }

    void tick() {}

    abstract void draw(FxCanvas g, Vec3 eye, float partial);

    final float time(float partial) {
        return age + partial;
    }

    /** Gone at one block from the viewer's eyes, whole from three. */
    static float near(Vec3 eye, Vec3 at) {
        return (float) Mth.clamp((eye.distanceTo(at) - 1) / 2, 0, 1);
    }
}
