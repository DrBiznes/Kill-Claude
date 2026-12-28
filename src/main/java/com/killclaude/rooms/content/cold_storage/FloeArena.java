package com.killclaude.rooms.content.cold_storage;

import com.killclaude.KcIds;
import com.killclaude.enemy.boss.ThermostatEntity;
import com.killclaude.layout.FinalBoss;

/** The Thermostat on the floor of a layer's last fight (docs/BOSSES.md §40). It needs a flat floor with 9 clear above it, and lays its top layer anew. */
public final class FloeArena {
    private FloeArena() {}

    public static final FinalBoss THERMOSTAT = new FinalBoss(KcIds.id("thermostat"), false, (boss, floor, branches) -> ((ThermostatEntity) boss).setYard(floor.yard("thermostat")));
}
