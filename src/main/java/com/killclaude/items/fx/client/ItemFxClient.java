package com.killclaude.items.fx.client;

import com.killclaude.combat.HitTag;
import com.killclaude.combat.spell.client.FxCanvas;
import com.killclaude.items.fx.FxParticles;
import com.killclaude.items.fx.ItemFx;
import com.killclaude.items.fx.ItemFxPayload;
import com.killclaude.net.HitFeedbackPayload;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * The client's side of the item effects. What has a shape (rings, ice, lightning, missiles) is a short-lived {@link Effect}
 * drawn as quads; what is loose (flames, smoke, dust, sparks) is a particle. Client thread only.
 */
public final class ItemFxClient {
    private ItemFxClient() {}

    private static final int MAX = 96;
    /** The same target shows the same sort of hit at most this often: a fast gun hits ten times a second. */
    private static final int IMPACT_EVERY = 4;
    private static final HitTag[] SHOWN = {HitTag.LIGHTNING, HitTag.FIRE, HitTag.COLD, HitTag.BLEED};

    private static final List<Effect> LIVE = new ArrayList<>();
    private static final Map<Integer, Effects.Missile> MISSILES = new HashMap<>();
    private static final Map<Long, Long> IMPACTS = new HashMap<>();
    static final RandomSource RANDOM = RandomSource.create();
    private static FxCanvas canvas;
    private static ClientLevel level;

