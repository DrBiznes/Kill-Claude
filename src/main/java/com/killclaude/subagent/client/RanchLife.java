package com.killclaude.subagent.client;

import com.killclaude.ranch.Building;
import com.killclaude.ranch.RanchLook;
import com.killclaude.ranch.life.HomePet;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** What this client sees of the life at the ranch, which is the server's ({@code ranch/life}). Robots ask here. */
public final class RanchLife {
    private RanchLife() {}

    /** @param awake where this player's own are who aren't asleep, idle or not @param mine how many of all are this player's */
    public record Seen(int all, int naps, int playing, List<Vec3> awake, int mine) {}

    public static volatile Seen seen = new Seen(0, 0, 0, List.of(), 0);

    static void init(IEventBus bus) {
        bus.addListener((ClientTickEvent.Post event) -> look());
    }

    private static void look() {
        Minecraft game = Minecraft.getInstance();
        if (game.level == null || game.player == null) {
            seen = new Seen(0, 0, 0, List.of(), 0);
            return;
        }
        // For robots only, so not each tick for everybody.
        if (game.level.getGameTime() % 5 != 0) return;
        List<HomePet> all = new java.util.ArrayList<>();
        for (Entity one : game.level.entitiesForRendering()) if (one instanceof HomePet pet) all.add(pet);
        seen = new Seen(all.size(), count(all, HomePet.Seen.NAP), count(all, HomePet.Seen.BUSY),
                all.stream().filter(pet -> pet.seen() != HomePet.Seen.NAP && pet.of(game.player)).map(Entity::position).toList(), (int) all.stream().filter(pet -> pet.of(game.player)).count());
    }

    private static int count(List<HomePet> all, HomePet.Seen what) {
        return (int) all.stream().filter(pet -> pet.seen() == what).count();
    }

    /** For robots: what this client was told stands there. */
    public static int stands(Building building) {
        ClientLevel level = Minecraft.getInstance().level;
        return level == null ? -1 : RanchLook.level(level, building);
    }

    /** For robots: whether this client has that block there, in the world's coordinates. */
    public static boolean sees(Vec3 at, Block block) {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null && level.getBlockState(BlockPos.containing(at)).is(block);
    }
}
