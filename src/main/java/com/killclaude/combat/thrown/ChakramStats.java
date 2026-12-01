package com.killclaude.combat.thrown;

/**
 * One Chakram tier (docs/m1b/arsenal.md §4). The Chakram is a weapon class: every tier is a
 * {@link ChakramItem} with its own stats and art, flying the same {@link ChakramEntity}. Numbers are
 * mirrored in arsenal.md §4; change both together.
 *
 * @param damage        per hit, before bounce bonuses
 * @param speed         blocks/tick on the way out
 * @param returnSpeed   blocks/tick on the way back
 * @param range         turns back after this many blocks...
 * @param outTicks      ...or after this many ticks
 * @param bounces       ricochets before it turns back
 * @param bounceBonus   damage added per bounce so far (0.25 = +25%)
 * @param assistAngle   after a bounce it steers at an enemy within this many degrees of its new course
 * @param assistRange   ...and this many blocks
 * @param rehitTicks    one enemy can be hit at most once per this many ticks
 * @param catchRecovery cooldown after a plain catch
 * @param perfectWindow a press of LMB while it returns within this many blocks is a Perfect catch
 */
public record ChakramStats(double damage, double speed, double returnSpeed, double range, int outTicks, int bounces,
                           double bounceBonus, double assistAngle, double assistRange, int rehitTicks, int catchRecovery,
                           double perfectWindow) {

    /**
     * The starting Chakram. Single target, a plain throw hits on the way out and on the way back:
     * 2 x 9 per ~30-tick cycle = ~12 DPS. Perfect catches cut the cycle to ~20 ticks (~18 DPS); bank
     * shots add +25% per bounce. Spark Wand is ~15 DPS, Blade ~35 (melee).
     */
    public static final ChakramStats BASE = new ChakramStats(9.0, 1.8, 1.8, 18.0, 30, 3, 0.25, 35.0, 14.0, 5, 10, 4.5);
}
