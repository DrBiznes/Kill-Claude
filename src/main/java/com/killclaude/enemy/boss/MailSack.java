package com.killclaude.enemy.boss;

import com.killclaude.rooms.content.frontier.FrontierModule;
import com.killclaude.rooms.content.frontier.TinEntity;
import com.killclaude.rooms.level.Site;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * A mail sack, as it hangs on a post, sits over the head of whoever carries it, and hangs in a claw: the model {@code mail_sack}
 * (ENEMIES §8), with an outline that shows through everything, so nobody has to look for it (james, playtest b6).
 * It swings about the top of its rope loop, which is {@link #LOOP} over its foot.
 */
public final class MailSack {
    private MailSack() {}

    public static final int GOLD = 0xFFD27A;
    /** From the model's foot up to the top of the loop it hangs by. */
    public static final double LOOP = 1.5;

    /**
     * One that hangs with the top of its loop at the given place.
     *
     * @param loop {@code idle} on a post, {@code held} in a claw
     * @param tags what the caller finds it by again
     */
    public static Entity hang(ServerLevel level, Vec3 top, String loop, String... tags) {
        TinEntity sack = new TinEntity(FrontierModule.TIN_MACHINE.get(), level).kind("mail_sack");
        sack.loop(loop);
        sack.setPos(top.x, top.y - LOOP, top.z);
        sack.setGlowingTag(true);
        sack.addTag(Site.RUN_TAG);
        for (String tag : tags) sack.addTag(tag);
        level.addFreshEntity(sack);
        return sack;
    }

    /** Puts one over a player's head, where it rides along. The caller discards it. */
    public static Entity over(ServerPlayer player) {
        Entity sack = hang(player.serverLevel(), player.position().add(0, 2 + LOOP, 0), "carried");
        sack.startRiding(player, true);
        return sack;
    }
}
