package com.killclaude.items.fx.client;

import static com.killclaude.items.fx.client.ItemFxClient.RANDOM;
import static com.killclaude.items.fx.client.ItemFxClient.jitter;
import static com.killclaude.items.fx.client.ItemFxClient.spawn;

import com.killclaude.combat.spell.client.FxCanvas;
import com.killclaude.combat.spell.client.FxCanvas.Cell;
import com.killclaude.combat.spell.client.FxCanvas.Layer;
import com.killclaude.combat.spell.client.FxCanvas.Palette;
import com.killclaude.items.Passive;
import com.killclaude.items.fx.FxParticles;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * What lasts on somebody, drawn for as long as the server says so: shock crackling, frost building up, a block of ice round
 * the frozen, the red of running low and the light under somebody who hangs in the air.
 */
final class Auras {
    private Auras() {}

    /** As {@code items/fx/AuraWatch} sends them. */
    private static final int CHILLS = 7, FROZEN = 8, SHOCK = 16, LOW = 32, HANG = 64, BLEEDS_AT = 7;
    private static final double SEEN = 40;
    private static final int MOST = 32;

    static final Palette SPARKS = new Palette(0xFFFFFF, 0xE4FBFF, 0x58C8E0, Cell.RUNE_LIGHT);
    private static final Palette RED = new Palette(0xFFD8D0, 0xFF3B30, 0x8E0C10, Cell.RUNE_VOID);

    private static final class Aura {
        int flags, ttl, age;
        Vec3 at = Vec3.ZERO, dripped = Vec3.ZERO;
        double half = 0.4, tall = 1.8;
    }

    private static final Map<Integer, Aura> LIVE = new HashMap<>();

    static void clear() {
        LIVE.clear();
    }

    static boolean none() {
        return LIVE.isEmpty();
    }

    static void told(int id, int flags, int ticks) {
        Aura aura = LIVE.get(id);
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        if (aura == null) {
            if (flags == 0) return;
            aura = new Aura();
            LIVE.put(id, aura);
        }
        Entity e = level.getEntity(id);
        if (e != null) place(aura, e);
        int before = aura.flags;
        aura.flags = flags;
        aura.ttl = ticks;
        if (e != null) onset(aura, before, flags);
        if ((before & FROZEN) != 0 && (flags & FROZEN) == 0) shatter(aura);
        if (flags == 0) LIVE.remove(id);
    }

    private static void place(Aura aura, Entity e) {
        aura.at = e.position();
        aura.half = e.getBbWidth() / 2;
        aura.tall = e.getBbHeight();
    }

