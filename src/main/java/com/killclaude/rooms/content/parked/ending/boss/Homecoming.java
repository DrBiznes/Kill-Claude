package com.killclaude.rooms.content.parked.ending.boss;

import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.show.Show;
import com.killclaude.sound.Conductor;
import com.killclaude.sound.MusicPayload.Focus;
import com.killclaude.sound.Tracks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.phys.Vec3;

/** The long way down after the last hit: the tower goes, everybody drifts, and the town mends itself below them. */
final class Homecoming extends Show {
    /** 40 blocks with this much of one's weight take about twenty seconds. */
    private static final double WEIGHT = 0.034;
    private static final int LETS_GO = 50, LONGEST = 500, STAYS = 100;
    private static final int[][] COLORS = {{0xE07B4F, 0xFFD9A0}, {0x7AD7C4, 0xFFF3D6}, {0xF2B84B, 0xE07B4F}};

    private final LastFight fight;
    private boolean won;
    private int landed = -1;

    Homecoming(LiveSite live, LastFight fight) {
        super(live);
        this.fight = fight;
    }

    @Override
    protected boolean play() {
        if (!this.won) {
            this.won = true;
            // First of all: from here on nobody can lose it any more.
            this.site.run.finishStage(LETS_GO + LONGEST + STAYS);
            this.fight.bow();
            this.site.stage("whole");
            this.site.unstage("porch_1");
            this.site.unstage("porch_2");
            this.site.play(Mending.floor(this.site, this.fight.tower.gone(), 10, 220));
            this.fight.say("home");
            Conductor.cue(this.site.run, Tracks.ROAD_HOME, Focus.OPEN);
        }
        var here = this.site.playersHere();
        if (this.t == LETS_GO) {
            this.fight.feather.on(here, WEIGHT);
            this.fight.tower.takeDown();
        }
        this.fight.feather.tick(this.site.level.getServer());
        if (this.t > LETS_GO && this.t < LETS_GO + LONGEST - 60 && this.t % 34 == 0) {
            double angle = this.t * 0.61;
            int[] color = COLORS[this.t / 34 % COLORS.length];
            Vec3 from = LastTown.MIDDLE.add(Math.cos(angle) * 34, 4, Math.sin(angle) * 34);
            rocket(0, from, 0, 0, 24 + this.t % 11, bang(this.t % 3 == 0 ? FireworkExplosion.Shape.LARGE_BALL : FireworkExplosion.Shape.BURST, color[0], color[1], true, true));
        }
        if (this.t < LETS_GO + 20) return false;
        if (this.landed < 0 && (here.stream().filter(p -> !p.isSpectator()).allMatch(ServerPlayer::onGround) || this.t > LETS_GO + LONGEST)) {
            this.landed = this.t;
            this.fight.feather.off();
            this.fight.claude(LastTown.MIDDLE.add(0, 0, 3), 0);
            this.fight.title("next", true);
            this.fight.say("next");
        }
        return this.landed >= 0 && this.t > this.landed + STAYS;
    }

    @Override
    public void end() {
        super.end();
        this.fight.end();
    }
}
