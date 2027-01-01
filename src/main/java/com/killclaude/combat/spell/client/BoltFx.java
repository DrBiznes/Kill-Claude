package com.killclaude.combat.spell.client;

import com.killclaude.combat.spell.SpellBoltEntity;
import com.killclaude.combat.spell.client.FxCanvas.Cell;
import com.killclaude.combat.spell.client.FxCanvas.Layer;
import com.killclaude.combat.spell.client.FxCanvas.Palette;
import com.killclaude.combat.spell.staff.CuttingEdge;
import com.killclaude.combat.spell.staff.SpinLock;
import com.killclaude.combat.spell.tome.BubbleSort;
import com.killclaude.combat.spell.tome.DarkMode;
import com.killclaude.net.SpellFxPayload.School;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Draws flying bolts: a crackling spark, a fireball, an ice shard, and an orb for the kinds out of the pool. */
final class BoltFx {
    private BoltFx() {}

    /** Ticks over which a bolt slides from the caster's hand onto its true path. */
    private static final float FROM_HAND = 4;

    private static @Nullable School school(SpellBoltEntity bolt) {
        return switch (bolt.typeId()) {
            case "spark", "stack" -> School.SHOCK;
            case "hop" -> School.HOP;
            case "ember", "pyre" -> School.FIRE;
            case "frost", "bubble", "big_bubble", "gust", "gale" -> School.FROST;
            case "rock", "boulder" -> School.EARTH;
            case "night", "moon" -> School.NIGHT;
            case "echo", "fork", "float", "great_float" -> School.VOID;
            case "crescent", "reap", "disc", "big_disc", "arrow", "great_arrow" -> School.LIGHT;
            default -> {
                BoltLook own = SpellLooks.bolt(bolt.typeId());
                yield own == null ? null : own.school();
            }
        };
    }

    /** These don't come out of the hand. */
    private static boolean fromHand(SpellBoltEntity bolt) {
        return switch (bolt.typeId()) {
            case "rock", "boulder", "night", "moon", "crescent", "reap", "gust", "gale", "big_bubble" -> false;
            default -> {
                BoltLook own = SpellLooks.bolt(bolt.typeId());
                yield own == null || own.fromHand();
            }
        };
    }

    /** Bolts really start at the eye. Drawn there, a player's own would fill their view. */
    private static Vec3 at(SpellBoltEntity bolt, float partial) {
        Vec3 at = new Vec3(Mth.lerp(partial, bolt.xo, bolt.getX()), Mth.lerp(partial, bolt.yo, bolt.getY()), Mth.lerp(partial, bolt.zo, bolt.getZ()));
        float age = bolt.tickCount + partial;
        if (age >= FROM_HAND || !fromHand(bolt)) return at;
        Vec3 hand = SpellFx.hand(bolt.casterId(), partial);
        return hand == null ? at : hand.lerp(at, age / FROM_HAND);
    }

