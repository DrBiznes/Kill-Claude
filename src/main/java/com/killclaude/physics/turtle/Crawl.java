package com.killclaude.physics.turtle;

import com.killclaude.physics.yacht.Rut;

/**
 * How the turtle goes along its way: only numbers, no world. Nobody steers it. It surges and settles like a sea turtle on a beach,
 * rests at every stop, and goes straight on to a stop where it is called.
 */
public final class Crawl {
    /** What a bell does. */
    public enum Answer { HERE, COMES, BUSY, STAYS }

    private final Rut way;
    private double s, speed;
    /** How far it still is to the stop it is going to, and how long it still lies at the one it is at. */
    private double left, rest = TurtleTuning.FIRST_REST;
    private int at, to;
    private boolean called, home;
    /** Within a heave, 0 to 1. Every other one leans to the other side. */
    private double heave;
    private int side = 1, heaves;
    /** 0 lying still, 1 well on its way: how much it moves its body. */
    private double lively;

    public Crawl(Rut way) {
        this.way = way;
        s = way.landing(0);
    }

    public double along() {
        return s;
    }

    public double speed() {
        return speed;
    }

    /** Counts its heaves. */
    int heaves() {
        return heaves;
    }

    public boolean restsAt(int stop) {
        return rest > 0 && at == stop;
    }

    /** Whether somebody has rung for it and it hasn't got there yet. */
    public boolean called() {
        return called;
    }

    public Answer call(int stop) {
        if (home) return stop > 0 ? Answer.STAYS : restsAt(0) ? Answer.HERE : Answer.COMES;
        if (called) return to == stop ? Answer.COMES : Answer.BUSY;
        if (restsAt(stop)) return Answer.HERE;
        called = true;
        if (rest > 0) rest = Math.min(rest, TurtleTuning.CALLED);
        head(stop);
        return Answer.COMES;
    }

    /** To its bed, whoever has rung for it, and there it stays. */
    public void home() {
        if (home) return;
        home = true;
        if (restsAt(0)) {
            called = false;
            return;
        }
        called = true;
        if (rest > 0) rest = Math.min(rest, TurtleTuning.CALLED);
        head(0);
    }

    /** Off to this stop: once round if it is too close to halt there. */
    private void head(int stop) {
        to = stop;
        left = way.ahead(s, way.landing(stop));
        if (left < speed * speed / TurtleTuning.BRAKE + 1) left += way.length();
    }

    public void step(double dt) {
        double was = lively;
        if (rest > 0) {
            lively = Math.max(0, was - 1.5 * dt);
            if (home && at == 0) return;
            rest -= dt;
            if (rest <= 0 && !called) head((at + 1) % way.landings());
            return;
        }
        heave += dt / TurtleTuning.HEAVE;
        if (heave >= 1) {
            heave -= 1;
            side = -side;
            heaves++;
        }
        double wants = TurtleTuning.SLOW + (TurtleTuning.PEAK - TurtleTuning.SLOW) * surge();
        speed = Math.min(Math.min(speed + TurtleTuning.START * (1 + 2 * was) * dt, wants), Math.sqrt(2 * TurtleTuning.BRAKE * left) * 0.8 + 0.1);
        double go = Math.min(left, speed * dt);
        s = way.wrap(s + go);
        left -= go;
        double most = Math.min(1, left / 6);
        lively = most < was ? Math.max(most, was - 1.5 * dt) : Math.min(most, was + 0.8 * dt);
        if (left > 0.03) return;
        s = way.landing(to);
        at = to;
        speed = left = 0;
        called = false;
        rest = TurtleTuning.REST;
    }

    /** 0 to 1: how hard it pulls right now. */
    private double surge() {
        double in = heave < TurtleTuning.SURGE ? heave / TurtleTuning.SURGE / 2 : 0.5 + (heave - TurtleTuning.SURGE) / (1 - TurtleTuning.SURGE) / 2;
        double sin = Math.sin(Math.PI * in);
        return sin * sin;
    }

    /** Its belly over the sand. */
    double lift() {
        return TurtleTuning.LIES + lively * (TurtleTuning.CRAWLS - TurtleTuning.LIES + TurtleTuning.HOPS * surge());
    }

    /** Nose up, radians. */
    double pitch() {
        return Math.atan(way.slope(s)) + lively * Math.toRadians(TurtleTuning.PITCH) * Math.sin(2 * Math.PI * heave);
    }

    /** Over to one side, radians. */
    double roll() {
        return lively * Math.toRadians(TurtleTuning.ROLL) * side * Math.sin(Math.PI * heave);
    }

    /** How far the flippers have pulled through: -1 is reached forward, 1 is right back. Quick with the surge, slow in getting ready again. */
    double stroke() {
        double in = heave < TurtleTuning.SURGE ? heave / TurtleTuning.SURGE : 1 - (heave - TurtleTuning.SURGE) / (1 - TurtleTuning.SURGE);
        return -lively * Math.cos(Math.PI * in);
    }

    /** 0 to 1: how high they are off the sand, on their way forward. */
    double reach() {
        return heave < TurtleTuning.SURGE ? 0 : lively * Math.sin(Math.PI * (heave - TurtleTuning.SURGE) / (1 - TurtleTuning.SURGE));
    }
}
