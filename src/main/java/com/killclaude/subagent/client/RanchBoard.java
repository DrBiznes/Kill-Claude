package com.killclaude.subagent.client;

import com.killclaude.KcIds;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.subagent.Errand;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.Postcard;
import com.killclaude.subagent.Ranch;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.SubagentSkin;
import com.killclaude.subagent.Things;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** What a player has collected: the album on its board, a face for each kind in each skin, and the paint in the pots. Drawn on their own screen. */
final class RanchBoard {
    private RanchBoard() {}

    /** The face on a skin's texture (art/scripts/subagents.py), as wide and high as it is in pixels. */
    private static final float FACE_U = 79 / 128f, FACE_V = 7 / 64f, FACE_W = 10 / 128f, FACE_H = 7 / 64f;
    private static final double SEEN_FROM = 28;
    private static final float TITLE = 0.55f, HEADS = 0.3f, LABELS = 1.65f, MARGIN = 0.15f, LETTER = 0.0125f;
    /** How much wider than high a postcard is. */
    private static final float CARD = 136 / 80f;
    private static final int EMPTY = 0xFF2A2320, UNKNOWN = 0xFF6B625A;

    private static final List<SubagentSkin> SKINS = Stream.of(SubagentSkin.values()).filter(skin -> !skin.earned()).toList();
    private static final List<Block> IN_THE_POTS = List.of(Blocks.GOLD_BLOCK, Blocks.ORANGE_WOOL, Blocks.MAGMA_BLOCK);

    static void render(RenderLevelStageEvent event, ClientLevel level) {
        Vec3 camera = event.getCamera().getPosition(), at = RanchLife.world(HubRanch.ALBUM);
        Herd herd = MyProfile.get(Herd.PART);
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        if (camera.closerThan(at, SEEN_FROM) && camera.z > at.z) {
            pose.pushPose();
            pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
            pose.scale(1, -1, 1);
            album(pose, buffers, herd, LevelRenderer.getLightColor(level, BlockPos.containing(at.add(HubRanch.ALBUM_WIDE / 2, -2, 0.5))));
            pose.popPose();
            buffers.endBatch();
        }
        at = RanchLife.world(HubRanch.ERRANDS);
        if (camera.closerThan(at, SEEN_FROM) && camera.z > at.z) {
            pose.pushPose();
            pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
            pose.scale(1, -1, 1);
            errands(pose, buffers, herd, LevelRenderer.getLightColor(level, BlockPos.containing(at.add(HubRanch.ERRANDS_WIDE / 2, -1.5, 0.5))));
            pose.popPose();
            buffers.endBatch();
        }
        at = RanchLife.world(HubRanch.CARDS);
        if (camera.closerThan(at, SEEN_FROM) && camera.z < at.z) {
            pose.pushPose();
            pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
            pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.scale(1, -1, 1);
            cards(pose, buffers, herd.things(), LevelRenderer.getLightColor(level, BlockPos.containing(at.add(-HubRanch.CARDS_WIDE / 2, -1.5, -0.5))));
            pose.popPose();
            buffers.endBatch();
        }
        for (int i = 0; i < Ranch.PAINTS.size(); i++) {
            BlockPos pot = HubLayout.LAND.world(HubRanch.POTS.get(i));
            if (!herd.hasPaint(Ranch.PAINTS.get(i)) || !pot.closerToCenterThan(camera, SEEN_FROM)) continue;
            pose.pushPose();
            pose.translate(pot.getX() + 0.5 - camera.x, pot.getY() + 0.86 - camera.y, pot.getZ() + 0.5 - camera.z);
            RanchToys.box(pose, buffers, IN_THE_POTS.get(i), 0.78, 0.06, 0.78, LevelRenderer.getLightColor(level, pot.above()));
            pose.popPose();
        }
        buffers.endBatch(Sheets.solidBlockSheet());
        buffers.endBatch(Sheets.cutoutBlockSheet());
    }