    static void tick(SpellBoltEntity bolt) {
        School school = school(bolt);
        if (school == null) return;
        Palette c = Palette.of(school);
        Vec3 at = at(bolt, 1);
        Vec3 back = bolt.getDeltaMovement().scale(-0.12);
        switch (bolt.typeId()) {
            case "spark", "stack" -> FxSparks.add(Layer.ADD, Cell.STAR, at, FxSparks.any().scale(0.05), 0.12, 8, c.core(), c.body());
            case "hop" -> FxSparks.add(Layer.ADD, Cell.GLOW, at, FxSparks.any().scale(0.01), 0.07, 9, c.core(), c.body());
            case "ember", "pyre" -> {
                for (int i = 0; i < (bolt.typeId().equals("pyre") ? 7 : 3); i++) {
                    Vec3 from = at.add(FxSparks.any().scale(0.12)).add(bolt.getDeltaMovement().scale(-i / 3.0));
                    FxSparks.add(Layer.ALPHA, Cell.flame(i + bolt.tickCount), from, back.add(FxSparks.any().scale(0.03)), 0.3, 7 + i, c.core(), c.edge()).burning(c.body());
                    FxSparks.add(Layer.ADD, Cell.GLOW, from, FxSparks.any().scale(0.07), 0.05, 12, c.core(), 0xFF4A1C).gravity(0.015).streak();
                }
                FxSparks.add(Layer.ALPHA, Cell.SMOKE, at, back, 0.18, 14, 0x6A3E30, 0x2B2628).grow(2).alpha(0.4f);
            }
            case "frost" -> FxSparks.add(Layer.ALPHA, Cell.SMOKE, at, back.scale(0.5), 0.12, 9, 0xF2FBFF, 0xA8D8F5).grow(1.8).alpha(0.45f);
            case "rock", "boulder" -> FxSparks.add(Layer.ALPHA, Cell.SMOKE, at, back.scale(0.5), 0.16, 10, 0xCFC4AE, 0x82786A).grow(2).alpha(0.4f);
            case "night" -> FxSparks.add(Layer.ALPHA, Cell.SMOKE, at, back.scale(0.4), 0.14, 10, c.edge(), 0x2A303C).grow(1.8).alpha(0.7f);
            case "moon" -> {
                for (int i = 0; i < 4; i++) {
                    Vec3 out = FxSparks.any();
                    FxSparks.add(Layer.ALPHA, Cell.SMOKE, at.add(out.scale(DarkMode.MOON_SIZE)), out.scale(0.04), 0.5, 20 + i, c.edge(), 0x2A303C).grow(1.8).alpha(0.5f);
                    FxSparks.add(Layer.ADD, Cell.STAR, at.add(FxSparks.any().scale(DarkMode.MOON_REACH)), new Vec3(0, -0.02, 0), 0.08, 18, c.core(), c.body());
                }
            }
            case "echo", "fork" -> FxSparks.add(Layer.ADD, Cell.GLOW, at, FxSparks.any().scale(0.03), 0.2, 10, c.core(), c.body());
            // Dust that rises instead of falling.
            case "float", "great_float" -> FxSparks.add(Layer.ADD, Cell.GLOW, at.add(FxSparks.any().scale(0.25)), new Vec3(0, 0.06, 0), 0.07, 12, c.core(), c.body()).gravity(-0.01);
            case "disc", "big_disc" -> FxSparks.add(Layer.ADD, Cell.STAR, at.add(FxSparks.any().scale(0.3)), FxSparks.any().scale(0.03), 0.1, 8, c.core(), c.body());
            case "bubble" -> {}
            case "big_bubble" -> {
                for (int i = 0; i < 3; i++) FxSparks.add(Layer.ADD, Cell.WAVE, at.add(FxSparks.any().scale(BubbleSort.BIGO_SIZE * 1.2)), new Vec3(0, 0.04, 0), 0.12, 16, 0xFFFFFF, c.body()).drag(1);
            }
            case "arrow" -> FxSparks.add(Layer.ADD, Cell.GLOW, at, FxSparks.any().scale(0.02), 0.1, 6, c.core(), c.body());
            case "great_arrow" -> {
                for (int i = 0; i < 3; i++) FxSparks.add(Layer.ADD, Cell.STAR, at.add(bolt.getDeltaMovement().scale(-i / 3.0)), FxSparks.any().scale(0.06), 0.14, 10, c.core(), c.body());
            }
            case "gust", "gale" -> FxSparks.add(Layer.ALPHA, Cell.SMOKE, at.add(FxSparks.any().scale(0.8)), back.scale(0.5), 0.2, 8, 0xF2FBFF, 0xA8D8F5).grow(1.8).alpha(0.35f);
            case "crescent", "reap" -> {
                Vec3[] axes = crescentAxes(bolt);
                double half = bolt.typeId().equals("reap") ? CuttingEdge.REAP_HALF_WIDTH : CuttingEdge.CRESCENT_HALF_WIDTH;
                for (int i = -1; i <= 1; i += 2) {
                    Vec3 end = at.add(axes[0].scale(i * half)).add(back.scale(5));
                    FxSparks.add(Layer.ADD, Cell.STAR, end, FxSparks.any().scale(0.03), 0.12, 9, c.core(), c.body());
                }
            }
            default -> {
                BoltLook own = SpellLooks.bolt(bolt.typeId());
                if (own != null) own.trail(bolt, at, back, c);
            }
        }
    }

