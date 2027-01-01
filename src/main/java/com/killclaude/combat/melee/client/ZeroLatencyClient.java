package com.killclaude.combat.melee.client;

import com.killclaude.camera.client.CameraClient;
import com.killclaude.client.fx.ImpactFx;
import com.killclaude.combat.arsenal.client.WeaponAura;
import com.killclaude.combat.melee.Hit;
import com.killclaude.combat.melee.MeleeModule;
import com.killclaude.combat.melee.ZeroLatencyPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import static com.killclaude.combat.melee.client.ZeroLatencyPixels.DEEP;
import static com.killclaude.combat.melee.client.ZeroLatencyPixels.INK;
import static com.killclaude.combat.melee.client.ZeroLatencyPixels.MID;
import static com.killclaude.combat.melee.client.ZeroLatencyPixels.PALE;
import static com.killclaude.combat.melee.client.ZeroLatencyPixels.TEAL;
import static com.killclaude.combat.melee.client.ZeroLatencyPixels.UP;
import static com.killclaude.combat.melee.client.ZeroLatencyPixels.WHITE;
import static com.killclaude.combat.melee.client.ZeroLatencyPixels.hash;
import static com.killclaude.combat.melee.client.ZeroLatencyPixels.snap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * What Zero Latency's magic looks like (docs/m1b/melee/zero_latency.md): the glint of the sheath, the clock that stands round where time
 * stopped and the great one in the air, the cuts that hang in it, the bang, the great sword, and the ghost of the blade behind every cut.
 * All in solid pixels ({@link ZeroLatencyPixels}). Client thread only.
 */
public final class ZeroLatencyClient {
    private ZeroLatencyClient() {}

    /** The marks round the edge, one of them gone for every little while. */
    private static final int MARKS = 60;
    private static final int MOTES = 80;

    private static final String[] PLUS = {".t.", "twt", ".t."};
    private static final String[] GEM = {"..k..", ".ktk.", "ktwpk", ".kpk.", "..k.."};
    private static final String[] GLINT = {
            "....w....",
            "....w....",
            "....p....",
            "...tpt...",
            "wwppwppww",
            "...tpt...",
            "....p....",
            "....w....",
            "....w....",
    };
    private static final String[] STAR = {
            "......w......",
            "t.....w.....t",
            ".p....p....p.",
            "..p..tpt..p..",
            "...tkpwpkt...",
            "...tpwwwpt...",
            "wwppwwwwwppww",
            "...tpwwwpt...",
            "...tkpwpkt...",
            "..p..tpt..p..",
            ".p....p....p.",
            "t.....w.....t",
            "......w......",
    };
    /** What hangs by a shot that stands still: paused. */
    private static final String[] PAUSE = {"kkk.kkk", "kpk.kpk", "ktk.ktk", "ktk.ktk", "kkk.kkk"};
    private static final String[] CORNER = {"ppptt", "pkkkk", "pk...", "tk...", "tk..."};

    /** Something with an end. {@code age} counts ticks. */
    private abstract static class Fx {
        int age;
        final int life;

        Fx(int life) {
            this.life = life;
        }

        void tick() {}

        abstract void draw(ZeroLatencyPixels c, float t);
    }

    /** Time standing still round one player. */
    private static final class Field {
        final Vec3 middle;
        final float reach;
        final int lasts;
        final boolean sharp;
        int age, closedAt = -1, closing;
        /** Which way the one who stopped it looked: the great clock hangs that way. */
        Vec3 ahead = new Vec3(0, 0, 1);
        final List<Cut> cuts = new ArrayList<>();
        final Map<Integer, Mark> marks = new HashMap<>();
        final Vec3[] motes = new Vec3[MOTES];

        Field(ZeroLatencyPayload p) {
            middle = p.a();
            reach = p.size();
            lasts = p.ticks();
            sharp = p.n() == 1;
            for (int i = 0; i < MOTES; i++) {
                double a = RANDOM.nextDouble() * Math.PI * 2, r = Math.sqrt(RANDOM.nextDouble()) * reach * 0.97;
                motes[i] = middle.add(Math.cos(a) * r, 0.2 + RANDOM.nextDouble() * 4, Math.sin(a) * r);
            }
        }
    }

    /** One that hangs in the air. */
    private static final class Cut {
        final Vec3 a, tilt;
        Vec3 b;
        final int opens;
        int age;

        Cut(Vec3 a, Vec3 b, int opens, int n) {
            double lean = (n % 2 == 0 ? 1 : -1) * (0.25 + RANDOM.nextDouble() * 0.3);
            this.tilt = new Vec3(0, lean, 0);
            this.a = a.subtract(tilt).add(0, 0.1, 0);
            this.b = b.add(tilt).add(0, 0.1, 0);
            this.opens = Math.max(1, opens);
        }
    }

    private static final class Mark {
        Vec3 at;
        double half;
        int cuts, age;
    }

    static final RandomSource RANDOM = RandomSource.create();
    /** Somebody with the sword in its sheath. */
    private static final class Sheath {
        final int ready, sharp, lasts;
        int age;

        Sheath(int ready, int sharp, int lasts) {
            this.ready = ready;
            this.sharp = sharp;
            this.lasts = lasts;
        }
    }

    private static final Map<Integer, Sheath> SHEATHS = new HashMap<>();
    private static final Map<Integer, Field> FIELDS = new HashMap<>();
    private static final List<Fx> LIVE = new ArrayList<>();
    private static @Nullable ZeroLatencyPixels canvas;
    private static @Nullable ClientLevel level;