    /** From the board's upper left corner, x to the right and y down. */
    private static void album(PoseStack pose, MultiBufferSource buffers, Herd herd, int light) {
        Font font = Minecraft.getInstance().font;
        SubagentKind[] kinds = SubagentKind.values();
        float wide = ((float) HubRanch.ALBUM_WIDE - LABELS - MARGIN * 2) / SKINS.size(), high = ((float) HubRanch.ALBUM_HIGH - TITLE - HEADS - MARGIN * 2) / kinds.length;
        long has = Stream.of(kinds).mapToLong(kind -> SKINS.stream().filter(skin -> herd.knows(kind, skin)).count()).sum();
        text(pose, buffers, font, Fonts.display(Component.translatable("killclaude.ranch.album", has, kinds.length * SKINS.size())), (float) HubRanch.ALBUM_WIDE / 2, 0.2f, LETTER * 2, Ui.IVORY, light, true);
        for (int x = 0; x < SKINS.size(); x++) text(pose, buffers, font, SKINS.get(x).title(), LABELS + MARGIN + wide * (x + 0.5f), MARGIN + TITLE + 0.08f, LETTER * 1.1f, Ui.OAT, light, true);
        // A face is ten by seven.
        float faceHigh = high * 0.82f, faceWide = faceHigh * 10 / 7;
        for (int y = 0; y < kinds.length; y++) {
            float top = MARGIN + TITLE + HEADS + high * y + (high - faceHigh) / 2;
            text(pose, buffers, font, kinds[y].title(), MARGIN + 0.1f, top + faceHigh / 2 - 0.08f, LETTER * 1.6f, kinds[y].rare() ? 0xFFF2B632 : Ui.IVORY, light, false);
            for (int x = 0; x < SKINS.size(); x++) {
                float left = LABELS + MARGIN + wide * (x + 0.5f) - faceWide / 2;
                boolean own = herd.knows(kinds[y], SKINS.get(x));
                quad(buffers.getBuffer(own ? RenderType.entityCutoutNoCull(SubagentRenderer.texture(SKINS.get(x))) : RenderType.entityCutoutNoCull(WHITE)), pose, left, top, faceWide, faceHigh, own ? -1 : EMPTY, own, light);
                if (!own) text(pose, buffers, font, Component.literal("?"), left + faceWide / 2, top + faceHigh / 2 - 0.07f, LETTER * 1.6f, UNKNOWN, light, true);
            }
        }
    }

    /** A column for each errand: what it has brought, and the faces of those who are sent there. */
    private static void errands(PoseStack pose, MultiBufferSource buffers, Herd herd, int light) {
        Font font = Minecraft.getInstance().font;
        float all = (float) HubRanch.ERRANDS_WIDE, wide = HubRanch.ERRAND_WIDE;
        text(pose, buffers, font, Fonts.display(Component.translatable("killclaude.ranch.board")), all / 2, 0.14f, LETTER * 2, Ui.IVORY, light, true);
        text(pose, buffers, font, Component.translatable("killclaude.ranch.board.how"), all / 2, 0.42f, LETTER * 1.1f, Ui.OAT, light, true);
        long waiting = herd.things().news().size();
        Component foot = waiting > 0 ? Component.translatable("killclaude.ranch.board.waiting", waiting) : Component.translatable("killclaude.ranch.board.click", Component.keybind("key.use"));
        text(pose, buffers, font, foot, all / 2, (float) HubRanch.ERRANDS_HIGH - 0.24f, LETTER * 1.1f, waiting > 0 ? 0xFFF2B632 : Ui.OAT, light, true);
        Errand[] errands = Errand.values();
        float faceWide = 0.4f, faceHigh = faceWide * 7 / 10;
        for (int i = 0; i < errands.length; i++) {
            Errand errand = errands[i];
            float mid = wide * (i + 0.5f);
            boolean open = herd.things().open(errand);
            text(pose, buffers, font, Component.translatable("killclaude.errand." + errand.id()), mid, 0.78f, LETTER * 1.7f, open ? Ui.IVORY : UNKNOWN, light, true);
            text(pose, buffers, font, Component.translatable(open ? "killclaude.ranch.board.brought" : "killclaude.ranch.board.all", herd.things().brought(errand), errand.brings().size()), mid, 1.06f, LETTER * 1.1f, open ? Ui.OAT : 0xFF8FB573, light, true);
            List<Herd.One> sent = herd.all().stream().filter(one -> !one.wrapped() && one.isA() != null && one.plan().equals(errand.id())).toList();
            if (sent.isEmpty()) text(pose, buffers, font, Component.translatable("killclaude.ranch.board.none"), mid, 1.62f, LETTER * 1.1f, UNKNOWN, light, true);
            // Four in a row, three rows: more than twelve have no room, and the last place says how many.
            for (int n = 0; n < Math.min(sent.size(), 12); n++) {
                float left = mid - 2 * (faceWide + 0.05f) + (n % 4) * (faceWide + 0.05f) + 0.025f, top = 1.34f + (n / 4) * (faceHigh + 0.07f);
                if (n == 11 && sent.size() > 12) text(pose, buffers, font, Component.literal("+" + (sent.size() - 11)), left + faceWide / 2, top + 0.05f, LETTER * 1.3f, Ui.OAT, light, true);
                else quad(buffers.getBuffer(RenderType.entityCutoutNoCull(SubagentRenderer.texture(sent.get(n).look()))), pose, left, top, faceWide, faceHigh, -1, true, light);
            }
        }
    }

