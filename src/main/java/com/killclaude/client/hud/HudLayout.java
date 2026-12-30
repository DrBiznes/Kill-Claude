package com.killclaude.client.hud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.killclaude.KillClaude;
import com.killclaude.client.map.Minimap;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.neoforged.fml.loading.FMLPaths;

/**
 * Where each part of our HUD stands and how big it is (HUD_AND_UI §2n). Every part has its place in gui pixels, so the GUI Scale option
 * sizes all of it; on top of that the player can move a part and give it a size of its own ({@link HudLayoutScreen}). Kept in
 * {@code config/killclaude-hud.json}, on this machine. Client thread only.
 */
public final class HudLayout {
    private HudLayout() {}

    public static final float SMALLEST = 0.5f, BIGGEST = 2;

    /** A part that moves as one. Vanilla's own (hearts, food, hotbar, boss bars) stay where Minecraft puts them. */
    public enum Part {
        /** The minimap. Diorama draws it, so it is moved through its settings ({@code Minimap}). */
        MAP,
        /** What to do next, in a line ({@link GoalLine}). It stands between the map and Claude's face, and the face makes room for it. */
        GOAL,
        /** Claude's face with the clock, what he says, and the run's rules beside it. */
        CLAUDE,
        /** Teammates' frames and the tiles of items that went off. */
        PARTY,
        MOVES,
        LOCATOR,
        TOKENS,
        /** What Claude offers, with the keys for yes and no. */
        OFFER,
        /** A branch or a layer was passed ({@link Passed}): a line at the top, for two or three seconds. */
        PASSED,
        /** The chat, drawn by {@code client.chat}: it grows up from the bottom left and never reaches the offer box. */
        CHAT;

        /** Moved by this share of the screen's width and height, so that a new window size or GUI scale keeps it where it was put. */
        private float x, y;
        private float size = 1;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        public float size() {
            return size;
        }

        public boolean changed() {
            return x != 0 || y != 0 || size != 1;
        }

        /** Gui pixels it is moved by. */
        public int dx(int width) {
            return Math.round(x * width);
        }

        public int dy(int height) {
            return Math.round(y * height);
        }

        /**
         * Where it stands when nothing was changed, {x, y, w, h}, and after those the point it grows from: the corner or edge of the
         * screen it belongs to.
         */
        public int[] home(int w, int h) {
            return switch (this) {
                case MAP -> new int[] {w - 82, 6, 76, 76, w - 6, 6};
                case GOAL -> {
                    int top = DifficultyFace.underMap();
                    yield new int[] {w - 6 - GoalLine.WIDTH, top, GoalLine.WIDTH, 16, w - 6, top};
                }
                case CLAUDE -> {
                    int top = DifficultyFace.top();
                    yield new int[] {w - 6 - DifficultyFace.WIDTH, top, DifficultyFace.WIDTH, DifficultyFace.HEIGHT, w - 6, top};
                }
                case PARTY -> new int[] {6, 6, 104, 69, 6, 6};
                case MOVES -> new int[] {w / 2 + 95, h - 20, 76, 20, w / 2 + 95, h};
                case LOCATOR -> new int[] {w / 2 - 91, h - 36, 182, 14, w / 2, h - 27};
                case TOKENS -> new int[] {w / 2 - 95 - 34, h - 16, 34, 14, w / 2 - 95, h};
                case OFFER -> new int[] {6, h / 2 - OfferHud.HEIGHT / 2, Math.min(OfferHud.WIDTH, w / 2 - 12), OfferHud.HEIGHT, 6, h / 2};
                case PASSED -> new int[] {w / 2 - Passed.WIDTH / 2, Passed.TOP, Passed.WIDTH, Passed.HEIGHT, w / 2, Passed.TOP};
                case CHAT -> {
                    int top = Math.max(h / 2 + 37, h - 40 - 90), wide = Math.min(220, w - 12);
                    yield new int[] {6, top, wide, h - 40 - top, 6, h - 40};
                }
            };
        }

        /** Where it stands now, {x, y, w, h}. */
        public int[] box(int w, int h) {
            int[] home = home(w, h);
            float left = home[4] + dx(w) + (home[0] - home[4]) * size, top = home[5] + dy(h) + (home[1] - home[5]) * size;
            return new int[] {Math.round(left), Math.round(top), Math.round(home[2] * size), Math.round(home[3] * size)};
        }

        /** Everything drawn until {@link #end} stands where the player put this part. */
        public void begin(GuiGraphics g) {
            g.pose().pushPose();
            if (!changed()) return;
            int[] home = home(g.guiWidth(), g.guiHeight());
            g.pose().translate(home[4] + dx(g.guiWidth()), home[5] + dy(g.guiHeight()), 0);
            g.pose().scale(size, size, 1);
            g.pose().translate(-home[4], -home[5], 0);
        }

        public void end(GuiGraphics g) {
            g.pose().popPose();
        }

        /** By so many gui pixels, and never off the screen. */
        void move(int byX, int byY, int w, int h) {
            int[] box = box(w, h);
            int toX = Mth.clamp(box[0] + byX, 0, Math.max(0, w - box[2])), toY = Mth.clamp(box[1] + byY, 0, Math.max(0, h - box[3]));
            x += (toX - box[0]) / (float) w;
            y += (toY - box[1]) / (float) h;
        }

        void size(float to) {
            size = Mth.clamp(Math.round(to * 10) / 10f, SMALLEST, BIGGEST);
        }

        void reset() {
            x = y = 0;
            size = 1;
        }
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("killclaude-hud.json");
    }

    public static void load() {
        if (!Files.exists(file())) return;
        try {
            JsonObject all = GSON.fromJson(Files.readString(file()), JsonObject.class);
            for (Part part : Part.values()) {
                if (all == null || !all.has(part.id())) continue;
                JsonObject one = all.getAsJsonObject(part.id());
                part.x = Mth.clamp(one.get("x").getAsFloat(), -1, 1);
                part.y = Mth.clamp(one.get("y").getAsFloat(), -1, 1);
                part.size(one.get("size").getAsFloat());
            }
        } catch (IOException | RuntimeException e) {
            KillClaude.LOGGER.warn("Could not read {}; the HUD stands where it always did", file(), e);
            for (Part part : Part.values()) part.reset();
        }
        Minimap.laidOut();
    }

    /** Every part back where the game puts it, and kept. */
    public static void resetAll() {
        for (Part part : Part.values()) part.reset();
        Minimap.laidOut();
        save();
    }

    static void save() {
        JsonObject all = new JsonObject();
        for (Part part : Part.values()) {
            if (!part.changed()) continue;
            JsonObject one = new JsonObject();
            one.addProperty("x", part.x);
            one.addProperty("y", part.y);
            one.addProperty("size", part.size);
            all.add(part.id(), one);
        }
        try {
            Files.writeString(file(), GSON.toJson(all));
        } catch (IOException e) {
            KillClaude.LOGGER.warn("Could not write {}", file(), e);
        }
    }
}
