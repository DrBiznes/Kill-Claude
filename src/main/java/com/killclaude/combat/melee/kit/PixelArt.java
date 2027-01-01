package com.killclaude.combat.melee.kit;

/**
 * A small drawing for an effect, one letter a pixel: {@code c} the palette's light colour, {@code b} its body, {@code e} its dark edge,
 * {@code k} near black, {@code w} white, {@code g} and {@code d} light and dark stone, {@code .} nothing. The first row is the top. Drawn as hard squares, on the floor, facing the camera
 * or standing as tall as a tower ({@link Fx}).
 */
public record PixelArt(String... rows) {
    public PixelArt {
        if (rows.length == 0) throw new IllegalArgumentException("an empty drawing");
    }

    public int width() {
        int w = 0;
        for (String row : rows) w = Math.max(w, row.length());
        return w;
    }

    public int height() {
        return rows.length;
    }
}
