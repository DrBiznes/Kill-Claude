package com.killclaude.client;

import com.google.common.collect.MapMaker;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.KeyCaps;
import com.killclaude.client.hud.RunOver;
import com.killclaude.client.hud.Ui;
import com.killclaude.rooms.text.client.FloatingBox;
import com.killclaude.talk.BubbleLayout;
import com.killclaude.talk.Speaker;
import com.killclaude.world.shop.client.ShelfLook;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * What somebody says, over their head (docs/HUD_AND_UI.md §2y). The same rounded paper as the chats beside the builds
 * ({@code rooms/text/client/ChatBubbles}), headed with who speaks, and with a point towards them. While several talk, the newest
 * line hangs over its speaker, and the ones before it make room and fade a little.
 */
public final class SpeechBubble {
    private SpeechBubble() {}

    /**
     * Who speaks, as far as the box shows it.
     *
     * @param paper   the box
     * @param ink     their name, and their mark if it is drawn
     * @param mark    drawn before the name, seven by seven, or null
     * @param face    a player's skin whose face stands there instead, or null
     * @param letters the font they speak in
     */
    public record Look(int paper, int ink, @Nullable String[] mark, @Nullable ResourceLocation face, Style letters) {
        /** Ivory, his star and his own letters ({@link Fonts#VOICE}): nobody else has any of the three. */
        public static final Look CLAUDE = new Look(Ui.IVORY, Ui.CLAY, FloatingBox.STAR, null, Fonts.VOICE_STYLE);
        /** With the face that isn't his. Gray, as under the work orders. */
        public static final Look FORGED = new Look(Ui.IVORY, Ui.PLATE, FloatingBox.STAR, null, Fonts.VOICE_STYLE);
        /** A key. */
        public static final Look KEEPER = drawn(0xFF2F6E5E, "..###..", "..#.#..", "..###..", "...#...", "...##..", "...#...", "...##..");
        /** A house. */
        public static final Look LOCAL = drawn(0xFF7A4E2D, "...#...", "..###..", ".#####.", "#######", ".##.##.", ".##.##.", ".##.##.");
        /** A paw. */
        public static final Look PET = drawn(0xFF6B4A78, "..#.#..", "#.#.#.#", "#.....#", "..###..", ".#####.", ".#####.", "..#.#..");
        /** Somebody nobody has ever seen. */
        public static final Look UNSEEN = new Look(Ui.OAT, Ui.SLATE_3, null, null, Style.EMPTY);

        private static Look drawn(int ink, String... mark) {
            return new Look(Ui.OAT, ink, mark, null, Style.EMPTY);
        }

        /** One of the many with a player's skin. */
        public static Look face(ResourceLocation skin) {
            return new Look(Ui.OAT, Ui.SLATE_3, null, skin, Style.EMPTY);
        }

        /** Where the name begins. */
        private int indent() {
            return (face != null ? 8 : mark != null ? 7 : -MARK_GAP) + MARK_GAP;
        }
    }

    /** How wide a line may be. One that would take more than {@link #ROWS} rows, and one that brings its own, gets the second. */
    private static final int WIDTH = 124, WIDE = 190, ROWS = 4;
    private static final int LINE = 10, PAD_X = 6, PAD_Y = 5, HEAD = 11, MARK_GAP = 4, TAIL = 4;
    /** How big a letter's pixel is for each block of distance, and between which distances: further off it shrinks like anything else. */
    private static final float PIXEL = 0.0055f, NEAR = 2, FAR = 8;
    /** How far over the head its point ends, in blocks. */
    private static final double OVER = 0.12;
    /** How far towards the camera the bubble usually hangs. */
    private static final float CLOSER = 0.45f;
    private static final double SEEN = 20;
    /** How far in front of a wall it stops. */
    private static final double WALL = 0.3;
    /** What lies on the box hangs this far in front of it, so the two don't flicker. */
    private static final float ON_TOP = 0.35f;
    /** How solid the paper and the letters are once somebody has answered: still easy to read, and plainly the older one. */
    private static final float PAST_PAPER = 0.72f, PAST_INK = 0.92f;
    /** Whoever speaks this near somebody else answers them. */
    private static final double TOGETHER = 12;
    /** This near to somebody who speaks, a name over a head would stand in the middle of what they say. */
    private static final double NAMELESS = 6;
    /** Milliseconds a bubble takes to come and to go, and after which one that isn't drawn any more is out of sight and in nobody's way. */
    private static final float COMES = 90, GOES = 220, GONE = 120;
    /** In this many milliseconds a bubble goes half of the way it still has. */
    private static final float HALFWAY = 55;
    /** As much of the screen as a bubble may use. */
    private static final float SCREEN = 0.94f;

