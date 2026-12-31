package com.killclaude.subagent.client;

import com.killclaude.subagent.Herd;
import com.killclaude.subagent.SubagentEntity;
import com.killclaude.subagent.SubagentModule;
import com.killclaude.subagent.SubagentSkin;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

/** The one on a page of the rancher's book, which no server knows. Those on the meadow are a {@code ranch/life/HomePet}. */
final class RanchPet extends SubagentEntity {
    /** Below everything the server numbers. */
    private static int nextId = -1_000_000;

    private final String key;
    private Herd.One one;

    RanchPet(ClientLevel level, Herd.One one, Vec3 at) {
        super(SubagentModule.SUBAGENT.get(), level);
        setId(nextId--);
        this.key = one.key();
        moveTo(at.x, at.y, at.z, 0, 0);
        yBodyRot = yBodyRotO = yHeadRot = yHeadRotO = getYRot();
        wear(one);
    }

    String key() {
        return key;
    }

    void wear(Herd.One now) {
        if (now.equals(one)) return;
        one = now;
        look(now.isA(), now.wrapped() ? SubagentSkin.CLAY : now.look());
        if (!now.wrapped()) wear(now.outfit());
    }

    /** Its trick, if it knows one. */
    void showOff() {
        if (one.trick() != null && !one.wrapped()) play(one.trick());
    }

    /** What its kind does, acted out on the spot. */
    void perform() {
        if (!one.wrapped()) play(one.kind());
    }

    @Override
    public boolean wrapped() {
        return one.wrapped();
    }
}
