package com.killclaude.rooms.finale;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.Stat;
import com.killclaude.combat.StatSheet;
import com.killclaude.director.BossBattle;
import com.killclaude.enemy.boss.FinalBossEntity;
import com.killclaude.layout.FinalBoss;
import com.killclaude.layout.Layers;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import java.util.List;
import net.minecraft.network.chat.Component;

/** The fight every final boss has in common. Each layer names its own ({@link com.killclaude.layout.Layer#finals}), and its seed picks one. */
public final class FinalBosses {
    private FinalBosses() {}

    /** Those of every layer, those that still fight on a court of their own, and a parked one that only the playground starts. */
    public static List<FinalBoss> all() {
        return java.util.stream.Stream.of(Layers.ALL, Layers.COURTS, Layers.PARKED).flatMap(List::stream).flatMap(layer -> layer.finals().stream()).distinct().toList();
    }

    /**
     * @param mountains mountain shrines used: each makes it half as tough again and hit a quarter harder
     * @param health    its own is multiplied by this, for the difficulty
     */
    public static BossBattle fight(FinalBoss which, LiveSite live, List<String> branches, int party, int mountains, double health, long seed) {
        FinaleFloor floor = new FinaleFloor(live);
        if (which.piers()) floor.raisePiers();
        Site.Boss spec = new Site.Boss(which.entity(), live.site.examFloor.centre(), (site, boss) -> {
            which.entrance().enter((FinalBossEntity) boss, floor, branches);
            if (mountains > 0) Combat.api().stats(boss).setModifier(KcIds.id("mountains"), Stat.DAMAGE, StatSheet.Op.MULTIPLY, 1 + 0.25 * mountains);
        }, (site, round) -> floor.say(Component.translatable("killclaude.boss." + which.id() + ".round" + round)), player -> {});
        return new BossBattle(live, spec, live.site.examSpawns, party, health * (1 + 0.5 * mountains), seed);
    }
}
