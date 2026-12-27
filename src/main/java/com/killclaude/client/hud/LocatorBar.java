package com.killclaude.client.hud;

import com.killclaude.KcIds;
import com.killclaude.client.map.Minimap;
import com.killclaude.net.LocatorPayload;
import com.killclaude.net.MapViewPayload;
import com.killclaude.run.Locator;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The locator bar (HUD_AND_UI §2a), in the vanilla XP bar's place: teammates' faces and
 * your next goals, placed by direction relative to where you look. A goal far off also has its sign standing over
 * the place itself, seen through anything: icon, and near the crosshair its name and distance. Off to the side → pinned to the
 * bar's end with a pointer; well above or below → an arrow. The marker you look straight at puts
 * its distance where the XP level number would be. Hidden when there is nothing to show.
 * Client thread only.
 */
public final class LocatorBar {
    private LocatorBar() {}

    private static final ResourceLocation BAR = KcIds.id("hud/locator/bar");
    private static final ResourceLocation GUARDIAN = KcIds.id("hud/locator/guardian");
    private static final ResourceLocation CHEST = KcIds.id("hud/locator/chest");
    private static final ResourceLocation EXIT = KcIds.id("hud/locator/exit");
    private static final ResourceLocation BRANCH = KcIds.id("hud/locator/branch");
    private static final ResourceLocation MONUMENT = KcIds.id("hud/locator/monument");
    private static final ResourceLocation BELL = KcIds.id("hud/locator/bell");
    private static final ResourceLocation ARROW_UP = KcIds.id("hud/locator/arrow_up");
    private static final ResourceLocation ARROW_DOWN = KcIds.id("hud/locator/arrow_down");
    private static final ResourceLocation EDGE_LEFT = KcIds.id("hud/locator/edge_left");
    private static final ResourceLocation EDGE_RIGHT = KcIds.id("hud/locator/edge_right");

    private static final Locator.Kind[] KINDS = Locator.Kind.values();

    private static List<LocatorPayload.Entry> entries = List.of();

    static void accept(LocatorPayload payload) {
        entries = List.copyOf(payload.entries());
    }

    /** For the minimap, which marks the same things. */
    public static List<LocatorPayload.Entry> entries() {
        return entries;
    }

    public static Locator.Kind kind(LocatorPayload.Entry e) {
        return e.kind() >= 0 && e.kind() < KINDS.length ? KINDS[e.kind()] : Locator.Kind.EXIT;
    }

    static void reset() {
        entries = List.of();
    }

    /** Pixels to the right for a face. Friends elsewhere all stand at the door, where the goal's icon is, so they go next to it and each other. */
    public static int beside(LocatorPayload.Entry friend) {
        if (!friend.away()) return 0;
        int before = 0;
        for (LocatorPayload.Entry e : entries) {
            if (e == friend) break;
            if (e.away() && e.x() == friend.x() && e.y() == friend.y() && e.z() == friend.z()) before++;
        }
        return 9 + 10 * before;
    }

    /** Something on the bar: a goal or a teammate ({@code entry}), or one of the level's places. */
    private record Placed(LocatorPayload.@Nullable Entry entry, MapViewPayload.@Nullable Place place, Locator.@Nullable Kind kind, float x, boolean pinned, int edge, int vertical, double distance) {
        boolean downed() {
            return entry != null && entry.downed();
        }

        Placed moved(float by) {
            return new Placed(entry, place, kind, x + by, pinned, edge, vertical, distance);
        }
    }

    /** Whether the name of a place stood over the bar in the last frame, where vanilla names the item you pick. */
    private static boolean naming;

    static boolean naming() {
        return naming;
    }

