package com.killclaude.ranch.sewing.client;

import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Somebody on a stage who turns about slowly, as on a turntable. */
final class Spin {
    private Spin() {}

    /** Ticks of the clock for one time round. */
    private static final long ROUND = 9000;

    /** The two rows of captions stay free below, as in {@code Parts.figure}. @param size gui pixels a block is big */
    static void draw(GuiGraphics g, int x, int y, int wide, int tall, Mannequin who, int size) {
        // It begins a little to the side of its face, and is seen from slightly above.
        float turn = Util.getMillis() % ROUND * 360f / ROUND;
        who.setYRot(0);
        who.yBodyRot = who.yBodyRotO = who.yHeadRot = who.yHeadRotO = 0;
        Quaternionf pose = Axis.ZP.rotationDegrees(180).mul(Axis.XP.rotationDegrees(-14)).mul(Axis.YP.rotationDegrees(turn));
        g.enableScissor(x + 1, y + 1, x + wide - 1, y + tall - 24);
        InventoryScreen.renderEntityInInventory(g, x + wide / 2f, y + tall - 38, size, new Vector3f(), pose, null, who);
        g.disableScissor();
    }
}
