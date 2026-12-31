package com.killclaude.subagent.client;

import com.killclaude.KcIds;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.subagent.Clothes;
import com.killclaude.subagent.ClothesTier;
import com.killclaude.subagent.Gear;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.SubagentSkin;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;

/** Small pictures of Subagents and their clothes for a screen. */
public final class BookArt {
    private BookArt() {}

    /** The small sign of a kind, eight by eight, as beside the hotbar. */
    public static void icon(GuiGraphics g, SubagentKind kind, int x, int y) {
        g.blit(KcIds.id("textures/gui/subagent/" + kind.id() + ".png"), x, y, 0, 0, 8, 8, 8, 8);
    }

    /** The face on a skin's texture: ten by seven (art/scripts/subagents.py), times the size. */
    public static void face(GuiGraphics g, SubagentSkin skin, int x, int y, int size) {
        g.blit(SubagentRenderer.texture(skin), x, y, 10 * size, 7 * size, 79, 7, 10, 7, 128, 256);
    }

    /** A piece of clothing as it is in the world, in a square this big, as well sewn as this player has it. */
    public static void piece(GuiGraphics g, Clothes piece, int x, int y, int side) {
        ClothesTier tier = MyProfile.get(Gear.PART).tier(piece);
        piece(g, piece, tier == null ? ClothesTier.PLAIN : tier, null, x, y, side);
    }

    /** They are made of blocks, so there is no picture of one. */
    public static void piece(GuiGraphics g, Clothes piece, ClothesTier tier, @Nullable DyeColor dye, int x, int y, int side) {
        // Drawn for a square of twenty.
        float small = side / 20f;
        g.flush();
        Lighting.setupForEntityInInventory();
        g.pose().pushPose();
        g.pose().translate(x, y, 150);
        g.pose().scale(small, small, small);
        g.pose().translate(10, switch (piece.slot()) {
            case HAT -> 15;
            case SCARF -> 4;
            case BACK -> 17;
        }, 0);
        float size = switch (piece.slot()) {
            case HAT -> 19;
            case SCARF -> 17;
            case BACK -> 14;
        };
        g.pose().scale(size, -size, size);
        g.pose().mulPose(Axis.XP.rotationDegrees(18));
        switch (piece.slot()) {
            // A hat's front is at -z, and a scarf hangs in front of its hook at +z.
            case HAT -> g.pose().mulPose(Axis.YP.rotationDegrees(180 + 28));
            case SCARF -> g.pose().mulPose(Axis.YP.rotationDegrees(28));
            case BACK -> g.pose().mulPose(Axis.YP.rotationDegrees(24));
        }
        ClothesArt.hung(g.pose(), g.bufferSource(), piece, tier, dye, Util.getMillis() % 1_000_000 / 50f, LightTexture.FULL_BRIGHT);
        g.pose().popPose();
        g.flush();
        Lighting.setupFor3DItems();
    }
}