    static void draw(FxCanvas g, SpellBoltEntity bolt, float partial) {
        // Slim while it leaves your own hand, full size a few blocks out.
        double k = Mth.clamp(at(bolt, partial).distanceTo(g.eye) / 6 - 0.05, 0.12, 1);
        School school = school(bolt);
        if (school == null) return;
        Palette c = Palette.of(school);
        Vec3 at = at(bolt, partial);
        Vec3 dir = bolt.getDeltaMovement().normalize();
        float age = bolt.tickCount + partial;
        double tail = Math.min(age, 3) * bolt.getDeltaMovement().length() * 0.55 * k * k;
        switch (bolt.typeId()) {
            case "hop" -> {
                // A glass marble with a shine on it, and a short tail that shows the way it hops.
                double r = 0.2 * Math.max(k, 0.3);
                if (dir.lengthSqr() > 0) g.strip(Layer.ADD, Cell.BEAM, at, at.subtract(dir.scale(tail * 0.8)), r * 0.7, r * 0.15, c.body(), 0.7f, c.body(), 0);
                g.ball(at, r, c.edge());
                g.sprite(Layer.ADD, Cell.WAVE, at, r * 1.15, 0, c.body(), 1);
                g.sprite(Layer.ALPHA, Cell.WHITE, at.add(g.left.scale(r * 0.4)).add(g.up.scale(r * 0.4)), Math.max(0.025, r * 0.28), 0, c.core(), 1);
            }
            case "spark", "stack" -> {
                Vec3 end = at.subtract(dir.scale(tail + 0.2 * k));
                g.lightning(end, at, 0.055 * k, bolt.getId() * 31L + bolt.tickCount, 2, c, 1);
                g.strip(Layer.ADD, Cell.BEAM, at, end, 0.16 * k, 0.02 * k, c.body(), 0.8f, c.body(), 0);
                g.light(at, 0.5 * k, c, 1);
                g.sprite(Layer.ADD, Cell.STAR, at, 0.42 * k, age * 0.9, c.core(), 1);
            }
            case "ember", "pyre" -> {
                // The finisher's is the same ball, well over half as big again.
                if (bolt.typeId().equals("pyre")) k *= 1.7;
                Vec3 end = at.subtract(dir.scale(tail + 0.3 * k));
                g.strip(Layer.ALPHA, Cell.BEAM, at, end, 0.42 * k, 0.05 * k, c.edge(), 0.85f, c.edge(), 0);
                g.strip(Layer.ADD, Cell.BEAM, at, end, 0.28 * k, 0.02 * k, c.body(), 0.9f, c.body(), 0);
                g.sprite(Layer.ALPHA, Cell.SMOKE, at, 0.42 * k, age * 0.5, c.edge(), 1);
                g.sprite(Layer.ALPHA, Cell.SMOKE, at, 0.31 * k, -age * 0.7, c.body(), 1);
                g.sprite(Layer.ALPHA, Cell.GLOW, at, 0.3 * k, 0, c.core(), 1);
                g.sprite(Layer.ADD, Cell.GLOW, at, 0.95 * k, 0, c.body(), 0.7f);
            }
            case "frost" -> {
                g.crystal(Cell.ICE, at.subtract(dir.scale(0.45 * k)), at.add(dir.scale(0.35 * k)), 0.09 * k, 0x4E9BE6, 0xF4FCFF);
                g.strip(Layer.ALPHA, Cell.BEAM, at, at.subtract(dir.scale(tail + 0.2 * k)), 0.13 * k, 0.02 * k, c.body(), 0.8f, c.edge(), 0);
                g.sprite(Layer.ADD, Cell.GLOW, at, 0.4 * k, 0, c.edge(), 0.8f);
            }
            case "rock", "boulder" -> {
                // A tumbling stone of three crossed crystals.
                double size = (bolt.typeId().equals("boulder") ? 0.85 : 0.42) * k;
                for (int i = 0; i < 3; i++) {
                    Vec3 axis = new Vec3(Math.cos(age * 0.4 + i * 2.1), Math.sin(age * 0.3 + i), Math.sin(age * 0.4 + i * 2.1)).normalize().scale(size);
                    g.crystal(Cell.ROCK, at.subtract(axis), at.add(axis), size * 0.7, 0x6E655A, 0xD2C8B6);
                }
                if (dir.lengthSqr() > 0) g.strip(Layer.ALPHA, Cell.BEAM, at, at.subtract(dir.scale(tail)), 0.3 * k, 0.05 * k, c.body(), 0.6f, c.body(), 0);
            }
            case "night" -> {
                boolean waits = dir.lengthSqr() == 0;
                Vec3 way = waits ? new Vec3(0, 1, 0) : dir;
                double reach = waits ? 0.5 * Math.min(1, age / 3) : 0.75;
                g.sprite(Layer.ADD, Cell.GLOW, at, 0.55 * k, 0, c.body(), 0.55f);
                g.crystal(Cell.WHITE, at.subtract(way.scale(reach * k)), at.add(way.scale(reach * 0.7 * k)), 0.12 * k, c.edge(), 0x39414F);
                g.strip(Layer.ADD, Cell.WHITE, at.subtract(way.scale(reach * k)), at.add(way.scale(reach * 0.7 * k)), 0.03 * k, 0.03 * k, c.body(), 1, c.core(), 1);
                if (!waits) g.strip(Layer.ALPHA, Cell.BEAM, at, at.subtract(dir.scale(tail * 1.3)), 0.24 * k, 0.03 * k, c.edge(), 0.9f, c.edge(), 0);
            }
            case "moon" -> {
                double r = DarkMode.MOON_SIZE * Math.min(1, age / 8);
                g.sprite(Layer.ALPHA, Cell.GLOW, at, r * 2.6, 0, c.edge(), 0.6f);
                g.sprite(Layer.ADD, Cell.GLOW, at, r * 2, 0, c.body(), 0.5f);
                g.ball(at, r, c.edge());
                // A rim of light, thicker on one side, like a moon that has almost gone.
                g.sprite(Layer.ADD, Cell.WAVE, at, r * 1.4, 0, c.core(), 1);
                g.sprite(Layer.ADD, Cell.WAVE, at.add(g.left.scale(r * 0.08)).add(g.up.scale(r * 0.08)), r * 1.36, 0, c.body(), 1);
                g.sprite(Layer.ADD, Cell.WAVE, at, DarkMode.MOON_REACH * (0.6 + 0.4 * (age / 16 % 1)), 0, c.body(), 0.5f * (1 - age / 16 % 1));
            }
            case "float", "great_float" -> {
                // A small dark ball with a ring round it, like something very heavy seen from far off.
                double r = (bolt.typeId().equals("great_float") ? 0.42 : 0.2) * k, turn = age * 0.5;
                Vec3 x = new Vec3(Math.cos(turn), 0, Math.sin(turn)), y = new Vec3(-Math.sin(turn) * 0.35, 0.94, Math.cos(turn) * 0.35);
                g.sprite(Layer.ALPHA, Cell.GLOW, at, r * 3.4, 0, c.edge(), 0.7f);
                g.plane(Layer.ALPHA, Cell.WAVE, at, x, y, r * 2.7, 0, c.edge(), 0.9f);
                g.plane(Layer.ADD, Cell.WAVE, at, x, y, r * 2.5, 0, c.body(), 1);
                g.ball(at, r, 0x14020C);
                g.sprite(Layer.ADD, Cell.WAVE, at, r * 1.45, 0, c.core(), 0.9f);
                if (dir.lengthSqr() > 0) g.strip(Layer.ADD, Cell.BEAM, at, at.subtract(dir.scale(tail)), 0.14 * k, 0.02 * k, c.body(), 0.6f, c.body(), 0);
            }
            case "crescent" -> crescent(g, bolt, at, dir, c, CuttingEdge.CRESCENT_HALF_WIDTH * Mth.clamp(age / 3, 0.25, 1), 0.3 * Math.max(k, 0.35), 1);
            case "reap" -> crescent(g, bolt, at, dir, c, CuttingEdge.REAP_HALF_WIDTH * Mth.clamp(age / 3, 0.25, 1), 0.5 * Math.max(k, 0.35), 1);
            // Wind: the same shape, pale, and it thins out as it goes.
            case "gust", "gale" -> {
                boolean gale = bolt.typeId().equals("gale");
                crescent(g, bolt, at, dir, c, (gale ? SpinLock.GALE_HALF_WIDTH : CuttingEdge.CRESCENT_HALF_WIDTH) * Mth.clamp(age / 2, 0.3, 1),
                        (gale ? 0.36 : 0.2) * Math.max(k, 0.35), Mth.clamp(1.15f - age / (SpinLock.GUST_LIFE + (gale ? 2f : 1f)), 0, 1));
            }
            case "disc", "big_disc" -> {
                double r = (bolt.typeId().equals("disc") ? 0.55 : 1.05) * Math.max(k, 0.3), turn = age * 0.9;
                // Flat like a thrown plate, tipped a little so that it shows from behind, and a ring that always faces you.
                Vec3 x = new Vec3(Math.cos(turn), 0.2 * Math.sin(turn), Math.sin(turn)).normalize(), y = new Vec3(-Math.sin(turn), 0.2 * Math.cos(turn), Math.cos(turn)).normalize();
                g.plane(Layer.ALPHA, Cell.WAVE, at, x, y, r * 1.08, 0, c.edge(), 0.9f);
                g.plane(Layer.ADD, Cell.WAVE, at, x, y, r, 0, c.body(), 1);
                g.plane(Layer.ADD, Cell.RUNE_LIGHT, at, x, y, r * 0.8, 0, c.core(), 0.8f);
                g.sprite(Layer.ALPHA, Cell.WAVE, at, r * 0.62, 0, c.edge(), 0.7f);
                g.sprite(Layer.ADD, Cell.WAVE, at, r * 0.6, 0, c.core(), 1);
                g.light(at, r * 0.8, c, 0.6f);
            }
            case "bubble", "big_bubble" -> {
                boolean big = bolt.typeId().equals("big_bubble");
                double r = big ? BubbleSort.BIGO_SIZE * Math.min(1, age / 8) : 0.34 * Math.max(k, 0.3) * (1 + 0.08 * Math.sin(age * 0.7 + bolt.getId()));
                // Soap: the rim is teal on one, rose on the next, pale on the third.
                int rim = new int[] {0x7DFFEA, 0xFF9CC8, 0xDDF4FF}[Math.floorMod(bolt.getId(), 3)];
                g.sprite(Layer.ALPHA, Cell.GLOW, at, r * 1.25, 0, c.body(), big ? 0.22f : 0.3f);
                g.sprite(Layer.ALPHA, Cell.WAVE, at, r * 1.04, 0, c.edge(), 0.8f);
                g.sprite(Layer.ADD, Cell.WAVE, at, r, 0, rim, 1);
                Vec3 shine = at.add(g.left.scale(r * 0.42)).add(g.up.scale(r * 0.42));
                g.sprite(Layer.ALPHA, Cell.WHITE, shine, Math.max(0.03, r * 0.11), 0, 0xFFFFFF, 0.95f);
                if (big) {
                    g.sprite(Layer.ADD, Cell.WAVE, at, r * (0.86 + 0.04 * Math.sin(age * 0.4)), 0, 0xFF9CC8, 0.5f);
                    g.sprite(Layer.ADD, Cell.WAVE, at, BubbleSort.BIGO_REACH * (1 - 0.4 * (age / 14 % 1)), 0, c.body(), 0.45f * (age / 14 % 1));
                    g.sprite(Layer.ALPHA, Cell.WHITE, shine.add(g.left.scale(-r * 0.2)).add(g.up.scale(r * 0.14)), r * 0.05, 0, 0xFFFFFF, 0.9f);
                }
            }
            case "arrow", "great_arrow" -> {
                boolean great = bolt.typeId().equals("great_arrow");
                double longer = (great ? 3.2 : 1.3) * Math.max(k, 0.25), wide = (great ? 0.2 : 0.1) * k;
                Vec3 nock = at.subtract(dir.scale(longer + tail));
                if (great) g.strip(Layer.ALPHA, Cell.BEAM, at.add(dir.scale(0.5 * k)), nock, wide * 2.2, wide * 0.6, c.edge(), 0.85f, c.edge(), 0);
                g.strip(Layer.ADD, Cell.BEAM, at.add(dir.scale(0.4 * k)), nock, wide * 1.4, wide * 0.4, c.body(), 0.95f, c.body(), 0);
                g.strip(Layer.ALPHA, Cell.WHITE, at.add(dir.scale(0.4 * k)), at.subtract(dir.scale(longer * 0.7)), wide * 0.4, wide * 0.25, c.core(), 1, c.core(), 0.6f);
                g.sprite(Layer.ADD, Cell.STAR, at, (great ? 0.75 : 0.35) * k, age * 0.6, c.core(), 1);
                if (great) {
                    Vec3 x = dir.cross(Math.abs(dir.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize(), y = dir.cross(x);
                    for (int i = 1; i <= 3; i++) g.plane(Layer.ADD, Cell.WAVE, at.subtract(dir.scale(i * 0.8 * k)), x, y, (0.75 - i * 0.14) * k, 0, c.body(), 0.8f);
                    g.lightning(nock, at, 0.04 * k, bolt.getId() * 31L + bolt.tickCount, 0, c, 0.8f);
                    g.light(at, 0.9 * k, c, 1);
                }
            }
            case "echo", "fork" -> {
                g.light(at, 0.75, c, 1);
                g.sprite(Layer.ADD, Cell.WAVE, at, 0.42 + 0.08 * Math.sin(age * 0.8), 0, c.core(), 0.9f);
            }
            default -> {
                BoltLook own = SpellLooks.bolt(bolt.typeId());
                if (own != null) own.draw(g, bolt, at, dir, k, partial, c);
            }
        }
    }

    /** Two ribbons crossed and bent back at the ends, so that the shape shows from behind and from the side. It opens as it leaves. */
    private static void crescent(FxCanvas g, SpellBoltEntity bolt, Vec3 at, Vec3 dir, Palette c, double wide, double thick, float alpha) {
        Vec3[] axes = crescentAxes(bolt);
        Vec3 side = axes[0], normal = axes[1];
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
                g.quad(Layer.ALPHA, Cell.WHITE, mid[i].subtract(a0.scale(1.7)), mid[i + 1].subtract(a1.scale(1.7)), mid[i + 1].add(a1.scale(1.2)), mid[i].add(a0.scale(1.2)), c.edge(), 0, c.edge(), 0.75f * alpha);
                g.quad(Layer.ADD, Cell.WHITE, mid[i].subtract(a0.scale(1.2)), mid[i + 1].subtract(a1.scale(1.2)), mid[i + 1].add(a1), mid[i].add(a0), c.body(), 0.15f * alpha, c.body(), alpha);
                g.quad(Layer.ALPHA, Cell.WHITE, mid[i].add(a0.scale(0.45)), mid[i + 1].add(a1.scale(0.45)), mid[i + 1].add(a1), mid[i].add(a0), c.core(), alpha, c.core(), alpha);
            }
        }
        // Not in the caster's own face.
        g.light(at, 0.9 * Math.min(1, wide), c, 0.6f * alpha * (float) Mth.clamp(at.distanceTo(g.eye) / 6 - 0.3, 0, 1));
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
