package com.killclaude.combat.spell.client;

import com.killclaude.combat.spell.SpellBoltEntity;
import com.killclaude.combat.spell.SpellTuning;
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
            case SPARK, STACK -> School.SHOCK;
            case PROMPT -> School.LIGHT;
            case EMBER -> School.FIRE;
            case FROST -> School.FROST;
            case ROCK -> School.EARTH;
            case NIGHT, MOON -> School.NIGHT;
            case ECHO, FORK, FLOAT -> School.VOID;
            case CRESCENT -> School.LIGHT;
        });
    }

    /** Bolts really start at the eye. Drawn there, a player's own would fill their view. */
    private static Vec3 at(SpellBoltEntity bolt, float partial) {
        Vec3 at = new Vec3(Mth.lerp(partial, bolt.xo, bolt.getX()), Mth.lerp(partial, bolt.yo, bolt.getY()), Mth.lerp(partial, bolt.zo, bolt.getZ()));
        float age = bolt.tickCount + partial;
        // These don't come out of the hand.
        if (age >= FROM_HAND || bolt.kind() == SpellBoltEntity.Kind.ROCK || bolt.kind() == SpellBoltEntity.Kind.NIGHT || bolt.kind() == SpellBoltEntity.Kind.MOON || bolt.kind() == SpellBoltEntity.Kind.CRESCENT) return at;
        Vec3 hand = SpellFx.hand(bolt.casterId(), partial);
        return hand == null ? at : hand.lerp(at, age / FROM_HAND);
    }

    static void tick(SpellBoltEntity bolt) {
        Palette c = palette(bolt);
        Vec3 at = at(bolt, 1);
        Vec3 back = bolt.getDeltaMovement().scale(-0.12);
        switch (bolt.kind()) {
            case SPARK, STACK -> FxSparks.add(Layer.ADD, Cell.STAR, at, FxSparks.any().scale(0.05), 0.12, 8, c.core(), c.body());
            case PROMPT -> FxSparks.add(Layer.ADD, Cell.GLOW, at, FxSparks.any().scale(0.02), 0.1, 6, c.core(), c.body());
            case EMBER -> {
                for (int i = 0; i < 3; i++) {
                    Vec3 from = at.add(FxSparks.any().scale(0.12)).add(bolt.getDeltaMovement().scale(-i / 3.0));
                    FxSparks.add(Layer.ALPHA, Cell.flame(i + bolt.tickCount), from, back.add(FxSparks.any().scale(0.03)), 0.3, 7 + i, c.core(), c.edge()).burning(c.body());
                    FxSparks.add(Layer.ADD, Cell.GLOW, from, FxSparks.any().scale(0.07), 0.05, 12, c.core(), 0xFF4A1C).gravity(0.015).streak();
                }
                FxSparks.add(Layer.ALPHA, Cell.SMOKE, at, back, 0.18, 14, 0x6A3E30, 0x2B2628).grow(2).alpha(0.4f);
            }
            case FROST -> FxSparks.add(Layer.ALPHA, Cell.SMOKE, at, back.scale(0.5), 0.12, 9, 0xF2FBFF, 0xA8D8F5).grow(1.8).alpha(0.45f);
            case ROCK -> FxSparks.add(Layer.ALPHA, Cell.SMOKE, at, back.scale(0.5), 0.16, 10, 0xCFC4AE, 0x82786A).grow(2).alpha(0.4f);
            case NIGHT -> FxSparks.add(Layer.ALPHA, Cell.SMOKE, at, back.scale(0.4), 0.14, 10, c.edge(), 0x2A303C).grow(1.8).alpha(0.7f);
            case MOON -> {
                for (int i = 0; i < 4; i++) {
                    Vec3 out = FxSparks.any();
                    FxSparks.add(Layer.ALPHA, Cell.SMOKE, at.add(out.scale(SpellTuning.MOON_SIZE)), out.scale(0.04), 0.5, 20 + i, c.edge(), 0x2A303C).grow(1.8).alpha(0.5f);
                    FxSparks.add(Layer.ADD, Cell.STAR, at.add(FxSparks.any().scale(SpellTuning.MOON_REACH)), new Vec3(0, -0.02, 0), 0.08, 18, c.core(), c.body());
                }
            }
            case ECHO, FORK -> FxSparks.add(Layer.ADD, Cell.GLOW, at, FxSparks.any().scale(0.03), 0.2, 10, c.core(), c.body());
            // Dust that rises instead of falling.
            case FLOAT -> FxSparks.add(Layer.ADD, Cell.GLOW, at.add(FxSparks.any().scale(0.25)), new Vec3(0, 0.06, 0), 0.07, 12, c.core(), c.body()).gravity(-0.01);
            case CRESCENT -> {
                Vec3[] axes = crescentAxes(bolt);
                for (int i = -1; i <= 1; i += 2) {
                    Vec3 end = at.add(axes[0].scale(i * SpellTuning.CRESCENT_HALF_WIDTH)).add(back.scale(5));
                    FxSparks.add(Layer.ADD, Cell.STAR, end, FxSparks.any().scale(0.03), 0.12, 9, c.core(), c.body());
                }
            }
        }
    }

    static void draw(FxCanvas g, SpellBoltEntity bolt, float partial) {
        // Slim while it leaves your own hand, full size a few blocks out.
        double k = Mth.clamp(at(bolt, partial).distanceTo(g.eye) / 6 - 0.05, 0.12, 1);
        Palette c = palette(bolt);
        Vec3 at = at(bolt, partial);
        Vec3 dir = bolt.getDeltaMovement().normalize();
        float age = bolt.tickCount + partial;
        double tail = Math.min(age, 3) * bolt.getDeltaMovement().length() * 0.55 * k * k;
        switch (bolt.kind()) {
            case PROMPT -> {
                // A bright dash, like the cursor of a prompt.
                if (dir.lengthSqr() > 0) g.strip(Layer.ADD, Cell.BEAM, at.add(dir.scale(0.3 * k)), at.subtract(dir.scale(tail + 0.5 * k)), 0.12 * k, 0.05 * k, c.core(), 0.95f, c.body(), 0);
                g.sprite(Layer.ADD, Cell.GLOW, at, 0.45 * k, 0, c.body(), 0.8f);
            }
            case SPARK, STACK -> {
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
            case ROCK -> {
                // A tumbling stone of three crossed crystals.
                double size = 0.42 * k;
                for (int i = 0; i < 3; i++) {
                    Vec3 axis = new Vec3(Math.cos(age * 0.4 + i * 2.1), Math.sin(age * 0.3 + i), Math.sin(age * 0.4 + i * 2.1)).normalize().scale(size);
                    g.crystal(Cell.ROCK, at.subtract(axis), at.add(axis), size * 0.7, 0x6E655A, 0xD2C8B6);
                }
                if (dir.lengthSqr() > 0) g.strip(Layer.ALPHA, Cell.BEAM, at, at.subtract(dir.scale(tail)), 0.3 * k, 0.05 * k, c.body(), 0.6f, c.body(), 0);
            }
            case NIGHT -> {
                boolean waits = dir.lengthSqr() == 0;
                Vec3 way = waits ? new Vec3(0, 1, 0) : dir;
                double reach = waits ? 0.5 * Math.min(1, age / 3) : 0.75;
                g.sprite(Layer.ADD, Cell.GLOW, at, 0.55 * k, 0, c.body(), 0.55f);
                g.crystal(Cell.WHITE, at.subtract(way.scale(reach * k)), at.add(way.scale(reach * 0.7 * k)), 0.12 * k, c.edge(), 0x39414F);
                g.strip(Layer.ADD, Cell.WHITE, at.subtract(way.scale(reach * k)), at.add(way.scale(reach * 0.7 * k)), 0.03 * k, 0.03 * k, c.body(), 1, c.core(), 1);
                if (!waits) g.strip(Layer.ALPHA, Cell.BEAM, at, at.subtract(dir.scale(tail * 1.3)), 0.24 * k, 0.03 * k, c.edge(), 0.9f, c.edge(), 0);
            }
            case MOON -> {
                double r = SpellTuning.MOON_SIZE * Math.min(1, age / 8);
                g.sprite(Layer.ALPHA, Cell.GLOW, at, r * 2.6, 0, c.edge(), 0.6f);
                g.sprite(Layer.ADD, Cell.GLOW, at, r * 2, 0, c.body(), 0.5f);
                g.ball(at, r, c.edge());
                // A rim of light, thicker on one side, like a moon that has almost gone.
                g.sprite(Layer.ADD, Cell.WAVE, at, r * 1.4, 0, c.core(), 1);
                g.sprite(Layer.ADD, Cell.WAVE, at.add(g.left.scale(r * 0.08)).add(g.up.scale(r * 0.08)), r * 1.36, 0, c.body(), 1);
                g.sprite(Layer.ADD, Cell.WAVE, at, SpellTuning.MOON_REACH * (0.6 + 0.4 * (age / 16 % 1)), 0, c.body(), 0.5f * (1 - age / 16 % 1));
            }
            case FLOAT -> {
                // A small dark ball with a ring round it, like something very heavy seen from far off.
                double r = 0.2 * k, turn = age * 0.5;
                Vec3 x = new Vec3(Math.cos(turn), 0, Math.sin(turn)), y = new Vec3(-Math.sin(turn) * 0.35, 0.94, Math.cos(turn) * 0.35);
                g.sprite(Layer.ALPHA, Cell.GLOW, at, r * 3.4, 0, c.edge(), 0.7f);
                g.plane(Layer.ALPHA, Cell.WAVE, at, x, y, r * 2.7, 0, c.edge(), 0.9f);
                g.plane(Layer.ADD, Cell.WAVE, at, x, y, r * 2.5, 0, c.body(), 1);
                g.ball(at, r, 0x14020C);
                g.sprite(Layer.ADD, Cell.WAVE, at, r * 1.45, 0, c.core(), 0.9f);
                if (dir.lengthSqr() > 0) g.strip(Layer.ADD, Cell.BEAM, at, at.subtract(dir.scale(tail)), 0.14 * k, 0.02 * k, c.body(), 0.6f, c.body(), 0);
            }
            case CRESCENT -> {
                Vec3[] axes = crescentAxes(bolt);
                Vec3 side = axes[0], normal = axes[1];
                // It opens as it leaves, and it is two ribbons crossed, so that it shows from behind and from the side.
                double wide = SpellTuning.CRESCENT_HALF_WIDTH * Mth.clamp(age / 3, 0.25, 1), thick = 0.3 * Math.max(k, 0.35);
                int n = 10;
                Vec3[] mid = new Vec3[n + 1];
                double[] half = new double[n + 1];
                for (int i = 0; i <= n; i++) {
                    double u = i * 2.0 / n - 1;
                    mid[i] = at.add(side.scale(u * wide)).subtract(dir.scale(u * u * wide * 0.6));
                    half[i] = thick * (1 - u * u) + 0.03;
                }
                for (int i = 0; i < n; i++) {
                    for (Vec3 across : new Vec3[] {normal, dir}) {
                        Vec3 a0 = across.scale(half[i]), a1 = across.scale(half[i + 1]);
                        g.quad(Layer.ALPHA, Cell.WHITE, mid[i].subtract(a0.scale(1.7)), mid[i + 1].subtract(a1.scale(1.7)), mid[i + 1].add(a1.scale(1.2)), mid[i].add(a0.scale(1.2)), c.edge(), 0, c.edge(), 0.75f);
                        g.quad(Layer.ADD, Cell.WHITE, mid[i].subtract(a0.scale(1.2)), mid[i + 1].subtract(a1.scale(1.2)), mid[i + 1].add(a1), mid[i].add(a0), c.body(), 0.15f, c.body(), 1);
                        g.quad(Layer.ALPHA, Cell.WHITE, mid[i].add(a0.scale(0.45)), mid[i + 1].add(a1.scale(0.45)), mid[i + 1].add(a1), mid[i].add(a0), c.core(), 1, c.core(), 1);
                    }
                }
                g.light(at, 0.9 * k, c, 0.6f);
            }
            case ECHO, FORK -> {
                g.light(at, 0.75, c, 1);
                g.sprite(Layer.ADD, Cell.WAVE, at, 0.42 + 0.08 * Math.sin(age * 0.8), 0, c.core(), 0.9f);
            }
        }
    }

    /** Across a crescent, and the way its flat side faces: it leans a little, to one side or the other by turns. */
    private static Vec3[] crescentAxes(SpellBoltEntity bolt) {
        Vec3 dir = bolt.getDeltaMovement().normalize();
        Vec3 flat = dir.cross(Math.abs(dir.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize(), up = flat.cross(dir);
        double lean = (bolt.getId() & 1) == 0 ? 0.4 : -0.4;
        Vec3 side = flat.scale(Math.cos(lean)).add(up.scale(Math.sin(lean)));
        return new Vec3[] {side, side.cross(dir)};
    }
}
