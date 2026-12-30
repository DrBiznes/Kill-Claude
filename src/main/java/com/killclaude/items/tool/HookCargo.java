package com.killclaude.items.tool;

import net.minecraft.server.level.ServerPlayer;

/** Something the Hookshot brought and its line still holds, carried in front of the player. While it does, the line can take nothing else. */
public interface HookCargo {
    /** Either button, pressed anew: it flies where the player looks. */
    void toss(ServerPlayer player);

    /** The player took something else in hand: it goes down where it is. */
    void setDown(ServerPlayer player);
}