    static void render(GuiGraphics g, LocalPlayer player, int w, int h, float partialTick, long now) {
        naming = false;
        List<MapViewPayload.Place> places = Minimap.places();
        if (entries.isEmpty() && places.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        int cx = w / 2;
        int barY = h - HudTuning.LOCATOR_FROM_BOTTOM;

        Vec3 eye = player.getEyePosition(partialTick);
        float yaw = player.getViewYRot(partialTick);
        List<Placed> placed = new ArrayList<>();
        for (LocatorPayload.Entry e : entries) {
            Locator.Kind kind = kind(e);
            Vec3 target = new Vec3(e.x(), e.y(), e.z());
            // A teammate the client can see: use its smooth position rather than the last update.
            if (kind == Locator.Kind.TEAMMATE && !e.away() && e.profile() != null && player.level().getPlayerByUUID(e.profile()) instanceof Player p) {
                target = p.getPosition(partialTick);
            }
            Placed at = put(e, null, kind, target.add(0, kind == Locator.Kind.TEAMMATE ? 1.5 : 0.5, 0), eye, yaw, cx);
            // At the right end there is only room towards the middle.
            int beside = beside(e);
            placed.add(beside == 0 ? at : at.moved(at.x() + beside > cx + HudTuning.LOCATOR_HALF_TRACK ? -beside : beside));
        }
        List<Placed> spots = new ArrayList<>();
        for (MapViewPayload.Place place : places) {
            Placed spot = put(null, place, null, place.pos().add(0, 1.5, 0), eye, yaw, cx);
            // The first one is the way on. Of the others only those ahead, or they would pile up at the ends.
            if (spots.isEmpty() || !spot.pinned()) spots.add(spot);
        }
        if (spots.size() > HudTuning.LOCATOR_PLACES) {
            spots.subList(1, spots.size()).sort(Comparator.comparingDouble(Placed::distance));
            spots.subList(HudTuning.LOCATOR_PLACES, spots.size()).clear();
        }

        g.blitSprite(BAR, cx - 91, barY, 182, 5);

        // Far first, so near ones draw on top; downed teammates last of all.
        placed.sort(FAR_FIRST);
        spots.sort(FAR_FIRST);
        placed.addAll(0, spots);
        Placed focus = null;
        for (Placed p : placed) {
            if (!p.pinned() && Math.abs(p.x() - cx) <= HudTuning.LOCATOR_FOCUS_PX
                    && (focus == null || Math.abs(p.x() - cx) < Math.abs(focus.x() - cx))) focus = p;
        }
        // An item icon has depth, so each one stands clear in front of the one before.
        for (int i = 0; i < placed.size(); i++) marker(g, mc, placed.get(i), barY, i * 100, now);
        if (focus == null) {
            // With one goal its distance always shows, whichever way you look.
            List<Placed> goals = placed.stream().filter(p -> p.entry() != null && p.kind() != Locator.Kind.TEAMMATE).toList();
            if (goals.size() == 1) focus = goals.get(0);
        }
        if (focus == null) return;
        distance(g, mc.font, focus, cx, h);
        // Nothing in the world says what it is, so the bar does. Of a teammate elsewhere, where that is.
        Component named = focus.place() != null ? focus.place().name() : focus.entry().away() ? focus.entry().label() : null;
        if (named != null) {
            String name = named.getString();
            outlined(g, mc.font, name, cx - mc.font.width(name) / 2, h - 59, Ui.IVORY);
            naming = true;
        }
    }

    private static final Comparator<Placed> FAR_FIRST = Comparator.<Placed>comparingInt(p -> p.downed() ? 1 : 0)
            .thenComparing(Comparator.comparingDouble(Placed::distance).reversed());

    private static Placed put(LocatorPayload.@Nullable Entry e, MapViewPayload.@Nullable Place place, Locator.@Nullable Kind kind, Vec3 target, Vec3 eye, float yaw, int cx) {
        double dx = target.x - eye.x, dy = target.y - eye.y, dz = target.z - eye.z;
        double flat = Math.sqrt(dx * dx + dz * dz);
        float targetYaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f;
        float rel = Mth.wrapDegrees(targetYaw - yaw);
        boolean pinned = Math.abs(rel) > HudTuning.LOCATOR_HALF_ANGLE;
        float x = cx + Mth.clamp(rel / HudTuning.LOCATOR_HALF_ANGLE, -1f, 1f) * HudTuning.LOCATOR_HALF_TRACK;
        double pitch = Math.toDegrees(Math.atan2(dy, Math.max(flat, 1.0e-3)));
        int vertical = Math.abs(dy) < HudTuning.LOCATOR_VERTICAL_MIN_BLOCKS ? 0
                : pitch > HudTuning.LOCATOR_VERTICAL_DEGREES ? 1 : pitch < -HudTuning.LOCATOR_VERTICAL_DEGREES ? -1 : 0;
        return new Placed(e, place, kind, x, pinned, rel < 0 ? -1 : 1, vertical, Math.sqrt(flat * flat + dy * dy));
    }
    /** The signs over far goals. Drawn before the rest of the HUD, so that nothing of it is covered. */
    static void renderSigns(GuiGraphics g, LocalPlayer player, float partialTick) {
        Font font = Minecraft.getInstance().font;
        Vec3 eye = player.getEyePosition(partialTick);
        LocatorPayload.Entry named = null;
        float[] namedAt = null;
        double nearest = HudTuning.SIGN_NAME_PX;
        for (LocatorPayload.Entry e : entries) {
            if (e.label() == null || kind(e) == Locator.Kind.TEAMMATE) continue;
            Vec3 target = new Vec3(e.x(), e.y() + 1, e.z());
            double distance = target.distanceTo(eye);
            float alpha = Mth.clamp((float) (distance - HudTuning.SIGN_FROM_BLOCKS) / 6, 0, 1);
            float[] at = alpha <= 0 ? null : ScreenPoint.of(g, target);
            if (at == null) continue;
            g.pose().pushPose();
            g.pose().translate(Ui.snap(at[0] - 4.5), Ui.snap(at[1] - 4.5), 0);
            icon(g, kind(e), e.colour(), 0, 0, 1, alpha);
            g.pose().popPose();
            double off = Math.hypot(at[0] - g.guiWidth() / 2f, at[1] - g.guiHeight() / 2f);
            if (off < nearest) {
                nearest = off;
                named = e;
                namedAt = at;
            }
        }
        if (named == null) return;
        String text = named.label().getString() + "  " + Math.round(new Vec3(named.x(), named.y(), named.z()).distanceTo(eye));
        int w = font.width(text) + 9;
        g.pose().pushPose();
        g.pose().translate(Ui.snap(namedAt[0] - w / 2.0), Ui.snap(namedAt[1] + 8), 0);
        Ui.panel(g, 0, 0, w, 15, 0xFF000000 | (named.colour() == 0xFFFFFF ? Ui.EDGE : named.colour()));
        g.drawString(font, text, 5, 4, Ui.IVORY, false);
        g.pose().popPose();
    }

    /** A goal's icon in the 9 by 9 pixels from {@code x}, {@code y}. */
    public static void icon(GuiGraphics g, Locator.Kind kind, int colour, int x, int y, float shade, float alpha) {
        ResourceLocation icon = switch (kind) {
            case GUARDIAN -> GUARDIAN;
            case CHEST -> CHEST;
            case BRANCH -> BRANCH;
            case MONUMENT -> MONUMENT;
            case BELL -> BELL;
            default -> EXIT;
        };
        RenderSystem.enableBlend();
        g.setColor((colour >> 16 & 255) / 255f * shade, (colour >> 8 & 255) / 255f * shade, (colour & 255) / 255f * shade, alpha);
        // The starburst is a little bigger than the rest, about the same middle.
        int more = kind == Locator.Kind.MONUMENT ? 1 : 0;
        g.blitSprite(icon, x - more, y - more, 9 + 2 * more, 9 + 2 * more);
        g.setColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
    }

    private static void marker(GuiGraphics g, Minecraft mc, Placed p, int barY, int depth, long now) {
        // The bar's own middle row is 0 here.
        int x = 0, midY = 0;
        g.pose().pushPose();
        g.pose().translate(Ui.snap(p.x()), barY + 2, depth);
        // Only teammates dim with distance. A goal is what you are looking for.
        float shade = p.entry() != null && p.entry().away() || p.distance() > HudTuning.LOCATOR_FAR_BLOCKS ? HudTuning.LOCATOR_FAR_SHADE : 1f;
        if (p.place() != null) {
            Ui.place(g, new ItemStack(p.place().icon()), Ui.PLATE);
        } else if (p.kind() == Locator.Kind.TEAMMATE) {
            boolean blink = p.entry().downed() && (now / HudTuning.LOCATOR_DOWNED_BLINK_MS) % 2 == 0;
            int border = p.entry().downed() ? (blink ? HudTuning.RED : 0xFF701818) : HudTuning.TEAL;
            g.fill(x - 5, midY - 5, x + 5, midY + 5, border);
            g.setColor(shade, shade, shade, 1f);
            PlayerFaceRenderer.draw(g, skin(mc, p.entry().profile()), x - 4, midY - 4, 8);
            g.setColor(1f, 1f, 1f, 1f);
        } else {
            icon(g, p.kind(), p.entry().colour(), x - 4, midY - 4, 1, 1);
        }
        if (p.pinned()) {
            if (p.edge() < 0) g.blitSprite(EDGE_LEFT, x - 10, midY - 3, 4, 7);
            else g.blitSprite(EDGE_RIGHT, x + 6, midY - 3, 4, 7);
        }
        if (p.vertical() > 0) g.blitSprite(ARROW_UP, x - 3, midY - 10, 7, 4);
        if (p.vertical() < 0) g.blitSprite(ARROW_DOWN, x - 3, midY + 6, 7, 4);
        g.pose().popPose();
    }

    private static PlayerSkin skin(Minecraft mc, UUID profile) {
        if (profile == null) return DefaultPlayerSkin.get(Util.NIL_UUID);
        PlayerInfo info = mc.getConnection() != null ? mc.getConnection().getPlayerInfo(profile) : null;
        return info != null ? info.getSkin() : DefaultPlayerSkin.get(profile);
    }

    /** Distance in blocks, drawn like the vanilla XP level number (black outline, coloured text). */
    private static void distance(GuiGraphics g, Font font, Placed p, int cx, int h) {
        String text = Integer.toString((int) Math.round(p.distance()));
        int colour = p.downed() || p.kind() == Locator.Kind.GUARDIAN ? HudTuning.RED : p.kind() == Locator.Kind.TEAMMATE
                ? HudTuning.TEAL : 0xFFFFFFFF;
        outlined(g, font, text, cx - font.width(text) / 2, h - 42, colour); // clear of the icon it belongs to
    }

    private static void outlined(GuiGraphics g, Font font, String text, int x, int y, int colour) {
        g.drawString(font, text, x + 1, y, 0xFF000000, false);
        g.drawString(font, text, x - 1, y, 0xFF000000, false);
        g.drawString(font, text, x, y + 1, 0xFF000000, false);
        g.drawString(font, text, x, y - 1, 0xFF000000, false);
        g.drawString(font, text, x, y, colour, false);
    }
}
