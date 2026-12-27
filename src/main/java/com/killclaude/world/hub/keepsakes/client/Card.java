package com.killclaude.world.hub.keepsakes.client;

import com.killclaude.client.hud.Ui;
import com.killclaude.world.hub.study.client.Holo;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.Vec3;

/**
 * What a thing in one of the houses says when you look at it.
 *
 * @param done how far they are, with {@code of}: a bar, if {@code of} is more than 1
 */
record Card(Component head, Component words, Component foot, boolean known, int done, int of) {
    static final int GRAY = 0xFF8A8883;
    private static final double WIDE = 2.1, LINE = 0.115;

    Card(Component head, Component words, Component foot) {
        this(head, words, foot, true, 0, 0);
    }

    /** With its lower edge at {@code at}. */
    void draw(Holo h, Vec3 at) {
        List<FormattedCharSequence> lines = new ArrayList<>(h.split(words, WIDE - 0.2, LINE));
        boolean bar = of > 1, small = !foot.getString().isEmpty();
        double high = 0.36 + lines.size() * (LINE + 0.035) + (small ? 0.17 : 0) + (bar ? 0.08 : 0), y = high - 0.16;
        h.facing(at);
        h.sheet(-WIDE / 2, 0, WIDE / 2, high, -0.004, 0xB41F1E1D);
        h.panel(-WIDE / 2, 0, WIDE / 2, high, 0, known ? Ui.CLAY : GRAY);
        h.flush();
        h.text(head, 0, y, 0.01, 0.18, known ? Ui.IVORY : GRAY);
        y -= 0.21;
        for (FormattedCharSequence line : lines) {
            h.line(line, y, 0.01, LINE, Ui.IVORY);
            y -= LINE + 0.035;
        }
        if (small) h.text(foot, 0, y - 0.03, 0.01, 0.1, Ui.CLAY_LIGHT);
        if (bar) {
            h.sheet(-0.8, 0.07, 0.8, 0.11, 0.01, Ui.SLATE_3);
            if (done > 0) h.sheet(-0.8, 0.07, -0.8 + 1.6 * Math.min(done, of) / of, 0.11, 0.012, Ui.CLAY);
        }
        h.end();
        h.flush();
    }
}
