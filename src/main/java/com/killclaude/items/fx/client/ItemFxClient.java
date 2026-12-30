package com.killclaude.items.fx.client;

import com.killclaude.combat.HitTag;
import com.killclaude.combat.spell.client.FxCanvas;
import com.killclaude.items.Passive;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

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
    /** When each throttled thing last showed. */
    private static final Map<Long, Long> SPOTS = new HashMap<>();
    static final RandomSource RANDOM = RandomSource.create();
    private static FxCanvas canvas;
    private static ClientLevel level;

    public static void init(IEventBus modBus) {
        modBus.addListener(FxParticle::register);
        ItemFx.onReceive = ItemFxClient::receive;
        WornSpot.init();
        EdgeFlash.init();
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> clear());
        NeoForge.EVENT_BUS.addListener(ItemFxClient::render);
    }

    private static void clear() {
        LIVE.clear();
        MISSILES.clear();
        IMPACTS.clear();
        SPOTS.clear();
        Auras.clear();
        Blood.clear();
        WornSpot.clear();
        Beams.clear();
        EdgeFlash.clear();
        StandIn.clear();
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
        Blood.tick();
        Beams.tick(level);
        StandIn.tick(level);
        if (IMPACTS.size() > 256) IMPACTS.clear();
        if (SPOTS.size() > 256) SPOTS.clear();
    }

    private static void render(RenderLevelStageEvent event) {
        // After the clouds, as the spells are drawn.
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER || level == null || LIVE.isEmpty() && MISSILES.isEmpty() && Auras.none() && Blood.none() && Beams.none()) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        if (canvas == null) canvas = new FxCanvas();
        canvas.begin(event.getCamera());
        Vec3 eye = event.getCamera().getPosition();
        HeadMarks.arrange(LIVE);
        for (Effect e : LIVE) e.draw(canvas, eye, partial);
        Beams.draw(canvas, level, eye, partial);
        for (Effects.Missile m : MISSILES.values()) m.draw(canvas, eye, partial);
        Blood.draw(canvas, eye);
        Auras.draw(canvas, level, eye, partial);
        canvas.end();
    }

    private static void receive(ItemFxPayload p) {
        if (Minecraft.getInstance().level == null) return;
        switch (p.kind()) {
            case FIRE_RING -> add(new Effects.FireRing(floor(p.a(), 5), p.size()));
            case FROST -> add(new Effects.Frost(floor(p.a(), 5), p.size(), p.strength() > 1.5f));
            case SHOCKWAVE -> add(new Effects.Shockwave(p.a(), floor(p.a(), 3), p.size(), p.strength()));
            case BOLT -> add(new Effects.Bolt(p.a(), p.b(), p.id(), p.other(), p.strength() > 0.5f, item(p.item()), (int) p.size()));
            case MISSILE -> MISSILES.computeIfAbsent(p.id(), id -> new Effects.Missile(p.a(), p.strength() > 0.5f, launch(p))).move(p.a(), p.b());
            case MISSILE_END -> {
                MISSILES.remove(p.id());
                missileHit(p.a(), p.strength() > 0.5f);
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
            case PAYLOAD -> add(new WaveEffects.Payload(p.a(), p.size()));
            case SPOT -> spot(p.id(), item(p.item()), p.strength() > 0.5f);
            case CASCADE -> add(new Tiered.Fireball(p.a(), floor(p.a(), 3), p.size(), p.strength(), true));
            case BLAST -> add(new Tiered.Fireball(p.a(), floor(p.a(), 3), p.size(), p.strength(), false));
            case ORPHANS -> add(new Tiered.Orphans(p.a(), floor(p.a(), 3)));
            case CRIT -> add(new Tiered.Crit(p.a()));
            case CHERRY -> {
                if (once(p.id(), 1000, 16)) add(new Tiered.Cherry(p.a(), p.id()));
            }
            case SHATTER -> add(new Tiered.Shatter(p.a(), floor(p.a(), 4), p.size()));
            case SURGE -> add(new Tiered.Surge(p.a(), p.b(), floor(p.a(), 5), p.size(), p.other()));
            case CRATER -> add(new Tiered.Crater(floor(p.a(), 3), p.size()));
            case COLUMN -> add(new Tiered.Column(floor(p.a(), 3)));
            case GHOST -> add(new Tiered.Ghost(p.a(), p.id(), p.other(), p.strength() > 0.5f));
            case LANCE -> add(new Tiered.Lance(p.a(), p.b()));
            case FLUSH -> add(new Tiered.Flush(p.a(), p.size()));
            case CRESCENT -> add(new Tiered.Crescent(p.a(), p.b(), p.size()));
            case THROTTLE -> {
                if (once(p.id(), 1001, 10)) add(HeadMarks.chevron(p.a(), p.id(), true));
            }
            case ROOT -> {
                if (once(p.id(), 1002, 10)) add(HeadMarks.chevron(p.a(), p.id(), false));
            }
            case LOAD -> add(new Tiered.Load(p.a(), p.id(), p.other()));
            case PARCEL -> add(new Tiered.Parcel(p.a(), p.id()));
            case WOUND -> {
                if (once(p.id(), 1003, 6) && !own(p.id())) add(new Blood.Wound(p.a(), p.id()));
            }
            case BLEED_BEAT -> {
                if (!own(p.id())) Blood.beat(p.a(), p.size(), p.other());
            }
            case BLOOD_BURST -> add(new Blood.Burst(p.a(), floor(p.a(), 3), p.size()));
            case BLOOD_LINK -> add(new Blood.Link(p.a(), p.b(), p.id()));
            case SIGN -> sign(p);
            case GAZE -> Beams.told(p.id(), p.other(), p.strength(), (int) p.size());
            case STAND_IN -> StandIn.start(p.a(), p.b());
        }
    }

    /** Whether it is yourself in first person: what is on your own body would fill the screen. */
    private static boolean own(int id) {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && id == mc.player.getId() && mc.options.getCameraType().isFirstPerson();
    }

    private static @Nullable Passive item(int ordinal) {
        Passive[] all = Passive.values();
        return ordinal < 0 || ordinal >= all.length ? null : all[ordinal];
    }

    /** Whether {@code what} may show on {@code id} again: not more often than every {@code every} ticks. */
    private static boolean once(int id, int what, int every) {
        long now = level == null ? 0 : level.getGameTime(), key = (long) id << 16 | what;
        Long last = SPOTS.get(key);
        if (last != null && now - last >= 0 && now - last < every) return false;
        SPOTS.put(key, now);
        return true;
    }

    /** The signs that a fast gun would repeat: at most so often on one target. */
    private static void sign(ItemFxPayload p) {
        Passive item = item(p.item());
        if (item == null) return;
        int every = switch (item) {
            case BUG_REPORT, QUICK_DRAW, STACK_TRACE, FIRST_IMPRESSION -> 8;
            case CHECKSUM_RING, ROUNDING_RING, GRACE_PERIOD, RATE_LIMIT_BRACELET, FIREWALL_BRACELET, BACKOFF_ANKLET, THERMAL_THROTTLE -> 4;
            default -> 0;
        };
        if (every > 0 && !once(p.id(), 2000 + item.ordinal(), every)) return;
        // Your own guard is out of your own sight: the edge of the screen says where it came from.
        if ((item == Passive.CHECKSUM_RING || item == Passive.FIREWALL_BRACELET) && own(p.id())) {
            EdgeFlash.from(p.b().subtract(p.a()), p.strength());
            return;
        }
        // Most of what reaches out over the ground is drawn on it.
        boolean feet = item == Passive.GRADIENT_DESCENT;
        Effect made = Signs.of(item, p, floor(feet ? p.a().add(0, 0.3, 0) : p.a(), 3));
        if (made != null) add(made);
    }

    private static void spot(int id, @Nullable Passive item, boolean heavy) {
        Minecraft mc = Minecraft.getInstance();
        if (item == null || mc.level == null || !(mc.level.getEntity(id) instanceof Player wearer) || !once(id, item.ordinal(), 3)) return;
        add(new Tiered.Spot(wearer, item, heavy));
    }

    /** How far off its path a new Webhook or Fan-Out missile is drawn: at the worn launcher, when it starts at its owner. An orphan leaves a corpse. */
    private static Vec3 launch(ItemFxPayload p) {
        Minecraft mc = Minecraft.getInstance();
        Passive item = item(p.item());
        if (item != Passive.WEBHOOK && item != Passive.FAN_OUT || mc.level == null || !(mc.level.getEntity(p.other()) instanceof Player owner) || owner.position().distanceToSqr(p.a()) > 9) return Vec3.ZERO;
        WornSpot.At spot = WornSpot.of(owner, item, 1);
        return spot == null ? Vec3.ZERO : spot.pos().subtract(p.a());
    }

    static void add(Effect effect) {
        // One mark of a sort over a head at a time: a new one takes the old one's place.
        if (effect instanceof HeadMarks.Mark mark) mark.replace(LIVE);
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
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI * 2 / 6;
            spawn(FxParticles.FLAME, feet.add(Math.cos(a) * (half + 0.1), 0.1 + RANDOM.nextDouble() * tall * 0.6, Math.sin(a) * (half + 0.1)),
                    0, 0.07 + RANDOM.nextDouble() * 0.06, 0, 0.75f);
        }
        for (int i = 0; i < 2; i++) spawn(FxParticles.EMBER, feet.add(0, tall / 2, 0), jitter(0.18), 0.15 + jitter(0.1), jitter(0.18), 1);
    }

    private static void missileHit(Vec3 at, boolean heavy) {
        if (heavy) {
            add(new Effects.Strike(at));
            spawn(FxParticles.FLASH, at, 0, 0, 0, 2.8f);
            for (int i = 0; i < 10; i++) spawn(FxParticles.SMOKE, at, jitter(0.2), jitter(0.2), jitter(0.2), 2);
            for (int i = 0; i < 16; i++) spawn(FxParticles.SPARK, at, jitter(0.6), jitter(0.6), jitter(0.6), 1.3f);
            for (int i = 0; i < 6; i++) spawn(FxParticles.EMBER, at, jitter(0.25), 0.2 + jitter(0.2), jitter(0.25), 1.6f);
            return;
        }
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
