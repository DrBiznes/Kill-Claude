package com.killclaude.combat.spell.client;

import com.killclaude.combat.spell.SpellBoltEntity;
import com.killclaude.combat.spell.client.FxCanvas.Cell;
import com.killclaude.combat.spell.client.FxCanvas.Layer;
import com.killclaude.combat.spell.client.FxCanvas.Palette;
import com.killclaude.net.SpellFxPayload.School;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Draws flying bolts: a crackling spark, a fireball, an ice shard, and an orb for the kinds out of the pool. */
final class BoltFx {
    private BoltFx() {}

    /** Ticks over which a bolt slides from the caster's hand onto its true path. */
    private static final float FROM_HAND = 4;

    private static Palette palette(SpellBoltEntity bolt) {
        return Palette.of(switch (bolt.kind()) {
            case SPARK -> School.SHOCK;
            case EMBER -> School.FIRE;
            case FROST -> School.FROST;
            case ECHO, FORK -> School.VOID;
        });
    }

    /** Bolts really start at the eye. Drawn there, a player's own would fill their view. */
    private static Vec3 at(SpellBoltEntity bolt, float partial) {
        Vec3 at = new Vec3(Mth.lerp(partial, bolt.xo, bolt.getX()), Mth.lerp(partial, bolt.yo, bolt.getY()), Mth.lerp(partial, bolt.zo, bolt.getZ()));
        float age = bolt.tickCount + partial;
        if (age >= FROM_HAND) return at;
        Vec3 hand = SpellFx.hand(bolt.casterId(), partial);
        return hand == null ? at : hand.lerp(at, age / FROM_HAND);
    }

    /** One that no hand threw (the Ensemble) flies past the player's head. That close it would be all they see. */
    private static boolean inTheFace(SpellBoltEntity bolt, Vec3 at) {
        return bolt.casterId() < 0 && at.distanceTo(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()) < 2.5;
    }

    static void tick(SpellBoltEntity bolt) {
        if (inTheFace(bolt, at(bolt, 1))) return;
        Palette c = palette(bolt);
        Vec3 at = at(bolt, 1);
        Vec3 back = bolt.getDeltaMovement().scale(-0.12);
        switch (bolt.kind()) {
            case SPARK -> FxSparks.add(Layer.ADD, Cell.STAR, at, FxSparks.any().scale(0.05), 0.12, 8, c.core(), c.body());
            case EMBER -> {
                for (int i = 0; i < 3; i++) {
                    Vec3 from = at.add(FxSparks.any().scale(0.12)).add(bolt.getDeltaMovement().scale(-i / 3.0));
                    FxSparks.add(Layer.ALPHA, Cell.flame(i + bolt.tickCount), from, back.add(FxSparks.any().scale(0.03)), 0.3, 7 + i, c.core(), c.edge()).burning(c.body());
                    FxSparks.add(Layer.ADD, Cell.GLOW, from, FxSparks.any().scale(0.07), 0.05, 12, c.core(), 0xFF4A1C).gravity(0.015).streak();
                }
                FxSparks.add(Layer.ALPHA, Cell.SMOKE, at, back, 0.18, 14, 0x6A3E30, 0x2B2628).grow(2).alpha(0.4f);
            }
            case FROST -> FxSparks.add(Layer.ALPHA, Cell.SMOKE, at, back.scale(0.5), 0.12, 9, 0xF2FBFF, 0xA8D8F5).grow(1.8).alpha(0.45f);
            case ECHO, FORK -> FxSparks.add(Layer.ADD, Cell.GLOW, at, FxSparks.any().scale(0.03), 0.2, 10, c.core(), c.body());
        }
    }

    static void draw(FxCanvas g, SpellBoltEntity bolt, float partial) {
        if (inTheFace(bolt, at(bolt, partial))) return;
        // Slim while it leaves your own hand, full size a few blocks out.
        double k = Mth.clamp(at(bolt, partial).distanceTo(g.eye) / 6 - 0.05, 0.12, 1);
        Palette c = palette(bolt);
        Vec3 at = at(bolt, partial);
        Vec3 dir = bolt.getDeltaMovement().normalize();
        float age = bolt.tickCount + partial;
        double tail = Math.min(age, 3) * bolt.getDeltaMovement().length() * 0.55 * k * k;
        switch (bolt.kind()) {
            case SPARK -> {
                Vec3 end = at.subtract(dir.scale(tail + 0.2 * k));
                g.lightning(end, at, 0.055 * k, bolt.getId() * 31L + bolt.tickCount, 2, c, 1);
                g.strip(Layer.ADD, Cell.BEAM, at, end, 0.16 * k, 0.02 * k, c.body(), 0.8f, c.body(), 0);
                g.light(at, 0.5 * k, c, 1);
                g.sprite(Layer.ADD, Cell.STAR, at, 0.42 * k, age * 0.9, c.core(), 1);
            }
            case EMBER -> {
                Vec3 end = at.subtract(dir.scale(tail + 0.3 * k));
                g.strip(Layer.ALPHA, Cell.BEAM, at, end, 0.42 * k, 0.05 * k, c.edge(), 0.85f, c.edge(), 0);
                g.strip(Layer.ADD, Cell.BEAM, at, end, 0.28 * k, 0.02 * k, c.body(), 0.9f, c.body(), 0);
                g.sprite(Layer.ALPHA, Cell.SMOKE, at, 0.42 * k, age * 0.5, c.edge(), 1);
                g.sprite(Layer.ALPHA, Cell.SMOKE, at, 0.31 * k, -age * 0.7, c.body(), 1);
                g.sprite(Layer.ALPHA, Cell.GLOW, at, 0.3 * k, 0, c.core(), 1);
                g.sprite(Layer.ADD, Cell.GLOW, at, 0.95 * k, 0, c.body(), 0.7f);
            }
            case FROST -> {
                g.crystal(Cell.ICE, at.subtract(dir.scale(0.45 * k)), at.add(dir.scale(0.35 * k)), 0.09 * k, 0x4E9BE6, 0xF4FCFF);
                g.strip(Layer.ALPHA, Cell.BEAM, at, at.subtract(dir.scale(tail + 0.2 * k)), 0.13 * k, 0.02 * k, c.body(), 0.8f, c.edge(), 0);
                g.sprite(Layer.ADD, Cell.GLOW, at, 0.4 * k, 0, c.edge(), 0.8f);
            }
            case ECHO, FORK -> {
                g.light(at, 0.75, c, 1);
                g.sprite(Layer.ADD, Cell.WAVE, at, 0.42 + 0.08 * Math.sin(age * 0.8), 0, c.core(), 0.9f);
            }
        }
    }
}
