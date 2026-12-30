package com.killclaude.client.menu.workshop;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * Claude at his workbench, behind the main menu. He builds on the first layer, block by block, under a lamp. Until he is saved it is
 * night, the other worlds are under sheets, and now and then a gray block turns up that he didn't put there. Afterwards it is morning.
 * He looks up at whatever room of the plan you point at ({@link #point}).
 */
public final class Workshop {
    private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    private static final ResourceLocation VIEW = KcIds.id("textures/gui/title/window.png"), GLOW = KcIds.id("textures/gui/title/glow.png"), SHADOW = KcIds.id("textures/gui/title/shadow.png");
    /** Where the back wall stands. */
    private static final float WALL = 56;
    /** Where visitors stand on the little world: its lowest terrace reaches from -11 to -3, and the garden's first leaves are at -10.5. */
    private static final float FRONT = -10.3f;
    /** Half of what must fit beside the plan, as the tangent of the angle it is seen under: the little world and Claude. */
    private static final float NEEDS = 0.2f;
    private static final Matrix4f HERE = new Matrix4f();
    private static final Vector3f AMBIENT_NIGHT = new Vector3f(0.165f, 0.176f, 0.298f), AMBIENT_DAY = new Vector3f(0.49f, 0.455f, 0.502f);
    private static final Vector3f OUTSIDE_NIGHT = new Vector3f(0.29f, 0.353f, 0.627f), OUTSIDE_DAY = new Vector3f(1, 0.878f, 0.69f);
    /** Blocks of the garden that are always there; Claude places the rest. */
    private static final int PLANTED = 2, PLANTED_AFTER = 6;
    /** Seconds: when the first block nobody asked for turns up, and how long until the next. */
    private static final float FIRST_PRANK = 16, NEXT_PRANK = 34;

    private static @Nullable ShaderInstance shader, windowShader;

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterShadersEvent event) -> {
            try {
                event.registerShader(new ShaderInstance(event.getResourceProvider(), KcIds.id("workshop"), DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL), loaded -> shader = loaded);
                event.registerShader(new ShaderInstance(event.getResourceProvider(), KcIds.id("workshop_window"), DefaultVertexFormat.POSITION_TEX), loaded -> windowShader = loaded);
            } catch (IOException e) {
                KillClaude.LOGGER.error("[menu] the workshop's shaders could not be loaded", e);
            }
        });
    }

    private static final class Puff {
        final Vector3f at, speed;
        final float r, g, b;
        float left = 0.6f;

        Puff(Vector3f at, Vector3f speed, int colour) {
            this.at = at;
            this.speed = speed;
            r = (colour >> 16 & 255) / 255f;
            g = (colour >> 8 & 255) / 255f;
            b = (colour & 255) / 255f;
        }
    }

    private final Random random = new Random();
    private final boolean won, calm;
    private final Part room = Part.group(), lamp = Part.group(), gray, held;
    private final Part face;
    private final Figure claude;
    private final List<Part> garden;
    private final List<Figure> guests = new ArrayList<>(), dummies = new ArrayList<>();
    private final List<Puff> puffs = new ArrayList<>();
    private final float[][] motes = new float[46][];
    private final Map<ResourceLocation, List<Part>> seen = new HashMap<>();

    private boolean lit;
    private @Nullable String pointed;
    private float time, power, day, cold, flicker, dive;
    private float prank, nextPrank = FIRST_PRANK;
    /** The block in Claude's hand, and for how long he has been at it. */
    private @Nullable Part job;
    private float jobTime, rest;
    private boolean placed;
    /** He says that he didn't put that there. Read and cleared by the menu. */
    private boolean puzzled;
    private boolean talking;
    private final Matrix4f view = new Matrix4f(), projection = new Matrix4f();

    /** @param calm nothing sways and nobody hops, for players who have turned the menu's movement off */
    public Workshop(boolean won, boolean calm) {
        this.won = won;
        this.calm = calm;
        day = won ? 1 : 0;
        build();

        Part.Model world = room(Part.model("terraces", Set.of("face_off", "planks")));
        world.all().at(0, 12, 0);
        world.bone("scaffold").shown = !won;
        face = world.bone("face");
        garden = world.bone("garden").parts;
        for (int i = 0; i < garden.size(); i++) garden.get(i).shown = i < (won ? PLANTED_AFTER : PLANTED);

        claude = new Figure(KcIds.id("textures/entity/claude/host.png"), false, 0.94f).eyes();
        claude.all.at(-27, 0, 8).turn.y = -0.62f;
        room.add(claude.all);
        Part hand = claude.rightArm.add(Part.group()).at(0, -11, -3);
        held = hand.add(new Part(KcIds.id("textures/block/world_terraces.png"))).at(0, -1, 0);
        held.size.set(1.05f);
        held.shown = false;

        Minecraft mc = Minecraft.getInstance();
        PlayerSkin me = mc.getSkinManager().getInsecureSkin(mc.getGameProfile());
        // Along the front edge of the lowest terrace, before the garden: nobody stands in a tree, whatever Claude has planted so far.
        float[][] spots = {{4.2f, FRONT}, {0.9f, FRONT}, {-2.4f, FRONT}, {-5.7f, FRONT}};
        for (int i = 0; i < 4; i++) {
            ResourceLocation skin = i == 0 ? me.texture() : ResourceLocation.withDefaultNamespace("textures/entity/player/wide/" + List.of("", "alex", "zuri", "kai").get(i) + ".png");
            guests.add(visitor(skin, i == 0 && me.model() == PlayerSkin.Model.SLIM, spots[i][0], spots[i][1]));
        }
        dummies.add(visitor(KcIds.id("textures/entity/claude/dummy.png"), false, 2.6f, FRONT));
        dummies.add(visitor(KcIds.id("textures/entity/claude/dummy.png"), false, -1.4f, FRONT));

        gray = room.add(Part.solid("gray_concrete", -6, 16, -6, 7, 4, 5).tint(1.9f, 1.95f, 2));
        gray.shown = false;
        for (int i = 0; i < motes.length; i++) motes[i] = new float[] {(random.nextFloat() - 0.5f) * 90 - 6, 10 + random.nextFloat() * 54, (random.nextFloat() - 0.5f) * 50, random.nextFloat() * 9};
    }

    private Part.Model room(Part.Model model) {
        room.add(model.all());
        return model;
    }

    private Figure visitor(ResourceLocation skin, boolean slim, float x, float z) {
        Figure figure = new Figure(skin, slim, 0.17f);
        figure.x = x;
        figure.z = z;
        room.add(figure.all);
        return figure;
    }

    /** The room itself: floor, wall, window, shelves, the bench and what stands on them. */
    private void build() {
        blocks("spruce_planks", -160, -16, -64, 20, 1, 8);
        blocks("dark_oak_planks", -160, 0, WALL, 20, 1, 1);
        blocks("dark_oak_planks", -160, 64, WALL, 20, 3, 1);
        blocks("dark_oak_planks", 0, 16, WALL, 10, 3, 1);
        blocks("dark_oak_planks", -160, 16, WALL, 6, 3, 1);
        String beam = "stripped_spruce_log";
        room.add(Part.solid(beam, 2, 0, WALL - 3, 8, 112, 8));
        room.add(Part.solid(beam, -66, 0, WALL - 3, 8, 112, 8));
        for (int x = -152; x < 160; x += 16) room.add(Part.solid(beam, x, 80, WALL - 4, 16, 8, 8));
        for (int y : new int[] {15, 39, 63}) room.add(Part.solid(beam, -32, y, WALL - 1, 64, y == 39 ? 2 : 4, 5));
        for (int x : new int[] {-64, -43, -21, 0}) room.add(Part.solid(beam, x, 16, WALL - 1, 2, 48, 4));
        blocks("bookshelf", -128, 0, WALL - 20, 3, 2, 1);
        blocks("bookshelf", -128, 32, WALL - 20, 2, 3, 1);

        room(Part.model("table", Set.of()));
        small(won ? "fine_print" : "sheet", -88, 32, 46, 0.6f, 0.1f);
        small(won ? "sandbox" : "sheet", -46, 20, WALL - 10, 0.5f, 0.15f);
        room.add(Part.solid(beam, -46, 16.5f, WALL - 10, 36, 3, 16));

        // Minecraft's lantern has its frames below each other in one picture.
        float[] side = {0, 2, 6, 7}, top = {0, 9, 6, 6}, capSide = {1, 0, 4, 2}, cap = {1, 10, 4, 4};
        Part light = lamp.add(new Part(Part.block("lantern")));
        light.box(-3, -7, -3, 6, 7, 6, new Part.Skin(16, 48, side, side, side, side, top, top), 0);
        light.box(-2, 0, -2, 4, 2, 4, new Part.Skin(16, 48, capSide, capSide, capSide, capSide, cap, cap), 0);
        light.glows = true;
        lamp.add(Part.solid("gray_concrete", 0, 2, 0, 1, 60, 1).tint(0.33f, 0.33f, 0.33f));
        room.add(lamp);
    }

    private void blocks(String block, float x, float y, float z, int across, int up, int deep) {
        Part part = room.add(new Part(Part.block(block)));
        Part.Skin skin = Part.Skin.block(16, 16, 16);
        for (int i = 0; i < across; i++) for (int j = 0; j < up; j++) for (int k = 0; k < deep; k++) part.box(x + i * 16, y + j * 16, z + k * 16, 16, 16, 16, skin, 0);
    }

    private void small(String world, float x, float y, float z, float size, float turn) {
        Part part = room(Part.model(world, Set.of())).all().at(x, y, z);
        part.size.set(size);
        part.turn.y = turn;
    }

    // ---- What the menu tells it --------------------------------------------------------------------

    /** Turns the lamp on. @param strike with a flicker, as if somebody just did it */
    public void light(boolean strike) {
        lit = true;
        if (strike) {
            flicker = 0.25f;
            puff(new Vector3f(4, 56, -10), 0xFFD9A0, 4);
        } else power = won ? 0.75f : 1;
    }

    /** The button under the mouse, or null. */
    public void point(@Nullable String id) {
        if (id != null && pointed == null && prank > 0) {
            // He has something better to look at.
            prank = 0;
            gray.shown = false;
            nextPrank = NEXT_PRANK;
        }
        pointed = id;
    }

    /** Into the little world. */
    public void dive() {
        if (dive == 0) dive = 0.001f;
    }

    /** Whether he has a bubble over his head: then he looks at you. */
    public void talking(boolean talks) {
        talking = talks;
    }

    /** True once each time he finds something he didn't build. */
    public boolean puzzled() {
        boolean was = puzzled;
        puzzled = false;
        return was;
    }

    /** For tests and pictures: the block that nobody put there, now. */
    public void prankNow() {
        nextPrank = 0;
    }

    /** Whether that block stands there. */
    public boolean pranked() {
        return gray.shown && prank > 3;
    }

    /** Where the bubble over Claude's head points at, as shares of the screen from the top left. */
    public float[] mouth() {
        Vector4f p = new Vector4f(-28, 38, 8, 1);
        view.transform(p);
        projection.transform(p);
        return new float[] {p.x / p.w * 0.5f + 0.5f, 0.5f - p.y / p.w * 0.5f};
    }

    // ---- What happens ------------------------------------------------------------------------------

    private static float toward(float from, float to, float step) {
        return from + (to - from) * Math.min(1, step);
    }

    private boolean pointedAt(String... ids) {
        for (String id : ids) if (id.equals(pointed)) return true;
        return false;
    }

    public void step(float dt) {
        time += dt;
        float sway = calm ? 0 : Mth.sin(time * 1.1f) * 1.4f;
        lamp.at.set(6 + sway, 59, -6);
        lamp.turn.z = sway * 0.022f;
        float want = !lit ? 0 : won ? 0.75f : 1;
        if (pointedAt("quit")) want *= 0.28f;
        if (pointedAt("settings")) want *= 1.12f + (calm ? 0 : Mth.sin(time * 5) * 0.25f);
        flicker = Math.max(0, flicker - dt);
        if (flicker > 0 && !calm) want *= Mth.sin(time * 70) > 0 ? 0.35f : 1;
        power = toward(power, want, dt * 9);
        cold = toward(cold, !won && (flicker > 0 || prank > 1.1f && prank < 4.2f) ? 1 : 0, dt * 8);
        face.shown = power > 0.15f;

        boolean busy = lit && dive == 0;
        if (busy && !won) prank(dt);
        if (busy && job == null && prank == 0 && pointed == null) pickUp(dt);
        float arm = job == null ? 0 : work(dt), turn = 0, nod = 0.42f;
        for (Part block : garden) {
            if (block.pop <= 0) continue;
            block.pop = Math.max(0, block.pop - dt);
            float wide = 1 + Mth.sin(block.pop / 0.25f * Mth.PI) * 0.3f;
            block.size.set(wide, 2 - wide, wide);
        }

        if (prank > 0 && prank < 1.5f) {
            turn = 1.5f;
            nod = -0.05f;
        } else if (prank >= 1.5f) {
            nod = 0.38f;
            if (prank > 4.2f) arm = 1;
        }
        boolean facing = pointed != null || talking && prank == 0;
        if (facing) {
            turn = -0.05f;
            nod = 0.02f;
        }
        if (pointedAt("settings")) {
            turn = 0.35f;
            nod = -0.45f;
            arm = 1.5f;
        }
        if (pointedAt("credits")) nod = 0.5f;
        if (!lit) {
            nod = 0.55f;
            turn = 0;
        }
        float ease = dt * 9;
        Vector3f head = claude.head.turn;
        head.y = toward(head.y, turn + (facing || calm ? 0 : Mth.sin(time * 0.7f) * 0.08f), ease);
        head.x = toward(head.x, -nod, ease);
        head.z = toward(head.z, prank > 1.9f && prank < 4.2f ? 0.24f : 0, ease);
        boolean wave = pointedAt("play", "continue", "multiplayer", "join");
        claude.rightArm.turn.x = toward(claude.rightArm.turn.x, arm * 1.35f + (arm > 0 ? 0 : 0.5f + Mth.sin(time * 2) * 0.03f), ease);
        claude.leftArm.turn.x = toward(claude.leftArm.turn.x, wave ? 2.7f : 0.42f, ease);
        claude.leftArm.turn.z = wave && !calm ? -0.25f + Mth.sin(time * 11) * 0.22f : 0;
        claude.all.at.y = calm ? 0 : Mth.sin(time * 1.6f) * 0.12f;
        if (!calm) claude.blink(time);

        visitors(dt);
        puffs.removeIf(puff -> {
            puff.left -= dt;
            puff.speed.y -= 22 * dt;
            puff.at.fma(dt, puff.speed);
            return puff.left <= 0;
        });
        if (dive > 0) dive += dt * 0.85f;
    }

    /** Who stands on the little world depends on what you point at: you, your party, or the dummies. */
    private void visitors(float dt) {
        int come = pointedAt("play", "continue") ? 1 : pointedAt("multiplayer", "join") ? 4 : 0;
        for (int i = 0; i < guests.size(); i++) {
            Figure guest = guests.get(i);
            guest.asked = i < come ? guest.asked + dt : 0;
            // Whoever joins a friend comes last.
            float late = pointedAt("join") ? i == 0 ? 0.35f : 0 : i * 0.09f;
            boolean here = i < come && guest.asked > late;
            guest.here = toward(guest.here, here ? 1 : 0, dt * (here ? 11 : 16));
            guest.all.shown = guest.here > 0.02f;
            float hop = calm ? 0 : Math.abs(Mth.sin(time * 6 + i * 1.3f)) * 0.7f;
            guest.all.at(guest.x, 16 + hop + (1 - guest.here) * 14, guest.z);
            guest.rightArm.turn.x = 2.6f + (calm ? 0 : Mth.sin(time * 12 + i) * 0.4f);
        }
        for (int i = 0; i < dummies.size(); i++) {
            Figure dummy = dummies.get(i);
            boolean here = pointedAt("playground");
            dummy.here = toward(dummy.here, here ? 1 : 0, dt * 12);
            dummy.all.shown = dummy.here > 0.02f;
            dummy.all.at(dummy.x, 16 + (1 - dummy.here) * 12, dummy.z).turn.z = here && !calm ? Mth.sin(time * 14 + i * 2) * 0.12f : 0;
        }
    }

    /** The lamp flickers, a gray block stands in the garden, he looks at it, and throws it out. */
    private void prank(float dt) {
        if (prank == 0) {
            if (pointed != null || (nextPrank -= dt) > 0 || job != null) return;
            prank = 0.001f;
        }
        float before = prank;
        prank += dt;
        if (before < 1.1f && prank >= 1.1f) {
            flicker = 0.45f;
            gray.shown = true;
            gray.at(-6, 16, -6).turn.zero();
            puff(gray.at, 0x8D939C, 10);
        }
        if (before < 2.6f && prank >= 2.6f) puzzled = true;
        if (before < 4.6f && prank >= 4.6f) puff(gray.at, 0x8D939C, 6);
        if (prank > 4.6f) {
            float k = (prank - 4.6f) / 0.9f;
            gray.at(-6 - 46 * k, 18 + 34 * k - 40 * k * k, -6 - 22 * k).turn.set(k * 5, k * 3, 0);
        }
        if (prank >= 5.5f) {
            gray.shown = false;
            prank = 0;
            nextPrank = NEXT_PRANK;
        }
    }

    private void pickUp(float dt) {
        rest -= dt;
        if (rest > 0) return;
        int always = won ? PLANTED_AFTER : PLANTED;
        for (Part block : garden) {
            if (block.shown) continue;
            job = block;
            jobTime = 0;
            placed = false;
            held.copy(block);
            held.shown = true;
            return;
        }
        // The garden is full: he starts over.
        for (int i = always; i < garden.size(); i++) {
            garden.get(i).shown = false;
            puff(middle(garden.get(i)), 0xE8F0D8, 3);
        }
        rest = 1.2f;
    }

    /** @return how far his arm is out */
    private float work(float dt) {
        jobTime += dt;
        float at = jobTime;
        if (at > 0.72f && !placed) {
            placed = true;
            held.shown = false;
            job.shown = true;
            job.pop = 0.25f;
            puff(new Vector3f(job.at).add(0, 12, 0), 0xFFF2DD, 7);
        }
        if (at > 1.3f) {
            job = null;
            rest = 0.55f + random.nextFloat() * 0.9f;
        }
        return at < 0.5f ? at / 0.5f : at < 0.75f ? 1 : Math.max(0, 1 - (at - 0.75f) / 0.4f);
    }

    private static Vector3f middle(Part block) {
        return block.world.getTranslation(new Vector3f());
    }

    private void puff(Vector3f at, int colour, int count) {
        for (int i = 0; i < count; i++) puffs.add(new Puff(new Vector3f(at), new Vector3f((random.nextFloat() - 0.5f) * 9, random.nextFloat() * 9, (random.nextFloat() - 0.5f) * 9), colour));
    }

    // ---- Drawing -----------------------------------------------------------------------------------

    /**
     * Fills the screen with it.
     *
     * @param middle where the bench belongs, as a share of the screen's width from the left, so the plan doesn't cover it
     * @param free how wide the part beside the plan is, in screen heights
     */
    public void draw(float middle, float free) {
        if (shader == null || windowShader == null) return;
        Minecraft mc = Minecraft.getInstance();
        float aspect = (float) mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight());
        // On a very wide screen it comes nearer instead of showing where the room ends.
        float usual = (float) Math.tan(Math.toRadians(16)) * Math.min(1, 2.4f / aspect);
        // In a narrow window it steps back, so that the bench still fits beside the plan.
        float half = Math.min(Math.max(usual, NEEDS / Math.max(0.01f, free)), (float) Math.tan(Math.toRadians(27)));
        // Unmoved, the bench is at 0.752 of the width; from further back it is nearer the middle.
        float aside = Math.max(-0.2f, middle * 2 - 1 - 0.504f * usual / half);
        projection.setPerspective(2 * (float) Math.atan(half), aspect, 1, 900).m20(-aside);
        float k = Math.min(1, dive), in = k * k * (3 - 2 * k), drift = calm ? 0 : Mth.sin(time * 0.12f) * 7;
        Vector3f eye = new Vector3f(13 + drift, 50, -104).lerp(new Vector3f(6, 24, -30), in), to = new Vector3f(19, 31.5f, 0).lerp(new Vector3f(3, 22, 6), in);
        view.setLookAt(eye.x, eye.y, eye.z, to.x, to.y, to.z, 0, 1, 0);

        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(projection, VertexSorting.DISTANCE_TO_ORIGIN);
        RenderSystem.getModelViewStack().pushMatrix().set(view);
        RenderSystem.applyModelViewMatrix();
        RenderSystem.clearColor(0, 0, 0, 1);
        RenderSystem.clear(16640, Minecraft.ON_OSX);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        RenderSystem.disableBlend();

        windowShader.safeGetUniform("Time").set(time);
        windowShader.safeGetUniform("Day").set(day);
        RenderSystem.setShader(() -> windowShader);
        RenderSystem.setShaderTexture(0, VIEW);
        BufferBuilder pane = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        pane.addVertex(23, 79, 130).setUv(0, 0);
        pane.addVertex(-127, 79, 130).setUv(1, 0);
        pane.addVertex(-127, -5, 130).setUv(1, 1);
        pane.addVertex(23, -5, 130).setUv(0, 1);
        BufferUploader.drawWithShader(pane.buildOrThrow());

        shader.safeGetUniform("Lamp").set(lamp.at.x, 56f, -6f);
        shader.safeGetUniform("Power").set(power);
        shader.safeGetUniform("Cold").set(cold);
        Vector3f ambient = new Vector3f(AMBIENT_NIGHT).lerp(AMBIENT_DAY, day), outside = new Vector3f(OUTSIDE_NIGHT).lerp(OUTSIDE_DAY, day);
        shader.safeGetUniform("Ambient").set(ambient.x, ambient.y, ambient.z);
        shader.safeGetUniform("Outside").set(outside.x, outside.y, outside.z);
        RenderSystem.setShader(() -> shader);
        seen.values().forEach(List::clear);
        room.place(HERE, seen);
        seen.forEach((texture, parts) -> {
            if (parts.isEmpty()) return;
            RenderSystem.setShaderTexture(0, texture);
            BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL);
            for (Part part : parts) part.draw(out);
            BufferUploader.drawWithShader(out.buildOrThrow());
        });

        air();
        RenderSystem.enableCull();
        RenderSystem.getModelViewStack().popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.restoreProjectionMatrix();
        // The buttons are drawn over all of it.
        RenderSystem.clear(256, Minecraft.ON_OSX);
    }

    /** Shadows, the lamp's glow, dust in its light and little puffs. */
    private void air() {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        BufferBuilder out = begin();
        shadow(out, 0, 0.2f, 0, 31, 30, 0.75f);
        shadow(out, -27, 0.3f, 8, 12, 10, 0.6f);
        draw(SHADOW, out);
        out = begin();
        for (Puff puff : puffs) card(out, puff.at.x, puff.at.y, puff.at.z, 0.35f, puff.r, puff.g, puff.b, Math.max(0, puff.left / 0.6f));
        draw(WHITE, out);

        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        out = begin();
        card(out, lamp.at.x, 56, -6, 27, 1, 1, 1, Math.min(1, power) * (1 - cold * 0.4f));
        draw(GLOW, out);
        out = begin();
        for (float[] mote : motes) {
            float own = mote[3], drift = calm ? 0 : time;
            card(out, mote[0] + Mth.sin(drift * 0.13f + own) * 7, mote[1] + Mth.sin(drift * 0.21f + own * 2) * 4, mote[2], 0.19f, 1, 0.85f, 0.63f,
                    Mth.clamp(power * (0.35f + 0.3f * Mth.sin(drift * 0.8f + own * 5)), 0, 1));
        }
        draw(WHITE, out);
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
    }

    private static BufferBuilder begin() {
        return Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    private static void draw(ResourceLocation texture, BufferBuilder out) {
        MeshData mesh = out.build();
        if (mesh == null) return;
        RenderSystem.setShaderTexture(0, texture);
        BufferUploader.drawWithShader(mesh);
    }

    private static void shadow(BufferBuilder out, float x, float y, float z, float w, float d, float strength) {
        out.addVertex(x - w, y, z - d).setUv(0, 0).setColor(1, 1, 1, strength);
        out.addVertex(x - w, y, z + d).setUv(0, 1).setColor(1, 1, 1, strength);
        out.addVertex(x + w, y, z + d).setUv(1, 1).setColor(1, 1, 1, strength);
        out.addVertex(x + w, y, z - d).setUv(1, 0).setColor(1, 1, 1, strength);
    }

    /** Turned to the camera. */
    private void card(BufferBuilder out, float x, float y, float z, float half, float r, float g, float b, float strength) {
        float rx = view.m00() * half, ry = view.m10() * half, rz = view.m20() * half, ux = view.m01() * half, uy = view.m11() * half, uz = view.m21() * half;
        out.addVertex(x - rx + ux, y - ry + uy, z - rz + uz).setUv(0, 0).setColor(r, g, b, strength);
        out.addVertex(x - rx - ux, y - ry - uy, z - rz - uz).setUv(0, 1).setColor(r, g, b, strength);
        out.addVertex(x + rx - ux, y + ry - uy, z + rz - uz).setUv(1, 1).setColor(r, g, b, strength);
        out.addVertex(x + rx + ux, y + ry + uy, z + rz + uz).setUv(1, 0).setColor(r, g, b, strength);
    }
}
