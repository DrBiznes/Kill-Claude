package com.killclaude.rooms.level;

import com.killclaude.rooms.zip.ZipTrolleyEntity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * The zip lines of a {@link LiveSite}: keeps a trolley waiting at the top of each, and hangs up the next one when somebody has
 * left with it. The ride itself is the trolley's ({@link ZipTrolleyEntity}). Server thread only.
 */
final class ZipRides {
    private final LiveSite live;
    private final Site site;
    private final ServerLevel level;
    private final Map<Site.Zip, ZipTrolleyEntity> waiting = new HashMap<>();
    private final List<ZipTrolleyEntity> gone = new ArrayList<>();

    ZipRides(LiveSite live) {
        this.live = live;
        this.site = live.site;
        this.level = live.level;
    }

    /** From the block in the post. */
    void start(ServerPlayer player, Site.Zip zip) {
        if (player.isPassenger()) return;
        ZipTrolleyEntity trolley = waiting.get(zip);
        if (trolley == null || trolley.isRemoved() || trolley.riding()) trolley = hang(zip);
        trolley.ride(player);
    }

    private ZipTrolleyEntity hang(Site.Zip zip) {
        ZipTrolleyEntity trolley = ZipTrolleyEntity.hang(level, site.world(zip.a()), site.world(zip.b()), zip.sag(), zip.t0(), zip.t1());
        waiting.put(zip, trolley);
        return trolley;
    }

    void tick() {
        if (site.zips.isEmpty() || live.ticks() % 10 != 0) return;
        gone.removeIf(ZipTrolleyEntity::isRemoved);
        for (Site.Zip zip : site.zips) {
            ZipTrolleyEntity trolley = waiting.get(zip);
            if (trolley != null && !trolley.isRemoved() && !trolley.riding()) continue;
            if (trolley != null && !trolley.isRemoved()) gone.add(trolley);
            // A trolley isn't saved with its chunk, so it is hung up again when that is back.
            if (level.isPositionEntityTicking(BlockPos.containing(site.world(zip.a())))) hang(zip);
            else waiting.remove(zip);
        }
    }

    void end() {
        waiting.values().forEach(ZipTrolleyEntity::discard);
        gone.forEach(ZipTrolleyEntity::discard);
        waiting.clear();
        gone.clear();
    }
}
