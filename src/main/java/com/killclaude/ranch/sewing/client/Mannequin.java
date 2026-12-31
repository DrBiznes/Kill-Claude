package com.killclaude.ranch.sewing.client;

import com.killclaude.subagent.Herd;
import com.killclaude.subagent.Outfit;
import com.killclaude.subagent.SubagentEntity;
import com.killclaude.subagent.SubagentModule;
import com.killclaude.subagent.SubagentSkin;
import net.minecraft.client.multiplayer.ClientLevel;

/** One of yours as the screen shows it, in whatever the mouse is on. It is in no world. */
final class Mannequin extends SubagentEntity {
    final String key;

    Mannequin(ClientLevel level, Herd.One one) {
        super(SubagentModule.SUBAGENT.get(), level);
        this.key = one.key();
        // Its own number, or it would share its animation with somebody out there.
        setId(-3_000_000 - (key.hashCode() & 0xFFFF));
    }

    void show(Herd.One one, Outfit wears) {
        look(one.isA(), one.look());
        wear(wears);
    }

    void painted(SubagentSkin skin) {
        look(kind(), skin);
    }
}
