package com.killclaude.ending.boss;

import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.show.Show;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/** He sits at his table and shuffles until the whole party has come to it, or half a minute has gone by. */
final class Waiting extends Show {
    private static final int LONGEST = 600;

    /** Which part the next one begins with. Only the playground sets it. */
    static int from;

    private int here;
    private @Nullable ActorEntity he;

    Waiting(LiveSite live) {
        super(live);
    }

    @Override
    protected boolean play() {
        List<ServerPlayer> standing = site.playersHere().stream().filter(p -> !p.isSpectator()).toList();
        if (standing.isEmpty()) return false;
        if (he == null || he.isRemoved()) he = TableAct.sitDown(site);
        long inside = standing.stream().filter(p -> site.site.world(LastTown.arena()).contains(p.position())).count();
        if (inside == 0) return false;
        here++;
        if (inside < standing.size() && here < LONGEST) return false;
        LastFight fight = new LastFight(site, standing.size(), he);
        he = null;
        fight.skipTo(from);
        from = 0;
        site.fight(new Site.Fight(LastFight.ID, Site.NEVER, List.of(), List.of(), List.of(), 0, fight.waveCount(), false, null, live -> live.play(new Homecoming(live, fight))),
                fight, Component.translatable("killclaude.ending.claude"));
        return true;
    }

    @Override
    public void end() {
        super.end();
        if (he != null) he.discard();
    }
}
