package com.killclaude.items.fx.client;

import static com.killclaude.items.fx.client.Effects.TEAL;

import com.killclaude.combat.spell.client.FxCanvas;
import com.killclaude.combat.spell.client.FxCanvas.Cell;
import com.killclaude.combat.spell.client.FxCanvas.Layer;
import com.killclaude.items.Passive;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The Attention Head's beam: one for each owner, on for as long as the server keeps saying so. Its far end slides over to a
 * new target, it thickens with focus, and it fades when nothing more is heard.
 */
final class Beams {
    private Beams() {}

    private static final float FADE = 0.2f;

    private static final class Beam {
        int target, ttl, age;
        float focus, wanted, alpha;
        /** Its far end now and a tick ago. */
        Vec3 end, before;
    }

    private static final Map<Integer, Beam> LIVE = new HashMap<>();

    static void clear() {
        LIVE.clear();
    }

    static boolean none() {
        return LIVE.isEmpty();
    }

    static void told(int owner, int target, float focus, int ticks) {
        Beam beam = LIVE.computeIfAbsent(owner, id -> new Beam());
        beam.target = target;
        beam.wanted = focus;
        beam.ttl = ticks;
    }

    static void tick(ClientLevel level) {
        LIVE.values().removeIf(beam -> {
            beam.age++;
            boolean held = --beam.ttl > 0;
            Entity on = level.getEntity(beam.target);
            beam.alpha = Mth.clamp(beam.alpha + (held ? 2 * FADE : -FADE), 0, 1);
            beam.focus += (beam.wanted - beam.focus) * 0.3f;
            if (on != null) {
                Vec3 middle = on.position().add(0, on.getBbHeight() / 2, 0);
                if (beam.end == null) beam.end = middle;
                beam.before = beam.end;
                beam.end = beam.end.lerp(middle, 0.55);
            } else {
                beam.before = beam.end;
            }
            return !held && beam.alpha <= 0;
        });
    }

    static void draw(FxCanvas g, ClientLevel level, Vec3 eye, float partial) {
        for (Map.Entry<Integer, Beam> entry : LIVE.entrySet()) {
            Beam beam = entry.getValue();
            if (beam.end == null || beam.alpha <= 0 || !(level.getEntity(entry.getKey()) instanceof Player owner)) continue;
            WornSpot.At spot = WornSpot.of(owner, Passive.ATTENTION_HEAD, partial);
            // Without the model (the playground), from over their shoulder.
            Vec3 from = spot != null ? spot.pos() : owner.getPosition(partial).add(0, owner.getBbHeight(), 0);
            Vec3 to = beam.before.lerp(beam.end, partial);
            float focus = beam.focus, a = beam.alpha, near = a * Effect.near(eye, to);
            float pulse = 1 + 0.12f * Mth.sin((beam.age + partial) * 0.9f);
            g.strip(Layer.ADD, Cell.BEAM, from, to, (0.012 + 0.025 * focus) * pulse, (0.02 + 0.08 * focus) * pulse, TEAL.body(), a * (0.35f + 0.45f * focus), TEAL.core(), near);
            if (focus > 0.9f) {
                g.strip(Layer.ADD, Cell.WHITE, from, to, 0.01, 0.018 * pulse, 0xFFFFFF, a, 0xFFFFFF, near);
                g.sprite(Layer.ADD, Cell.STAR, to, 0.3 * pulse, (beam.age + partial) * 0.15f, TEAL.core(), near);
            }
            g.light(to, 0.25 + 0.55 * focus, TEAL, near);
        }
    }
}