    /** A bubble as it was drawn last. Everyone's is drawn by their own renderer, so the others are known from the frame before. */
    private static final class Up {
        String line = "";
        /** As it was when the line began: his own face may be back before his line is gone. */
        final Look look;
        boolean keeperScene;
        /** In ticks, on the level's clock. */
        double began;
        long since, seen, ended;
        float dx, dy, past;
        @Nullable BubbleLayout.Box home;
        Vec3 at = Vec3.ZERO;

        Up(Look look) {
            this.look = look;
        }
    }

    private static final Map<Entity, Up> UP = new MapMaker().weakKeys().makeMap();

    /**
     * Call it from the entity's renderer, after the entity itself, every frame: with an empty line too, so that the last one can fade.
     *
     * @param top  how high above the entity's feet its head ends
     * @param line what they say now, or empty
     * @param now  who they are; a line keeps the one it began with
     * @param age  ticks since the line began
     */
    public static void draw(Entity entity, double top, String line, Look now, float age, float partialTick, PoseStack pose, MultiBufferSource buffers, EntityRenderDispatcher dispatcher, Font font) {
        long time = Util.getMillis();
        Up up = UP.get(entity);
        boolean over = line.isEmpty();
        if (over) {
            if (up == null) return;
            if (up.ended == 0) up.ended = time;
            if (time - up.ended >= GOES || time - up.seen > GONE) {
                UP.remove(entity);
                return;
            }
        }
        if (dispatcher.distanceToSqr(entity) >= SEEN * SEEN) return;
        if (!over) {
            double began = entity.level().getGameTime() + partialTick - age;
            if (up == null || up.ended != 0 || !up.line.equals(line) || Math.abs(up.began - began) > 5) {
                up = new Up(now);
                up.keeperScene = entity instanceof Speaker speaker && speaker.says().getContents() instanceof TranslatableContents text
                        && text.getKey().startsWith("killclaude.follower.keeper.");
                up.line = line;
                up.began = began;
                up.since = up.seen = time;
                UP.put(entity, up);
            }
        }

        // ---- What is in it ----
        Look look = up.look;
        String text = KeyCaps.fill(up.line);
        Style letters = look.letters;
        boolean own = text.indexOf('\n') >= 0;
        List<String> rows = rows(font, text, letters, own ? WIDE : WIDTH);
        if (!own && rows.size() > ROWS) rows = rows(font, text, letters, WIDE);
        Component name = Fonts.small(entity.getName().getString());
        int inside = Math.max(look.indent() + font.width(name), rows.stream().mapToInt(row -> font.width(KeyCaps.glyphs(row, letters))).max().orElse(0));
        int w = inside + PAD_X * 2, h = PAD_Y * 2 + HEAD + rows.size() * LINE - 1;

        // ---- Where it hangs ----
        Vec3 head = entity.getPosition(partialTick).add(0, top + OVER, 0), to = dispatcher.camera.getPosition().subtract(head);
        float closer = closer(entity, head, to);
        float pixel = PIXEL * (1 - closer) * Mth.clamp((float) to.length(), NEAR, FAR);
        Vec3 cameraToBubble = to.scale(closer - 1);
        Camera camera = dispatcher.camera;
        float bubbleDepth = (float) cameraToBubble.dot(new Vec3(camera.getLookVector()));
        if (bubbleDepth < 0.05f) return;
        if (up.keeperScene) RunOver.keeperSpeaking();
        float unit = pixel / bubbleDepth;
        up.at = head;
        up.home = new BubbleLayout.Box(-(float) cameraToBubble.dot(new Vec3(camera.getLeftVector())) / bubbleDepth, (float) cameraToBubble.dot(new Vec3(camera.getUpVector())) / bubbleDepth, w / 2f * unit, (h + TAIL) * unit, up.began);
        settle(up, time, camera, partialTick);

        // ---- Drawing ----
        float solid = Math.min(1, (time - up.since) / COMES) * (over ? 1 - (time - up.ended) / GOES : 1), alpha = solid * Mth.lerp(up.past, 1, PAST_INK);
        // The font draws anything fainter than this at full strength.
        if (alpha < 0.05f) return;
        BubbleLayout.Box dialogue = new BubbleLayout.Box(up.home.x() + up.dx, up.home.y() + up.dy,
                up.home.halfWide(), up.home.high(), up.began);
        float scale = ShelfLook.dialogueDepth(entity, dialogue, camera, font, partialTick, bubbleDepth) / bubbleDepth;
        // Move along the camera ray and resize by the same factor to preserve the box's projection.
        Vec3 offset = to.scale(closer).add(cameraToBubble.scale(scale - 1));
        pose.pushPose();
        pose.translate(offset.x, top + OVER + offset.y, offset.z);
        pose.mulPose(dispatcher.cameraOrientation());
        pose.scale(pixel * scale, -pixel * scale, pixel * scale);
        pose.translate(up.dx / unit, -up.dy / unit, 0);
        int left = -w / 2, high = -h - TAIL;
        Matrix4f at = new Matrix4f(pose.last().pose()), onTop = new Matrix4f(at).translate(0, 0, ON_TOP);
        VertexConsumer box = buffers.getBuffer(RenderType.textBackground());
        int paper = FloatingBox.fade(look.paper, solid * Mth.lerp(up.past, 1, PAST_PAPER));
        FloatingBox.rounded(box, at, left, high, w, h, paper);
        // It points at whoever speaks, as far as it can from where it was moved to.
        int point = Mth.clamp(Math.round(-up.dx / unit), left + 9, left + w - 9);
        for (int i = 0; i < TAIL; i++) FloatingBox.fill(box, at, point - TAIL + i, -TAIL + i, point + TAIL - i, -TAIL + i + 1, paper);
        int x = left + PAD_X, y = high + PAD_Y;
        if (look.mark != null) FloatingBox.pixels(box, onTop, look.mark, x, y, FloatingBox.fade(look.ink, alpha));
        if (look.face != null) face(buffers.getBuffer(RenderType.text(look.face)), onTop, x, y - 1, alpha);
        font.drawInBatch(name, x + look.indent(), y + 1 - Fonts.SMALL_RISE, FloatingBox.fade(look.ink, alpha), false, onTop, buffers, Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT);
        int shown = over ? Integer.MAX_VALUE : (int) (age * 2.2f);
        y += HEAD;
        for (String row : rows) {
            if (shown <= 0) break;
            font.drawInBatch(KeyCaps.glyphs(row.substring(0, Math.min(row.length(), shown)), letters), x, y, FloatingBox.fade(Ui.SLATE, alpha), false, onTop, buffers, Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT);
            shown -= row.length();
            y += LINE;
        }
        pose.popPose();
    }

