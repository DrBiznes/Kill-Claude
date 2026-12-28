package com.killclaude.rooms.content.cache;

import com.killclaude.KcIds;
import com.killclaude.enemy.boss.CollectorEntity;
import com.killclaude.layout.FinalBoss;

/** The Collector on the floor of a layer's last fight (docs/BOSSES.md §42). It needs 20 clear blocks round the middle, and 10 up. It changes no block. */
public final class HoardArena {
    private HoardArena() {}

    public static final FinalBoss COLLECTOR = new FinalBoss(KcIds.id("collector"), false, (boss, floor, branches) -> ((CollectorEntity) boss).setYard(floor.yard("collector")));
}
