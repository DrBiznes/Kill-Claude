package com.killclaude.camera.client;

import com.killclaude.client.hud.KeyCaps;
import com.killclaude.camera.Intro;
import com.killclaude.camera.Filmed;
import com.killclaude.net.FilmSeenPayload;
import com.killclaude.sound.client.GameMusic;
import com.killclaude.sound.client.NameSound;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * A boss comes in (docs/CAMERA.md §4a). Three parts with a cut between them: the camera leaves the player and shows the place,
 * the boss gets up in pictures of its own ({@link Storyboards}), and it stands there with its name before the view goes home.
 */
final class BossFilm extends Film {
    private static final double IN = 0.55, OUT = 0.45;
    /** The last picture begins this long before it has got up, and the name comes down this long into it. */
    private static final double EARLY = 0.25, NAME = 0.12;
    /** The cut to the boss waits for the boss, but not longer than this. */
    private static final double LATE = 0.6;

    private final int id;
    private @Nullable Stage stage;
    private Storyboards.Storyboard board;
    private double lead, up, hold, length;
    private boolean there;
    private double[] fits;
    private boolean named, asked;
    private int votes, watching;

    BossFilm(int id) {
        this.id = id;
    }

    /** Somebody who doesn't watch: the boss needn't wait for them, and its name comes the plain way. */
    static void without(int id) {
        PacketDistributor.sendToServer(new FilmSeenPayload(id, false));
        BossCard.plain(id);
    }

    @Override
    double length() {
        return length;
    }

    @Override
    boolean ready(Minecraft mc) {
        Entity boss = mc.level.getEntity(id);
        if (!(boss instanceof Filmed filmed)) return false;
        Intro intro = Intro.of(filmed);
        lead = intro.lead() / 20.0;
        up = intro.up() / 20.0;
        hold = intro.hold() / 20.0;
        length = intro.ticks() / 20.0;
        board = Storyboards.of(filmed.filmId());
        stage = new Stage(boss, mc.player);
        // On the side where more of it can be shot as meant.
        double[] right = fits(), left;
        stage.hand = -1;
        left = fits();
        if (sum(right) >= sum(left) - 0.01) {
            stage.hand = 1;
            fits = right;
        } else fits = left;
        return true;
    }

    private double[] fits() {
        List<Shot> shots = board.shots();
        double[] out = new double[shots.size()];
        for (int i = 0; i < out.length; i++) out[i] = shots.get(i).fit(stage);
        return out;
    }

    private static double sum(double[] values) {
        double sum = 0;
        for (double value : values) sum += value;
        return sum;
    }

    @Override
    View shoot(double t, View from, View live, float partialTick) {
        List<Shot> shots = board.shots();
        int last = shots.size() - 1;
        if (!there) {
            // The cut is the moment it appears, whatever the two clocks say: the server's, and this one's on a slow frame.
            if (((Filmed) stage.boss).waits() && t < lead + LATE || t < IN) {
                View shot = shots.getFirst().at(t / lead, stage, fits[0], partialTick);
                return t < IN ? from.lerp(shot, View.ease(t / IN)) : shot;
            }
            there = true;
            // Its song begins on the cut to it, under the picture (docs/SOUND.md §3c).
            GameMusic.entrance(GameMusic.Entrance.RISES);
            lead = t;
            length = lead + up + hold;
        }
        double turn = lead + up - EARLY;
        if (t < turn) {
            double total = 0, s = (t - lead) / (turn - lead);
            for (int i = 1; i < last; i++) total += shots.get(i).weight();
            for (int i = 1; i < last; i++) {
                double share = shots.get(i).weight() / total;
                if (s <= share || i == last - 1) return shots.get(i).at(s / share, stage, fits[i], partialTick);
                s -= share;
            }
        }
        if (!named && t >= turn + NAME) {
            named = true;
            BossCard.show(stage.boss);
            Shake.add(0.4);
            NameSound.play();
            GameMusic.entrance(GameMusic.Entrance.NONE);
        }
        View shot = shots.get(last).at((t - turn) / (length - turn), stage, fits[last], partialTick);
        return shot.lerp(live, View.ease((t - (length - OUT)) / OUT));
    }

    /** Jump is a say, not a skip: the film ends for everybody who watches once they all want it to. Alone, that is at once. */
    @Override
    boolean skip(Minecraft mc) {
        if (!asked && mc.getConnection() != null) PacketDistributor.sendToServer(new FilmSeenPayload(id, true));
        asked = true;
        return false;
    }

    @Override
    Component hint(Minecraft mc) {
        if (asked && watching > 1) return Component.translatable("killclaude.camera.skip.waiting", votes, watching);
        if (votes > 0 && !asked) return Component.translatable("killclaude.camera.skip.join", KeyCaps.of(mc.options.keyJump), votes, watching);
        return super.hint(mc);
    }

    /** From the server: how many of those who watch want it skipped. */
    void votes(int boss, int votes, int watching) {
        if (boss != id) return;
        this.votes = votes;
        this.watching = watching;
    }

    boolean shows(int boss) {
        return boss == id;
    }

    @Override
    void ended(Minecraft mc) {
        GameMusic.entrance(GameMusic.Entrance.NONE);
        if (mc.getConnection() == null) return;
        PacketDistributor.sendToServer(new FilmSeenPayload(id, false));
        if (!named) BossCard.plain(id);
    }
}