    private static void cards(PoseStack pose, MultiBufferSource buffers, Things things, int light) {
        Font font = Minecraft.getInstance().font;
        Postcard[] all = Postcard.values();
        int across = (all.length + 1) / 2;
        float wide = ((float) HubRanch.CARDS_WIDE - MARGIN * 2) / across, high = ((float) HubRanch.CARDS_HIGH - 0.42f - MARGIN) / 2;
        // A picture is sixteen by nine with a white edge round it, and each hangs a little askew.
        float w = Math.min(wide * 0.9f, high * 0.88f * CARD), h = w / CARD;
        text(pose, buffers, font, Fonts.display(Component.translatable("killclaude.ranch.cards", things.cards().size(), all.length)), (float) HubRanch.CARDS_WIDE / 2, 0.14f, LETTER * 1.8f, Ui.IVORY, light, true);
        for (int i = 0; i < all.length; i++) {
            boolean own = things.has(all[i]);
            pose.pushPose();
            pose.translate(MARGIN + wide * (i % across + 0.5f), 0.42f + high * (i / across + 0.5f), 0);
            if (own) pose.mulPose(Axis.ZP.rotationDegrees((i * 37 % 7 - 3) * 0.9f));
            quad(buffers.getBuffer(RenderType.entityCutoutNoCull(own ? KcIds.id("textures/gui/postcard/" + all[i].id() + ".png") : WHITE)), pose, -w / 2, -h / 2, w, h, own ? -1 : EMPTY, false, light);
            if (!own) text(pose, buffers, font, Component.literal("?"), 0, -0.1f, LETTER * 2.2f, UNKNOWN, light, true);
            pose.popPose();
        }
    }

    private static final net.minecraft.resources.ResourceLocation WHITE = net.minecraft.resources.ResourceLocation.withDefaultNamespace("textures/misc/white.png");

    private static void quad(VertexConsumer to, PoseStack pose, float x, float y, float w, float h, int colour, boolean face, int light) {
        for (float[] c : new float[][] {{0, 0}, {0, 1}, {1, 1}, {1, 0}}) {
            to.addVertex(pose.last(), x + c[0] * w, y + c[1] * h, 0).setColor(colour).setUv(face ? FACE_U + c[0] * FACE_W : c[0], face ? FACE_V + c[1] * FACE_H : c[1])
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose.last(), 0, 0, 1);
        }
    }

    private static void text(PoseStack pose, MultiBufferSource buffers, Font font, Component line, float x, float y, float size, int colour, int light, boolean middle) {
        pose.pushPose();
        pose.translate(x, y, 0.01f);
        pose.scale(size, size, size);
        font.drawInBatch(line, middle ? -font.width(line) / 2f : 0, 0, colour, false, pose.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET, 0, light);
        pose.popPose();
    }
}
