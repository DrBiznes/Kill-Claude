package com.killclaude.physics;

import net.neoforged.neoforge.common.NeoForge;

/** Wires the physics module's listeners. Called from the mod constructor. */
public final class PhysicsModule {
    private PhysicsModule() {}

    public static void init() {
        PhysicsRegistry.register(NeoForge.EVENT_BUS);
        KinematicMover.register(NeoForge.EVENT_BUS);
    }
}
