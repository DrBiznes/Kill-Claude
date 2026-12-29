package com.killclaude.client.sky;

import com.killclaude.net.WeatherPayload;
import com.killclaude.rooms.sculpt.Noise;

/** How strong a world's weather is. It follows from the world's clock, so everybody in a party has the same without a word from the server. */
enum Weather {
    /** A shower now and then, over The Terraces. */
    SHOWER(3000, 0.6, 0.74, 0),
    /** Wind with sand in it. */
    SAND(1300, 0.46, 0.76, 0.12),
    /** It always snows, and now and then it blows. */
    SNOW(1500, 0.42, 0.74, 0.3),
    /** The Frontier's dust storms: seldom, short and thick. */
    DUST(2400, 0.6, 0.68, 0);

    /** Natural, but for photo mode's {@code -Pweather}. */
    static final WeatherPayload.Mode START = WeatherPayload.Mode.byName(System.getProperty("killclaude.dev.weather", ""));
    /** What the playground's button has set. */
    static WeatherPayload.Mode mode = START;

    final double least;
    private final double wave, from, to;

    /**
     * @param wave  about how many ticks from one lull to the next
     * @param from  the noise above which it picks up; it is around 0.5 most of the time
     * @param to    where it is at its strongest
     * @param least how strong it is between
     */
    Weather(double wave, double from, double to, double least) {
        this.wave = wave;
        this.from = from;
        this.to = to;
        this.least = least;
    }

    /** From 0 to 1. */
    double strength(double time) {
        return switch (mode) {
            case CALM -> least;
            case FULL -> 1;
            case NATURAL -> least + (1 - least) * Noise.step(from, to, Noise.at(0x3EA7 + ordinal(), time / wave, 0.5, 0.5));
        };
    }
}
