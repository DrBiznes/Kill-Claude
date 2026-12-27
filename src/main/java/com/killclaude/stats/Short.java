package com.killclaude.stats;

import com.killclaude.combat.gun.GunKit;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;

/** When somebody is short of something. The same for the stats and for the live director, so that both mean one thing by it. */
public final class Short {
    private Short() {}

    public static final String HEALTH = "health", FOOD = "food", BULLETS = "bullets";
    /** A share of full health, points on the food bar, and rounds with the loaded ones. */
    public static final double LITTLE_HEALTH = 0.4;
    public static final int HUNGRY = 8, FEW_ROUNDS = 32;

    public static List<String> of(ServerPlayer player) {
        List<String> out = new ArrayList<>();
        if (player.isSpectator()) return out;
        if (player.getHealth() <= player.getMaxHealth() * LITTLE_HEALTH) out.add(HEALTH);
        if (player.getFoodData().getFoodLevel() <= HUNGRY) out.add(FOOD);
        if (GunKit.hasGun(player) && GunKit.rounds(player) < FEW_ROUNDS) out.add(BULLETS);
        return out;
    }
}
