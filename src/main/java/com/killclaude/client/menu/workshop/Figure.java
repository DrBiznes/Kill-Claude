package com.killclaude.client.menu.workshop;

import net.minecraft.resources.ResourceLocation;

/** Somebody with a player's skin. */
final class Figure {
    final Part all = Part.group(), head, rightArm, leftArm;
    /** Where the feet of a visitor belong, how far they have come, and for how long they have been asked to. */
    float x, z, here, asked;

    /** @param slim whether the skin has the narrow arms */
    Figure(ResourceLocation skin, boolean slim, float size) {
        int arm = slim ? 3 : 4;
        head = limb(skin, 0, 24, -4, 0, -4, 8, 8, 8, 0, 0, 32, 0);
        limb(skin, 0, 12, -4, 0, -2, 8, 12, 4, 16, 16, 16, 32);
        rightArm = limb(skin, 6, 22, -2, -10, -2, arm, 12, 4, 40, 16, 40, 32);
        leftArm = limb(skin, -6, 22, 2 - arm, -10, -2, arm, 12, 4, 32, 48, 48, 48);
        limb(skin, 2, 12, -2, -12, -2, 4, 12, 4, 0, 16, 0, 32);
        limb(skin, -2, 12, -2, -12, -2, 4, 12, 4, 16, 48, 0, 48);
        all.size.set(size);
    }

    private Part limb(ResourceLocation skin, float px, float py, float x, float y, float z, int w, int h, int d, int u, int v, int overU, int overV) {
        Part part = new Part(skin).at(px, py, 0);
        part.box(x, y, z, w, h, d, Part.Skin.unfolded(64, 64, u, v, w, h, d), 0);
        part.box(x, y, z, w, h, d, Part.Skin.unfolded(64, 64, overU, overV, w, h, d), 0.3f);
        return all.add(part);
    }
}
