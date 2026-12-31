package com.killclaude.voice.client;

/** A microphone that is being listened to, to show that it hears. Closed by whoever opened it. */
public interface MicMeter extends AutoCloseable {
    /** How loud it hears right now, 0 to 1. */
    double level();

    /** The computer would not give it to us. */
    boolean failed();

    @Override
    void close();
}