    /** What happens once as something comes on. */
    private static void onset(Aura aura, int before, int flags) {
        int came = flags & ~before;
        Vec3 middle = aura.at.add(0, aura.tall / 2, 0);
        if ((came & SHOCK) != 0) {
            spawn(FxParticles.FLASH, middle, 0, 0, 0, 0.6f);
            for (int i = 0; i < 5; i++) spawn(FxParticles.SPARK, middle, jitter(0.3), jitter(0.3), jitter(0.3), 0.8f);
        }
        if ((flags & CHILLS) > (before & CHILLS) && (flags & FROZEN) == 0) {
            for (int i = 0; i < 2 + (flags & CHILLS); i++) spawn(FxParticles.FROST, middle, jitter(0.14), 0.05 + jitter(0.08), jitter(0.14), 1);
        }
        if ((came & LOW) != 0) {
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8;
                spawn(FxParticles.EMBER, aura.at.add(0, 0.2, 0), Math.cos(a) * 0.22, 0.12, Math.sin(a) * 0.22, 1.6f);
            }
        }
    }

    /** The ice breaks. */
    private static void shatter(Aura aura) {
        ClientLevel level = Minecraft.getInstance().level;
        Vec3 middle = aura.at.add(0, aura.tall / 2, 0);
        spawn(FxParticles.FLASH, middle, 0, 0, 0, 1);
        for (int i = 0; i < 28; i++) {
            spawn(FxParticles.FROST, middle.add(jitter(aura.half), jitter(aura.tall / 2), jitter(aura.half)), jitter(0.25), 0.08 + jitter(0.2), jitter(0.25), 1.5f);
        }
        for (int i = 0; i < 6; i++) spawn(FxParticles.CLOUD, middle, jitter(0.12), jitter(0.08), jitter(0.12), 1);
        if (level != null) level.playLocalSound(middle.x, middle.y, middle.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.6f, 1.2f, false);
    }

    static void tick(ClientLevel level) {
        LIVE.entrySet().removeIf(entry -> {
            Aura aura = entry.getValue();
            Entity e = level.getEntity(entry.getKey());
            aura.age++;
            if (e == null || --aura.ttl <= 0) {
                if ((aura.flags & FROZEN) != 0) shatter(aura);
                return true;
            }
            place(aura, e);
            sparse(aura);
            return false;
        });
    }

    /** The loose pieces that come off now and then. */
    private static void sparse(Aura aura) {
        int wounds = aura.flags >> BLEEDS_AT;
        if (wounds > 0) bleeding(aura, wounds);
        Vec3 somewhere = aura.at.add(jitter(aura.half + 0.1), RANDOM.nextDouble() * aura.tall, jitter(aura.half + 0.1));
        if ((aura.flags & SHOCK) != 0 && aura.age % 5 == 0) spawn(FxParticles.SPARK, somewhere, jitter(0.08), jitter(0.08), jitter(0.08), 0.7f);
        if ((aura.flags & CHILLS) != 0 && (aura.flags & FROZEN) == 0 && RANDOM.nextInt(12) < (aura.flags & CHILLS)) spawn(FxParticles.FROST, somewhere, 0, -0.02, 0, 0.6f);
        if ((aura.flags & LOW) != 0 && aura.age % 2 == 0) {
            double a = RANDOM.nextDouble() * Math.PI * 2;
            spawn(FxParticles.EMBER, aura.at.add(Math.cos(a) * 0.7, 0.2 + RANDOM.nextDouble() * 0.6, Math.sin(a) * 0.7), 0, 0.2, 0, 1.2f);
        }
        if ((aura.flags & HANG) != 0 && aura.age % 3 == 0) {
            double a = RANDOM.nextDouble() * Math.PI * 2;
            spawn(FxParticles.CLOUD, aura.at.add(Math.cos(a) * 0.5, 0, Math.sin(a) * 0.5), 0, -0.06, 0, 0.35f);
        }
    }

    /** Drops that fall off them, more with more wounds, and a trail on the ground behind them as they move. */
    private static void bleeding(Aura aura, int wounds) {
        for (int i = 0; i < 1 + wounds / 4; i++) {
            if (RANDOM.nextInt(6) >= Math.min(6, 1 + wounds)) continue;
            Vec3 from = aura.at.add(jitter(aura.half + 0.05), aura.tall * (0.25 + 0.5 * RANDOM.nextDouble()), jitter(aura.half + 0.05));
            spawn(FxParticles.DROP, from, 0, -0.03, 0, 1.2f);
        }
        boolean moved = aura.at.distanceToSqr(aura.dripped) > 0.16;
        if (moved || aura.age % Math.max(6, 26 - 3 * wounds) == 0) {
            aura.dripped = aura.at;
            Blood.drop(aura.at, 0.06 + 0.014 * Math.min(8, wounds));
        }
    }

    static void draw(FxCanvas g, ClientLevel level, Vec3 eye, float partial) {
        int drawn = 0;
        for (Map.Entry<Integer, Aura> entry : LIVE.entrySet()) {
            Entity e = level.getEntity(entry.getKey());
            if (e == null) continue;
            Aura aura = entry.getValue();
            Vec3 at = e.getPosition(partial);
            if (eye.distanceToSqr(at) > SEEN * SEEN || ++drawn > MOST) continue;
            boolean own = e == Minecraft.getInstance().getCameraEntity() && Minecraft.getInstance().options.getCameraType().isFirstPerson();
            float time = aura.age + partial;
            // Round your own head they would be a wall: only what lies at your feet is drawn for yourself.
            if (!own) {
                if ((aura.flags & SHOCK) != 0) crackle(g, at, aura, entry.getKey());
                if ((aura.flags & FROZEN) != 0) ice(g, eye, at, aura, entry.getKey());
                else if ((aura.flags & CHILLS) != 0) frost(g, eye, at, aura, entry.getKey());
            }
            if ((aura.flags & LOW) != 0) low(g, at, own, time);
            if ((aura.flags & HANG) != 0) hang(g, at, time);
            // While they are low the handle on them glows with the same beat.
            if ((aura.flags & LOW) != 0 && e instanceof Player wearer) {
                WornSpot.At spot = WornSpot.of(wearer, Passive.EXCEPTION_HANDLER, partial);
                if (spot != null) g.light(spot.pos().add(spot.out().scale(0.1)), 0.3, RED, 0.4f + 0.6f * (1 - (time % 10) / 10));
            }
        }
    }

    /** Short jagged arcs that jump about over the body, another set every other tick. */
    private static void crackle(FxCanvas g, Vec3 at, Aura aura, int id) {
        RandomSource random = RandomSource.create(id * 31L + aura.age / 2);
        for (int i = 0; i < 4; i++) {
            Vec3 a = skin(at, aura, random), b = skin(at, aura, random);
            Vec3 d = b.subtract(a);
            if (d.length() > 0.9) b = a.add(d.normalize().scale(0.9));
            g.lightning(a, b, 0.02, random.nextLong(), 0, SPARKS, 1);
        }
    }

    /** A point just off the body. */
    private static Vec3 skin(Vec3 at, Aura aura, RandomSource random) {
        double a = random.nextDouble() * Math.PI * 2, r = aura.half + 0.12;
        return at.add(Math.cos(a) * r, 0.1 + random.nextDouble() * aura.tall, Math.sin(a) * r);
    }

    /** Ice growing from the feet up: more shards, taller and higher on the body with every chill. */
    private static void frost(FxCanvas g, Vec3 eye, Vec3 at, Aura aura, int id) {
        if (eye.distanceTo(at.add(0, aura.tall / 2, 0)) < 1.8) return;
        int chills = Math.min(4, aura.flags & CHILLS);
        RandomSource random = RandomSource.create(id * 127L);
        for (int i = 0; i < chills * 6; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = aura.half + 0.03;
            double up = random.nextDouble() * aura.tall * 0.14 * (i / 6);
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a)), base = at.add(out.x * r, up, out.z * r);
            g.crystal(Cell.ICE, base, base.add(out.scale(0.14)).add(0, 0.14 + random.nextDouble() * 0.18, 0), 0.06 + 0.01 * chills, Effects.ICE.edge(), Effects.ICE.core());
        }
        g.floor(Layer.ALPHA, Cell.GLOW, at.add(0, 0.04, 0), aura.half + 0.15 * chills, 0, Effects.ICE.body(), 0.3f + 0.12f * chills);
    }

    /** A block of ice round all of them, see-through, with shards at its foot and on top. */
    private static void ice(FxCanvas g, Vec3 eye, Vec3 at, Aura aura, int id) {
        if (eye.distanceTo(at.add(0, aura.tall / 2, 0)) < 1.5) return;
        double h = aura.half + 0.14, top = aura.tall + 0.12;
        Vec3[] low = {at.add(-h, 0, -h), at.add(h, 0, -h), at.add(h, 0, h), at.add(-h, 0, h)};
        for (int i = 0; i < 4; i++) {
            Vec3 a = low[i], b = low[(i + 1) & 3];
            g.quad(Layer.ALPHA, Cell.ICE, a, b, b.add(0, top, 0), a.add(0, top, 0), Effects.ICE.edge(), 0.62f, Effects.ICE.body(), 0.5f);
            // Its edges, so that it reads as a block and not as a tint.
            g.strip(Layer.ADD, Cell.WHITE, a, a.add(0, top, 0), 0.02, 0.02, Effects.ICE.core(), 0.8f, Effects.ICE.core(), 0.8f);
            g.strip(Layer.ADD, Cell.WHITE, a.add(0, top, 0), b.add(0, top, 0), 0.02, 0.02, Effects.ICE.core(), 0.8f, Effects.ICE.core(), 0.8f);
        }
        g.quad(Layer.ALPHA, Cell.ICE, low[0].add(0, top, 0), low[1].add(0, top, 0), low[2].add(0, top, 0), low[3].add(0, top, 0),
                Effects.ICE.core(), 0.5f, Effects.ICE.core(), 0.5f);
        RandomSource random = RandomSource.create(id * 127L);
        for (int i = 0; i < 14; i++) {
            double a = i * Math.PI * 2 / 14, high = i % 3 == 0 ? top : 0;
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a)), base = at.add(out.x * h, high, out.z * h);
            g.crystal(Cell.ICE, base, base.add(out.scale(0.2)).add(0, 0.2 + random.nextDouble() * 0.35, 0), 0.11, Effects.ICE.edge(), Effects.ICE.core());
        }
    }

    /**
     * A red ring at the feet that beats like a heart, twice a second. Your own beats far enough out that you see it without
     * looking down.
     */
    private static void low(FxCanvas g, Vec3 at, boolean own, float time) {
        float beat = 1 - (time % 10) / 10;
        Vec3 ground = at.add(0, 0.08, 0);
        ring(g, ground, 0.75 + (own ? 2.2 : 0.5) * (1 - beat), 0.16, RED, 0.35f + 0.65f * beat);
        ring(g, ground, 0.6, 0.08, RED, 0.8f);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + time * 0.08;
            Vec3 foot = Effects.round(ground, a, 0.75);
            g.strip(Layer.ADD, Cell.BEAM, foot, foot.add(0, 0.4 + 0.5 * beat, 0), 0.05, 0.01, RED.body(), 0.9f * beat, RED.edge(), 0);
        }
    }

    /** Two thin arcs that turn under the feet of somebody in the air. */
    private static void hang(FxCanvas g, Vec3 at, float time) {
        Vec3 under = at.add(0, -0.08, 0);
        double turn = time * 0.25;
        for (int side = 0; side < 2; side++) {
            for (int i = 0; i < 8; i++) {
                double a0 = turn + side * Math.PI + i * 0.2, a1 = a0 + 0.2;
                float fade = Mth.clamp((i + 1) / 8f, 0, 1);
                g.strip(Layer.ADD, Cell.WHITE, Effects.round(under, a0, 0.65), Effects.round(under, a1, 0.65), 0.025, 0.025,
                        Effects.TEAL.core(), fade * 0.8f, Effects.TEAL.core(), fade * 0.8f);
            }
        }
    }

    private static void ring(FxCanvas g, Vec3 middle, double radius, double wide, Palette c, float alpha) {
        int n = 24;
        for (int i = 0; i < n; i++) {
            double a0 = i * Math.PI * 2 / n, a1 = (i + 1) * Math.PI * 2 / n;
            g.quad(Layer.ALPHA, Cell.WHITE, Effects.round(middle, a0, radius - wide), Effects.round(middle, a1, radius - wide),
                    Effects.round(middle, a1, radius), Effects.round(middle, a0, radius), c.body(), alpha, c.edge(), alpha);
        }
    }
}