    /** Whether the name over this one's head has to go for now: they speak, and the box gives their name, or somebody beside them does. */
    public static boolean hidesName(Entity entity) {
        long now = Util.getMillis();
        return UP.values().stream().anyMatch(up -> now - up.seen < GONE && up.at.distanceToSqr(entity.position()) < NAMELESS * NAMELESS);
    }

    private static List<String> rows(Font font, String text, Style letters, int wide) {
        return font.getSplitter().splitLines(KeyCaps.glyphs(text, letters), wide, Style.EMPTY).stream().map(FormattedText::getString).toList();
    }

    /** Moves it a little further to where it should hang among the others that are up. */
    private static void settle(Up up, long now, Camera camera, float partialTick) {
        List<BubbleLayout.Box> boxes = new ArrayList<>();
        boolean answered = false;
        boxes.add(up.home);
        for (Up other : UP.values()) {
            if (other == up || other.home == null || now - other.seen > GONE) continue;
            boxes.add(other.home);
            answered |= other.began > up.began && other.at.distanceToSqr(up.at) < TOGETHER * TOGETHER;
        }
        // The picture's own size, whatever the field of view is right now.
        Matrix4f picture = RenderSystem.getProjectionMatrix();
        float wide = SCREEN / Math.abs(picture.m00()), high = SCREEN / Math.abs(picture.m11());
        List<BubbleLayout.Box> fixed = player(camera, partialTick);
        if (up.keeperScene && !camera.isDetached() && camera.getEntity() instanceof Player player && !player.getMainHandItem().isEmpty()) {
            // Keep the letters clear of a raised weapon without hiding the hand while the player loots.
            float side = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
            fixed = List.of(new BubbleLayout.Box(side * wide * 0.61f, -high, wide * 0.39f, high * 1.52f, 0));
        }
        BubbleLayout.Box there = BubbleLayout.place(boxes, fixed, wide, high).getFirst();
        float share = up.since == now ? 1 : 1 - (float) Math.pow(0.5, (now - up.seen) / HALFWAY);
        up.dx = Mth.lerp(share, up.dx, there.x() - up.home.x());
        up.dy = Mth.lerp(share, up.dy, there.y() - up.home.y());
        up.past = Mth.lerp(share, up.past, answered ? 1 : 0);
        up.seen = now;
    }