    public static void init(IEventBus modBus) {
        modBus.addListener(FxParticle::register);
        ItemFx.onReceive = ItemFxClient::receive;
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> clear());
        NeoForge.EVENT_BUS.addListener(ItemFxClient::render);
    }

    private static void clear() {
        LIVE.clear();
        MISSILES.clear();
        IMPACTS.clear();
        Auras.clear();
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != level) {
            level = mc.level;
            clear();
        }
        if (level == null || mc.isPaused()) return;
        LIVE.removeIf(e -> {
            if (e.age++ >= e.life) return true;
            e.tick();
            return false;
        });
        MISSILES.values().removeIf(Effects.Missile::tick);
        Auras.tick(level);
        if (IMPACTS.size() > 256) IMPACTS.clear();
    }

    private static void render(RenderLevelStageEvent event) {
        // After the clouds, as the spells are drawn.
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER || level == null || LIVE.isEmpty() && MISSILES.isEmpty() && Auras.none()) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        if (canvas == null) canvas = new FxCanvas();
        canvas.begin(event.getCamera());
        Vec3 eye = event.getCamera().getPosition();
        for (Effect e : LIVE) e.draw(canvas, eye, partial);
        for (Effects.Missile m : MISSILES.values()) m.draw(canvas, eye, partial);
        Auras.draw(canvas, level, eye, partial);
        canvas.end();
    }

    private static void receive(ItemFxPayload p) {
        if (Minecraft.getInstance().level == null) return;
        switch (p.kind()) {
            case FIRE_RING -> add(new Effects.FireRing(floor(p.a(), 5), p.size()));
            case FROST -> add(new Effects.Frost(floor(p.a(), 5), p.size()));
            case SHOCKWAVE -> add(new Effects.Shockwave(p.a(), floor(p.a(), 3), p.size(), p.strength()));
            case BOLT -> add(new Effects.Bolt(p.a(), p.b(), p.id(), p.other()));
            case MISSILE -> MISSILES.computeIfAbsent(p.id(), id -> new Effects.Missile(p.a())).move(p.a(), p.b());
            case MISSILE_END -> {
                MISSILES.remove(p.id());
                missileHit(p.a());
            }
            case PUFF -> puff(p.a(), 1);
            case DUST -> dust(floor(p.a(), 2), p.size(), p.strength());
            case IMPACT -> impact(p.a(), p.id());
            case ZAP -> add(new WaveEffects.Zap(p.a(), p.b(), p.id(), p.other()));
            case STATE -> Auras.told(p.id(), p.other(), (int) p.size());
            case JUMP_RING -> add(new WaveEffects.JumpRing(p.a(), floor(p.a(), 3), p.size()));
            case TURN -> add(new WaveEffects.Turn(p.a(), p.b().subtract(p.a())));
            case IGNITE -> ignite(p.a(), p.size(), p.strength() * 3);
            case HEAL -> add(new WaveEffects.Gift(p.a(), p.id(), FxParticles.PLUS, Math.round(3 + 9 * p.strength())));
            case GOLD -> add(new WaveEffects.Gift(p.a(), p.id(), FxParticles.GOLD, 6));
            case PAYLOAD -> add(new WaveEffects.Payload(p.a(), floor(p.a(), 3), p.size()));
        }
    }

    private static void add(Effect effect) {
        if (LIVE.size() >= MAX) LIVE.remove(0);
        LIVE.add(effect);
    }

    /** The ground under a point, at most {@code deep} blocks down; the point itself when there is none. */
    private static Vec3 floor(Vec3 at, double deep) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return at;
        HitResult hit = mc.level.clip(new ClipContext(at.add(0, 0.4, 0), at.add(0, -deep, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
        return hit.getType() == HitResult.Type.MISS ? at : new Vec3(at.x, hit.getLocation().y + 0.06, at.z);
    }

    /** One particle, {@code size} times its sort's own size. */
    static void spawn(DeferredHolder<ParticleType<?>, SimpleParticleType> type, Vec3 at, double dx, double dy, double dz, float size) {
        Particle made = Minecraft.getInstance().particleEngine.createParticle(type.get(), at.x, at.y, at.z, dx, dy, dz);
        if (made instanceof FxParticle particle) particle.sized(size);
    }

    static double jitter(double size) {
        return (RANDOM.nextDouble() - 0.5) * 2 * size;
    }

    // ---- What a hit looks like ---------------------------------------------------------------

    /** Every hit that lands, by its tags: whatever item or weapon gets a tag shows it without being told. */
    public static void onHit(HitFeedbackPayload hit) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || hit.tags() == 0) return;
        if (hit.targetId() == mc.player.getId() && mc.options.getCameraType().isFirstPerson()) return;
        long now = mc.level.getGameTime();
        int tags = 0;
        for (HitTag tag : SHOWN) {
            int bit = 1 << tag.ordinal();
            if ((hit.tags() & bit) == 0) continue;
            long key = (long) hit.targetId() << 8 | tag.ordinal();
            Long last = IMPACTS.get(key);
            if (last != null && now - last >= 0 && now - last < IMPACT_EVERY) continue;
            IMPACTS.put(key, now);
            tags |= bit;
        }
        if (tags != 0) impact(new Vec3(hit.x(), hit.y() - 0.2, hit.z()), tags);
    }

    private static void impact(Vec3 at, int tags) {
        if ((tags & 1 << HitTag.LIGHTNING.ordinal()) != 0) {
            spawn(FxParticles.FLASH, at, 0, 0, 0, 0.6f);
            for (int i = 0; i < 6; i++) spawn(FxParticles.SPARK, at, jitter(0.25), jitter(0.25), jitter(0.25), 1);
        }
        if ((tags & 1 << HitTag.FIRE.ordinal()) != 0) {
            for (int i = 0; i < 3; i++) spawn(FxParticles.FLAME, at.add(jitter(0.2), jitter(0.2), jitter(0.2)), jitter(0.04), 0.03, jitter(0.04), 0.7f);
            for (int i = 0; i < 6; i++) spawn(FxParticles.EMBER, at, jitter(0.16), 0.08 + jitter(0.1), jitter(0.16), 1);
        }
        if ((tags & 1 << HitTag.COLD.ordinal()) != 0) {
            spawn(FxParticles.CLOUD, at, 0, 0.02, 0, 0.8f);
            for (int i = 0; i < 8; i++) spawn(FxParticles.FROST, at, jitter(0.16), 0.05 + jitter(0.1), jitter(0.16), 1);
        }
        if ((tags & 1 << HitTag.BLEED.ordinal()) != 0) {
            for (int i = 0; i < 8; i++) spawn(FxParticles.DROP, at, jitter(0.14), 0.1 + jitter(0.1), jitter(0.14), 1);
        }
    }

    /** Catching fire: flames up round the body and embers thrown off. */
    private static void ignite(Vec3 feet, double half, double tall) {
        spawn(FxParticles.FLASH, feet.add(0, tall / 2, 0), 0, 0, 0, 0.9f);
        for (int i = 0; i < 14; i++) {
            double a = i * Math.PI * 2 / 14;
            spawn(FxParticles.FLAME, feet.add(Math.cos(a) * (half + 0.1), 0.1 + RANDOM.nextDouble() * tall * 0.6, Math.sin(a) * (half + 0.1)),
                    0, 0.08 + RANDOM.nextDouble() * 0.08, 0, 0.9f);
        }
        for (int i = 0; i < 8; i++) spawn(FxParticles.EMBER, feet.add(0, tall / 2, 0), jitter(0.18), 0.15 + jitter(0.1), jitter(0.18), 1);
    }

    private static void missileHit(Vec3 at) {
        spawn(FxParticles.FLASH, at, 0, 0, 0, 1.5f);
        for (int i = 0; i < 6; i++) spawn(FxParticles.SMOKE, at, jitter(0.14), jitter(0.14), jitter(0.14), 1.2f);
        for (int i = 0; i < 8; i++) spawn(FxParticles.SPARK, at, jitter(0.4), jitter(0.4), jitter(0.4), 1);
    }

    // ---- At the feet -------------------------------------------------------------------------

    /** The cloud of a jump from nothing. The jumping player's own client calls it at once. */
    public static void puff(Vec3 feet, float size) {
        int n = Math.round(10 * size);
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n + jitter(0.2);
            Vec3 at = feet.add(Math.cos(a) * 0.3, 0.05 + jitter(0.06), Math.sin(a) * 0.3);
            spawn(FxParticles.CLOUD, at, Math.cos(a) * 0.11, -0.035 + jitter(0.02), Math.sin(a) * 0.11, size);
        }
    }

    /** A low ring of dust that rolls out to about {@code radius}. */
    private static void dust(Vec3 ground, double radius, double strength) {
        int n = (int) Math.round(10 + radius * 8);
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n + jitter(0.15);
            // With a friction of 0.8 a piece gets five times as far as its first step.
            double speed = radius / 5 * (0.8 + RANDOM.nextDouble() * 0.3);
            Vec3 at = ground.add(Math.cos(a) * 0.3, 0.18, Math.sin(a) * 0.3);
            spawn(FxParticles.DUST, at, Math.cos(a) * speed, 0.01 + RANDOM.nextDouble() * 0.03 * strength, Math.sin(a) * speed, 0.7f + 0.6f * (float) strength);
        }
    }
}
