package com.killclaude.world.miniature.client;

import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.meta.Worlds;
import com.killclaude.rooms.text.client.FloatingBox;
import com.killclaude.world.miniature.MiniWorld;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.jetbrains.annotations.Nullable;

/**
 * What hangs over a worktable: an entry as in Minecraft's own list of worlds, with the picture, the name, and what the player at this computer has played.
 * It shows to whoever stands within four blocks or looks at the table, and not by itself (docs/ROOM_KIT.md §4c).
 */
final class WorldLabel {
    /** Minecraft's picture for a world that has none. */
    private static final ResourceLocation NO_PICTURE = ResourceLocation.withDefaultNamespace("textures/misc/unknown_server.png");
    /** Over the highest model, in blocks above the ground. It grows upwards. */
    private static final double BOTTOM = 2.45;
    private static final double FADE_FROM = 4, GONE = 5.5;
    /** Looked at: from this far, and this near the middle of the view. */
    private static final double LOOKED_FROM = 18, AIM = 0.985, AIM_GONE = 0.96;
    private static final int PICTURE = 32, PAD = 4, GAP = 5, LINE = 11;

    private final Font font;

    WorldLabel(Font font) {
        this.font = font;
    }

    /** @param played null for a world that is still covered */
    void draw(BlockEntity table, MiniWorld world, Worlds.@Nullable World played, PoseStack pose, MultiBufferSource buffers) {
        net.minecraft.client.Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        double far = camera.getPosition().distanceTo(Vec3.atLowerCornerWithOffset(table.getBlockPos(), 0.5, BOTTOM, 0.5));
        Vec3 way = Vec3.atLowerCornerWithOffset(table.getBlockPos(), 0.5, 1.5, 0.5).subtract(camera.getPosition());
        double aim = way.normalize().dot(new Vec3(camera.getLookVector()));
        float looked = far < LOOKED_FROM ? (float) Math.max(0, Math.min(1, (aim - AIM_GONE) / (AIM - AIM_GONE))) : 0;
        float alpha = Math.max(FloatingBox.alpha(far, FADE_FROM, GONE), looked);
        if (alpha == 0) return;
        List<Component> lines = played == null ? List.of(Component.translatable("killclaude.miniature.unknown"))
                : List.of(Fonts.display(world.name()), Fonts.small(Component.translatable("killclaude.miniature.played", time(played.seconds()))), Fonts.small(Component.translatable("killclaude.miniature.last", date(played.lastPlayed()))));
        int text = 0;
        for (Component line : lines) text = Math.max(text, font.width(line));
        int wide = PAD + PICTURE + GAP + text + PAD + 1, high = PICTURE + PAD * 2, half = (wide + 1) / 2;
        float left = -half + PAD + PICTURE + GAP, first = (high - lines.size() * LINE) / 2f + 1.5f;
        pose.pushPose();
        pose.translate(0.5, BOTTOM, 0.5);
        FloatingBox.draw(pose, buffers, far, half, -high, high, alpha, at -> {
            picture(played == null ? NO_PICTURE : world.icon(), at, -half + PAD, PAD, alpha, buffers);
            for (int i = 0; i < lines.size(); i++) FloatingBox.write(font, lines.get(i), left, first + i * LINE, FloatingBox.fade(i == 0 ? Ui.IVORY : Ui.OAT_DARK, alpha), at, buffers);
        });
        pose.popPose();
    }

    private static void picture(ResourceLocation what, Matrix4f at, float x, float y, float alpha, MultiBufferSource buffers) {
        VertexConsumer to = buffers.getBuffer(RenderType.textPolygonOffset(what));
        int white = FloatingBox.fade(0xFFFFFFFF, alpha);
        for (int[] corner : new int[][] {{0, 0}, {0, 1}, {1, 1}, {1, 0}}) {
            to.addVertex(at, x + corner[0] * PICTURE, y + corner[1] * PICTURE, 0).setColor(white).setUv(corner[0], corner[1]).setLight(LightTexture.FULL_BRIGHT);
        }
    }

    private static Component time(long seconds) {
        if (seconds < 60) return Component.translatable("killclaude.miniature.seconds");
        long minutes = seconds / 60;
        return minutes < 60 ? Component.translatable("killclaude.miniature.minutes", minutes) : Component.translatable("killclaude.miniature.hours", minutes / 60, minutes % 60);
    }

    /** As Minecraft writes it in its list. */
    private static String date(long millis) {
        return DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT).format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()));
    }
}
