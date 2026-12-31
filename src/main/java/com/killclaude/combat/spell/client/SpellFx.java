package com.killclaude.combat.spell.client;

import com.killclaude.client.fx.ImpactFx;
import com.killclaude.combat.spell.SpellBoltEntity;
import com.killclaude.combat.spell.SpellItem;
import com.killclaude.combat.spell.client.FxCanvas.Cell;
import com.killclaude.combat.spell.client.FxCanvas.Layer;
import com.killclaude.combat.spell.client.FxCanvas.Palette;
import com.killclaude.combat.spell.client.staff.StaffLooks;
import com.killclaude.combat.spell.client.tome.TomeLooks;
import com.killclaude.combat.spell.client.wand.WandLooks;
import com.killclaude.combat.spell.staff.CuttingEdge;
import com.killclaude.combat.spell.staff.FloatingPoint;
import com.killclaude.combat.spell.staff.SpinLock;
import com.killclaude.combat.spell.tome.Tomes;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.SpellFxPayload.School;
import com.killclaude.net.SpellFxPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Quaternionf;

/**
 * Every spell effect that isn't a flying bolt ({@link BoltFx}): one short-lived object per
 * {@link SpellFxPayload}. Client thread only.
 */
public final class SpellFx {
    private SpellFx() {}

    private static final int MAX = 160;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private static final List<SpellEffect> LIVE = new ArrayList<>();
    private static final FxCanvas CANVAS = new FxCanvas();
    private static ClientLevel level;

