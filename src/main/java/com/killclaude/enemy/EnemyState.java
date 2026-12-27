package com.killclaude.enemy;

/** Enemy state machine states. Ordinals are synced to clients; append only. */
public enum EnemyState {
    /** Harmless, playing {@code spawn}. */
    SPAWNING,
    /** No target, or waiting. */
    IDLE,
    /** Closing on / repositioning around the target. */
    MOVE,
    /** In place, facing the target, about to commit (Cursor only in M1). */
    AIM,
    /** Committed. Aim is locked, {@code telegraph_<attack>} plays, floor telegraph is drawn. */
    TELEGRAPH,
    /** The attack itself. */
    ATTACK,
    /** Punish window after the attack. */
    RECOVER,
    /** Playing {@code death}; removed when it ends. */
    DYING,
    /** Bosses: the weak spot is offered. Still takes no damage. */
    OPEN,
    /** Bosses: caught, on the way down. */
    YANKED,
    /** Bosses: down, and everything hurts it. Scraper: dazed by a wall. */
    STUNNED,
    /** Bosses: a round is lost and a piece comes off. */
    BREAKING,
    /** Bosses: beaten and itself again. Stays that way. */
    FREED;

    private static final EnemyState[] VALUES = values();

    public static EnemyState byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : IDLE;
    }
}