    public static void init() {
        ZeroLatencyPayload.onClient = ZeroLatencyClient::receive;
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> clear());
        NeoForge.EVENT_BUS.addListener(ZeroLatencyClient::render);
        NeoForge.EVENT_BUS.addListener(ZeroLatencyClient::edges);
    }

    private static void clear() {
        SHEATHS.clear();
        FIELDS.clear();
        LIVE.clear();
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != level) {
            level = mc.level;
            clear();
        }
        if (level == null || mc.isPaused()) return;
        // Putting it away is always said. This is for a message that never came.
        SHEATHS.values().removeIf(sheath -> ++sheath.age > sheath.lasts + 40);
        FIELDS.values().removeIf(field -> {
            field.age++;
            field.cuts.forEach(cut -> cut.age++);
            field.marks.values().forEach(mark -> mark.age++);
            // The end is always said. This is for a message that never came.
            return field.age > field.lasts + 60;
        });
        List<Fx> now = new ArrayList<>(LIVE);
        for (Fx fx : now) {
            fx.age++;
            fx.tick();
        }
        LIVE.removeIf(fx -> fx.age >= fx.life);
    }

    private static void receive(ZeroLatencyPayload p) {
        if (level == null) return;
        Field field = FIELDS.get(p.owner());
        boolean own = own(p.owner());
        switch (p.kind()) {
            case OPEN -> {
                Field made = new Field(p);
                Entity holder = level.getEntity(p.owner());
                if (holder != null) made.ahead = Vec3.directionFromRotation(0, holder.getYRot());
                SHEATHS.remove(p.owner());
                FIELDS.put(p.owner(), made);
                LIVE.add(new Wall(p.a(), 0.5, p.size(), 7, 2.2));
                WeaponAura.flare(p.owner(), p.ticks() + 30);
                if (own) {
                    ImpactFx.kick(1.2f, 4);
                    CameraClient.shake(0.15);
                }
            }
            case CUT -> {
                if (field != null) field.cuts.add(new Cut(p.a(), p.b(), p.ticks(), p.n()));
                sparks(p.a().lerp(p.b(), 0.2), 10, 0.25, 0.12);
            }
            case CUT_END -> {
                if (field == null || field.cuts.isEmpty()) return;
                Cut last = field.cuts.get(field.cuts.size() - 1);
                last.b = p.b().add(last.tilt);
            }
            case MARK -> {
                if (field == null) return;
                Mark mark = field.marks.computeIfAbsent(p.n(), id -> new Mark());
                Entity entity = level.getEntity(p.n());
                mark.at = p.a();
                mark.half = entity == null ? 1 : Math.max(entity.getBbWidth(), entity.getBbHeight() * 0.7) * 0.5 + 0.6;
                mark.cuts = p.ticks();
                mark.age = 0;
                sparks(p.a(), 14, 0.4, 0.16);
                if (own) ImpactFx.kick(0.5f, 2);
            }
            case CLOSE -> {
                if (field == null) return;
                field.closedAt = field.age;
                field.closing = Math.max(1, p.ticks());
                if (own) quiet();
            }
            case BURST -> burst(p, field, own);
            case SPLIT -> LIVE.add(new Split(p.owner(), p.a(), p.b(), p.size(), p.ticks()));
            case GONE -> {
                FIELDS.remove(p.owner());
                // The great sword too, if it was on its way down.
                LIVE.removeIf(fx -> fx instanceof Split split && split.owner == p.owner());
                WeaponAura.flare(p.owner(), 0);
                if (own) quiet();
            }
            case GHOST -> LIVE.add(new Ghost(p));
            case SHEATHE -> SHEATHS.put(p.owner(), new Sheath(p.ticks(), p.n(), (int) p.size()));
            case PUT_AWAY -> SHEATHS.remove(p.owner());
        }
    }

    private static void burst(ZeroLatencyPayload p, @Nullable Field field, boolean own) {
        FIELDS.remove(p.owner());
        Vec3 middle = field == null ? p.a() : field.middle;
        LIVE.add(new Wall(middle, 1, p.size() + 1.5, 9, 3.2));
        if (field != null) {
            LIVE.add(new Shatter(clockMiddle(field), field.ahead));
            for (Cut cut : field.cuts) {
                LIVE.add(new CutBurst(cut));
                for (int i = 0; i < 9; i++) sparks(cut.a.lerp(cut.b, i / 8.0), 2, 0.15, 0.32);
            }
            for (Mark mark : field.marks.values()) {
                LIVE.add(new MarkBurst(mark));
                sparks(mark.at, 10 + mark.cuts * 8, 0.3, 0.42);
            }
        }
        if (own) {
            ImpactFx.kick(3, 7);
            CameraClient.shake(0.5);
        }
    }

    /** What the buttons do isn't true any more. An empty message would leave its box. */
    private static void quiet() {
        Minecraft.getInstance().gui.setOverlayMessage(null, false);
    }

    private static boolean own(int id) {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getId() == id;
    }

    private static boolean inOwnEyes(int id) {
        return own(id) && Minecraft.getInstance().options.getCameraType().isFirstPerson();
    }

    private static void sparks(Vec3 at, int count, double spread, double speed) {
        if (LIVE.size() > 600) return;
        for (int i = 0; i < count; i++) LIVE.add(new Spark(at.add(gauss(spread), gauss(spread), gauss(spread)), new Vec3(gauss(speed), gauss(speed) + speed * 0.4, gauss(speed))));
    }

    private static double gauss(double size) {
        return RANDOM.nextGaussian() * size;
    }

    // --- drawing --------------------------------------------------------------------------------

    private static void render(RenderLevelStageEvent event) {
        // After the clouds, as the spells are drawn.
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER || level == null || FIELDS.isEmpty() && LIVE.isEmpty() && SHEATHS.isEmpty()) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 eye = event.getCamera().getPosition();
        for (Fx fx : LIVE) if (fx instanceof Split split) split.sword(eye, split.age + partial);
        if (canvas == null) canvas = new ZeroLatencyPixels();
        canvas.begin(event.getCamera());
        SHEATHS.forEach((owner, sheath) -> draw(canvas, owner, sheath, partial));
        for (Field field : FIELDS.values()) draw(canvas, field, partial);
        for (Fx fx : LIVE) fx.draw(canvas, fx.age + partial);
        canvas.end();
    }

    /** In the sheath: pixels are drawn to the hilt, and at the glint a star stands on it, white while letting go is right on it. */
    private static void draw(ZeroLatencyPixels c, int owner, Sheath sheath, float partial) {
        Entity entity = level.getEntity(owner);
        if (entity == null) return;
        float age = sheath.age + partial;
        Vec3 ahead = Vec3.directionFromRotation(0, entity.getViewYRot(partial)), side = new Vec3(-ahead.z, 0, ahead.x);
        Vec3 hip = entity.getPosition(partial).add(ahead.scale(0.55)).add(side.scale(0.42)).add(0, 1.0, 0);
        // In your own eyes the hip is under the screen: it glints by the hilt one sees, smaller.
        double scale = 1;
        if (inOwnEyes(owner)) {
            hip = c.eye.add(c.up.cross(c.right).scale(1.6)).add(c.right.scale(0.22)).add(c.up.scale(-0.38));
            scale = 0.45;
        }
        // Drawn in: more of them the nearer the glint is, each a step at a time.
        int count = 6 + (int) (10 * Mth.clamp(age / sheath.ready, 0, 1));
        for (int i = 0; i < count; i++) {
            double way = Math.floor((age * 0.09 + hash(i * 17)) % 1 * 6) / 6;
            double a = i * 2.39996, far = (1.5 * (1 - way) + 0.15) * (scale < 1 ? 0.3 : 1);
            Vec3 at = hip.add(Math.cos(a) * far, (hash(i * 5) - 0.5) * far, Math.sin(a) * far);
            c.pixel(at, (0.02 + 0.025 * way) * scale, way > 0.6 ? PALE : way > 0.3 ? TEAL : DEEP);
        }
        float since = age - sheath.ready;
        if (since < 0) return;
        boolean sharp = since <= sheath.sharp;
        double size = (sharp ? 0.062 : since % 8 < 4 ? 0.035 : 0.027) * scale;
        c.sprite(GLINT, hip, size);
        // Four chips fly off it as it glints, and are gone with the window.
        if (sharp) {
            double out = (0.3 + Math.floor(since) * 0.1) * scale;
            for (int i = 0; i < 4; i++) {
                double a = Math.PI / 4 + i * Math.PI / 2;
                c.pixel(hip.add(c.right.scale(Math.cos(a) * out)).add(c.up.scale(Math.sin(a) * out)), 0.05 * scale, i % 2 == 0 ? WHITE : TEAL);
            }
        }
    }

    private static void draw(ZeroLatencyPixels c, Field f, float partial) {
        float age = f.age + partial, closing = f.closedAt < 0 ? 0 : Mth.clamp((age - f.closedAt) / f.closing, 0, 1);
        float in = (float) Math.ceil(Math.min(1, age / 6) * 6) / 6;
        float left = 1 - Mth.clamp(age / f.lasts, 0, 1);
        // In the sheath: everything holds its breath, and trembles.
        double tremble = closing > 0 ? (((int) (age * 2) & 1) == 0 ? 0.0625 : -0.0625) * closing : 0;
        marks(c, f, in, left, tremble);
        clock(c, f, in, left, age, tremble);
        // Dust that has stopped in the air.
        for (int i = 0; i < f.motes.length; i++) {
            Vec3 at = f.motes[i];
            if (at.distanceToSqr(c.eye) < 4 || i >= f.motes.length * in) continue;
            if (closing > 0) at = at.lerp(f.middle.add(0, 1, 0), closing * closing);
            boolean glint = ((int) (age / 4) + i) % 9 == 0;
            if (i % 8 == 0) c.sprite(PLUS, at, glint ? 0.06 : 0.04);
            else c.pixel(at, glint ? 0.05 : 0.031, glint ? WHITE : i % 3 == 0 ? PALE : i % 3 == 1 ? TEAL : MID);
        }
        double strain = closing > 0 ? 1 + closing * 0.5 * (((int) (age * 2) & 1) == 0 ? 1 : 0.6) : 1;
        int n = 0;
        for (Cut cut : f.cuts) {
            float open = Mth.clamp((cut.age + partial) / cut.opens, 0, 1);
            cut(c, cut.a.add(0, tremble, 0), cut.a.lerp(cut.b, open).add(0, tremble, 0), 0.19 * strain, age + cut.opens, n++);
        }
        for (var entry : f.marks.entrySet()) {
            Mark mark = entry.getValue();
            Entity entity = level.getEntity(entry.getKey());
            if (entity != null) mark.at = entity.getPosition(partial).add(0, entity.getBbHeight() * 0.5, 0);
            float open = Mth.clamp((mark.age + partial) / 3, 0, 1);
            for (int i = 0; i < mark.cuts; i++) slash(c, mark.at, mark.half * (i == mark.cuts - 1 ? open : 1), ANGLES[i % 3], 0.12 * strain);
        }
        StasisClient.eachShot(level, shot -> {
            if (shot.position().distanceTo(f.middle) > f.reach + 2) return;
            Vec3 at = shot.getPosition(partial).add(0, shot.getBbHeight() * 0.5, 0);
            double half = shot.getBbWidth() * 0.6 + 0.3;
            // A frame of four corners, and the sign that it is paused.
            for (int i = 0; i < 4; i++) {
                Vec3 x = c.right.scale(i % 2 == 0 ? 1 : -1), y = c.up.scale(i < 2 ? 1 : -1);
                c.drawing(CORNER, at.add(x.scale(-half)).add(y.scale(half)), x, y, 0.04);
            }
            c.sprite(PAUSE, at.add(0, half + 0.3, 0), 0.05);
        });
    }

    /** A clock face of standing blocks round the field. One after another goes out, and the next to go stands white. */
    private static void marks(ZeroLatencyPixels c, Field f, float in, float left, double tremble) {
        int lit = Mth.ceil(left * MARKS);
        for (int i = 0; i < MARKS; i++) {
            double a = i * Math.PI * 2 / MARKS - Math.PI / 2;
            Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a)), along = new Vec3(-way.z, 0, way.x);
            Vec3 foot = f.middle.add(way.scale(f.reach * in)).add(0, 0.02, 0);
            boolean on = i >= MARKS - lit, next = i == MARKS - lit, big = i % 5 == 0;
            double near = c.clear(foot.add(0, 0.6, 0), 2.5, 5.5);
            if (near <= 0) continue;
            double tall = snap((on ? big ? 1.4 : next ? 1.1 : 0.6 : 0.19) * near), half = big ? 0.125 : 0.0625;
            if (tall <= 0) continue;
            foot = foot.add(0, i % 2 == 0 ? tremble : -tremble, 0);
            c.box(foot.add(0, tall * 0.2, 0), along.scale(half + 0.03), UP.scale(tall * 0.2), way.scale(half + 0.03), INK);
            if (!on) continue;
            c.box(foot.add(0, tall * 0.6, 0), along.scale(half), UP.scale(tall * 0.2), way.scale(half), next ? PALE : MID);
            c.box(foot.add(0, tall * 0.9, 0), along.scale(half), UP.scale(tall * 0.1), way.scale(half), next ? WHITE : TEAL);
            if (big) c.sprite(GEM, foot.add(0, tall + 0.32, 0), 0.07 * near);
        }
    }

    private static Vec3 clockMiddle(Field f) {
        return f.middle.add(f.ahead.scale(f.reach + 0.5)).add(0, 6, 0);
    }

    /** The pixels of the great clock in the air, so many across, each so big. */
    private static final int FACE = 33;
    private static final double DOT = 0.19;

    /**
     * The great clock: it hangs over the far side of the field, above the middle of the view, and nothing is inside its ring but its hands.
     * Its hands stand still, only the thin one keeps trying to move on. The ring runs out as the marks on the floor do.
     */
    private static void clock(ZeroLatencyPixels c, Field f, float in, float left, float age, double tremble) {
        Vec3 middle = clockMiddle(f).add(0, tremble, 0), x = new Vec3(-f.ahead.z, 0, f.ahead.x);
        double size = DOT * in;
        if (c.eye.distanceTo(middle) < 5) return;
        int half = FACE / 2;
        for (int row = -half - 1; row <= half + 1; row++) {
            for (int col = -half - 1; col <= half + 1; col++) {
                double r = Math.sqrt(col * col + row * row);
                if (r < 9.5 || r > 16.8) continue;
                double angle = (Math.atan2(col, row) / (Math.PI * 2) + 1) % 1;
                int rgb = -1;
                if (r >= 15.6) rgb = r < 16.8 ? INK : -1;
                else if (r >= 13.6) rgb = angle >= 1 - left ? r >= 14.6 ? TEAL : PALE : (col + row & 1) == 0 ? DEEP : -1;
                else if (r >= 12.6) rgb = INK;
                // Twelve strokes, the four great ones longer.
                if (r < 12.6 && r >= (Math.round(angle * 12) % 3 == 0 ? 9.5 : 11) && Math.abs(angle * 12 - Math.round(angle * 12)) * r < 1.9) rgb = PALE;
                if (rgb >= 0) face(c, middle, x, col, row, size, rgb);
            }
        }
        // Ten past ten, as every clock in a shop, and the second hand, which jumps and is put back.
        hand(c, middle, x, -Math.PI / 3, 7, 1, size, WHITE);
        hand(c, middle, x, Math.PI / 3, 10.5, 1, size, PALE);
        hand(c, middle, x, Math.PI + (((int) age) % 10 < 3 ? 0.14 : 0), 11.5, 0, size, TEAL);
        c.drawing(GEM, middle.add(f.ahead.scale(-0.05)), x, UP, size);
        // Great gems at its four ends.
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2;
            c.drawing(GEM, middle.add(x.scale(Math.sin(a) * 19 * size)).add(UP.scale(Math.cos(a) * 19 * size)), x, UP, size);
        }
    }

    private static void face(ZeroLatencyPixels c, Vec3 middle, Vec3 x, double col, double row, double size, int rgb) {
        Vec3 at = middle.add(x.scale(col * size)).add(UP.scale(row * size)), a = x.scale(size / 2), b = UP.scale(size / 2);
        c.quad(at.subtract(a).subtract(b), at.add(a).subtract(b), at.add(a).add(b), at.subtract(a).add(b), rgb);
    }

    private static void hand(ZeroLatencyPixels c, Vec3 middle, Vec3 x, double angle, double length, int thick, double size, int rgb) {
        Vec3 near = middle.subtract(x.cross(UP).scale(0.02));
        for (double d = 2.5; d <= length; d += 1) {
            double col = Math.round(Math.sin(angle) * d), row = Math.round(Math.cos(angle) * d);
            face(c, near, x, col, row, size, rgb);
            if (thick > 0 && d < length - 1) face(c, near, x, col + 1, row, size, rgb);
        }
    }

    private static final double[] ANGLES = {0.6, -0.75, 1.45};

    /** A tear in the air from a to b, and a star that runs along it. */
    private static void cut(ZeroLatencyPixels c, Vec3 a, Vec3 b, double half, float flow, int seed) {
        if (a.distanceToSqr(b) < 0.01) return;
        c.blade(a, b, half, 0.6, 1.4, 4, seed);
        Vec3 glint = a.lerp(b, Math.floor(flow * 0.045f % 1 * 12) / 12);
        if (c.eye.distanceTo(glint) > 3.5) c.sprite(GLINT, glint, 0.055);
    }

    /** The same across somebody, always seen from its side. */
    private static void slash(ZeroLatencyPixels c, Vec3 at, double half, double angle, double wide) {
        Vec3 to = at.subtract(c.eye);
        if (to.lengthSqr() < 1.5) return;
        to = to.normalize();
        Vec3 side = to.cross(UP).normalize(), up = side.cross(to);
        // In front of whoever it cuts, or it would be inside them.
        Vec3 near = at.subtract(to.scale(half * 0.75));
        Vec3 way = side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle))).scale(half);
        c.blade(near.subtract(way), near.add(way), wide, 0.5, 2, 0, (int) (angle * 9));
    }

    private static Vec3 on(Vec3 middle, double r, double a) {
        return middle.add(Math.cos(a) * r, 0, Math.sin(a) * r);
    }

    // --- what comes and goes --------------------------------------------------------------------

    private static final class Spark extends Fx {
        Vec3 at, before, speed;

        Spark(Vec3 at, Vec3 speed) {
            super(8 + RANDOM.nextInt(10));
            this.at = this.before = at;
            this.speed = speed;
        }

        @Override
        void tick() {
            before = at;
            at = at.add(speed);
            speed = speed.scale(0.86).add(0, -0.012, 0);
        }

        @Override
        void draw(ZeroLatencyPixels c, float t) {
            float partial = t - age;
            int step = (int) (t / life * 3);
            Vec3 now = before.lerp(at, partial);
            if (now.distanceToSqr(c.eye) < 2) return;
            double half = step == 0 ? 0.0625 : step == 1 ? 0.047 : 0.031;
            c.cube(now.subtract(speed.scale(1.3)), half * 0.6, step == 0 ? TEAL : DEEP);
            c.cube(now, half, step == 0 ? WHITE : step == 1 ? PALE : TEAL);
        }
    }

    /** A wave of standing blocks that runs out along the floor. Teal and high, not the flat ring that enemies warn with. */
    private static final class Wall extends Fx {
        final Vec3 middle;
        final double from, to, tall;

        Wall(Vec3 middle, double from, double to, int life, double tall) {
            super(life);
            this.middle = middle;
            this.from = from;
            this.to = to;
            this.tall = tall;
        }

        @Override
        void draw(ZeroLatencyPixels c, float t) {
            float part = Mth.clamp(t / life, 0, 1), eased = 1 - (1 - part) * (1 - part);
            double r = Mth.lerp(eased, from, to), kept = Math.ceil((1 - part * part) * 4) / 4;
            int n = Math.max(12, (int) (r * Math.PI * 2 / 0.6));
            for (int i = 0; i < n; i++) {
                double a = i * Math.PI * 2 / n;
                Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a)), along = new Vec3(-way.z, 0, way.x), foot = on(middle, r, a);
                double high = snap(tall * kept * (i % 3 == 0 ? 1 : i % 3 == 1 ? 0.55 : 0.3) * c.clear(foot.add(0, 1, 0), 2, 6));
                if (high <= 0) continue;
                c.box(foot.add(0, high * 0.35, 0), along.scale(0.14), UP.scale(high * 0.35), way.scale(0.07), MID);
                c.box(foot.add(0, high * 0.85, 0), along.scale(0.09), UP.scale(high * 0.15), way.scale(0.06), WHITE);
                // Behind it, lower and darker.
                if (r > 1.2) c.box(on(middle, r - 0.8, a + 0.05).add(0, high * 0.15, 0), along.scale(0.1), UP.scale(high * 0.15), way.scale(0.05), DEEP);
            }
        }
    }

    /** Bits of the air broken out along a line: flat four-cornered shards that fly off, turn, and get smaller in steps. */
    private static void shards(ZeroLatencyPixels c, Vec3 a, Vec3 b, int count, float t, int life, int seed) {
        double kept = Math.ceil(Mth.clamp(1 - t / life, 0, 1) * 4) / 4;
        for (int i = 0; i < count; i++) {
            Vec3 out = new Vec3(hash(seed + i * 3) - 0.5, hash(seed + i * 3 + 1) - 0.35, hash(seed + i * 3 + 2) - 0.5).normalize();
            Vec3 at = a.lerp(b, hash(seed + i * 11)).add(out.scale(0.3 + (0.12 + 0.2 * hash(i * 5)) * t)).add(0, -0.008 * t * t, 0);
            if (c.eye.distanceToSqr(at) < 4) continue;
            double size = (0.08 + 0.12 * hash(i * 7 + seed)) * kept, turn = i + t * 0.35;
            Vec3 x = c.right.scale(Math.cos(turn) * size).add(c.up.scale(Math.sin(turn) * size)), y = c.up.scale(Math.cos(turn) * size).subtract(c.right.scale(Math.sin(turn) * size));
            c.quad(at.subtract(x), at.subtract(y.scale(0.4)), at.add(x), at.add(y), i % 3 == 0 ? WHITE : i % 3 == 1 ? TEAL : DEEP);
        }
    }

    private static final class CutBurst extends Fx {
        final Cut cut;
        final int seed = RANDOM.nextInt(1000);
        final double[] angles = new double[3];

        CutBurst(Cut cut) {
            super(13);
            this.cut = cut;
            for (int i = 0; i < angles.length; i++) angles[i] = RANDOM.nextDouble() * Math.PI;
        }

        @Override
        void draw(ZeroLatencyPixels c, float t) {
            float open = Math.min(1, t / 2), left = Mth.clamp(1 - (t - 3) / (life - 3), 0, 1);
            double kept = Math.ceil(left * 4) / 4;
            Vec3 more = cut.b.subtract(cut.a).normalize().scale(1.6 * open);
            Vec3 a = cut.a.subtract(more), b = cut.b.add(more);
            c.blade(a, b, (0.12 + 0.2 * open) * kept, 0.6, 2.2, 3, seed);
            // Smaller ones break out of it.
            for (int i = 0; i < angles.length; i++) {
                float late = Mth.clamp((t - 1 - i * 0.4f) / 3, 0, 1);
                if (late > 0) slash(c, a.lerp(b, (i + 0.5) / angles.length), 1.1 * late, angles[i], 0.07 * kept);
            }
            shards(c, a, b, 10, t, life, seed);
        }
    }

    private static final class MarkBurst extends Fx {
        final Mark mark;

        MarkBurst(Mark mark) {
            super(12);
            this.mark = mark;
        }

        @Override
        void draw(ZeroLatencyPixels c, float t) {
            float open = Math.min(1, t / 2.5f), left = Mth.clamp(1 - (t - 3) / (life - 3), 0, 1);
            double kept = Math.ceil(left * 4) / 4;
            for (int i = 0; i < mark.cuts; i++) slash(c, mark.at, mark.half * (1 + open * 1.1), ANGLES[i % 3], (0.09 + 0.09 * open) * kept);
            if (kept > 0) c.sprite(STAR, mark.at.add(0, 0.2, 0), (0.06 + mark.cuts * 0.025) * (0.5 + 0.5 * open) * kept);
            shards(c, mark.at, mark.at, 4 + mark.cuts * 2, t, life, mark.cuts * 31);
        }
    }

    /** The great clock bursts into its pieces. */
    private static final class Shatter extends Fx {
        final Vec3 middle, x;

        Shatter(Vec3 middle, Vec3 ahead) {
            super(16);
            this.middle = middle;
            this.x = new Vec3(-ahead.z, 0, ahead.x);
        }

        @Override
        void draw(ZeroLatencyPixels c, float t) {
            double kept = Math.ceil(Mth.clamp(1 - t / life, 0, 1) * 4) / 4;
            for (int i = 0; i < 90; i++) {
                double a = i * 2.39996, r = 14.5 * DOT * (i % 3 == 0 ? 0.3 + 0.6 * hash(i) : 1);
                Vec3 out = x.scale(Math.sin(a)).add(UP.scale(Math.cos(a)));
                Vec3 at = middle.add(out.scale(r + t * (0.1 + 0.12 * hash(i * 3)))).add(x.cross(UP).scale((hash(i * 7) - 0.5) * t * 0.25)).add(0, -0.012 * t * t, 0);
                c.cube(at, 0.13 * kept * (0.5 + hash(i * 13)), i % 4 == 0 ? WHITE : i % 4 == 1 ? TEAL : i % 4 == 2 ? PALE : DEEP);
            }
        }
    }

    /** The sword itself, as long as the arena is wide: it stands up in the sky ahead, broadside, comes down across everything, and the air stays split. */
    private static final class Split extends Fx {
        /** Until when it comes, and until when it stands there for one to see it. */
        private static final int COMES = 4, WAITS = 8;
        /** How high its tip is at first and at last, as an angle from the floor, how far ahead it comes down, and how high the hand is that isn't there. */
        private static final double UP_AT = 1.2, DOWN = -0.03, AHEAD = 8, HAND = 0.45;
        final int owner, hits;
        final double reach;
        final Vec3 way, side;
        Vec3 middle;

        Split(int owner, Vec3 middle, Vec3 way, double reach, int hits) {
            super(hits + 16);
            this.owner = owner;
            this.middle = middle;
            this.reach = reach;
            this.hits = Math.max(WAITS + 1, hits);
            this.way = way;
            this.side = new Vec3(-way.z, 0, way.x);
        }

        /** Where the hand would be, to the left. */
        private Vec3 hand() {
            return middle.add(way.scale(AHEAD)).add(side.scale(-reach * 0.55)).add(0, HAND, 0);
        }

        @Override
        void tick() {
            Entity entity = level == null ? null : level.getEntity(owner);
            if (entity != null && age < COMES) middle = entity.position();
            if (age != hits) return;
            Vec3 a = hand();
            for (int i = 0; i <= 24; i++) sparks(a.add(side.scale(reach * i / 24)).add(0, 0.2 - HAND, 0), 5, 0.15, 0.4);
            LIVE.add(new Wall(middle, 3, reach + 2, 10, 4));
            if (own(owner)) {
                ImpactFx.kick(5, 9);
                CameraClient.shake(0.8);
            }
        }

        private double angle(float t) {
            float part = Mth.clamp((t - WAITS) / (hits - WAITS), 0, 1);
            // Drawn back a little before it falls.
            double back = t < WAITS ? 0.12 * Mth.clamp((t - COMES) / (WAITS - COMES), 0, 1) : 0.12 * (1 - part);
            return Mth.lerp(part * part * part, UP_AT, DOWN) + back;
        }

        private Vec3 out(double angle) {
            return side.scale(Math.cos(angle)).add(0, Math.sin(angle), 0);
        }

        /** The item's own model, many times as long as it is in a hand. */
        void sword(Vec3 eye, float t) {
            float size = Math.min(1, t / COMES);
            if (t > hits + 4) size = Math.max(0, 1 - (t - hits - 4) / 4);
            if (size <= 0.02f) return;
            Minecraft mc = Minecraft.getInstance();
            // Two of its three blocks are blade.
            float scale = (float) (reach / 2) * size;
            double angle = angle(t);
            Vec3 at = hand().subtract(eye);
            Vector3f along = out(angle).toVector3f(), back = out(angle + Math.PI / 2).toVector3f();
            PoseStack pose = new PoseStack();
            pose.translate(at.x, at.y, at.z);
            // The blade is the model's y, and its edge looks along -z: that is where it goes.
            pose.mulPose(new Quaternionf().setFromNormalized(new Matrix3f(new Vector3f(along).cross(back), along, back)));
            pose.scale(scale, scale, scale);
            // From the guard on it is above the hand.
            pose.translate(0, 0.5f, 0);
            MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
            mc.getItemRenderer().renderStatic(new ItemStack(MeleeModule.ZERO_LATENCY.get()), ItemDisplayContext.NONE, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, buffers, mc.level, 0);
            buffers.endBatch();
        }

        @Override
        void draw(ZeroLatencyPixels c, float t) {
            Vec3 hand = hand();
            float left = t <= hits ? 1 : Mth.clamp(1 - (t - hits) / (life - hits), 0, 1);
            double kept = Math.ceil(left * 4) / 4;
            double now = angle(t), top = UP_AT + 0.12;
            // The sky it has come through: two crescents of steps, one behind the other.
            if (t > WAITS && now < top - 0.03) {
                c.crescent(hand, side, UP, 3.4 * (reach / 16), reach + 0.9, top, now, left, 3);
                c.crescent(hand.add(way.scale(0.4)), side, UP, 1.6 * (reach / 16), reach * 0.62, top, now, left, 3);
            }
            if (t < hits + 5) {
                Vec3 out = out(now), over = out(now + Math.PI / 2), a = hand.add(out.scale(1));
                float lit = Math.min(1, t / COMES) * left;
                // Blocks march up both its sides, the back of it wider than the edge.
                for (int i = 0; i < 30; i++) {
                    double along = (i + t * 0.9) % 30 / 30.0;
                    double wide = 1.15 + 0.3 * hash(i);
                    Vec3 at = a.add(out.scale(along * reach)).add(over.scale(i % 2 == 0 ? wide : -wide));
                    double half = (0.1 + 0.1 * hash(i * 3)) * Math.ceil(lit * 4) / 4;
                    c.box(at, out.scale(half * 2.5), over.scale(half), way.scale(half), i % 4 == 0 ? WHITE : i % 4 == 1 ? PALE : i % 4 == 2 ? TEAL : DEEP);
                }
                // The glint runs up it before it falls.
                if (t < WAITS + 1) c.sprite(STAR, a.lerp(hand.add(out.scale(reach + 1)), Mth.clamp((t - 2) / (WAITS - 2), 0.05f, 1)).subtract(way.scale(0.6)), 0.2 * lit);
            }
            // The split it leaves, from one side to the other, with slabs of light standing in it that sink.
            if (t > hits) {
                Vec3 middle = hand.add(side.scale(reach * 0.55)).add(0, 0.15 - HAND, 0);
                double wide = reach * Math.min(1, (t - hits) / 3);
                Vec3 a = middle.subtract(side.scale(wide)), b = middle.add(side.scale(wide));
                for (int i = -26; i <= 26; i++) {
                    double s = i * reach / 26;
                    if (Math.abs(s) > wide) continue;
                    Vec3 foot = middle.add(side.scale(s));
                    double high = snap((1 + 4 * hash(i * 9 + 40)) * kept * c.clear(foot.add(0, 1, 0), 2.5, 6)), thick = 0.07 + 0.1 * hash(i * 5);
                    if (high <= 0) continue;
                    c.box(foot.add(0, high * 0.3, 0), side.scale(thick), UP.scale(high * 0.3), way.scale(0.07), MID);
                    c.box(foot.add(0, high * 0.75, 0), side.scale(thick * 0.7), UP.scale(high * 0.15), way.scale(0.06), TEAL);
                    c.box(foot.add(0, high * 0.95, 0), side.scale(thick * 0.4), UP.scale(high * 0.05), way.scale(0.05), WHITE);
                }
                c.blade(a, b, (0.3 + 0.15 * hash(1)) * kept, 0.5, 2, 2, 7);
                shards(c, a, b, 60, t - hits, life - hits, 91);
            }
        }
    }

    /** A cut of the chain once more, by a blade that nobody holds. */
    private static final class Ghost extends Fx {
        private static final int BEFORE = 3;
        final int owner, hits;
        final Vec3 way;
        final double reach;
        final Hit.Way kind;
        Vec3 at;

        Ghost(ZeroLatencyPayload p) {
            super(p.ticks() + 8);
            owner = p.owner();
            hits = p.ticks();
            way = p.b();
            reach = p.size();
            at = p.a();
            Hit.Way[] ways = Hit.Way.values();
            kind = ways[Mth.clamp(p.n(), 0, ways.length - 1)];
        }

        @Override
        void draw(ZeroLatencyPixels c, float t) {
            float since = t - (hits - BEFORE);
            if (since < 0) return;
            Entity entity = level == null ? null : level.getEntity(owner);
            if (entity != null && t < hits) at = entity.getPosition(t - age);
            float swung = Math.min(1, since / BEFORE), left = Mth.clamp(1 - (t - hits) / (life - hits), 0, 1), eased = 1 - (1 - swung) * (1 - swung);
            Vec3 side = new Vec3(-way.z, 0, way.x);
            // It stands across the view, or one would only see its edge, and hangs through below the middle of it.
            boolean down = kind != Hit.Way.FROM_RIGHT && kind != Hit.Way.FROM_LEFT;
            double lean = down ? 1.25 : 0.42, hand = kind == Hit.Way.FROM_LEFT ? -1 : 1;
            Vec3 start = side.scale(hand * Math.cos(lean)).add(UP.scale(Math.sin(lean))), belly = side.scale(hand * Math.sin(lean)).subtract(UP.scale(Math.cos(lean)));
            Vec3 middle = at.add(way.scale(reach * 0.62)).add(0, down ? 1.5 : 1.9, 0).subtract(belly.scale(down ? 1.2 : 0.6));
            double r = down ? 2.9 : 2.7;
            double now = Mth.lerp(eased, -1.3, 1.3);
            c.crescent(middle, belly, start.scale(-1), 1.0, r, -1.3, now, left, 1.8);
            // The blade that nobody holds, and two late pictures of it: the lag it is named for.
            if (t < hits + 2) {
                // In your own eyes the late ones would stand in the middle of the view.
                for (int i = inOwnEyes(owner) ? 0 : 2; i >= 0; i--) {
                    double a = Math.max(-1.3, now - i * 0.45);
                    Vec3 out = belly.scale(Math.cos(a)).add(start.scale(-Math.sin(a))), over = belly.scale(-Math.sin(a)).add(start.scale(-Math.cos(a)));
                    katana(c, middle.add(out.scale(r * 0.3)), out, over, r * 0.78, i);
                }
            }
        }

        /** A katana of pixels from its hilt along {@code out}, its edge to {@code over}. The late ones are dark and full of holes. */
        private static void katana(ZeroLatencyPixels c, Vec3 foot, Vec3 out, Vec3 over, double length, int late) {
            int n = 24;
            double step = length / n;
            for (int i = 0; i < n; i++) {
                if (late > 0 && (i + late) % (late + 1) == 0) continue;
                // A little curve toward its tip.
                double bend = Math.round(Math.pow(i / (double) n, 2) * 3) * -0.0625;
                Vec3 a = foot.add(out.scale(i * step)).add(over.scale(bend)), b = foot.add(out.scale((i + 1) * step)).add(over.scale(bend));
                if (c.eye.distanceToSqr(a) < 3) continue;
                if (i < 5) slice(c, a, b, over, -0.07, 0.07, late > 0 ? INK : i % 2 == 0 ? DEEP : INK);
                else if (i == 5) slice(c, a, b, over, -0.22, 0.22, late > 0 ? DEEP : PALE);
                else {
                    double tip = i > n - 4 ? 0.5 : 1;
                    slice(c, a, b, over, -0.09 * tip, 0, late > 0 ? DEEP : TEAL);
                    slice(c, a, b, over, 0, 0.09 * tip, late > 0 ? MID : WHITE);
                }
            }
        }

        private static void slice(ZeroLatencyPixels c, Vec3 a, Vec3 b, Vec3 over, double low, double high, int rgb) {
            c.quad(a.add(over.scale(low)), b.add(over.scale(low)), b.add(over.scale(high)), a.add(over.scale(high)), rgb);
        }
    }

    // --- the edge of the screen -----------------------------------------------------------------

    /** For whoever stopped the time, a frame of dark steps round the screen and the corners of a paused picture. The middle stays open. */
    private static void edges(RenderGuiEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        Field field = mc.player == null ? null : FIELDS.get(mc.player.getId());
        if (field == null) return;
        float age = field.age + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        GuiGraphics g = event.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight(), band = Math.max(4, h / 30);
        int steps = Math.min(3, 1 + (int) (age / 2)) + (field.closedAt >= 0 && age - field.closedAt > field.closing / 2f ? 1 : 0);
        for (int i = 0; i < steps; i++) {
            int argb = Math.max(30, 120 - i * 30) << 24 | INK, o = i * band;
            g.fill(o, o, w - o, o + band, argb);
            g.fill(o, h - o - band, w - o, h - o, argb);
            g.fill(o, o + band, o + band, h - o - band, argb);
            g.fill(w - o - band, o + band, w - o, h - o - band, argb);
        }
        int px = Math.max(2, h / 120), in = band, arm = px * 8;
        for (int i = 0; i < 4; i++) {
            int x = i % 2 == 0 ? in : w - in, y = i < 2 ? in : h - in, dx = i % 2 == 0 ? 1 : -1, dy = i < 2 ? 1 : -1;
            fill(g, x, y, x + dx * arm, y + dy * px, 0xFF000000 | TEAL);
            fill(g, x, y, x + dx * px, y + dy * arm, 0xFF000000 | TEAL);
            fill(g, x + dx * px * 2, y + dy * px * 2, x + dx * px * 4, y + dy * px * 4, 0xFF000000 | PALE);
        }
    }

    private static void fill(GuiGraphics g, int x0, int y0, int x1, int y1, int argb) {
        g.fill(Math.min(x0, x1), Math.min(y0, y1), Math.max(x0, x1), Math.max(y0, y1), argb);
    }
}