    /** Seen from behind, the player's own head and back stand before whoever they look at, and would hide half a line. */
    private static List<BubbleLayout.Box> player(Camera camera, float partialTick) {
        if (!camera.isDetached()) return List.of();
        Entity player = camera.getEntity();
        Vec3 top = player.getPosition(partialTick).add(0, player.getBbHeight() + 0.05, 0).subtract(camera.getPosition());
        float deep = (float) top.dot(new Vec3(camera.getLookVector()));
        if (deep < 0.3f) return List.of();
        float high = player.getBbHeight() / deep;
        return List.of(new BubbleLayout.Box(-(float) top.dot(new Vec3(camera.getLeftVector())) / deep, (float) top.dot(new Vec3(camera.getUpVector())) / deep - high, 0.34f / deep, high, 0));
    }

    /** The face of a player's skin, eight by eight, with the eyes where {@link Ui#claudeFace} finds them and what is worn on the head. */
    private static void face(VertexConsumer out, Matrix4f at, int x, int y, float alpha) {
        part(out, at, x, y, 8, 8, 8, 8, 0, alpha);
        part(out, at, x + 2, y + 3, 1, 2, 29, 6, 0.1f, alpha);
        part(out, at, x + 5, y + 3, 1, 2, 30, 6, 0.1f, alpha);
        part(out, at, x, y, 8, 8, 40, 8, 0.2f, alpha);
    }

    private static void part(VertexConsumer out, Matrix4f at, int x, int y, int w, int h, int u, int v, float z, float alpha) {
        int colour = FloatingBox.fade(0xFFFFFFFF, alpha);
        for (int[] p : new int[][] {{0, 0}, {0, h}, {w, h}, {w, 0}})
            out.addVertex(at, x + p[0], y + p[1], z).setColor(colour).setUv((u + p[0]) / 64f, (v + p[1]) / 64f).setLight(LightTexture.FULL_BRIGHT);
    }

    /**
     * How far towards the camera the bubble may hang. A wall between the speaker and whoever looks stops it on the speaker's
     * side, where the wall then covers it: before, it hung in front of the wall and was read from outside the house.
     */
    private static float closer(Entity entity, Vec3 over, Vec3 to) {
        if (to.length() < 1.0e-3) return CLOSER;
        // From the head, not from over it: under a low ceiling the spot over the head is inside a block already.
        Vec3 head = over.add(0, -0.4, 0), want = over.add(to.scale(CLOSER));
        HitResult hit = entity.level().clip(new ClipContext(head, want, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, entity));
        if (hit.getType() == HitResult.Type.MISS) return CLOSER;
        return (float) (CLOSER * Mth.clamp((hit.getLocation().distanceTo(head) - WALL) / head.distanceTo(want), 0, 1));
    }
}
