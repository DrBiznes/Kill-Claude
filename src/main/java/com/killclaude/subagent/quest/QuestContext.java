package com.killclaude.subagent.quest;

import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** What a quest may ask of the run and of the lost one that wants it done. */
public interface QuestContext {
    Run run();

    /** The main area. Block changes go through {@code LiveSite.set}, which puts them back. */
    LiveSite live();

    /** Where the level put the quest, in the level's own coordinates. */
    Site.Quest spot();

    /** Where the lost one stands, in the world, or null while nobody is near enough for it to be there. */
    @Nullable Vec3 pet();

    /** It says this, if it is there. */
    void say(Component line);

    /**
     * The quest is won. Calling it again does nothing.
     *
     * @param who who did the last of it
     * @param flourish done the hard way too: better odds of a rare skin
     */
    void done(ServerPlayer who, boolean flourish);
}
