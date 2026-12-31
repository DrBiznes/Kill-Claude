package com.killclaude.combat.gun.own.beamsearch;

/** The numbers of Beam Search. What they may add up to is in docs/m1b/gun_rework.md §5. */
public final class BeamSearchTuning {
    private BeamSearchTuning() {}

    /** One pulse of the beam. It forks to BEAM_FORKS others within BEAM_FORK_RANGE of whom it hits, each for BEAM_FORK of it. */
    public static final double BEAM_DAMAGE = 10;
    public static final int BEAM_FORKS = 3;
    public static final double BEAM_FORK = 0.5;
    public static final double BEAM_FORK_RANGE = 7;
    public static final double BEAM_RANGE = 40;
    public static final double BEAM_WIDE = 0.15;
    public static final int BEAM_FIRE_DELAY = 4;
    public static final int BEAM_MAGAZINE = 24;
    public static final int BEAM_RELOAD_TICKS = 32;

    /** Ticks the light stays after the last pulse. */
    public static final int BEAM_LINGER = 6;
}
