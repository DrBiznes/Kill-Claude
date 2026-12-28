package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.follower.FollowerEntity;
import com.killclaude.follower.Sight;
import com.killclaude.follower.WalkingClaude;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Layers;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.world.hub.host.Ways;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Claude who comes along into a run (docs/FOLLOWER.md). */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class FollowerGameTests {
    private FollowerGameTests() {}

    /** Every layer has something for him to look at, with a place to stand near it. */
    @GameTest(template = "empty")
    public static void claudeFindsWhatIsWrong(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (Layer layer : Layers.ALL) {
            for (String map : layer.maps()) {
                Site site = Levels.get(map).join();
                List<Sight> sights = Sight.in(site);
                if (sights.isEmpty()) wrong.add(map + ": nothing is wrong here");
                for (Sight sight : sights) {
                    boolean room = false;
                    for (int turn = 0; turn < 8 && !room; turn++) {
                        Vec3 at = sight.at().add(Math.sin(turn * Math.PI / 4) * 2.2, 0, Math.cos(turn * Math.PI / 4) * 2.2);
                        Vec3 ground = Ways.ground(site, at.x, at.y, at.z);
                        room = ground != null && Math.abs(ground.y - sight.at().y) < 3;
                    }
                    if (!room) wrong.add(map + ": nowhere to stand at " + sight);
                }
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join(" | ", wrong));
        helper.succeed();
    }

    /** Nothing aims at him, hits him or bumps into him, and he has a set line for everything, short enough for his bubble. */
    @GameTest(template = "empty")
    public static void claudeIsInNobodysWay(GameTestHelper helper) {
        FollowerEntity claude = WalkingClaude.FOLLOWER.get().create(helper.getLevel());
        helper.assertTrue(claude != null && !claude.isPickable() && !claude.canBeHitByProjectile() && !claude.isPushable() && !claude.canBeCollidedWith(), "somebody can run into him");
        helper.assertTrue(!claude.hurt(helper.getLevel().damageSources().generic(), 5), "he can be hurt");
        String base = "killclaude.follower.";
        for (String event : new String[] {"arrive", "sees", "no_fighting", "after_fight", "keeper.meets", "keeper.answers", "keeper.goes"}) helper.assertTrue(Language.getInstance().has(base + event + ".1"), "nothing to say for " + event);
        Language.getInstance().getLanguageData().forEach((key, line) -> {
            if (key.startsWith(base)) helper.assertTrue(line.length() <= 60 && !line.contains("Grok"), key + " is too long or says too much");
        });
        helper.succeed();
    }
}