    public static void init() {
        KcNetwork.onSpellFx = SpellFx::spawn;
        WandLooks.init();
        StaffLooks.init();
        TomeLooks.init();
        SpellItem.clientTime = () -> {
            ClientLevel now = Minecraft.getInstance().level;
            return now == null ? 0 : now.getGameTime();
        };
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> clear());
        NeoForge.EVENT_BUS.addListener(SpellFx::render);
    }

    private static void clear() {
        LIVE.clear();
        Chunk.LIFTED.clear();
        FxSparks.clear();
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != level) {
            level = mc.level;
            clear();
        }
        if (level == null || mc.isPaused()) return;
        FxSparks.tick();
        LIVE.removeIf(e -> !e.step());
        for (Entity e : level.entitiesForRendering()) if (e instanceof SpellBoltEntity bolt) BoltFx.tick(bolt);
    }

    private static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER || level == null) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        // After the clouds: they don't write depth, so anything drawn before them ends up behind.
        Vec3 eye = event.getCamera().getPosition();
        PoseStack pose = new PoseStack();
        pose.translate(-eye.x, -eye.y, -eye.z);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        for (SpellEffect e : LIVE) e.blocks(pose, buffers, partial);
        buffers.endBatch();
        CANVAS.begin(event.getCamera());
        for (SpellEffect e : LIVE) e.draw(CANVAS, partial);
        for (Entity e : level.entitiesForRendering()) if (e instanceof SpellBoltEntity bolt) BoltFx.draw(CANVAS, bolt, partial);
        FxSparks.draw(CANVAS, partial);
        CANVAS.end();
    }

    private static void spawn(SpellFxPayload p) {
        if (Minecraft.getInstance().level == null) return;
        Function<SpellFxPayload, SpellEffect> own = p.shape() == SpellFxPayload.Shape.CUSTOM ? SpellLooks.effect(p.look()) : null;
        if (p.shape() == SpellFxPayload.Shape.CUSTOM && own == null) return;
        if (LIVE.size() >= MAX) LIVE.remove(0);
        LIVE.add(switch (p.shape()) {
            case CAST -> new Cast(p);
            case MARK -> new Mark(p);
            case ARC -> new Arc(p);
            case STRIKE -> new Strike(p);
            case HIT -> new Hit(p);
            case BLAST -> new Blast(p);
            case METEOR -> new Meteor(p);
            case SPIKES -> new Spikes(p);
            case HOLE -> new Hole(p);
            case BEAM -> new Beam(p);
            case RING -> new Ring(p);
            case STREAK -> new Streak(p);
            case LIFT, HURL -> new Chunk(p);
            case WALL -> new Wall(p);
            case FLOAT -> new Hover(p);
            case BREATH -> new Breath(p);
            case PILLARS -> new Pillars(p);
            case SWEEP -> new Sweep(p);
            case TORNADO -> new Twister(p);
            case CUSTOM -> own.apply(p);
        });
    }

    /** Shakes the camera, less with distance. */
    private static void shake(Vec3 at, float degrees, double reach, int ticks) {
        double d = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(at);
        if (d < reach) ImpactFx.kick((float) (degrees * (1 - d / reach)), ticks);
    }

    /** Where a caster's casting hand is on screen, first person or not. Null when they are out of sight. */
    public static Vec3 hand(int caster, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getEntity(caster) instanceof LivingEntity e)) return null;
        Vec3 look = e.getViewVector(partial);
        if (e == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson()) {
            Camera camera = mc.gameRenderer.getMainCamera();
            return camera.getPosition().add(new Vec3(camera.getLookVector()).scale(0.95)).subtract(new Vec3(camera.getLeftVector()).scale(0.42))
                    .subtract(new Vec3(camera.getUpVector()).scale(0.26));
        }
        Vec3 side = new Vec3(-look.z, 0, look.x);
        side = side.lengthSqr() < 1e-6 ? Vec3.ZERO : side.normalize();
        return e.getPosition(partial).add(0, e.getBbHeight() * 0.72, 0).add(look.scale(0.7)).add(side.scale(0.35));
    }

    private static float easeOut(float t) {
        t = 1 - Mth.clamp(t, 0, 1);
        return 1 - t * t * t;
    }

    // --- casting --------------------------------------------------------------------------------

    /** A rune circle and a burst turning against each other in front of the hand, with motes drawn in. */
    private static final class Cast extends SpellEffect {
        Cast(SpellFxPayload p) {
            super(p, p.ticks());
        }

        @Override
        protected void tick() {
            Vec3 at = hand(p.caster(), 1);
            if (at != null && age < 10) {
                FxSparks.add(Layer.ADD, Cell.STAR, at.add(FxSparks.any().scale(0.5)), Vec3.ZERO, 0.05, 6, c.core(), c.body()).toward(at);
            }
        }

        @Override
        protected void draw(FxCanvas g, float partial) {
            Vec3 at = hand(p.caster(), partial);
            if (at == null) return;
            Entity caster = Minecraft.getInstance().level.getEntity(p.caster());
            Vec3 look = caster.getViewVector(partial);
            Vec3 x = look.cross(Math.abs(look.y) > 0.95 ? new Vec3(1, 0, 0) : UP).normalize();
            Vec3 y = look.cross(x);
            float in = easeOut((age + partial) / 5f), out = Math.min(1, (life + 1 - age - partial) / 4f);
            // Small and see-through in your own face, full size on anyone else.
            boolean own = caster == Minecraft.getInstance().getCameraEntity() && Minecraft.getInstance().options.getCameraType().isFirstPerson();
            double half = p.size() * (own ? 0.30 : 0.6) * in;
            float a = out * (own ? 0.8f : 1f);
            double turn = (age + partial) * 0.12;
            Vec3 ahead = at.add(look.scale(own ? 0.35 : 0.25));
            g.plane(Layer.ALPHA, c.rune(), ahead, x, y, half * 1.03, turn, c.edge(), a * 0.8f);
            g.plane(Layer.ADD, c.rune(), ahead, x, y, half, turn, c.body(), a);
            g.plane(Layer.ADD, Cell.STAR, ahead.add(look.scale(0.18)), x, y, half * 0.45, -turn * 1.7, c.core(), a);
            g.light(ahead, half * 0.55, c, a * 0.35f);
        }
    }

    /** The rune circle on the floor where a spell will land. */
    private static final class Mark extends SpellEffect {
        Mark(SpellFxPayload p) {
            super(p, p.ticks() + 5);
        }

        @Override
        protected void draw(FxCanvas g, float partial) {
            float in = easeOut((age + partial) / 5f), out = Math.min(1, (life + 1 - age - partial) / 5f);
            Vec3 at = p.a().add(0, 0.05, 0);
            double turn = (age + partial) * 0.05;
            g.floor(Layer.ALPHA, c.rune(), at, p.size() * in * 1.02, turn, c.edge(), out * 0.95f);
            g.floor(Layer.ADD, c.rune(), at.add(0, 0.01, 0), p.size() * in, turn, c.body(), out);
            // A second circle closes in: when it reaches the middle, it lands.
            double closing = p.size() * Math.max(0.1, 1.5 - 1.4 * Math.min(1, (age + partial) / Math.max(1, p.ticks())));
            g.floor(Layer.ADD, Cell.WAVE, at.add(0, 0.02, 0), closing, 0, c.body(), out * 0.45f);
        }
    }

    // --- lightning ------------------------------------------------------------------------------

    private static final class Arc extends SpellEffect {
        Arc(SpellFxPayload p) {
            super(p, p.ticks());
            for (int i = 0; i < 8; i++) {
                FxSparks.add(Layer.ADD, Cell.GLOW, p.b(), FxSparks.any().scale(FxSparks.range(0.1, 0.35)), 0.06, 8, c.core(), c.body()).gravity(0.02).streak();
            }
        }

        @Override
        protected void draw(FxCanvas g, float partial) {
            Vec3 from = p.caster() >= 0 ? hand(p.caster(), partial) : p.a();
            if (from == null) return;
            float a = 1 - t(partial) * t(partial);
            g.lightning(from, p.b(), 0.07 * p.size(), seed + age / 2, 2, c, a);
            g.light(p.b(), 0.7 * p.size(), c, a);
        }
    }

    /** Thunderstrike landing. */
    private static final class Strike extends SpellEffect {
        Strike(SpellFxPayload p) {
            super(p, p.ticks());
            shake(p.b(), 3.2f, 28, 3);
            for (int i = 0; i < 46; i++) {
                Vec3 out = FxSparks.any();
                Vec3 v = new Vec3(out.x, Math.abs(out.y) * 0.9 + 0.15, out.z).scale(FxSparks.range(0.25, 0.85));
                FxSparks.add(Layer.ADD, Cell.GLOW, p.b().add(0, 0.2, 0), v, FxSparks.range(0.06, 0.13), 12 + i % 9, c.core(), c.body()).gravity(0.05).streak();
            }
            for (int i = 0; i < 14; i++) {
                double a = i * Math.PI * 2 / 14;
                FxSparks.add(Layer.ALPHA, Cell.SMOKE, p.b().add(0, 0.2, 0), new Vec3(Math.cos(a), 0.12, Math.sin(a)).scale(FxSparks.range(0.2, 0.4)), 0.4, 22,
                        0x9FD8DA, 0x5B6E78).grow(2.4).alpha(0.4f);
            }
        }

        @Override
        protected void draw(FxCanvas g, float partial) {
            float t = t(partial), fade = 1 - t * t;
            Vec3 floor = p.b().add(0, 0.06, 0);
            // It strikes twice: a flash, a dip, a second flash.
            float flash = age < 3 || age == 5 || age == 6 ? 1 : 0.45f;
            for (int i = 0; i < 3; i++) {
                double lean = i == 0 ? 0 : 2.2;
                double turn = seed + i * 2.1;
                g.lightning(p.a().add(Math.cos(turn) * lean, 0, Math.sin(turn) * lean), p.b(), i == 0 ? 0.30 : 0.13, seed + i * 31 + age / 2, i == 0 ? 5 : 2, c, fade * flash);
            }
            // The column of light, and arcs crawling out over the floor.
            g.strip(Layer.ADD, Cell.BEAM, p.a(), p.b(), 1.1, 1.6, c.body(), fade * flash * 0.35f, c.core(), fade * flash * 0.7f);
            for (int i = 0; i < 7; i++) {
                double turn = seed * 0.7 + i * Math.PI * 2 / 7 + age / 3 * 0.4;
                Vec3 out = floor.add(Math.cos(turn) * p.size(), 0.1, Math.sin(turn) * p.size());
                g.lightning(floor.add(0, 0.15, 0), out, 0.07, seed + i * 7 + age / 2, 1, c, fade);
            }
            float wave = easeOut(t * 1.6f);
            g.floor(Layer.ALPHA, Cell.CRACKS, floor, p.size() * 0.9, seed, 0x0A2C3A, fade * 0.8f);
            g.floor(Layer.ALPHA, Cell.WAVE, floor.add(0, 0.02, 0), p.size() * 1.35 * wave, 0, c.edge(), (1 - wave) * 1.6f);
            g.floor(Layer.ADD, Cell.WAVE, floor.add(0, 0.03, 0), p.size() * 1.3 * wave, 0, c.core(), (1 - wave) * 1.8f);
            g.light(p.b().add(0, 0.8, 0), p.size() * 1.1, c, fade * flash);
        }
    }

    // --- hits and explosions --------------------------------------------------------------------

    private static final class Hit extends SpellEffect {
        private final boolean atHand;

        Hit(SpellFxPayload p) {
            super(p, 6);
            atHand = p.a().equals(Vec3.ZERO);
            Vec3 at = atHand ? hand(p.caster(), 1) : p.a();
            if (at == null) return;
            int n = atHand ? 4 : 12;
            for (int i = 0; i < n; i++) {
                Vec3 v = (atHand ? p.b().scale(0.7) : p.b().scale(-0.5)).add(FxSparks.any().scale(0.8)).scale(FxSparks.range(0.12, 0.4) * (0.6 + p.size()));
                if (p.school() == School.FROST) {
                    FxSparks.add(Layer.ALPHA, Cell.ICE, at, v, 0.05 * (0.7 + p.size()), 12 + i % 5, c.core(), c.body()).gravity(0.04);
                } else {
                    FxSparks.add(Layer.ADD, Cell.GLOW, at, v, 0.07 * (0.5 + p.size()), 8 + i % 5, c.core(), c.body()).gravity(0.02).streak();
                }
            }
        }

        @Override
        protected void draw(FxCanvas g, float partial) {
            Vec3 at = atHand ? hand(p.caster(), partial) : p.a();
            if (at == null) return;
            float t = t(partial), out = easeOut(t);
            double size = p.size() * (atHand ? 0.6 : 1); // a wand does this several times a second, in your face
            g.light(at, size * (1 + out), c, 1 - t);
            g.sprite(Layer.ADD, Cell.STAR, at, size * (1.6 - t), seed, c.core(), 1 - t);
            if (!atHand) g.sprite(Layer.ADD, Cell.WAVE, at, p.size() * 1.6 * out, 0, c.body(), 1 - out);
            if (!atHand && p.school() == School.SHOCK) {
                for (int i = 0; i < 3; i++) {
                    double a = seed + i * 2.1;
                    Vec3 off = g.left.scale(Math.cos(a)).add(g.up.scale(Math.sin(a))).scale(p.size() * 1.7);
                    g.lightning(at, at.add(off), 0.035, seed + i + age / 2, 0, c, 1 - t);
                }
            }
        }
    }

    /** Fireball, meteor impact, and the black hole letting go. */
    private static final class Blast extends SpellEffect {
        Blast(SpellFxPayload p) {
            // The dark moon bursts dark.
            super(p, p.size() > 3.5f ? 20 : 12, p.school() == School.NIGHT ? new Palette(0x8E9AAE, 0x3C4658, 0x0B0E15, Cell.RUNE_VOID) : Palette.of(p.school()));
            double r = p.size();
            boolean fire = p.school() == School.FIRE;
            boolean big = r > 3.5;
            shake(p.a(), big ? 4f : 1.1f, r * 6, big ? 5 : 1);
            for (int i = 0; i < r * 14; i++) {
                Vec3 out = FxSparks.any();
                Vec3 v = new Vec3(out.x, out.y * 0.7 + 0.35, out.z).scale(r * FxSparks.range(0.06, 0.2));
                FxSparks.add(Layer.ADD, Cell.GLOW, p.a(), v, FxSparks.range(0.05, 0.13), 14 + i % 14, c.core(), fire ? 0xFF4A1C : c.body()).gravity(0.035).streak();
            }
            for (int i = 0; i < r * 5; i++) {
                Vec3 out = FxSparks.any();
                Vec3 v = new Vec3(out.x, Math.abs(out.y) * 0.8, out.z).scale(r * FxSparks.range(0.05, 0.13));
                FxSparks.add(Layer.ALPHA, Cell.SMOKE, p.a(), v, r * 0.13, 20 + i % 16, fire ? 0x5A3A30 : c.edge(), fire ? 0x2B2628 : 0x2A0818)
                        .grow(2.4).alpha(0.42f).gravity(-0.004);
                for (int k = 0; k < 3; k++) {
                    FxSparks.add(Layer.ALPHA, Cell.flame(i + k), p.a().add(FxSparks.any().scale(r * 0.15)), v.add(FxSparks.any().scale(r * 0.05)), r * 0.09, 8 + (i + k * 3) % 9,
                            c.core(), c.edge()).burning(c.body()).grow(1.4).alpha(0.85f);
                }
            }
            if (big && p.school() == School.EARTH) {
                for (int i = 0; i < 26; i++) {
                    Vec3 out = FxSparks.any();
                    FxSparks.add(Layer.ALPHA, Cell.ROCK, p.a(), new Vec3(out.x * 0.5, 0.3 + Math.abs(out.y) * 0.5, out.z * 0.5), FxSparks.range(0.12, 0.32), 32, 0xC9BFAE, 0x6E655A).gravity(0.055).drag(0.97);
                }
            }
            if (big && fire) {
                for (int i = 0; i < 16; i++) {
                    Vec3 out = FxSparks.any();
                    FxSparks.add(Layer.ALPHA, Cell.ROCK, p.a(), new Vec3(out.x * 0.5, 0.35 + Math.abs(out.y) * 0.5, out.z * 0.5), FxSparks.range(0.1, 0.28), 30,
                            0xFFB08A, 0x5C4038).gravity(0.055).drag(0.97);
                }
            }
        }

        @Override
        protected void draw(FxCanvas g, float partial) {
            float t = t(partial), out = easeOut(t * 1.5f);
            double r = p.size();
            // The ball: dark rim, body, hot middle, each gone a little sooner than the last.
            float ball = Math.max(0, 1 - t * 2.1f);
            for (int i = 0; i < 6; i++) {
                double a = seed + i * 1.05;
                Vec3 off = g.left.scale(Math.cos(a)).add(g.up.scale(Math.sin(a))).scale(r * 0.38 * out);
                g.sprite(Layer.ALPHA, Cell.SMOKE, p.a().add(off), r * 0.62 * out, a + t, i % 2 == 0 ? c.edge() : c.body(), ball);
            }
            g.sprite(Layer.ALPHA, Cell.SMOKE, p.a(), r * 0.55 * out, seed, c.core(), ball * ball);
            g.sprite(Layer.ADD, Cell.GLOW, p.a(), r * 1.35, 0, c.body(), Math.max(0, 0.65f - t));
            if (t < 0.25f) g.sprite(Layer.ADD, Cell.STAR, p.a(), r * 2.2 * (1 - t * 2), seed, c.core(), 1 - t * 4);
            // Shockwaves: one on the floor, one facing you.
            float gone = 1 - out;
            g.floor(Layer.ALPHA, Cell.WAVE, p.a().subtract(0, 0.4, 0), r * 1.25 * out, 0, c.edge(), gone * 1.5f);
            g.floor(Layer.ADD, Cell.WAVE, p.a().subtract(0, 0.38, 0), r * 1.2 * out, 0, c.core(), gone * 1.6f);
            g.sprite(Layer.ADD, Cell.WAVE, p.a(), r * out, 0, c.body(), gone);
            if (r > 3.5 && (p.school() == School.FIRE || p.school() == School.EARTH)) g.floor(Layer.ALPHA, Cell.CRACKS, p.a().subtract(0, 0.52, 0), r * 0.8, seed, 0x2A0F0A, 1 - t);
        }
    }

    // --- fire -----------------------------------------------------------------------------------

    private static final class Meteor extends SpellEffect {
        Meteor(SpellFxPayload p) {
            super(p, p.ticks());
        }

        private Vec3 at(float time) {
            float t = Mth.clamp(time / p.ticks(), 0, 1);
            return p.a().lerp(p.b(), t * t * 0.6 + t * 0.4); // speeds up as it falls
        }

        @Override
        protected void tick() {
            Vec3 at = at(age);
            Vec3 back = p.a().subtract(p.b()).normalize();
            for (int i = 0; i < 7; i++) {
                Vec3 v = back.scale(FxSparks.range(0.05, 0.3)).add(FxSparks.any().scale(0.09));
                Vec3 from = at.add(FxSparks.any().scale(0.7));
                FxSparks.add(Layer.ALPHA, Cell.flame(i), from, v, 0.8, 9 + i, c.core(), c.edge()).burning(c.body());
                FxSparks.add(Layer.ALPHA, Cell.SMOKE, from.add(back), v, 0.6, 24 + i, 0x6A3E30, 0x241F22).grow(2.2).alpha(0.5f);
                FxSparks.add(Layer.ADD, Cell.GLOW, from, v.scale(2), 0.1, 16, c.core(), 0xFF4A1C).streak();
            }
        }

        @Override
        protected void draw(FxCanvas g, float partial) {
            Vec3 at = at(age + partial);
            Vec3 back = p.a().subtract(p.b()).normalize();
            double r = p.size(), spin = (age + partial) * 0.35;
            // A tumbling rock from three crossed crystals.
            for (int i = 0; i < 3; i++) {
                Vec3 axis = new Vec3(Math.cos(spin + i * 2.1), Math.sin(spin * 0.7 + i), Math.sin(spin + i * 2.1)).normalize().scale(r * 0.75);
                g.crystal(Cell.ROCK, at.subtract(axis), at.add(axis), r * 0.52, 0xB4553A, 0xFFC08A);
            }
            g.strip(Layer.ALPHA, Cell.BEAM, at, at.add(back.scale(6)), r * 1.15, r * 0.3, c.edge(), 0.8f, c.edge(), 0);
            g.strip(Layer.ADD, Cell.BEAM, at, at.add(back.scale(5)), r * 0.85, r * 0.15, c.body(), 0.9f, c.edge(), 0);
            g.sprite(Layer.ADD, Cell.GLOW, at, r * 2.4, 0, c.body(), 0.75f);
        }
    }

    // --- earth ----------------------------------------------------------------------------------

    /** What the ground is made of there, three by three and two deep: first it rises, then it is thrown. */
    private static final class Chunk extends SpellEffect {
        private record Piece(Vec3 off, BlockState state) {}

        private static final Map<Integer, List<Piece>> LIFTED = new HashMap<>();
        private final boolean up;
        private final List<Piece> pieces;

        Chunk(SpellFxPayload p) {
            super(p, p.ticks() - 1);
            up = p.shape() == SpellFxPayload.Shape.LIFT;
            if (up) {
                pieces = new ArrayList<>();
                BlockPos floor = BlockPos.containing(p.a().subtract(0, 0.3, 0));
                for (BlockPos at : BlockPos.betweenClosed(floor.offset(-1, -1, -1), floor.offset(1, 0, 1))) {
                    BlockState state = level.getBlockState(at);
                    BlockPos off = at.subtract(floor);
                    // Rounder than a box, and smaller below.
                    boolean corner = off.getX() != 0 && off.getZ() != 0, below = off.getY() < 0 && (off.getX() != 0 || off.getZ() != 0);
                    if (!corner && !below && state.getRenderShape() == RenderShape.MODEL) pieces.add(new Piece(new Vec3(off.getX(), off.getY(), off.getZ()), state));
                }
                if (pieces.isEmpty()) pieces.add(new Piece(Vec3.ZERO, Blocks.STONE.defaultBlockState()));
                LIFTED.put(p.caster(), pieces);
                shake(p.a(), 1.5f, 16, 6);
            } else {
                List<Piece> mine = LIFTED.remove(p.caster());
                pieces = mine == null ? List.of(new Piece(Vec3.ZERO, Blocks.STONE.defaultBlockState())) : mine;
            }
        }

        private Vec3 at(float time) {
            float t = Mth.clamp(time / p.ticks(), 0, 1);
            if (up) return p.a().lerp(p.b(), easeOut(t));
            return p.a().lerp(p.b(), t).add(0, Math.sin(t * Math.PI) * p.a().distanceTo(p.b()) * 0.1, 0);
        }

        @Override
        protected void tick() {
            Vec3 at = at(age);
            for (int i = 0; i < 3; i++) {
                FxSparks.add(Layer.ALPHA, Cell.ROCK, at.add(FxSparks.any().scale(1.1)), new Vec3(0, -0.05, 0), FxSparks.range(0.05, 0.12), 16, 0xC9BFAE, 0x6E655A).gravity(0.04);
                FxSparks.add(Layer.ALPHA, Cell.SMOKE, at.add(FxSparks.any()), FxSparks.any().scale(0.05), 0.4, 14 + i, 0xCFC4AE, 0x82786A).grow(2).alpha(0.35f);
            }
        }

        @Override
        protected void draw(FxCanvas g, float partial) {
            float time = age + partial;
            if (up) g.light(p.a().add(0, 0.2, 0), 1.6 * (1 - time / p.ticks()), c, 0.6f);
        }

        @Override
        protected void blocks(PoseStack pose, MultiBufferSource buffers, float partial) {
            float time = age + partial, t = Mth.clamp(time / p.ticks(), 0, 1);
            Vec3 at = at(time);
            int light = LevelRenderer.getLightColor(level, BlockPos.containing(at));
            Vec3 way = p.b().subtract(p.a()).multiply(1, 0, 1);
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            // It wobbles as it comes up and tumbles once it flies.
            if (up) pose.mulPose(Axis.YP.rotationDegrees(t * 25));
            else if (way.lengthSqr() > 1e-4) pose.mulPose(new Quaternionf().rotateAxis(t * 5, (float) way.z, 0, (float) -way.x).rotateY(25 * Mth.DEG_TO_RAD));
            for (Piece piece : pieces) {
                pose.pushPose();
                // The first tick it still lies in the ground.
                pose.translate(piece.off.x * 0.97 - 0.5, piece.off.y * 0.97 - (up ? 1 - 0.5 * t : 0.5), piece.off.z * 0.97 - 0.5);
                Minecraft.getInstance().getBlockRenderer().renderSingleBlock(piece.state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
            pose.popPose();
        }
    }

    // --- the firewall ---------------------------------------------------------------------------

    /** Bright posts, rows that climb, and see-through in between, so that one still sees whom to shoot. */
    private static final class Wall extends SpellEffect {
        Wall(SpellFxPayload p) {
            super(p, p.ticks());
        }

        @Override
        protected void tick() {
            Vec3 along = p.b().subtract(p.a());
            for (int i = 0; i < 3; i++) {
                Vec3 at = p.a().add(along.scale(FxSparks.range(0, 1)));
                FxSparks.add(Layer.ADD, Cell.flame(i + age), at.add(0, 0.2, 0), new Vec3(0, FxSparks.range(0.05, 0.14), 0), 0.24, 16, c.core(), c.body());
            }
        }

        @Override
        protected void draw(FxCanvas g, float partial) {
            float time = age + partial, left = life + 1 - time;
            // Up at once, and it flickers before it goes.
            float a = Math.min(1, time / 4) * (left < 24 && (int) (left / 3) % 2 == 0 ? 0.4f : 1);
            Vec3 along = p.b().subtract(p.a());
            Vec3 up = new Vec3(0, p.size() * easeOut(time / 6), 0);
            int posts = Math.max(1, (int) Math.round(along.length()));
            g.quad(Layer.ALPHA, Cell.WHITE, p.a(), p.b(), p.b().add(up), p.a().add(up), c.edge(), 0.45f * a, c.edge(), 0.12f * a);
            for (int i = 0; i <= posts; i++) {
                Vec3 at = p.a().add(along.scale(i / (double) posts));
                boolean end = i == 0 || i == posts;
                g.strip(Layer.ADD, Cell.WHITE, at, at.add(up), end ? 0.09 : 0.03, end ? 0.09 : 0.03, c.body(), a * (end ? 1 : 0.7f), c.body(), a * (end ? 1 : 0.35f));
            }
            for (int i = 0; i < 4; i++) {
                float k = (i + time / 24f) % 4 / 4;
                Vec3 at = up.scale(k);
                g.strip(Layer.ADD, Cell.WHITE, p.a().add(at), p.b().add(at), 0.035, 0.035, c.body(), a * (1 - k) * 0.9f, c.body(), a * (1 - k) * 0.9f);
            }
            g.strip(Layer.ADD, Cell.BEAM, p.a().add(0, 0.08, 0), p.b().add(0, 0.08, 0), 0.35, 0.35, c.body(), a, c.body(), a);
            Vec3 mid = p.a().add(along.scale(0.5)).add(up.scale(0.55)), x = along.normalize();
            g.plane(Layer.ADD, c.rune(), mid, x, new Vec3(0, 1, 0), 0.7, time * 0.02, c.body(), a * 0.35f);
        }
    }

    // --- frost ----------------------------------------------------------------------------------

    /** One row of crystals of an Ice Wave. */
    private static final class Spikes extends SpellEffect {
        private record Crystal(Vec3 base, Vec3 tip, double half, int delay) {}

        private final List<Crystal> crystals = new ArrayList<>();

        Spikes(SpellFxPayload p) {
            super(p, p.ticks());
            Vec3 side = new Vec3(-p.b().z, 0, p.b().x);
            for (int i = 0; i < 5; i++) {
                double across = (i - 2) * 0.62 + FxSparks.range(-0.2, 0.2);
                double tall = p.size() * (1.1 - Math.abs(i - 2) * 0.24) * FxSparks.range(0.75, 1.2);
                Vec3 base = p.a().add(side.scale(across)).add(p.b().scale(FxSparks.range(-0.4, 0.4))).subtract(0, 0.25, 0);
                Vec3 lean = p.b().scale(0.45).add(side.scale(across * 0.42)).add(UP).normalize();
                crystals.add(new Crystal(base, base.add(lean.scale(tall)), 0.13 + tall * 0.09, Math.abs(i - 2) / 2));
            }
            for (int i = 0; i < 9; i++) {
                Vec3 at = p.a().add(side.scale(FxSparks.range(-1.4, 1.4)));
                FxSparks.add(Layer.ALPHA, Cell.SMOKE, at, new Vec3(0, FxSparks.range(0.02, 0.1), 0).add(p.b().scale(0.08)), 0.35, 16 + i, 0xF2FBFF, 0xA8D8F5).grow(2).alpha(0.4f);
                FxSparks.add(Layer.ALPHA, Cell.ICE, at, FxSparks.any().scale(0.15).add(0, 0.25, 0), 0.07, 14 + i, c.core(), c.body()).gravity(0.035);
            }
            shake(p.a(), 0.8f, 10, 1);
        }

        @Override
        protected void tick() {
            if (age != life - 3) return;
            for (Crystal k : crystals) {
                for (int i = 0; i < 5; i++) {
                    FxSparks.add(Layer.ALPHA, Cell.ICE, k.base.lerp(k.tip, FxSparks.RANDOM.nextDouble()), FxSparks.any().scale(0.12), 0.11, 14 + i, c.core(), c.body()).gravity(0.03);
                }
            }
        }

        @Override
        protected void draw(FxCanvas g, float partial) {
            float time = age + partial, left = life - 2 - time;
            if (left > 0) {
                for (Crystal k : crystals) {
                    float grow = Mth.clamp((time - k.delay) / 3f, 0, 1);
                    if (grow <= 0) continue;
                    double tall = grow < 1 ? grow * 1.18 : 1 + 0.18 * Math.max(0, 1 - (time - k.delay - 3) / 2);
                    g.crystal(Cell.ICE, k.base, k.base.lerp(k.tip, tall), k.half * (0.5 + 0.5 * grow), 0x4E9BE6, 0xF4FCFF);
                }
            }
            float flash = Math.max(0, 1 - time / 7f);
            g.light(p.a().add(0, 0.6, 0), p.size() * 0.9, c, flash);
            g.floor(Layer.ALPHA, Cell.CRACKS, p.a().add(0, 0.04, 0), 1.7, seed, 0xE9F8FF, Mth.clamp(left / 8, 0, 0.7f));
        }
    }

    // --- the books ------------------------------------------------------------------------------

    private static final class Hole extends SpellEffect {
        Hole(SpellFxPayload p) {
            super(p, p.ticks());
            shake(p.a(), 1.5f, 24, 4);
        }

        @Override
        protected void tick() {
            if (age > life - 8) return;
            for (int i = 0; i < 9; i++) {
                Vec3 out = FxSparks.any();
                Vec3 at = p.a().add(new Vec3(out.x, out.y * 0.45, out.z).scale(p.size() * FxSparks.range(0.45, 1)));
                FxSparks.add(i < 5 ? Layer.ADD : Layer.ALPHA, Cell.GLOW, at, Vec3.ZERO, 0.11, 26, c.body(), i < 5 ? c.core() : c.edge()).toward(p.a()).streak();
            }
        }

        @Override
        protected void draw(FxCanvas g, float partial) {
            float time = age + partial;
            float in = easeOut(time / 8f);
            // Swells, then snaps shut just before the burst.
            float shut = Mth.clamp((life + 1 - time) / 5f, 0, 1);
            double r = p.size() * 0.19 * in * (1 + 0.05 * Math.sin(time * 0.9)) * (0.15 + 0.85 * shut);
            double tilt = 0.42;
            Vec3 x = new Vec3(1, 0, 0), y = new Vec3(0, Math.sin(tilt), Math.cos(tilt));
            g.sprite(Layer.ALPHA, Cell.GLOW, p.a(), r * 3.2, 0, 0x1C0211, 0.5f);
            // The disc: turning fast inside, slower outside. The hole hides its far side.
            g.plane(Layer.ALPHA, Cell.SWIRL, p.a(), x, y, r * 3.5, -time * 0.16, c.edge(), 0.95f);
            g.plane(Layer.ADD, Cell.SWIRL, p.a(), x, y, r * 3.2, -time * 0.24, c.body(), 1);
            g.plane(Layer.ADD, Cell.SWIRL, p.a(), x, y, r * 2.5, -time * 0.42, c.core(), 0.9f);
            g.ball(p.a(), r, 0x050006);
            // The light bent round its edge.
            g.sprite(Layer.ADD, Cell.WAVE, p.a(), r * 1.38, 0, c.core(), 0.95f);
            g.sprite(Layer.ADD, Cell.GLOW, p.a(), r * 3, 0, c.edge(), 0.35f);
            // Rings falling in along the floor show how far it reaches.
            for (int i = 0; i < 2; i++) {
                float k = 1 - (time / 22f + i * 0.5f) % 1;
                g.floor(Layer.ALPHA, Cell.WAVE, p.b().add(0, 0.05 + i * 0.01, 0), p.size() * k * 1.1, 0, c.body(), Math.min(1, (1 - k) * 3) * 0.55f * shut);
            }
        }
    }

    private static final class Beam extends SpellEffect {
        Beam(SpellFxPayload p) {
            super(p, p.ticks());
        }

        private Entity caster() {
            Entity e = Minecraft.getInstance().level.getEntity(p.caster());
            return e instanceof LivingEntity l && l.isAlive() && l.getMainHandItem().is(Tomes.BOOK_OF_FULL_ATTENTION.get()) ? e : null;
        }

        private Vec3 end(Entity caster, float partial) {
            Vec3 eye = caster.getEyePosition(partial);
            Vec3 far = eye.add(caster.getViewVector(partial).scale(p.size()));
            HitResult hit = caster.level().clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
            return hit.getType() == HitResult.Type.MISS ? far : com.killclaude.physics.SableBridge.toWorld(caster.level(), hit.getLocation());
        }

        @Override
        protected void tick() {
            Entity caster = caster();
            if (caster == null) {
                life = Math.min(life, age); // the caster let go of the book: over
                return;
            }
            Vec3 end = end(caster, 1), from = hand(p.caster(), 1);
            if (from == null) return;
            Vec3 back = from.subtract(end).normalize();
            for (int i = 0; i < 7; i++) {
                FxSparks.add(Layer.ADD, Cell.GLOW, end, back.scale(0.35).add(FxSparks.any().scale(0.45)), 0.13, 12 + i, c.core(), c.body()).gravity(0.03).streak();
            }
            FxSparks.add(Layer.ALPHA, Cell.SMOKE, end, back.scale(0.1).add(0, 0.05, 0), 0.5, 18, 0xD8FFF8, 0x4C8F8A).grow(2.2).alpha(0.4f);
            shake(caster.position(), 0.7f, 12, 1);
        }

        @Override
        protected void draw(FxCanvas g, float partial) {
            Entity caster = caster();
            Vec3 from = hand(p.caster(), partial);
            if (caster == null || from == null) return;
            Vec3 end = end(caster, partial);
            Vec3 dir = end.subtract(from);
            double length = dir.length();
            if (length < 0.3) return;
            dir = dir.scale(1 / length);
            float time = age + partial;
            float width = Math.min(1, time / 3f) * Math.min(1, (life + 1 - time) / 5f) * (1 + 0.07f * Mth.sin(time * 2.3f));
            // It opens up over the first few blocks, so it never fills the caster's own view.
            Vec3 open = from.add(dir.scale(Math.min(length * 0.6, 9)));
            beam(g, from, open, 0.05 * width, 0.75 * width);
            beam(g, open, end, 0.75 * width, 0.75 * width);
            // Rings running down it, and lightning wound around it.
            Vec3 x = dir.cross(Math.abs(dir.y) > 0.95 ? new Vec3(1, 0, 0) : UP).normalize(), y = dir.cross(x);
            for (double d = 3 + time * 1.3 % 3.2; d < length; d += 3.2) {
                double open01 = Math.min(1, d / 10);
                g.plane(Layer.ADD, Cell.WAVE, from.add(dir.scale(d)), x, y, 1.15 * width * open01, 0, c.body(), 0.75f);
            }
            for (int i = 0; i < 2; i++) {
                Vec3 off = x.scale(Math.cos(time * 0.5 + i * Math.PI)).add(y.scale(Math.sin(time * 0.5 + i * Math.PI))).scale(0.55 * width);
                g.lightning(from.add(dir.scale(Math.min(5, length * 0.5))).add(off), end.add(off), 0.05, seed + i * 9 + age / 2, 1, c, 0.9f);
            }
            g.light(end, 2.3 * width, c, 1);
            g.sprite(Layer.ADD, Cell.STAR, end, 2.6 * width, time * 0.3, c.core(), 0.9f);
        }

        private void beam(FxCanvas g, Vec3 a, Vec3 b, double wa, double wb) {
            g.strip(Layer.ALPHA, Cell.BEAM, a, b, wa * 2.0, wb * 2.0, c.edge(), 0.7f, c.edge(), 0.7f);
            g.strip(Layer.ADD, Cell.BEAM, a, b, wa * 1.5, wb * 1.5, c.body(), 0.9f, c.body(), 0.9f);
            g.strip(Layer.ALPHA, Cell.BEAM, a, b, wa * 0.8, wb * 0.8, c.core(), 1, c.core(), 1);
            g.strip(Layer.ALPHA, Cell.WHITE, a, b, wa * 0.3, wb * 0.3, c.core(), 1, c.core(), 1);
        }
    }

    // --- weight ---------------------------------------------------------------------------------

    /** Rounding Error: a circle where nothing weighs anything. Pieces of the floor drift up, hang, and are thrown back down. */
    private static final class Hover extends SpellEffect {
        private record Piece(Vec3 at, BlockState state, double high, double spin, float size) {}

        private static final int FALL = 3;
        private final List<Piece> pieces = new ArrayList<>();

        Hover(SpellFxPayload p) {
            super(p, p.ticks() + FALL);
            for (int i = 0; i < 14; i++) {
                double turn = i * 2.4, out = p.size() * 0.92 * Math.sqrt((i + 0.5) / 14);
                Vec3 at = p.a().add(Math.cos(turn) * out, 0, Math.sin(turn) * out);
                BlockState state = level.getBlockState(BlockPos.containing(at.x, p.a().y - 0.3, at.z));
                if (state.getRenderShape() != RenderShape.MODEL) continue;
                pieces.add(new Piece(at, state, FxSparks.range(1.2, 4.6), FxSparks.range(-2, 2), (float) FxSparks.range(0.3, 0.7)));
            }
            shake(p.a(), 1.2f, 20, 8);
        }

        /** How far up the hold is by now: 0 on the floor, 1 where things hang, and 0 again when it is over. */
        private float up(float time) {
            if (time > p.ticks()) {
                float fall = (time - p.ticks()) / FALL;
                return Math.max(0, 1 - fall * fall);
            }
            return easeOut(time / (p.ticks() * 0.7f));
        }

        @Override
        protected void tick() {
            if (age > p.ticks()) return;
            for (int i = 0; i < 5; i++) {
                double turn = FxSparks.range(0, Math.PI * 2), out = p.size() * Math.sqrt(FxSparks.RANDOM.nextDouble());
                Vec3 at = p.a().add(Math.cos(turn) * out, FxSparks.range(0, 1.5), Math.sin(turn) * out);
                FxSparks.add(Layer.ADD, Cell.GLOW, at, new Vec3(0, FxSparks.range(0.1, 0.25), 0), 0.08, 18, c.core(), c.body()).drag(1).streak();
                if (i == 0) FxSparks.add(Layer.ALPHA, Cell.ROCK, at, new Vec3(0, 0.08, 0), FxSparks.range(0.06, 0.14), 22, 0xC9BFAE, 0x6E655A).drag(0.99);
            }
        }

        @Override
        protected void draw(FxCanvas g, float partial) {
            float time = age + partial, up = up(time);
            float in = easeOut(time / 6f), out = Mth.clamp((life + 1 - time) / 3f, 0, 1);
            double r = p.size() * in;
            Vec3 floor = p.a().add(0, 0.05, 0);
            g.floor(Layer.ALPHA, c.rune(), floor, r * 1.02, time * 0.04, c.edge(), out * 0.95f);
            g.floor(Layer.ADD, c.rune(), floor.add(0, 0.01, 0), r, time * 0.04, c.body(), out);
            g.floor(Layer.ADD, c.rune(), floor.add(0, 0.02, 0), r * 0.45, -time * 0.09, c.core(), out * 0.8f);
            // Rings leave the floor one after the other and thin out on the way up.
            for (int i = 0; i < 3; i++) {
                float k = (time / 14f + i / 3f) % 1;
                Vec3 at = p.a().add(0, 0.1 + k * (FloatingPoint.ROUND_HEIGHT + 2.5), 0);
                g.floor(Layer.ALPHA, Cell.WAVE, at, r * (1 - 0.25 * k), 0, c.edge(), (1 - k) * 0.6f * out);
                g.floor(Layer.ADD, Cell.WAVE, at.add(0, 0.01, 0), r * (1 - 0.25 * k), 0, c.body(), (1 - k) * 0.7f * out);
            }
            // Thin lines of light straight up from the rim: the edge of where it holds.
            for (int i = 0; i < 12; i++) {
                double turn = i * Math.PI / 6 + time * 0.03;
                Vec3 base = p.a().add(Math.cos(turn) * r, 0, Math.sin(turn) * r);
                double tall = (FloatingPoint.ROUND_HEIGHT + 2.5) * up * (0.6 + 0.4 * Math.sin(i * 1.7 + time * 0.2));
                g.strip(Layer.ADD, Cell.WHITE, base, base.add(0, tall, 0), 0.04, 0.02, c.body(), 0.8f * out, c.body(), 0);
            }
            g.light(p.a().add(0, FloatingPoint.ROUND_HEIGHT * up, 0), p.size() * 0.5, c, 0.5f * out);
        }

        @Override
        protected void blocks(PoseStack pose, MultiBufferSource buffers, float partial) {
            float time = age + partial, up = up(time);
            if (up <= 0) return;
            for (Piece piece : pieces) {
                double y = piece.high * up + 0.12 * Math.sin(time * 0.25 + piece.spin * 3);
                Vec3 at = piece.at.add(0, y, 0);
                pose.pushPose();
                pose.translate(at.x, at.y, at.z);
                pose.mulPose(new Quaternionf().rotateAxis((float) (time * 0.06 * piece.spin), 0.3f, 1, 0.2f));
                pose.scale(piece.size, piece.size, piece.size);
                pose.translate(-0.5, -0.5, -0.5);
                Minecraft.getInstance().getBlockRenderer().renderSingleBlock(piece.state, pose, buffers, LevelRenderer.getLightColor(level, BlockPos.containing(at)), OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
        }
    }

    // --- more fire ------------------------------------------------------------------------------

    /** One puff of Overclock's stream. A puff is only what it throws out; the stream is one puff after the other. */
    private static final class Breath extends SpellEffect {
        Breath(SpellFxPayload p) {
            super(p, p.ticks());
        }

        @Override
        protected void tick() {
            Vec3 from = hand(p.caster(), 1);
            if (from == null || !(level.getEntity(p.caster()) instanceof LivingEntity caster)) return;
            Vec3 look = caster.getViewVector(1);
            // Flames need about ten ticks to the end of the stream; drag is off, so they get there.
            double speed = p.size() / 10;
            for (int i = 0; i < 6; i++) {
                Vec3 v = look.scale(speed * FxSparks.range(0.75, 1.1)).add(FxSparks.any().scale(speed * 0.13));
                Vec3 at = from.add(look.scale(0.5)).add(v.scale(FxSparks.RANDOM.nextDouble()));
                FxSparks.add(Layer.ALPHA, Cell.flame(i + age), at, v, 0.16, 9 + i % 3, c.core(), c.edge()).burning(c.body()).grow(4.5).drag(1).alpha(0.9f);
                if (i < 2) FxSparks.add(Layer.ADD, Cell.GLOW, at, v.scale(1.2).add(FxSparks.any().scale(0.06)), 0.06, 12, c.core(), 0xFF4A1C).drag(0.97).gravity(0.01).streak();
            }
            Vec3 far = from.add(look.scale(p.size() * 0.8));
            FxSparks.add(Layer.ALPHA, Cell.SMOKE, far.add(FxSparks.any().scale(0.6)), look.scale(0.08).add(0, 0.06, 0), 0.45, 16, 0x5A3A30, 0x2B2628).grow(2.2).alpha(0.35f);
        }

        @Override
        protected void draw(FxCanvas g, float partial) {
            Vec3 from = hand(p.caster(), partial);
            if (from == null || !(level.getEntity(p.caster()) instanceof LivingEntity caster)) return;
            Vec3 look = caster.getViewVector(partial);
            g.light(from.add(look.scale(0.4)), 0.22, c, 0.8f);
            g.sprite(Layer.ADD, Cell.GLOW, from.add(look.scale(p.size() * 0.5)), p.size() * 0.3, 0, c.edge(), 0.25f);
        }
    }

    /** One ring of Thermal Runaway: pillars of fire out of the floor, all at once. */
    private static final class Pillars extends SpellEffect {
        private final List<Vec3> bases = new ArrayList<>();
        private final double tall;

        Pillars(SpellFxPayload p) {
            super(p, p.ticks());
            tall = p.b().z;
            int n = Math.max(1, (int) Math.round(p.b().x));
            for (int i = 0; i < n; i++) {
                double turn = p.b().y + i * Math.PI * 2 / n;
                Vec3 at = p.a().add(Math.cos(turn) * p.size(), 0, Math.sin(turn) * p.size());
                // On the floor there, if there is one within a few steps up or down. Not behind a wall.
                if (level.clip(new ClipContext(p.a().add(0, 1.2, 0), at.add(0, 1.2, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty())).getType() != HitResult.Type.MISS) continue;
                HitResult down = level.clip(new ClipContext(at.add(0, 1.2, 0), at.subtract(0, 4, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
                if (down.getType() == HitResult.Type.MISS) continue;
                Vec3 base = com.killclaude.physics.SableBridge.toWorld(level, down.getLocation());
                bases.add(base);
                for (int k = 0; k < 9; k++) {
                    Vec3 v = new Vec3(FxSparks.range(-0.06, 0.06), FxSparks.range(0.25, 0.75), FxSparks.range(-0.06, 0.06));
                    FxSparks.add(Layer.ALPHA, Cell.flame(k + i), base.add(FxSparks.any().scale(0.3)), v, 0.5, 9 + k, c.core(), c.edge()).burning(c.body()).grow(1.6).drag(0.93);
                    if (k < 4) FxSparks.add(Layer.ADD, Cell.GLOW, base, v.scale(1.4).add(FxSparks.any().scale(0.12)), 0.09, 18, c.core(), 0xFF4A1C).gravity(0.03).drag(0.97).streak();
                    if (k < 3) FxSparks.add(Layer.ALPHA, Cell.SMOKE, base.add(0, tall * 0.6, 0), v.scale(0.4), 0.5, 26 + k * 3, 0x5A3A30, 0x2B2628).grow(2.4).alpha(0.4f);
                }
            }
            shake(p.a(), 2.6f, p.size() * 3 + 10, 4);
        }

        @Override
        protected void draw(FxCanvas g, float partial) {
            float time = age + partial, t = t(partial);
            float rise = easeOut(time / 3f), fade = 1 - t * t;
            // Thick while it breaks out, then it thins to a thread.
            double wide = 0.7 * (1 - 0.75 * easeOut(Math.max(0, time - 4) / (life - 3f)));
            for (int i = 0; i < bases.size(); i++) {
                Vec3 base = bases.get(i), top = base.add(0, tall * rise, 0), waist = base.add(0, tall * rise * 0.35, 0);
                g.strip(Layer.ALPHA, Cell.BEAM, base, waist, wide * 1.5, wide * 1.2, c.edge(), 0.85f * fade, c.edge(), 0.8f * fade);
                g.strip(Layer.ALPHA, Cell.BEAM, waist, top, wide * 1.2, wide * 0.25, c.edge(), 0.8f * fade, c.edge(), 0);
                g.strip(Layer.ADD, Cell.BEAM, base, waist, wide, wide * 0.8, c.body(), fade, c.body(), 0.9f * fade);
                g.strip(Layer.ADD, Cell.BEAM, waist, top, wide * 0.8, wide * 0.1, c.body(), 0.9f * fade, c.body(), 0);
                g.strip(Layer.ALPHA, Cell.WHITE, base, waist, wide * 0.3, wide * 0.18, c.core(), fade, c.core(), 0.9f * fade);
                // Flames climbing it.
                for (int k = 0; k < 3; k++) {
                    float h = (time / 7f + k / 3f + i * 0.37f) % 1;
                    g.sprite(Layer.ALPHA, Cell.flame(age / 2 + k + i), base.add(0, tall * rise * h, 0), wide * (1.5 - h), 0, h < 0.4f ? c.body() : c.edge(), fade * (1 - h));
                }
                float wave = easeOut(time / 8f);
                g.floor(Layer.ALPHA, Cell.CRACKS, base.add(0, 0.04, 0), 1.1, seed + i, 0x2A0F0A, fade * 0.9f);
                g.floor(Layer.ADD, Cell.WAVE, base.add(0, 0.06, 0), 1.6 * wave, 0, c.body(), (1 - wave) * 1.5f);
                g.light(base.add(0, 0.5, 0), 1.3, c, fade * 0.8f);
            }
        }
    }

    // --- wind -----------------------------------------------------------------------------------

    /** Cyclone: a funnel of rings, narrow at the floor and wide at the top, that leans as it walks. Arms of wind wind up it. */
    private static final class Twister extends SpellEffect {
        private static final int LAYERS = 11;
        private final Vec3 step;
        private Vec3 at, before;

        Twister(SpellFxPayload p) {
            super(p, p.ticks() + 6);
            step = p.b().multiply(1, 0, 1);
            at = before = p.a();
            shake(p.a(), 1.2f, 18, 6);
        }

        private double wide(double h) {
            return 0.5 + h * h * p.size() * 0.85;
        }

        /** The middle of the funnel at a height, 0 to 1: the top lags behind and wanders. */
        private Vec3 middle(Vec3 foot, double h, float time) {
            return foot.add(Math.cos(time * 0.23 + h * 4) * h * 0.9, h * SpinLock.CYCLONE_TALL, Math.sin(time * 0.19 + h * 4) * h * 0.9).subtract(step.scale(h * 5));
        }

        @Override
        protected void tick() {
            before = at;
            if (age >= p.ticks()) return;
            if (age <= p.b().y) at = com.killclaude.combat.spell.staff.SpinLock.cycloneStep(level, at, step);
            for (int i = 0; i < 5; i++) {
                double h = FxSparks.RANDOM.nextDouble(), turn = FxSparks.range(0, Math.PI * 2), r = wide(h);
                Vec3 from = middle(at, h, age).add(Math.cos(turn) * r, 0, Math.sin(turn) * r);
                Vec3 round = new Vec3(-Math.sin(turn), 0.25, Math.cos(turn)).scale(0.25 + 0.3 * h);
                if (i < 2) FxSparks.add(Layer.ALPHA, Cell.ROCK, from, round, FxSparks.range(0.06, 0.16), 14, 0xC9BFAE, 0x6E655A).drag(0.97);
                else FxSparks.add(Layer.ALPHA, Cell.SMOKE, from, round.scale(0.6), 0.35, 12 + i, 0xF2FBFF, 0xA8B8C8).grow(2).alpha(0.3f);
            }
            BlockState floor = level.getBlockState(BlockPos.containing(at.x, at.y - 0.3, at.z));
            if (!floor.isAir() && age % 2 == 0) {
                level.addParticle(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, floor), at.x, at.y + 0.2, at.z, 0, 0.3, 0);
            }
        }

        @Override
        protected void draw(FxCanvas g, float partial) {
            float time = age + partial;
            float in = easeOut(time / 8f), out = Mth.clamp((life + 1 - time) / 6f, 0, 1), a = in * out;
            Vec3 foot = before.lerp(at, partial);
            Vec3[][] arms = new Vec3[3][LAYERS];
            for (int k = 0; k < LAYERS; k++) {
                double h = k / (LAYERS - 1.0), r = wide(h) * in;
                Vec3 c0 = middle(foot, h, time);
                // Rings: every other one bright, the rest only an outline against the sky.
                g.floor(Layer.ALPHA, Cell.WAVE, c0, r * 1.03, 0, c.edge(), a * (0.35f + 0.25f * (float) h));
                if (k % 2 == 0) g.floor(Layer.ADD, Cell.WAVE, c0.add(0, 0.01, 0), r, 0, c.body(), a * 0.7f);
                for (int arm = 0; arm < 3; arm++) {
                    double turn = time * 0.55 + arm * Math.PI * 2 / 3 - h * 5.5;
                    arms[arm][k] = c0.add(Math.cos(turn) * r, 0, Math.sin(turn) * r);
                }
            }
            for (Vec3[] arm : arms) {
                for (int k = 0; k + 1 < LAYERS; k++) {
                    double w = 0.05 + 0.16 * k / LAYERS;
                    g.strip(Layer.ALPHA, Cell.WHITE, arm[k], arm[k + 1], w * 1.6, w * 1.8, c.edge(), a * 0.5f, c.edge(), a * 0.5f);
                    g.strip(Layer.ALPHA, Cell.WHITE, arm[k], arm[k + 1], w, w * 1.1, c.core(), a * 0.9f, c.core(), a * 0.9f);
                }
            }
            g.floor(Layer.ALPHA, c.rune(), foot.add(0, 0.05, 0), p.size() * 0.6 * in, -time * 0.3, c.edge(), a * 0.9f);
            g.floor(Layer.ADD, c.rune(), foot.add(0, 0.06, 0), p.size() * 0.58 * in, -time * 0.3, c.body(), a);
            g.light(foot.add(0, 1, 0), 1.6, c, a * 0.6f);
        }
    }

    // --- the sword ------------------------------------------------------------------------------

    /**
     * Bleeding Edge: a sword of light far bigger than who holds it. It gathers over the right shoulder, then goes
     * round from right to left and leaves a fan of light where it has been. It follows the caster.
     */
    private static final class Sweep extends SpellEffect {
        private static final int AFTER = 7;
        private final int windup;
        private Vec3 dir;

        Sweep(SpellFxPayload p) {
            super(p, p.ticks() + AFTER);
            windup = Math.max(1, p.ticks() - CuttingEdge.SWORD_SWING);
            dir = p.b();
        }

        private Vec3 origin(Entity caster, float partial) {
            return caster.getPosition(partial).add(0, caster.getBbHeight() * 0.68, 0);
        }

        private Vec3 right() {
            return new Vec3(-dir.z, 0, dir.x);
        }

        /** Which way the blade points when the swing is this far, 0 to 1. */
        private Vec3 swung(double s) {
            double turn = Math.toRadians(CuttingEdge.SWORD_ARC * (0.5 - s));
            return dir.scale(Math.cos(turn)).add(right().scale(Math.sin(turn))).add(0, 0.28 - 0.4 * s, 0).normalize();
        }

        private float swing(float time) {
            float s = Mth.clamp((time - windup) / CuttingEdge.SWORD_SWING, 0, 1);
            return s * s * (3 - 2 * s);
        }

        @Override
        protected void tick() {
            if (!(level.getEntity(p.caster()) instanceof LivingEntity caster)) return;
            if (age < windup) {
                // Until it goes, it turns with whoever holds it.
                Vec3 look = caster.getViewVector(1).multiply(1, 0, 1);
                if (look.lengthSqr() > 1e-4) dir = look.normalize();
            }
            if (age == windup) shake(caster.position(), 3.5f, 24, 5);
            if (age < windup || age > windup + CuttingEdge.SWORD_SWING) return;
            Vec3 from = origin(caster, 1), blade = swung(swing(age)), left = right().scale(-1);
            for (int i = 0; i < 10; i++) {
                Vec3 at = from.add(blade.scale(FxSparks.range(1.5, p.size())));
                FxSparks.add(Layer.ADD, Cell.GLOW, at, left.scale(FxSparks.range(0.1, 0.5)).add(FxSparks.any().scale(0.15)), 0.1, 10 + i, c.core(), c.body()).gravity(0.02).streak();
                if (i < 3) FxSparks.add(Layer.ADD, Cell.STAR, at, FxSparks.any().scale(0.04), 0.2, 12, c.core(), c.body());
            }
        }

        @Override
        protected void draw(FxCanvas g, float partial) {
            if (!(level.getEntity(p.caster()) instanceof LivingEntity caster)) return;
            float time = age + partial;
            Vec3 from = origin(caster, partial);
            float after = Mth.clamp((time - windup - CuttingEdge.SWORD_SWING) / AFTER, 0, 1);
            Vec3 blade;
            double length;
            float alpha;
            if (time < windup) {
                float grow = easeOut(time / windup);
                blade = right().scale(0.5).add(0, 0.82, 0).subtract(dir.scale(0.25)).normalize().lerp(swung(0), Math.max(0, time / windup - 0.7) / 0.3).normalize();
                length = p.size() * grow;
                alpha = Math.min(1, time / 2);
            } else {
                blade = swung(swing(time));
                length = p.size() * (1 - 0.3 * after);
                alpha = 1 - after;
            }
            // Where it has been: a fan from the right as far as the blade, brightest right behind it.
            if (time >= windup) {
                float s = swing(time);
                int n = 14;
                for (int i = 0; i < n; i++) {
                    float s0 = s * i / n, s1 = s * (i + 1) / n;
                    Vec3 b0 = swung(s0), b1 = swung(s1);
                    float a0 = (1 - after) * Math.max(0, 1 - (s - s0) * 2.2f), a1 = (1 - after) * Math.max(0, 1 - (s - s1) * 2.2f);
                    if (a1 <= 0.02f) continue;
                    Vec3 in0 = from.add(b0.scale(length * 0.3)), in1 = from.add(b1.scale(length * 0.3)), out0 = from.add(b0.scale(length)), out1 = from.add(b1.scale(length));
                    g.quad(Layer.ALPHA, Cell.WHITE, in0, in1, out1, out0, c.edge(), 0, c.edge(), 0.5f * (a0 + a1) / 2);
                    g.quad(Layer.ADD, Cell.WHITE, in0, in1, out1, out0, c.body(), 0, c.body(), 0.8f * (a0 + a1) / 2);
                    g.strip(Layer.ADD, Cell.WHITE, out0, out1, 0.08, 0.08, c.core(), a0, c.core(), a1);
                }
            }
            if (alpha <= 0.02f) return;
            // The blade starts an arm's length out, so that whoever swings it can see past it.
            Vec3 base = from.add(blade.scale(1.1)), tip = from.add(blade.scale(Math.max(1.4, length))), point = tip.add(blade.scale(0.9));
            double wide = 0.62;
            g.strip(Layer.ALPHA, Cell.BEAM, base, tip, wide * 1.35, wide * 1.1, c.edge(), 0.8f * alpha, c.edge(), 0.8f * alpha);
            g.strip(Layer.ALPHA, Cell.BEAM, tip, point, wide * 1.1, 0.03, c.edge(), 0.8f * alpha, c.edge(), 0.6f * alpha);
            g.strip(Layer.ADD, Cell.BEAM, base, tip, wide, wide * 0.8, c.body(), alpha, c.body(), alpha);
            g.strip(Layer.ADD, Cell.BEAM, tip, point, wide * 0.8, 0.02, c.body(), alpha, c.body(), alpha);
            g.strip(Layer.ALPHA, Cell.WHITE, base, tip, wide * 0.22, wide * 0.16, c.core(), alpha, c.core(), alpha);
            g.strip(Layer.ALPHA, Cell.WHITE, tip, point, wide * 0.16, 0.02, c.core(), alpha, c.core(), alpha);
            // The guard: a rune circle that the blade stands in, and a bar across it.
            Vec3 x = blade.cross(Math.abs(blade.y) > 0.95 ? new Vec3(1, 0, 0) : UP).normalize(), y = blade.cross(x);
            g.plane(Layer.ALPHA, c.rune(), base, x, y, 1.25, time * 0.2, c.edge(), 0.8f * alpha);
            g.plane(Layer.ADD, c.rune(), base.add(blade.scale(0.02)), x, y, 1.2, time * 0.2, c.body(), alpha);
            g.strip(Layer.ADD, Cell.BEAM, base.subtract(x.scale(1.3)), base.add(x.scale(1.3)), 0.2, 0.2, c.core(), alpha, c.core(), alpha);
            for (double d = 0.3; d < 1; d += 0.3) {
                g.plane(Layer.ADD, Cell.WAVE, from.add(blade.scale(1.1 + (length - 1.1) * d)), x, y, wide * 1.5, 0, c.body(), 0.6f * alpha);
            }
            g.lightning(base, tip, 0.05, seed + age / 2, 1, c, alpha * 0.9f);
            g.light(tip, 1.4, c, alpha);
            g.sprite(Layer.ADD, Cell.STAR, point, 1.1, time * 0.4, c.core(), alpha);
        }
    }

    // --- scrolls --------------------------------------------------------------------------------

    private static final class Ring extends SpellEffect {
        Ring(SpellFxPayload p) {
            super(p, 9 + (int) (p.size() * 0.5));
            shake(p.a(), 1.2f, 12, 2);
            for (int i = 0; i < 28; i++) {
                double a = i * Math.PI * 2 / 28;
                FxSparks.add(Layer.ADD, Cell.GLOW, p.a().add(0, 0.5, 0), new Vec3(Math.cos(a), 0.12, Math.sin(a)).scale(p.size() * 0.11), 0.1, 12, c.core(), c.body()).streak();
            }
        }

        @Override
        protected void draw(FxCanvas g, float partial) {
            float t = t(partial), out = easeOut(t);
            g.floor(Layer.ALPHA, Cell.WAVE, p.a(), p.size() * 1.15 * out, 0, c.edge(), (1 - t) * 0.9f);
            g.floor(Layer.ADD, Cell.WAVE, p.a().add(0, 0.02, 0), p.size() * 1.12 * out, 0, c.core(), 1 - t);
            g.floor(Layer.ADD, c.rune(), p.a().add(0, 0.03, 0), Math.min(3, p.size() * 0.6) * out, t * 2, c.body(), 1 - t);
            // A low wall of light on the rim.
            double r = p.size() * 0.95 * out, tall = 1.3 * (1 - t);
            for (int i = 0; i < 32; i++) {
                double a0 = i * Math.PI / 16, a1 = (i + 1) * Math.PI / 16;
                Vec3 a = p.a().add(Math.cos(a0) * r, 0, Math.sin(a0) * r), b = p.a().add(Math.cos(a1) * r, 0, Math.sin(a1) * r);
                g.quad(Layer.ADD, Cell.WHITE, a, b, b.add(0, tall, 0), a.add(0, tall, 0), c.body(), (1 - t) * 0.7f, c.body(), 0);
            }
        }
    }

    private static final class Streak extends SpellEffect {
        Streak(SpellFxPayload p) {
            super(p, 10);
            Vec3 way = p.b().subtract(p.a());
            for (int i = 0; i < 26; i++) {
                Vec3 at = p.a().add(way.scale(i / 26.0)).add(FxSparks.any().scale(0.4));
                FxSparks.add(Layer.ADD, Cell.STAR, at, way.scale(0.02), 0.12, 10 + i % 8, c.core(), c.body());
            }
        }

        @Override
        protected void draw(FxCanvas g, float partial) {
            float a = 1 - t(partial);
            g.strip(Layer.ALPHA, Cell.BEAM, p.a(), p.b(), 0.2, 0.9, c.edge(), 0, c.edge(), a * 0.6f);
            g.strip(Layer.ADD, Cell.BEAM, p.a(), p.b(), 0.1, 0.6, c.body(), 0, c.body(), a);
            g.light(p.a(), 1.4 * a, c, a);
        }
    }
}
