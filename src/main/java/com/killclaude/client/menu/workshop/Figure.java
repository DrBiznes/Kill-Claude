package com.killclaude.client.menu.workshop;

import net.minecraft.resources.ResourceLocation;

/** Somebody with a player's skin. */
final class Figure {
    final Part all = Part.group(), head, rightArm, leftArm;
    /** Where the feet of a visitor belong, how far they have come, and for how long they have been asked to. */
    float x, z, here, asked;
    private final ResourceLocation skin;
    /** The eyes of one of ours, open and shut; null on anybody else. */
    private Part eyes, lids;

    /** @param slim whether the skin has the narrow arms */
    Figure(ResourceLocation skin, boolean slim, float size) {
        this.skin = skin;
        int arm = slim ? 3 : 4;
        head = limb(skin, 0, 24, -4, 0, -4, 8, 8, 8, 0, 0, 32, 0);
        limb(skin, 0, 12, -4, 0, -2, 8, 12, 4, 16, 16, 16, 32);
        rightArm = limb(skin, 6, 22, -2, -10, -2, arm, 12, 4, 40, 16, 40, 32);
        leftArm = limb(skin, -6, 22, 2 - arm, -10, -2, arm, 12, 4, 32, 48, 48, 48);
        limb(skin, 2, 12, -2, -12, -2, 4, 12, 4, 0, 16, 0, 32);
        limb(skin, -2, 12, -2, -12, -2, 4, 12, 4, 16, 48, 0, 48);
        all.size.set(size);
    }

    /**
     * Gives one of ours his eyes. They are no longer on the face of the skin: Just Expressions draws them from a corner of it
     * (docs/MOTION.md §4a), and nothing here goes through that pack, so they are put on from the same pixels, as {@code Ui.claudeFace} does.
     */
    Figure eyes() {
        eyes = head.add(new Part(skin));
        lids = head.add(new Part(skin));
        // The pupil's column of each eye, where the ink was; its lid is the pixel above it. The left of the face is at +x.
        for (int[] eye : new int[][] {{1, 29}, {-2, 30}}) {
            eye(eyes, eye[0], eye[1], 6, 2);
            eye(lids, eye[0], eye[1], 5, 1);
        }
        lids.shown = false;
        return this;
    }

    /** A hair before the face and well into the head, so that nothing of it lies in the face itself. */
    private static void eye(Part part, float x, int u, int v, int tall) {
        float[] pixels = {u, v, 1, tall};
        part.box(x, 3, -4.06f, 1, 2, 0.5f, new Part.Skin(64, 64, pixels, pixels, pixels, pixels, pixels, pixels), 0);
    }

    /** Now and then. */
    void blink(float time) {
        if (eyes == null) return;
        lids.shown = time % 4.3f > 4.17f;
        eyes.shown = !lids.shown;
    }

    private Part limb(ResourceLocation skin, float px, float py, float x, float y, float z, int w, int h, int d, int u, int v, int overU, int overV) {
        Part part = new Part(skin).at(px, py, 0);
        part.box(x, y, z, w, h, d, Part.Skin.unfolded(64, 64, u, v, w, h, d), 0);
        part.box(x, y, z, w, h, d, Part.Skin.unfolded(64, 64, overU, overV, w, h, d), 0.3f);
        return all.add(part);
    }
}
